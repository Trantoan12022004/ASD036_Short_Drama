package com.dramaclips.shortdrama.reel.story.api

import com.dramaclips.shortdrama.reel.story.model.CategoryEntity
import com.dramaclips.shortdrama.reel.story.model.EpisodeEntity
import com.dramaclips.shortdrama.reel.story.model.MovieCard
import com.dramaclips.shortdrama.reel.story.model.MovieEntity
import java.math.BigDecimal

object FilmMapper {
    // Helper: resolve 1 giá trị text theo ngôn ngữ ưu tiên, fallback sang ngôn ngữ đầu tiên
    private fun List<LocaleTextResponse>.pickValue(preferredLang: String = "en"): String {
        val matched = firstOrNull { it.languageCode == preferredLang }?.value
        if (matched != null) {
            return matched
        }
        return firstOrNull()?.value ?: ""
    }

    // Map FilmListResponse sang MovieCard để hiển thị trực tiếp (không qua DB)
    fun FilmListResponse.toMovieCard(preferredLang: String = "en"): MovieCard {
        return MovieCard(
            id = id,
            title = names.pickValue(preferredLang),
            posterUrl = covers.pickValue(preferredLang),
            rating = rating.toFloat(),
            viewCount = viewCount,
            badgeText = categories.firstOrNull()?.slug
        )
    }

    // Map FilmListResponse sang MovieEntity để lưu vào Room.
    // KHÔNG resolve lang - lưu thẳng toàn bộ list đa ngôn ngữ từ API.
    fun FilmListResponse.toMovieEntity(): MovieEntity {
        return MovieEntity(
            id = id,
            legacyId = legacyId,
            names = names,
            covers = covers,
            rating = rating.toFloat(),
            viewCount = viewCount,
            searchCount = searchCount,
            totalEpisode = totalEpisode,
            subtitle = subtitle,
            firstEpisodeId = firstEpisode.id
        )
    }

    // Map GenreResponse sang CategoryEntity để lưu vào Room.
    // KHÔNG resolve lang - lưu thẳng toàn bộ list translations từ API.
    fun GenreResponse.toCategoryEntity(): CategoryEntity? {
        val categoryId = id
        if (categoryId == null) {
            return null
        }
        val resolvedSlug: String
        if (slug != null) {
            resolvedSlug = slug
        } else {
            resolvedSlug = ""
        }
        // Nếu không có translations, tạo 1 entry giả từ slug để UI vẫn hiển thị được
        val resolvedTranslations: List<LocaleTextResponse>
        if (!translations.isNullOrEmpty()) {
            resolvedTranslations = translations
        } else {
            resolvedTranslations = listOf(LocaleTextResponse(value = resolvedSlug))
        }
        return CategoryEntity(
            id = categoryId,
            slug = resolvedSlug,
            translations = resolvedTranslations
        )
    }

    // Map tập đầu tiên (firstEpisode) của 1 phim trong danh sách sang EpisodeEntity.
    // Được gọi ngay khi đồng bộ catalog để phim nào cũng có sẵn 1 row episode-1 trong Room,
    // nhờ vậy user có thể bấm yêu thích 1 phim ngay từ Home mà không cần mở chi tiết phim trước.
    // KHÔNG resolve lang - lưu thẳng toàn bộ list đa ngôn ngữ từ API.
    fun FilmListResponse.toFirstEpisodeEntity(): EpisodeEntity? {
        val segment = firstEpisode
        val episodeId = segment.id
        if (episodeId == null) {
            return null
        }

        // Resolve số tập: server trả về 0-based index, UI hiển thị 1-based
        val resolvedEpisodeNumber: Int
        if (segment.episodeNumber != null) {
            resolvedEpisodeNumber = segment.episodeNumber + 1
        } else {
            resolvedEpisodeNumber = 1
        }

        val resolvedViewCount: Long
        if (segment.viewCount != null) {
            resolvedViewCount = segment.viewCount
        } else {
            resolvedViewCount = viewCount
        }

        // Poster tập: ưu tiên thumbnail riêng, nếu không có dùng covers của phim
        val resolvedPosters: List<LocaleTextResponse>
        val thumbnails = segment.thumbnails
        if (!thumbnails.isNullOrEmpty()) {
            resolvedPosters = thumbnails
        } else {
            resolvedPosters = covers
        }

        return EpisodeEntity(
            id = episodeId,
            movieId = id,
            movieNames = names,
            posters = resolvedPosters,
            episodeNumber = resolvedEpisodeNumber,
            totalEpisode = totalEpisode,
            url = segment.url,
            premium = segment.premium ?: false,
            rating = segment.rating?.toFloat(),
            viewCount = resolvedViewCount,
            subtitleUrl = resolveSubtitleUrl(segment),
            subtitles = segment.subtitles,
            thumbnails = segment.thumbnails
        )
    }

