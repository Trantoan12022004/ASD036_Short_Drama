package com.dramaclips.shortdrama.reel.story.data.local.repository

import android.content.Context
import android.util.Log
import com.dramaclips.shortdrama.reel.story.api.DramaApiIntegrator
import com.dramaclips.shortdrama.reel.story.api.FilmDetailResponse
import com.dramaclips.shortdrama.reel.story.api.FilmListResponse
import com.dramaclips.shortdrama.reel.story.api.FilmPageResponse
import com.sulotion.security.KeyStoreManager

class MovieRepository(private val context: Context) {

    // Lấy service singleton và header từ DramaApiIntegrator
    private val service = DramaApiIntegrator.getService(context)
    private fun buildHeaders(): KeyStoreManager.TimeBoundApiHeaders {
        return DramaApiIntegrator.createHeaders(context)
    }

    // ─── Home Screen ─────────────────────────────────────────

    suspend fun getTopViewedMovies(): Result<List<FilmListResponse>> {
        return try {
            val h = buildHeaders()
            val result = service.getTopViewedMovies(
                apiKeyToken = h.apiKeyToken,
                packageName = h.packageName,
                deviceId = h.deviceId,
                requestId = h.requestId,
                timestampMillis = h.timestamp
            )
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getTopRatedMovies(): Result<List<FilmListResponse>> {
        return try {
            val h = buildHeaders()
            val result = service.getTopRatedMovies(
                apiKeyToken = h.apiKeyToken,
                packageName = h.packageName,
                deviceId = h.deviceId,
                requestId = h.requestId,
                timestampMillis = h.timestamp
            )
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMoviesByPage(page: Int, size: Int = 20): Result<FilmPageResponse> {
        return try {
            val h = buildHeaders()
            val result = service.getAllMoviesByPage(
                apiKeyToken = h.apiKeyToken,
                packageName = h.packageName,
                deviceId = h.deviceId,
                requestId = h.requestId,
                timestampMillis = h.timestamp,
                page = page,
                size = size
            )
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCategoryNames(): Result<List<String>> {
        return try {
            val h = buildHeaders()
            val result = service.getCategoryNames(
                apiKeyToken = h.apiKeyToken,
                packageName = h.packageName,
                deviceId = h.deviceId,
                requestId = h.requestId,
                timestampMillis = h.timestamp
            )
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCategoryMovies(): Result<Map<String, List<FilmListResponse>>> {
        return try {
            val h = buildHeaders()
            val result = service.getCategoryMovies(
                apiKeyToken = h.apiKeyToken,
                packageName = h.packageName,
                deviceId = h.deviceId,
                requestId = h.requestId,
                timestampMillis = h.timestamp
            )
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Search Screen ────────────────────────────────────────

    suspend fun getTopSearchedMovies(): Result<List<FilmListResponse>> {
        return try {
            val h = buildHeaders()
            val result = service.getTopSearchedMovies(
                apiKeyToken = h.apiKeyToken,
                packageName = h.packageName,
                deviceId = h.deviceId,
                requestId = h.requestId,
                timestampMillis = h.timestamp
            )
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchMovies(keyword: String, page: Int = 0, size: Int = 20): Result<FilmPageResponse> {
        return try {
            val h = buildHeaders()
            val result = service.searchMovies(
                apiKeyToken = h.apiKeyToken,
                packageName = h.packageName,
                deviceId = h.deviceId,
                requestId = h.requestId,
                timestampMillis = h.timestamp,
                keyword = keyword,
                page = page,
                size = size
            )
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Movie Detail Screen ──────────────────────────────────

    suspend fun getMovieDetail(movieId: Long): Result<FilmDetailResponse> {
        return try {
            val h = buildHeaders()
            val result = service.getMovieEpisodeById(
                apiKeyToken = h.apiKeyToken,
                packageName = h.packageName,
                deviceId = h.deviceId,
                requestId = h.requestId,
                timestampMillis = h.timestamp,
                id = movieId
            )
            Log.d("DEBUG_PLAYER", "API RESPONSE: $result")
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMoviesByCategory(name: String, page: Int = 0, size: Int = 20): Result<FilmPageResponse> {
        return try {
            val h = buildHeaders()
            val result = service.getMoviesByCategory(
                apiKeyToken = h.apiKeyToken,
                packageName = h.packageName,
                deviceId = h.deviceId,
                requestId = h.requestId,
                timestampMillis = h.timestamp,
                name = name,
                page = page,
                size = size
            )
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


}
