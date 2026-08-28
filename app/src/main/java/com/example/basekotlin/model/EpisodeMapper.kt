package com.example.basekotlin.model

// Map EpisodeEntity (Room) sang WatchedEpisode (UI model dùng cho PlaylistAdapter).
// Yêu cầu truyền lang để resolve tên phim và poster đúng ngôn ngữ hiện tại.
fun EpisodeEntity.toWatchedEpisode(lang: String): WatchedEpisode {
    return WatchedEpisode(
        episodeId = id,
        movieId = movieId,
        movieTitle = resolveTitle(lang),
        posterUrl = resolvePoster(lang),
        episodeNumber = episodeNumber,
        totalEpisode = totalEpisode,
        viewCount = viewCount,
        isFavorite = isFavorite,
        favoritedAt = favoritedAt,
        lastWatchedAt = lastWatchedAt
    )
}