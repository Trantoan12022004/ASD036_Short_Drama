package com.dramaclips.shortdrama.reel.story.ui.play_video.model

import com.dramaclips.shortdrama.reel.story.api.FilmDetailResponse
import com.dramaclips.shortdrama.reel.story.api.SegmentResponse

object PlayVideoMapper {

    fun buildEpisodeNumberList(detail: FilmDetailResponse): List<EpisodeNumberItem> {
        val totalEpisode: Int
        if (detail.totalEpisode != null) {
            totalEpisode = detail.totalEpisode
        } else {
            val episodeListSize = detail.episodes?.size
            if (episodeListSize != null) {
                totalEpisode = episodeListSize
            } else {
                totalEpisode = 0
            }
        }

        // Map episodeNumber -> SegmentResponse để tra cứu nhanh
        val segmentByNumber = mutableMapOf<Int, SegmentResponse>()
        val episodeList = detail.episodes
        if (episodeList != null) {
            for (segment in episodeList) {
                val episodeNumber = segment.episodeNumber
                if (episodeNumber != null) {
                    segmentByNumber[episodeNumber] = segment
                }
            }
        }

        val result = mutableListOf<EpisodeNumberItem>()
        var index = 0
        while (index < totalEpisode) {
            val segment = segmentByNumber[index]
            val hasUrl: Boolean
            if (segment != null && !segment.url.isNullOrBlank()) {
                hasUrl = true
            } else {
                hasUrl = false
            }
            result.add(EpisodeNumberItem(number = index, hasVideoUrl = hasUrl))
            index = index + 1
        }
        return result
    }
}