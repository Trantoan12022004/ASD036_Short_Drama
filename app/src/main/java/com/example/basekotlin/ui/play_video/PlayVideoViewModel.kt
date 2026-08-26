package com.example.basekotlin.ui.play_video

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.basekotlin.api.FilmDetailResponse
import com.example.basekotlin.api.FilmMapper
import com.example.basekotlin.data.local.repository.LocalEpisodeRepository
import com.example.basekotlin.data.local.repository.MovieRepository
import com.example.basekotlin.model.EpisodeEntity
import com.example.basekotlin.util.SystemUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PlayVideoViewModel(application: Application) : AndroidViewModel(application) {
    private val movieRepository = MovieRepository(application)
    // Repository duy nhất cho cache episode + trạng thái "đã xem"/"yêu thích"
    private val localEpisodeRepository = LocalEpisodeRepository(application)

    private var codeLang = SystemUtil.getPreLanguage(application)

    private val _filmDetail: MutableStateFlow<FilmDetailResponse?> = MutableStateFlow(null)
    val filmDetail: StateFlow<FilmDetailResponse?> = _filmDetail.asStateFlow()

    private val _currentEpisodeIndex: MutableStateFlow<Int> = MutableStateFlow(0)
    val currentEpisodeIndex: StateFlow<Int> = _currentEpisodeIndex.asStateFlow()

    private val _isLoading: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage: MutableStateFlow<String?> = MutableStateFlow(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun loadFilmDetail(movieId: Long) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = movieRepository.getMovieDetail(movieId)
            if (result.isSuccess) {
                val detail = result.getOrNull()
                _filmDetail.value = detail
                if (detail != null) {
                    cacheEpisodes(detail)
                }
            } else {
                val exception = result.exceptionOrNull()
                Log.e("PlayVideoViewModel", "Load film detail failed", exception)
                _errorMessage.value = exception?.message
            }
            _isLoading.value = false
        }
    }

    // Cache toàn bộ episode của phim vào Room. Dùng upsertEpisodesMetadata (merge, không xóa-rồi-chèn)
    // nên isFavorite/lastWatchedAt của các tập đã lưu trước đó sẽ KHÔNG bị mất.
    private suspend fun cacheEpisodes(detail: FilmDetailResponse) {
        val episodeList = detail.episodes
        if (episodeList == null) {
            return
        }
        val episodeEntities = mutableListOf<EpisodeEntity>()
        for (segment in episodeList) {
            val entity = FilmMapper.toEpisodeEntity(detail, segment, codeLang)
            if (entity != null) {
                episodeEntities.add(entity)
            }
        }
        localEpisodeRepository.upsertEpisodesMetadata(episodeEntities)
    }

    fun setCurrentEpisodeIndex(index: Int) {
        _currentEpisodeIndex.value = index
    }

    // Đánh dấu 1 tập là "đã xem gần đây" - chỉ được PlayVideoActivity gọi sau khi phát vượt quá 10 giây
    fun markEpisodeAsRecentlyWatched(episodeId: Long) {
        viewModelScope.launch {
            localEpisodeRepository.markAsRecentlyWatched(episodeId)
        }
    }
}