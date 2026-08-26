package com.example.basekotlin.model

// Map EpisodeEntity (Room) sang WatchedEpisode (UI model dùng cho PlaylistAdapter)
fun EpisodeEntity.toWatchedEpisode(): WatchedEpisode {
    return WatchedEpisode(
        episodeId = id,
        movieId = movieId,
        movieTitle = movieTitle,
        posterUrl = posterUrl,
        episodeNumber = episodeNumber,
        totalEpisode = totalEpisode,
        viewCount = viewCount,
        isFavorite = isFavorite,
        lastWatchedAt = lastWatchedAt
    )
}