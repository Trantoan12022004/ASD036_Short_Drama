package com.example.basekotlin.data.local.repository

import android.content.Context
import android.util.Log
import com.example.basekotlin.api.FilmListResponse
import com.example.basekotlin.api.FilmMapper.toCategoryEntity
import com.example.basekotlin.api.FilmMapper.toFirstEpisodeEntity
import com.example.basekotlin.api.FilmMapper.toMovieEntity
import com.example.basekotlin.data.local.AppDatabase
import com.example.basekotlin.model.CategoryEntity
import com.example.basekotlin.model.EpisodeEntity
import com.example.basekotlin.model.MovieCategoryCrossRef
import com.example.basekotlin.model.MovieEntity
import com.example.basekotlin.util.SharedPreUtils
import java.util.concurrent.TimeUnit

class SyncRepository(private val context: Context) {

    companion object {
        // Khoảng thời gian tối thiểu giữa 2 lần đồng bộ catalog: 1 ngày
        private val SYNC_INTERVAL_MS = TimeUnit.DAYS.toMillis(1)
        private const val KEY_LAST_SYNC_AT = "KEY_CATALOG_LAST_SYNC_AT"
        private const val KEY_LAST_SYNC_LANG = "KEY_CATALOG_LAST_SYNC_LANG"
    }

    private val remoteRepository = MovieRepository(context)
    private val movieCatalogDao = AppDatabase.getInstance(context).movieCatalogDao()
    private val localEpisodeRepository = LocalEpisodeRepository(context)

    // Chỉ gọi API đồng bộ nếu: chưa từng đồng bộ, hoặc đã quá 1 ngày kể từ lần đồng bộ thành công
    // gần nhất, hoặc ngôn ngữ hiện tại khác ngôn ngữ lúc đồng bộ gần nhất (đổi ngôn ngữ cần cập nhật
    // lại title/category ngay, không chờ đủ 1 ngày). Truyền forceSync = true để ép đồng bộ ngay lập tức
    // (ví dụ dùng cho tính năng pull-to-refresh sau này).
    suspend fun syncIfNeeded(preferredLang: String, forceSync: Boolean = false): Result<Unit> {
        val prefs = SharedPreUtils.getInstance()
        val lastSyncAt = prefs.getLong(KEY_LAST_SYNC_AT, 0L)
        val lastSyncLang = prefs.getString(KEY_LAST_SYNC_LANG, "")
        val now = System.currentTimeMillis()
        val elapsedMs = now - lastSyncAt

        val neverSynced = lastSyncAt <= 0L
        val isExpired = elapsedMs >= SYNC_INTERVAL_MS
        val languageChanged = lastSyncLang != preferredLang

        if (!forceSync && !neverSynced && !isExpired && !languageChanged) {
            val elapsedMinutes = elapsedMs / 60000L
            Log.d("SyncRepository", "Bỏ qua đồng bộ, lần cuối cách đây $elapsedMinutes phút")
            return Result.success(Unit)
        }

        val result = syncAll(preferredLang)
        if (result.isSuccess) {
            prefs.setLong(KEY_LAST_SYNC_AT, now)
            prefs.setString(KEY_LAST_SYNC_LANG, preferredLang)
        }
        return result
    }

    suspend fun syncAll(preferredLang: String): Result<Unit> {
        return try {
            val trendingResult = remoteRepository.getTopViewedMovies()
            val spotlightResult = remoteRepository.getTopRatedMovies()
            val newReleaseResult = remoteRepository.getMoviesByPage(page = 0)
            val topSearchResult = remoteRepository.getTopSearchedMovies()

            val trendingList = trendingResult.getOrDefault(emptyList())
            val spotlightList = spotlightResult.getOrDefault(emptyList())
            val newReleaseList: List<FilmListResponse>
            val newReleasePage = newReleaseResult.getOrNull()
            if (newReleasePage != null) {
                newReleaseList = newReleasePage.items
            } else {
                newReleaseList = emptyList()
            }
            val topSearchList = topSearchResult.getOrDefault(emptyList())

            val mergedMovies: MutableMap<Long, MovieEntity> = mutableMapOf()
            val allCategories: MutableMap<Long, CategoryEntity> = mutableMapOf()
            val crossRefSet: MutableSet<MovieCategoryCrossRef> = mutableSetOf()

            mergeSection(trendingList, preferredLang, mergedMovies, allCategories, crossRefSet) { entity, order ->
                entity.copy(isTrending = true, trendingOrder = order)
            }
            mergeSection(spotlightList, preferredLang, mergedMovies, allCategories, crossRefSet) { entity, order ->
                entity.copy(isSpotlight = true, spotlightOrder = order)
            }
            mergeSection(newReleaseList, preferredLang, mergedMovies, allCategories, crossRefSet) { entity, order ->
                entity.copy(isNewRelease = true, newReleaseOrder = order)
            }
            mergeSection(topSearchList, preferredLang, mergedMovies, allCategories, crossRefSet) { entity, _ ->
                entity.copy(isTopSearch = true)
            }

            movieCatalogDao.replaceAll(
                categories = allCategories.values.toList(),
                movies = mergedMovies.values.toList(),
                crossRefs = crossRefSet.toList()
            )

            // Cache episode-1 của mọi phim gặp được, để có thể yêu thích 1 phim ngay từ Home
            // mà không cần mở chi tiết phim trước. Upsert giữ nguyên isFavorite/lastWatchedAt cũ.
            val allFilms = trendingList + spotlightList + newReleaseList + topSearchList
            val firstEpisodeById: MutableMap<Long, EpisodeEntity> = mutableMapOf()
            for (filmItem in allFilms) {
                val episodeEntity = filmItem.toFirstEpisodeEntity(preferredLang)
                if (episodeEntity != null) {
                    firstEpisodeById[episodeEntity.id] = episodeEntity
                }
            }
            localEpisodeRepository.upsertEpisodesMetadata(firstEpisodeById.values.toList())

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("SyncRepository", "Sync catalog failed", e)
            Result.failure(e)
        }
    }

    private fun mergeSection(
        source: List<FilmListResponse>,
        preferredLang: String,
        mergedMovies: MutableMap<Long, MovieEntity>,
        allCategories: MutableMap<Long, CategoryEntity>,
        crossRefSet: MutableSet<MovieCategoryCrossRef>,
        applyFlag: (MovieEntity, Int) -> MovieEntity
    ) {
        var index = 0
        for (filmItem in source) {
            val existingEntity = mergedMovies[filmItem.id]
            val baseEntity: MovieEntity
            if (existingEntity != null) {
                baseEntity = existingEntity
            } else {
                baseEntity = filmItem.toMovieEntity(preferredLang)
            }

            val updatedEntity = applyFlag(baseEntity, index)
            mergedMovies[filmItem.id] = updatedEntity

            for (genre in filmItem.categories) {
                val categoryEntity = genre.toCategoryEntity(preferredLang)
                if (categoryEntity != null) {
                    allCategories[categoryEntity.id] = categoryEntity
                    crossRefSet.add(MovieCategoryCrossRef(movieId = filmItem.id, categoryId = categoryEntity.id))
                }
            }
            index = index + 1
        }
    }
}