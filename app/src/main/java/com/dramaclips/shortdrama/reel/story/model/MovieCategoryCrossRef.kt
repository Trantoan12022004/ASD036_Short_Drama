package com.dramaclips.shortdrama.reel.story.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

// Quan hệ N-N giữa Movie và Category
@Entity(
    tableName = "movie_category_cross_ref",
    primaryKeys = ["movieId", "categoryId"],
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["id"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("categoryId"), Index("movieId")]
)
data class MovieCategoryCrossRef(
    val movieId: Long,
    val categoryId: Long
)