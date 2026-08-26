package com.example.basekotlin.api

import com.example.basekotlin.model.CategoryEntity
import com.example.basekotlin.model.EpisodeEntity
import com.example.basekotlin.model.MovieCard
import com.example.basekotlin.model.MovieEntity

object FilmMapper {
    private fun List<LocaleTextResponse>.pickValue(preferredLang: String = "en"): String {
        return firstOrNull { it.languageCode == preferredLang }?.value
            ?: firstOrNull()?.value
            ?: ""
    }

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

    fun FilmListResponse.toMovieEntity(preferredLang: String): MovieEntity {
        return MovieEntity(
            id = id,
            legacyId = legacyId,
            title = names.pickValue(preferredLang),
            posterUrl = covers.pickValue(preferredLang),
            rating = rating.toFloat(),
            viewCount = viewCount,
            searchCount = searchCount,
            totalEpisode = totalEpisode,
            subtitle = subtitle,
            firstEpisodeId = firstEpisode.id
        )
    }

    fun GenreResponse.toCategoryEntity(preferredLang: String): CategoryEntity? {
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
        val resolvedName: String
        if (translations != null) {
            resolvedName = translations.pickValue(preferredLang)
        } else {
            resolvedName = resolvedSlug
        }
        return CategoryEntity(id = categoryId, slug = resolvedSlug, name = resolvedName)
    }

    // Map tập đầu tiên (firstEpisode) của 1 phim trong danh sách sang EpisodeEntity.
    // Được gọi ngay khi đồng bộ catalog để phim nào cũng có sẵn 1 row episode-1 trong Room,
    // nhờ vậy user có thể bấm yêu thích 1 phim ngay từ Home mà không cần mở chi tiết phim trước.
    fun FilmListResponse.toFirstEpisodeEntity(preferredLang: String): EpisodeEntity? {
        val segment = firstEpisode
        val episodeId = segment.id
        if (episodeId == null) {
            return null
        }
        val movieTitle = names.pickValue(preferredLang)
        val moviePoster = covers.pickValue(preferredLang)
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
        return EpisodeEntity(
            id = episodeId,
            movieId = id,
            movieTitle = movieTitle,
            posterUrl = resolveEpisodePoster(segment, moviePoster, preferredLang),
            episodeNumber = resolvedEpisodeNumber,
            totalEpisode = totalEpisode,
            url = segment.url,
            premium = segment.premium ?: false,
            rating = segment.rating?.toFloat(),
            viewCount = resolvedViewCount,
            subtitleUrl = resolveSubtitle(segment, preferredLang)
        )
    }

    // Map 1 tập phim trong màn chi tiết phim (FilmDetailResponse.episodes) sang EpisodeEntity.
    // Trả về null nếu server không có id cho tập hoặc phim (không đủ dữ liệu để cache).
    fun toEpisodeEntity(detail: FilmDetailResponse, segment: SegmentResponse, preferredLang: String): EpisodeEntity? {
        val episodeId = segment.id
        val movieId = detail.id
        if (episodeId == null || movieId == null) {
            return null
        }
        val movieTitle: String
        if (detail.names != null) {
            movieTitle = detail.names.pickValue(preferredLang)
        } else {
            movieTitle = ""
        }
        val moviePoster: String
        if (detail.covers != null) {
            moviePoster = detail.covers.pickValue(preferredLang)
        } else {
            moviePoster = ""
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
            movieTitle = movieTitle,
            posterUrl = resolveEpisodePoster(segment, moviePoster, preferredLang),
            episodeNumber = (segment.episodeNumber ?: 0) + 1,
            totalEpisode = totalEpisode,
            url = segment.url,
            premium = segment.premium ?: false,
            rating = segment.rating?.toFloat(),
            viewCount = segment.viewCount ?: 0L,
            subtitleUrl = resolveSubtitle(segment, preferredLang)
        )
    }

    // Ưu tiên thumbnail riêng của tập, nếu không có thì dùng poster của phim
    private fun resolveEpisodePoster(segment: SegmentResponse, moviePoster: String, preferredLang: String): String {
        val thumbnails = segment.thumbnails
        if (thumbnails != null) {
            val thumbnailValue = thumbnails.pickValue(preferredLang)
            if (thumbnailValue.isNotBlank()) {
                return thumbnailValue
            }
        }
        return moviePoster
    }

    private fun resolveSubtitle(segment: SegmentResponse, preferredLang: String): String? {
        val subtitles = segment.subtitles
        if (subtitles == null) {
            return null
        }
        return subtitles.pickValue(preferredLang)
    }

    // Map ngược MovieEntity (đọc từ Room) sang MovieCard để tái sử dụng adapter UI hiện có
    fun MovieEntity.toMovieCard(isFavorite: Boolean = false): MovieCard {
        return MovieCard(
            id = id,
            title = title,
            posterUrl = posterUrl,
            rating = rating,
            viewCount = viewCount,
            badgeText = null,
            isFavorite = isFavorite
        )
    }
}