    // Map 1 tập phim trong màn chi tiết phim (FilmDetailResponse.episodes) sang EpisodeEntity.
    // Trả về null nếu server không có id cho tập hoặc phim (không đủ dữ liệu để cache).
    // KHÔNG resolve lang - lưu thẳng toàn bộ list đa ngôn ngữ từ API.
    fun toEpisodeEntity(detail: FilmDetailResponse, segment: SegmentResponse): EpisodeEntity? {
        val episodeId = segment.id
        val movieId = detail.id
        if (episodeId == null || movieId == null) {
            return null
        }

        // Lưu toàn bộ names đa ngôn ngữ, nếu không có thì tạo list rỗng
        val movieNameList: List<LocaleTextResponse>
        if (!detail.names.isNullOrEmpty()) {
            movieNameList = detail.names
        } else {
            movieNameList = emptyList()
        }

        // Poster tập: ưu tiên thumbnail riêng, nếu không có dùng covers của phim
        val resolvedPosters: List<LocaleTextResponse>
        val thumbnails = segment.thumbnails
        if (!thumbnails.isNullOrEmpty()) {
            resolvedPosters = thumbnails
        } else if (!detail.covers.isNullOrEmpty()) {
            resolvedPosters = detail.covers
        } else {
            resolvedPosters = emptyList()
        }

        val totalEpisode: Int
        if (detail.totalEpisode != null) {
            totalEpisode = detail.totalEpisode
        } else {
            totalEpisode = 0
        }

        return EpisodeEntity(
            id = episodeId,
            movieId = movieId,
            movieNames = movieNameList,
            posters = resolvedPosters,
            episodeNumber = (segment.episodeNumber ?: 0) + 1,
            totalEpisode = totalEpisode,
            url = segment.url,
            premium = segment.premium ?: false,
            rating = segment.rating?.toFloat(),
            viewCount = segment.viewCount ?: 0L,
            subtitleUrl = resolveSubtitleUrl(segment),
            subtitles = segment.subtitles,
            thumbnails = segment.thumbnails
        )
    }

    // Chuyển đổi từ EpisodeEntity trong Room sang SegmentResponse cho Player UI
    fun EpisodeEntity.toSegmentResponse(): SegmentResponse {
        val ratingBigDecimal: BigDecimal?
        if (rating != null) {
            ratingBigDecimal = BigDecimal(rating.toString())
        } else {
            ratingBigDecimal = null
        }
        return SegmentResponse(
            id = id,
            legacyId = null,
            episodeNumber = episodeNumber - 1,
            url = url,
            premium = premium,
            rating = ratingBigDecimal,
            viewCount = viewCount,
            thumbnails = thumbnails,
            subtitles = subtitles
        )
    }

    // Chuyển danh sách EpisodeEntity từ Room DB thành FilmDetailResponse cho PlayVideoActivity.
    // Resolve tên/poster theo ngôn ngữ hiện tại khi build response.
    fun buildFilmDetailFromEntities(
        movieId: Long,
        entities: List<EpisodeEntity>,
        preferredLang: String
    ): FilmDetailResponse? {
        if (entities.isEmpty()) {
            return null
        }
        val firstItem = entities[0]
        val segmentList = mutableListOf<SegmentResponse>()
        for (item in entities) {
            segmentList.add(item.toSegmentResponse())
        }
        val total = firstItem.totalEpisode
        val resolvedTitle = firstItem.movieNames.pickValue(preferredLang)
        val resolvedPoster = firstItem.posters.pickValue(preferredLang)
        return FilmDetailResponse(
            id = movieId,
            names = listOf(LocaleTextResponse(value = resolvedTitle)),
            covers = listOf(LocaleTextResponse(value = resolvedPoster)),
            totalEpisode = total,
            episodes = segmentList
        )
    }

    // Map ngược MovieEntity (đọc từ Room) sang MovieCard để tái sử dụng adapter UI hiện có.
    // Yêu cầu truyền lang để resolve tên/poster theo ngôn ngữ hiện tại.
    fun MovieEntity.toMovieCard(lang: String, isFavorite: Boolean = false): MovieCard {
        val resolvedTitle = names.pickValue(lang)
        val resolvedPoster = covers.pickValue(lang)
        return MovieCard(
            id = id,
            title = resolvedTitle,
            posterUrl = resolvedPoster,
            rating = rating,
            viewCount = viewCount,
            badgeText = null,
            isFavorite = isFavorite
        )
    }

    // Lấy URL phụ đề của tập: subtitleUrl từ subtitles list (không cần lang vì đây là URL để ExoPlayer tự xử lý)
    private fun resolveSubtitleUrl(segment: SegmentResponse): String? {
        val subtitles = segment.subtitles
        if (subtitles.isNullOrEmpty()) {
            return null
        }
        // Lấy URL đầu tiên có giá trị
        for (subtitle in subtitles) {
            val value = subtitle.value
            if (!value.isNullOrBlank()) {
                return value
            }
        }
        return null
    }
}