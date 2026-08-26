package com.example.basekotlin.util

import android.Manifest
import com.example.basekotlin.model.MovieCard

object GlobalData {
    val NOTIFICATIONS_PERMISSION = Manifest.permission.POST_NOTIFICATIONS
    val NOTIFICATIONS_REQUEST_CODE = 102

    val IS_AGE_CONFIRM = "IS_AGE_CONFIRM"

//    val listAllTrending: MutableList<MovieCard> = mutableListOf()
//    val listAllNewRelease: MutableList<MovieCard> = mutableListOf()
//    val listAllSpotlightDrama: MutableList<MovieCard> = mutableListOf()
//    val listAllMovieHome: MutableList<MovieCard> = mutableListOf()
}