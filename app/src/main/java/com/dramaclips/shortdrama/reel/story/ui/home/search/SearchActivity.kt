package com.dramaclips.shortdrama.reel.story.ui.home.search

import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.viewModels
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.gone
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.model.MovieCard
import com.dramaclips.shortdrama.reel.story.databinding.ActivitySearchBinding
import com.dramaclips.shortdrama.reel.story.ui.home.MainViewModel
import com.dramaclips.shortdrama.reel.story.ui.home.adapter.TopSearchMovieCardAdapter
import com.dramaclips.shortdrama.reel.story.ui.play_video.PlayVideoActivity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchActivity : BaseActivity<ActivitySearchBinding>(ActivitySearchBinding::inflate) {

    // ViewModel quản lý dữ liệu
    private val viewModel: MainViewModel by viewModels()

    // Adapter cho danh sách Trending Searches
    private val topSearchAdapter = TopSearchMovieCardAdapter()

    // Adapter cho danh sách Search Results
    private val searchResultAdapter = TopSearchMovieCardAdapter()

    // Job phục vụ debounce khi người dùng gõ tìm kiếm
    private var searchDebounceJob: Job? = null

    // Thời gian debounce (ms)
    private val debounceDelayMs: Long = 400L

    override fun initView() {
        // Cài đặt adapter cho các RecyclerView
        setupAdapters()

        // Xử lý các sự kiện click và nhập liệu
        setupListeners()
    }

    override fun bindView() {
        // Quan sát dữ liệu từ ViewModel
        observeViewModel()
    }

    /**
     * Khởi tạo và gán adapter cho các RecyclerView
     */
    private fun setupAdapters() {
        binding.rvTrendingSearches.adapter = topSearchAdapter
        binding.rvSearchResults.adapter = searchResultAdapter

        // Xử lý khi click vào phim trong Trending
        topSearchAdapter.onClick = { movieCard: MovieCard ->
            onMovieItemClicked(movieCard)
        }

        // Xử lý khi click vào phim trong Search Results
        searchResultAdapter.onClick = { movieCard: MovieCard ->
            onMovieItemClicked(movieCard)
        }
    }

    /**
     * Cài đặt các listener cho ô tìm kiếm và các nút bấm
     */
    private fun setupListeners() {
        // Nút Back quay lại màn hình trước
        binding.btnBack.tap {
            onBack()
        }

        // Nút Search trên thanh công cụ
        binding.btnSearch.tap {
            val query = binding.etSearch.text.toString().trim()
            performSearch(query)
        }

        // Bắt sự kiện nhấn phím Action Search trên bàn phím mềm
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = binding.etSearch.text.toString().trim()
                performSearch(query)
                true
            } else {
                false
            }
        }

        // Tự động tìm kiếm với debounce khi người dùng gõ từ khóa
        binding.etSearch.doAfterTextChanged { editable ->
            val text = editable?.toString() ?: ""
            val query = text.trim()

            // Hủy job trước đó nếu người dùng đang tiếp tục gõ
            val currentJob = searchDebounceJob
            if (currentJob != null) {
                currentJob.cancel()
            }

            if (query.isEmpty()) {
                // Khi xóa hết từ khóa, quay lại hiển thị Trending
                showTrendingLayout()
                viewModel.clearSearchResults()
            } else {
                // Hiển thị giao diện search kết quả
                showSearchResultsLayout()

                // Tạo job mới để gọi search sau khoảng thời gian debounce
                searchDebounceJob = lifecycleScope.launch {
                    delay(debounceDelayMs)
                    viewModel.searchMovies(query)
                }
            }
        }
    }

    /**
     * Thực hiện hành động tìm kiếm ngay lập tức
     */
    private fun performSearch(query: String) {
        val currentJob = searchDebounceJob
        if (currentJob != null) {
            currentJob.cancel()
        }

        if (query.isEmpty()) {
            showTrendingLayout()
            viewModel.clearSearchResults()
        } else {
            showSearchResultsLayout()
            viewModel.searchMovies(query)
        }
    }

    /**
     * Cập nhật trạng thái hiển thị của khu vực Search Results
     */
    private fun updateSearchResultUi(isLoading: Boolean, results: List<MovieCard>) {
        // Nếu đang tải dữ liệu từ API
        if (isLoading) {
            binding.pbSearchLoading.visible()
            binding.rvSearchResults.gone()
            binding.layoutEmptyState.gone()
            return
        }

        // Đã tải xong, ẩn thanh loading
        binding.pbSearchLoading.gone()

        val currentQuery = binding.etSearch.text.toString().trim()

        // Nếu ô tìm kiếm rỗng, không hiển thị gì ở khu vực search result
        if (currentQuery.isEmpty()) {
            binding.rvSearchResults.gone()
            binding.layoutEmptyState.gone()
            return
        }

        // Nếu có từ khóa nhưng không có kết quả trả về -> hiện thông báo No Result
        if (results.isEmpty()) {
            binding.rvSearchResults.gone()
            binding.layoutEmptyState.visible()
        } else {
            // Có kết quả tìm kiếm -> hiển thị RecyclerView và gán dữ liệu
            binding.layoutEmptyState.gone()
            binding.rvSearchResults.visible()
            searchResultAdapter.addListData(results.toMutableList())
        }
    }

    /**
     * Quan sát các StateFlow trong MainViewModel
     */
    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                // 1. Quan sát danh sách Top Search Movies (Trending)
                launch {
                    viewModel.topSearchMovies.collect { movieCards ->
                        if (movieCards.isNotEmpty()) {
                            topSearchAdapter.addListData(movieCards.toMutableList())
                        }
                    }
                }

                // 2. Quan sát kết quả tìm kiếm
                launch {
                    viewModel.searchResults.collect { movieCards ->
                        val currentSearching = viewModel.isSearching.value
                        updateSearchResultUi(currentSearching, movieCards)
                    }
                }

                // 3. Quan sát trạng thái loading khi tìm kiếm
                launch {
                    viewModel.isSearching.collect { isLoading ->
                        val currentResults = viewModel.searchResults.value
                        updateSearchResultUi(isLoading, currentResults)
                    }
                }

                // 4. Quan sát thông báo lỗi
                launch {
                    viewModel.errorMessage.collect { message ->
                        if (message != null) {
                            Toast.makeText(this@SearchActivity, message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    /**
     * Chuyển sang hiển thị giao diện Trending Searches
     */
    private fun showTrendingLayout() {
        binding.layoutTrendingSearches.visible()
        binding.layoutSearchResults.gone()
    }

    /**
     * Chuyển sang hiển thị giao diện Search Results
     */
    private fun showSearchResultsLayout() {
        binding.layoutTrendingSearches.gone()
        binding.layoutSearchResults.visible()
    }

    /**
     * Xử lý khi click vào 1 phim
     */
    private fun onMovieItemClicked(movieCard: MovieCard) {
        val bundle = Bundle().apply {
            putLong("EXTRA_MOVIE_ID", movieCard.id)
            putString("EXTRA_MOVIE_TITLE", movieCard.title)
            putString("EXTRA_MOVIE_POSTER", movieCard.posterUrl)
        }
        startNextActivity(PlayVideoActivity::class.java, bundle)
    }
}
