package com.dramaclips.shortdrama.reel.story.model

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

// Dùng khi cần đọc 1 phim kèm toàn bộ thể loại của nó trong 1 lần query
data class MovieWithCategories(
    @Embedded val movie: MovieEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = MovieCategoryCrossRef::class,
            parentColumn = "movieId",
            entityColumn = "categoryId"
        )
    )
    val categories: List<CategoryEntity>
)

// Dùng khi cần đọc 1 phim kèm các tập đã cache của nó
data class MovieWithEpisodes(
    @Embedded val movie: MovieEntity,
    @Relation(parentColumn = "id", entityColumn = "movieId")
    val episodes: List<EpisodeEntity>
)