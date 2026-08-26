package com.example.basekotlin.ui.home.movie_tag

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.basekotlin.R
import com.example.basekotlin.base.BaseActivity
import com.example.basekotlin.base.tap
import com.example.basekotlin.databinding.ActivityMovieTagBinding
import com.example.basekotlin.model.MovieCard
import com.example.basekotlin.model.MovieEntity
import com.example.basekotlin.ui.home.MainViewModel
import com.example.basekotlin.ui.home.adapter.CategoryMovieCardAdapter
import com.example.basekotlin.ui.home.adapter.TopSearchMovieCardAdapter
import com.example.basekotlin.ui.play_video.PlayVideoActivity
import kotlinx.coroutines.launch
import kotlin.getValue

class SpotlightActivity : BaseActivity<ActivityMovieTagBinding>(ActivityMovieTagBinding::inflate) {
    // ViewModel quản lý dữ liệu (mỗi Activity tự có 1 instance riêng)
    private val viewModel: MainViewModel by viewModels()

    // Adapter hiển thị danh sách phim theo thể loại (tái dùng layout item_search)
    private val categoryAdapter = TopSearchMovieCardAdapter()

    // Id thể loại được truyền từ màn Home, -1 nghĩa là không hợp lệ

    override fun getData() {
        val categoryName = intent.getStringExtra("EXTRA_CATEGORY_NAME")
        binding.tvCategory.text = categoryName
    }

    override fun initView() {
        // Cài đặt adapter cho RecyclerView
        setupAdapters()

        // Xử lý sự kiện click nút Back
        setupListeners()

    }

    override fun bindView() {
        // Quan sát dữ liệu từ ViewModel
        observeViewModel()
    }

    private fun setupAdapters() {
        binding.rvCategory.adapter = categoryAdapter

        // Xử lý khi click vào 1 phim trong danh sách
        categoryAdapter.onClick = { movieCard ->
            onMovieItemClicked(movieCard)
        }
    }

    private fun setupListeners() {
        // Nút Back quay lại màn hình trước
        binding.btnBack.tap {
            onBack()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                // Quan sát danh sách phim theo thể loại đã chọn
                launch {
                    viewModel.topRateMovies.collect { movieCards ->
                        categoryAdapter.addListData(movieCards.toMutableList())
                    }
                }

                // Quan sát trạng thái loading để hiện/ẩn skeleton
                launch {
                    viewModel.isLoading.collect { isLoading ->
                        categoryAdapter.showSkeleton(isLoading)
                    }
                }

                // Quan sát thông báo lỗi
                launch {
                    viewModel.errorMessage.collect { message ->
                        if (message != null) {
                            Toast.makeText(this@SpotlightActivity, message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun onMovieItemClicked(movieCard: MovieCard) {
        val bundle = Bundle().apply {
            putLong("EXTRA_MOVIE_ID", movieCard.id)
            putString("EXTRA_MOVIE_TITLE", movieCard.title)
            putString("EXTRA_MOVIE_POSTER", movieCard.posterUrl)
        }
        startNextActivity(PlayVideoActivity::class.java, bundle)
    }
}