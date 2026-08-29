package com.dramaclips.shortdrama.reel.story.ui.home

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dramaclips.shortdrama.reel.story.api.FilmDetailResponse
import com.dramaclips.shortdrama.reel.story.api.FilmMapper
import com.dramaclips.shortdrama.reel.story.api.FilmMapper.toMovieCard
import com.dramaclips.shortdrama.reel.story.data.local.repository.LocalCatalogRepository
import com.dramaclips.shortdrama.reel.story.data.local.repository.LocalEpisodeRepository
import com.dramaclips.shortdrama.reel.story.data.local.repository.MovieRepository
import com.dramaclips.shortdrama.reel.story.data.local.repository.SyncRepository
import com.dramaclips.shortdrama.reel.story.model.CategoryEntity
import com.dramaclips.shortdrama.reel.story.model.EpisodeEntity
import com.dramaclips.shortdrama.reel.story.model.MovieCard
import com.dramaclips.shortdrama.reel.story.model.MovieEntity
import com.dramaclips.shortdrama.reel.story.model.WatchedEpisode
import com.dramaclips.shortdrama.reel.story.model.toWatchedEpisode
import com.dramaclips.shortdrama.reel.story.util.SystemUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val movieRepository = MovieRepository(application)
    private val syncRepository = SyncRepository(application)
    private val localCatalogRepository = LocalCatalogRepository(application)
    // Repository duy nhất cho toàn bộ trạng thái "đã xem gần đây" + "yêu thích" (thay cho LocalMovieRepository cũ)
    private val localEpisodeRepository = LocalEpisodeRepository(application)

    private var codeLang = SystemUtil.getPreLanguage(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _searchResults: MutableStateFlow<List<MovieCard>> = MutableStateFlow(emptyList())
    val searchResults: StateFlow<List<MovieCard>> = _searchResults.asStateFlow()


    private val _isSearching: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _filmDetail: MutableStateFlow<FilmDetailResponse?> = MutableStateFlow(null)
    val filmDetail: StateFlow<FilmDetailResponse?> = _filmDetail.asStateFlow()

    private val _selectedCategoryId: MutableStateFlow<Long?> = MutableStateFlow(null)


    private val _errorMessage: MutableStateFlow<String?> = MutableStateFlow(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isLoading: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Danh sách tập phim "đã xem gần đây" (chỉ tính tập đã phát > 10 giây, xem PlayVideoActivity).
    // Resolve tên/poster theo codeLang hiện tại khi map sang WatchedEpisode.
    val recentlyWatched: StateFlow<List<WatchedEpisode>> = localEpisodeRepository.getRecentlyWatched()
        .map { list -> list.map { entity -> entity.toWatchedEpisode(codeLang) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Danh sách tập phim yêu thích. Resolve tên/poster theo codeLang hiện tại.
    val favorites: StateFlow<List<WatchedEpisode>> = localEpisodeRepository.getFavoriteEpisodes()
        .map { list -> list.map { entity -> entity.toWatchedEpisode(codeLang) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Trending (banner + mini list), cờ yêu thích được suy ra từ trạng thái yêu thích của tập 1.
    // Resolve tên/poster theo codeLang hiện tại khi map sang MovieCard.
    val bannerMovies: StateFlow<List<MovieCard>> = combine(
        localCatalogRepository.getTrendingMovies(),
        localEpisodeRepository.getFavoriteEpisodeIds()
    ) { movieEntities, favoriteEpisodeIds ->
        val favoriteIdSet = favoriteEpisodeIds.toSet()
        movieEntities.map { entity ->
            val isFavorite = favoriteIdSet.contains(entity.firstEpisodeId)
            entity.toMovieCard(lang = codeLang, isFavorite = isFavorite)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // New Release. Resolve tên/poster theo codeLang hiện tại.
    val allMovies: StateFlow<List<MovieCard>> = combine(
        localCatalogRepository.getNewReleaseMovies(),
        localEpisodeRepository.getFavoriteEpisodeIds()
    ) { movieEntities, favoriteEpisodeIds ->
        val favoriteIdSet = favoriteEpisodeIds.toSet()
        movieEntities.map { entity ->
            val isFavorite = favoriteIdSet.contains(entity.firstEpisodeId)
            entity.toMovieCard(lang = codeLang, isFavorite = isFavorite)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Spotlight. Resolve tên/poster theo codeLang hiện tại.
    val topRateMovies: StateFlow<List<MovieCard>> = combine(
        localCatalogRepository.getSpotlightMovies(),
        localEpisodeRepository.getFavoriteEpisodeIds()
    ) { movieEntities, favoriteEpisodeIds ->
        val favoriteIdSet = favoriteEpisodeIds.toSet()
        movieEntities.map { entity ->
            val isFavorite = favoriteIdSet.contains(entity.firstEpisodeId)
            entity.toMovieCard(lang = codeLang, isFavorite = isFavorite)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Top Search. Resolve tên/poster theo codeLang hiện tại.
    val topSearchMovies: StateFlow<List<MovieCard>> = localCatalogRepository.getTopSearchMovies()
        .map { movieEntities -> movieEntities.map { entity -> entity.toMovieCard(lang = codeLang) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allCategories: StateFlow<List<CategoryEntity>> = localCatalogRepository.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val movieCategory: StateFlow<List<MovieEntity>> = _selectedCategoryId
        .flatMapLatest { categoryId ->
            if (categoryId == null) {
                flowOf(emptyList())
            } else {
                localCatalogRepository.getMoviesByCategoryId(categoryId)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())



    init {
        syncCatalog()
    }

    fun loadMovieCategory(id: Long) {
        _selectedCategoryId.value = id
    }

    private fun syncCatalog() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = syncRepository.syncIfNeeded(preferredLang = codeLang)
            if (result.isFailure) {
                val exception = result.exceptionOrNull()
                _errorMessage.value = "Lỗi đồng bộ dữ liệu: ${exception?.message}"
            }
            _isLoading.value = false
        }
    }

    fun searchMovies(keyword: String) {
        val trimmedKeyword = keyword.trim()
        if (trimmedKeyword.isEmpty()) {
            _searchResults.value = emptyList()
            _isSearching.value = false
            return
        }
        viewModelScope.launch {
            _isSearching.value = true
            val result = movieRepository.searchMovies(keyword = trimmedKeyword, page = 0)
            if (result.isSuccess) {
                val pageResponse = result.getOrNull()
                if (pageResponse != null) {
                    val filmList = pageResponse.items
                    val movieCards = filmList.map { filmItem -> filmItem.toMovieCard(preferredLang = codeLang) }
                    _searchResults.value = movieCards
                } else {
                    _searchResults.value = emptyList()
                }
            } else {
                val exception = result.exceptionOrNull()
                val message = exception?.message
                if (message != null) {
                    _errorMessage.value = message
                }
                _searchResults.value = emptyList()
            }
            _isSearching.value = false
        }
    }

    fun clearSearchResults() {
        _searchResults.value = emptyList()
        _isSearching.value = false
    }

    // Toggle yêu thích 1 tập phim cụ thể - dùng cho tab "Yêu thích" trong Playlist
    fun toggleFavorite(episodeId: Long) {
        viewModelScope.launch {
            localEpisodeRepository.toggleFavorite(episodeId)
        }
    }

    // Toggle yêu thích 1 phim (nút tim trên Banner ở Home) - luôn tác động lên tập 1 của phim đó
    fun toggleFavoriteMovie(movie: MovieCard) {
        viewModelScope.launch {
            val movieEntity = localCatalogRepository.getMovieById(movie.id)
            val firstEpisodeId = movieEntity?.firstEpisodeId
            if (movieEntity == null || firstEpisodeId == null) {
                _errorMessage.value = "Không thể cập nhật yêu thích cho phim này"
                return@launch
            }

            val existingEpisode = localEpisodeRepository.getEpisodeById(firstEpisodeId)
            val nextFavoriteState: Boolean
            if (existingEpisode != null) {
                nextFavoriteState = !existingEpisode.isFavorite
            } else {
                nextFavoriteState = true
            }

            // Placeholder chỉ dùng nếu tập 1 chưa từng có row trong Room (trường hợp hiếm).
            // Tạo placeholder với toàn bộ raw data đa ngôn ngữ từ MovieEntity.
            val placeholder = EpisodeEntity(
                id = firstEpisodeId,
                movieId = movieEntity.id,
                movieNames = movieEntity.names,
                posters = movieEntity.covers,
                episodeNumber = 1,
                totalEpisode = movieEntity.totalEpisode,
                url = null,
                premium = false,
                rating = null,
                viewCount = movieEntity.viewCount,
                subtitleUrl = null
            )
            localEpisodeRepository.setFavorite(firstEpisodeId, nextFavoriteState, placeholder)
        }
    }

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
                val detail = FilmMapper.buildFilmDetailFromEntities(movieId, localEpisodes, codeLang)
                _filmDetail.value = detail
            }

            if (isFullEpisodes) {
                _isLoading.value = false
                return@launch
            }

            // Bước 2: Gọi API lấy đầy đủ tất cả các tập của phim nếu DB chưa đủ
            val result = movieRepository.getMovieDetail(movieId)
            if (result.isSuccess) {
                val detail = result.getOrNull()
                _filmDetail.value = detail
            } else {
                val exception = result.exceptionOrNull()
                Log.e("MainViewModel", "Load film detail failed", exception)
                if (!hasLocalData) {
                    _errorMessage.value = exception?.message
                }
            }
            _isLoading.value = false
        }
    }
}