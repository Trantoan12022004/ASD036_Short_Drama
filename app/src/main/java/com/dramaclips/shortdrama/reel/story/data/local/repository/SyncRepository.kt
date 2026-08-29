package com.dramaclips.shortdrama.reel.story.data.local.repository

import android.content.Context
import android.util.Log
import com.dramaclips.shortdrama.reel.story.api.FilmListResponse
import com.dramaclips.shortdrama.reel.story.api.FilmMapper
import com.dramaclips.shortdrama.reel.story.api.FilmMapper.toCategoryEntity
import com.dramaclips.shortdrama.reel.story.api.FilmMapper.toFirstEpisodeEntity
import com.dramaclips.shortdrama.reel.story.api.FilmMapper.toMovieEntity
import com.dramaclips.shortdrama.reel.story.data.local.AppDatabase
import com.dramaclips.shortdrama.reel.story.model.CategoryEntity
import com.dramaclips.shortdrama.reel.story.model.EpisodeEntity
import com.dramaclips.shortdrama.reel.story.model.MovieCategoryCrossRef
import com.dramaclips.shortdrama.reel.story.model.MovieEntity
import com.dramaclips.shortdrama.reel.story.util.SharedPreUtils
import java.util.concurrent.TimeUnit

class SyncRepository(private val context: Context) {

    companion object {
        // Khoảng thời gian tối thiểu giữa 2 lần đồng bộ catalog: 1 ngày
        private val SYNC_INTERVAL_MS = TimeUnit.DAYS.toMillis(1)
        private const val KEY_LAST_SYNC_AT = "KEY_CATALOG_LAST_SYNC_AT"
        private const val KEY_LAST_SYNC_LANG = "KEY_CATALOG_LAST_SYNC_LANG"
    }

    private val remoteRepository = MovieRepository(context)
    private val movieCatalogDao = AppDatabase.Companion.getInstance(context).movieCatalogDao()
    private val localEpisodeRepository = LocalEpisodeRepository(context)

    // Chỉ gọi API đồng bộ nếu: chưa từng đồng bộ, hoặc đã quá 1 ngày kể từ lần đồng bộ thành công
    // gần nhất. Truyền forceSync = true để ép đồng bộ ngay lập tức (ví dụ pull-to-refresh).
    // Lưu ý: không còn cần sync lại khi đổi ngôn ngữ vì dữ liệu đa ngôn ngữ đã được lưu đầy đủ
    // trong DB - resolve lang chỉ xảy ra khi đọc ra UI.
    suspend fun syncIfNeeded(preferredLang: String, forceSync: Boolean = false): Result<Unit> {
        val prefs = SharedPreUtils.Companion.getInstance()
        val lastSyncAt = prefs.getLong(KEY_LAST_SYNC_AT, 0L)
        val now = System.currentTimeMillis()
        val elapsedMs = now - lastSyncAt

        val neverSynced = lastSyncAt <= 0L
        val isExpired = elapsedMs >= SYNC_INTERVAL_MS

        if (!forceSync && !neverSynced && !isExpired) {
            val elapsedMinutes = elapsedMs / 60000L
            Log.d("SyncRepository", "Bỏ qua đồng bộ, lần cuối cách đây $elapsedMinutes phút")
            return Result.success(Unit)
        }

        val result = syncAll(preferredLang)
        if (result.isSuccess) {
            prefs.setLong(KEY_LAST_SYNC_AT, now)
            // Lưu lại lang để tham khảo (không còn dùng để trigger re-sync)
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

            // KHÔNG truyền preferredLang vào mergeSection - toMovieEntity() lưu raw data
            mergeSection(trendingList, mergedMovies, allCategories, crossRefSet) { entity, order ->
                entity.copy(isTrending = true, trendingOrder = order)
            }
            mergeSection(spotlightList, mergedMovies, allCategories, crossRefSet) { entity, order ->
                entity.copy(isSpotlight = true, spotlightOrder = order)
            }
            mergeSection(newReleaseList, mergedMovies, allCategories, crossRefSet) { entity, order ->
                entity.copy(isNewRelease = true, newReleaseOrder = order)
            }
            mergeSection(topSearchList, mergedMovies, allCategories, crossRefSet) { entity, _ ->
                entity.copy(isTopSearch = true)
            }

            movieCatalogDao.replaceAll(
                categories = allCategories.values.toList(),
                movies = mergedMovies.values.toList(),
                crossRefs = crossRefSet.toList()
            )

            // Cache episode-1 nhanh chóng cho các phim gặp được (không cần lang)
            val allFilms = trendingList + spotlightList + newReleaseList + topSearchList
            val firstEpisodeById: MutableMap<Long, EpisodeEntity> = mutableMapOf()
            for (filmItem in allFilms) {
                val episodeEntity = filmItem.toFirstEpisodeEntity()
                if (episodeEntity != null) {
                    firstEpisodeById[episodeEntity.id] = episodeEntity
                }
            }
            if (firstEpisodeById.isNotEmpty()) {
                localEpisodeRepository.upsertEpisodesMetadata(firstEpisodeById.values.toList())
            }

            // Tải chi tiết và lưu toàn bộ danh sách tập của tất cả các phim vào Room Database
            val uniqueMovieIds = mergedMovies.keys.toList()
            val allEpisodeEntities = mutableListOf<EpisodeEntity>()
            for (movieId in uniqueMovieIds) {
                val detailResult = remoteRepository.getMovieDetail(movieId)
                if (detailResult.isSuccess) {
                    val detail = detailResult.getOrNull()
                    if (detail != null) {
                        val episodeList = detail.episodes
                        if (episodeList != null) {
                            for (segment in episodeList) {
                                // KHÔNG truyền preferredLang - toEpisodeEntity() lưu raw data
                                val entity = FilmMapper.toEpisodeEntity(detail, segment)
                                if (entity != null) {
                                    allEpisodeEntities.add(entity)
                                }
                            }
                        }
                    }
                }
            }

            if (allEpisodeEntities.isNotEmpty()) {
                localEpisodeRepository.upsertEpisodesMetadata(allEpisodeEntities)
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("SyncRepository", "Sync catalog failed", e)
            Result.failure(e)
        }
    }

    // Merge 1 danh sách phim vào map tổng.
    // Nếu phim đã tồn tại (xuất hiện ở nhiều section), giữ nguyên data raw đã có và chỉ apply flag mới.
    // Không cần re-resolve lang vì data lưu dạng raw List<LocaleTextResponse>.
    private fun mergeSection(
        source: List<FilmListResponse>,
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
                // Phim đã tồn tại: giữ nguyên raw data (names, covers), chỉ cập nhật flag
                baseEntity = existingEntity
            } else {
                // Phim mới: tạo entity với toàn bộ raw data đa ngôn ngữ
                baseEntity = filmItem.toMovieEntity()
            }

            val updatedEntity = applyFlag(baseEntity, index)
            mergedMovies[filmItem.id] = updatedEntity

            for (genre in filmItem.categories) {
                val categoryEntity = genre.toCategoryEntity()
                if (categoryEntity != null) {
                    allCategories[categoryEntity.id] = categoryEntity
                    crossRefSet.add(
                        MovieCategoryCrossRef(
                            movieId = filmItem.id,
                            categoryId = categoryEntity.id
                        )
                    )
                }
            }
            index = index + 1
        }
    }
}