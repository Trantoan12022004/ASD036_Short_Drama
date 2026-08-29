package com.dramaclips.shortdrama.reel.story.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.dramaclips.shortdrama.reel.story.base.BaseFragment
import com.dramaclips.shortdrama.reel.story.base.gone
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.ui.home.adapter.PlaylistAdapter
import com.dramaclips.shortdrama.reel.story.ui.play_video.PlayVideoActivity
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.FragmentPlaylistBinding
import kotlinx.coroutines.launch


class PlaylistFragment : BaseFragment<FragmentPlaylistBinding>() {
    private val viewModel: MainViewModel by activityViewModels()

    // Tab hiện tại: 0 = recently watched, 1 = favorites
    private var currentTabIndex: Int = 0

    // Adapter cho tab "Đã xem gần đây"
    private val recentAdapter = PlaylistAdapter()
    // Adapter cho tab "Yêu thích"
    private val favoriteAdapter = PlaylistAdapter()

    override fun setBinding(
        inflater: LayoutInflater?,
        container: ViewGroup?,
        saveInstanceState: Bundle?
    ): FragmentPlaylistBinding {
        return FragmentPlaylistBinding.inflate(inflater!!, container, false)
    }

    override fun initView() {
        // Gắn adapter vào RecyclerView
        binding.rvRecently.adapter = recentAdapter
        binding.rvFavorite.adapter = favoriteAdapter

        // Thiết lập listener cho cả 2 adapter
        setupAdapterListeners(recentAdapter)
        setupAdapterListeners(favoriteAdapter)

        // Hiển thị tab mặc định
        updateTabVisibility()
    }

    override fun bindView() {
        // Bắt đầu observe dữ liệu từ ViewModel
        observeData()

        // Click tab "Đã xem gần đây"
        binding.tvRecently.tap {
            currentTabIndex = 0
            updateTabVisibility()
        }

        // Click tab "Yêu thích"
        binding.tvFavorite.tap {
            currentTabIndex = 1
            updateTabVisibility()
        }
    }

    private fun setupAdapterListeners(adapter: PlaylistAdapter) {
        // Click vào item -> mở PlayVideoActivity đúng tập phim
        adapter.onItemClick = { item ->
            val bundle = Bundle()
            bundle.putLong("EXTRA_MOVIE_ID", item.movieId)
            bundle.putLong("EXTRA_EPISODE_ID", item.episodeId)
            bundle.putString("EXTRA_MOVIE_POSTER", item.posterUrl)
            bundle.putString("EXTRA_MOVIE_TITLE", item.movieTitle)
            startNextActivity(PlayVideoActivity::class.java, bundle)
        }

        // Click vào nút favorite -> toggle trạng thái yêu thích của tập phim
        adapter.onFavoriteClick = { item ->
            viewModel.toggleFavorite(item.episodeId)
        }
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Observe danh sách recently watched
                launch {
                    viewModel.recentlyWatched.collect { itemList ->
                        recentAdapter.addListData(itemList.toMutableList())
                        // Cập nhật lại giao diện ẩn/hiện empty state khi danh sách thay đổi
                        updateTabVisibility()
                    }
                }
                // Observe danh sách favorites
                launch {
                    viewModel.favorites.collect { itemList ->
                        favoriteAdapter.addListData(itemList.toMutableList())
                        // Cập nhật lại giao diện ẩn/hiện empty state khi danh sách thay đổi
                        updateTabVisibility()
                    }
                }
            }
        }
    }

    /**
     * Cập nhật hiển thị giao diện theo tab đang chọn và kiểm tra dữ liệu để ẩn/hiện layoutEmptyState
     */
    private fun updateTabVisibility() {
        if (currentTabIndex == 0) {
            // Tab "Đã xem gần đây"
            binding.tvRecently.setBackgroundResource(R.drawable.bg_btn_100_select)
            binding.tvFavorite.setBackgroundResource(R.drawable.bg_search_bar)
            binding.rvFavorite.gone()

            val isRecentEmpty = recentAdapter.itemCount == 0
            if (isRecentEmpty) {
                // Không có item -> Ẩn RV recently và hiện layoutEmptyState
                binding.rvRecently.gone()
                binding.layoutEmptyState.visible()
            } else {
                // Có item -> Hiện RV recently và ẩn layoutEmptyState
                binding.rvRecently.visible()
                binding.layoutEmptyState.gone()
            }
        } else {
            // Tab "Yêu thích"
            binding.tvRecently.setBackgroundResource(R.drawable.bg_search_bar)
            binding.tvFavorite.setBackgroundResource(R.drawable.bg_btn_100_select)
            binding.rvRecently.gone()

            val isFavoriteEmpty = favoriteAdapter.itemCount == 0
            if (isFavoriteEmpty) {
                // Không có item -> Ẩn RV favorite và hiện layoutEmptyState
                binding.rvFavorite.gone()
                binding.layoutEmptyState.visible()
            } else {
                // Có item -> Hiện RV favorite và ẩn layoutEmptyState
                binding.rvFavorite.visible()
                binding.layoutEmptyState.gone()
            }
        }
    }
}