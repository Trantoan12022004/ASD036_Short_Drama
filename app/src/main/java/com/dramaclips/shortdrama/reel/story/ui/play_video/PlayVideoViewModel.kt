package com.dramaclips.shortdrama.reel.story.ui.play_video

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dramaclips.shortdrama.reel.story.api.FilmDetailResponse
import com.dramaclips.shortdrama.reel.story.api.FilmMapper
import com.dramaclips.shortdrama.reel.story.data.local.repository.LocalEpisodeRepository
import com.dramaclips.shortdrama.reel.story.data.local.repository.MovieRepository
import com.dramaclips.shortdrama.reel.story.model.EpisodeEntity
import com.dramaclips.shortdrama.reel.story.util.SystemUtil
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

    // Tải chi tiết phim: hiển thị ngay dữ liệu đã có trong DB, nếu chưa đủ toàn bộ tập thì gọi API tải tiếp
    fun loadFilmDetail(movieId: Long) {
        viewModelScope.launch {
            _isLoading.value = true

            // Bước 1: Kiểm tra danh sách tập hiện có trong Room DB
            val localEpisodes = localEpisodeRepository.getEpisodesForMovieDirect(movieId)
            val hasLocalData = localEpisodes.isNotEmpty()

            var isFullEpisodes = false
            if (hasLocalData) {
                val firstEpisode = localEpisodes[0]
                val expectedTotal = firstEpisode.totalEpisode
                if (expectedTotal > 0 && localEpisodes.size >= expectedTotal) {
                    isFullEpisodes = true
                }
                // Phát ngay dữ liệu tập đang có để người dùng không phải chờ
                val detail = FilmMapper.buildFilmDetailFromEntities(movieId, localEpisodes, codeLang)
                _filmDetail.value = detail
            }

            // Nếu DB đã đủ toàn bộ các tập thì không cần gọi API nữa
            if (isFullEpisodes) {
                _isLoading.value = false
                return@launch
            }

            // Bước 2: Gọi API lấy đầy đủ tất cả các tập của phim này với độ ưu tiên cao nhất
            val result = movieRepository.getMovieDetail(movieId)
            if (result.isSuccess) {
                val detail = result.getOrNull()
                if (detail != null) {
                    _filmDetail.value = detail
                    cacheEpisodes(detail)
                }
            } else {
                val exception = result.exceptionOrNull()
                Log.e("PlayVideoViewModel", "Load film detail failed", exception)
                if (!hasLocalData) {
                    _errorMessage.value = exception?.message
                }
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
            // KHÔNG truyền lang - toEpisodeEntity() lưu raw data đa ngôn ngữ
            val entity = FilmMapper.toEpisodeEntity(detail, segment)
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