package com.dramaclips.shortdrama.reel.story.ui.home

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.CompositePageTransformer
import androidx.viewpager2.widget.MarginPageTransformer
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.dramaclips.shortdrama.reel.story.base.BaseFragment
import com.dramaclips.shortdrama.reel.story.base.gone
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.model.TagModel
import com.dramaclips.shortdrama.reel.story.model.resolveName
import com.dramaclips.shortdrama.reel.story.ui.home.adapter.BannerAdapter
import com.dramaclips.shortdrama.reel.story.ui.home.adapter.MovieCardAdapter1
import com.dramaclips.shortdrama.reel.story.ui.home.adapter.TagAdapter
import com.dramaclips.shortdrama.reel.story.ui.home.movie_tag.MovieTagActivity
import com.dramaclips.shortdrama.reel.story.ui.home.movie_tag.NewReleaseActivity
import com.dramaclips.shortdrama.reel.story.ui.home.movie_tag.SpotlightActivity
import com.dramaclips.shortdrama.reel.story.ui.home.movie_tag.TrendingActivity
import com.dramaclips.shortdrama.reel.story.ui.play_video.PlayVideoActivity
import com.dramaclips.shortdrama.reel.story.util.SystemUtil
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.FragmentCinemixBinding
import kotlinx.coroutines.launch
import kotlin.getValue
import kotlin.jvm.java
import kotlin.math.abs

class CinemixFragment : BaseFragment<FragmentCinemixBinding>() {

    // Delay duration between automatic slides in milliseconds
    private val autoScrollDelayMs: Long = 8000L

    // Adapter for banner ViewPager2
    private lateinit var bannerAdapter: BannerAdapter
    private val viewModel: MainViewModel by activityViewModels()
    private val tagAdapter = TagAdapter()
    private val trendingAdapter = MovieCardAdapter1()
    private val releaseAdapter = MovieCardAdapter1()
    private val topRateAdapter = MovieCardAdapter1()

    // Handler to schedule auto-scroll tasks
    private val autoScrollHandler: Handler = Handler(Looper.getMainLooper())

    // Flag indicating whether auto-scroll is actively running
    private var isAutoScrollRunning: Boolean = false

    // Flag indicating whether banner ViewPager position is initialized
    private var isBannerPositionInitialized: Boolean = false

    // Runnable task executed on each auto-scroll tick
    private val autoScrollRunnable: Runnable = object : Runnable {
        override fun run() {
            // Check if fragment binding is still active
            val currentItem = binding.vpBanner.currentItem
            val nextItem = currentItem + 1
            binding.vpBanner.setCurrentItem(nextItem, true)

            // Schedule the next auto scroll tick
            autoScrollHandler.postDelayed(this, autoScrollDelayMs)
        }
    }

    // Callback to pause/resume auto-scroll when user drags manually
    private val pageChangeCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageScrollStateChanged(state: Int) {
            super.onPageScrollStateChanged(state)

            // Pause auto-scroll when user starts dragging
            if (state == ViewPager2.SCROLL_STATE_DRAGGING) {
                stopAutoScroll()
            } else if (state == ViewPager2.SCROLL_STATE_IDLE) {
                // Resume auto-scroll when dragging stops
                startAutoScroll()
            }
        }
    }
    private var tagList: List<TagModel> = emptyList()
    override fun setBinding(
        inflater: LayoutInflater?,
        container: ViewGroup?,
        saveInstanceState: Bundle?
    ): FragmentCinemixBinding {
        val bindingInflated = FragmentCinemixBinding.inflate(inflater!!, container, false)
        return bindingInflated
    }
    override fun getData() {
        tagList = createTagList()
    }

    override fun initView() {
        binding.sectionVibes.btnSeeAll.gone()
        binding.sectionTrending.titleSection.text = getString(R.string.trending_now)
        binding.sectionRelease.titleSection.text = getString(R.string.new_release)
        binding.spotlight.titleSection.text = getString(R.string.spotlight)

        // Initialize banner adapter
        setupBannerAdapter()

        // Setup ViewPager2 carousel visual effects and transformers
        setupBannerViewPager()
        // Set ngôn ngữ hiện tại cho tagAdapter trước khi setup
        tagAdapter.lang = SystemUtil.getPreLanguage(requireContext())
        setupTagListAdapter()
        setupTrendingAdapter()
        setupReleaseAdapter()
        setupSpotlightAdapter()
    }

    override fun bindView() {
        // Quan sát dữ liệu phim từ ViewModel
        observeMovie()

        // Xử lý click nút See All cho mục Trending Now
        binding.sectionTrending.btnSeeAll.tap {
            val bundle = Bundle()
            val categoryName = getString(R.string.trending_now)
            bundle.putString("EXTRA_CATEGORY_NAME", categoryName)
            startNextActivity(TrendingActivity::class.java, bundle)
        }

        // Xử lý click nút See All cho mục New Release
        binding.sectionRelease.btnSeeAll.tap {
            val bundle = Bundle()
            val categoryName = getString(R.string.new_release)
            bundle.putString("EXTRA_CATEGORY_NAME", categoryName)
            startNextActivity(NewReleaseActivity::class.java, bundle)
        }

        // Xử lý click nút See All cho mục Spotlight
        binding.spotlight.btnSeeAll.tap {
            val bundle = Bundle()
            val categoryName = getString(R.string.spotlight)
            bundle.putString("EXTRA_CATEGORY_NAME", categoryName)
            startNextActivity(SpotlightActivity::class.java, bundle)
        }
    }

    private fun observeMovie(){
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                launch {
                    viewModel.bannerMovies.collect { movieCards ->
                        if (movieCards.isNotEmpty()) {
                            bannerAdapter.addListData(movieCards.toMutableList())
                            trendingAdapter.addListData(movieCards.toMutableList())

                            // Chỉ căn giữa vị trí ở lần khởi tạo đầu tiên, không reset lại khi DB update
                            if (!isBannerPositionInitialized) {
                                val listSize = movieCards.size
                                val halfMax = Int.MAX_VALUE / 2
                                val remainder = halfMax % listSize
                                val startPosition = halfMax - remainder
                                binding.vpBanner.setCurrentItem(startPosition, false)
                                isBannerPositionInitialized = true

                                // Load ảnh movie best lần đầu
                                val firstMovie = movieCards.first()
                                Glide.with(requireContext())
                                    .load(firstMovie.posterUrl)
                                    .placeholder(R.drawable.bg_skeleton)
                                    .into(binding.movieBest.ivCardMovie)
                                binding.movieBest.root.tap {
                                    val bundle = Bundle().apply {
                                        putLong("EXTRA_MOVIE_ID", firstMovie.id)
                                        putString("EXTRA_MOVIE_TITLE", firstMovie.title)
                                        putString("EXTRA_MOVIE_POSTER", firstMovie.posterUrl)
                                    }
                                    startNextActivity(PlayVideoActivity::class.java, bundle)
                                }
                            }
                        }
                    }
                }

                launch {
                    viewModel.allMovies.collect { movieCards ->
                        if (movieCards.isNotEmpty()) {
                            releaseAdapter.addListData(movieCards.toMutableList())
                        }
                    }
                }

                launch {
                    viewModel.topRateMovies.collect { movieCards ->
                        if (movieCards.isNotEmpty()) {
                            topRateAdapter.addListData(movieCards.toMutableList())
                        }
                    }
                }


                launch {
                    viewModel.allCategories.collect { categories ->
                            tagAdapter.addListData(categories.toMutableList())
                        }
                    }

                // Collect trạng thái loading
                launch {
                    viewModel.isLoading.collect { isLoading ->
                        // Hiển thị/ẩn progress bar (nếu có)
                        // binding.progressBar.isVisible = isLoading
                        bannerAdapter.showSkeleton(isLoading)
                    }
                }
                // Collect lỗi
                launch {
                    viewModel.errorMessage.collect { message ->
                        if (message != null) {
                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }

    }

    private fun setupTagListAdapter(){
        binding.rvTags.adapter = tagAdapter
        tagAdapter.onClick = { category ->
            val bundle = Bundle().apply {
                putLong("EXTRA_CATEGORY_ID", category.id)
                // Resolve tên thể loại đúng ngôn ngữ khi truyền sang MovieTagActivity
                val lang = SystemUtil.getPreLanguage(requireContext())
                putString("EXTRA_CATEGORY_NAME", category.resolveName(lang))
            }
            startNextActivity(MovieTagActivity::class.java, bundle)
        }
    }

    @OptIn(UnstableApi::class)
    private fun setupTrendingAdapter(){
        binding.rvTrendings.adapter = trendingAdapter
        trendingAdapter.onClick = { movie ->
            val bundle = Bundle().apply {
                putLong("EXTRA_MOVIE_ID", movie.id)
                putString("EXTRA_MOVIE_TITLE", movie.title)
                putString("EXTRA_MOVIE_POSTER", movie.posterUrl)
            }
            startNextActivity(PlayVideoActivity::class.java, bundle)
        }
    }

    private fun setupReleaseAdapter(){
        binding.rvRelease.adapter = releaseAdapter
        releaseAdapter.onClick = { movie ->
            val bundle = Bundle().apply {
                putLong("EXTRA_MOVIE_ID", movie.id)
                putString("EXTRA_MOVIE_TITLE", movie.title)
                putString("EXTRA_MOVIE_POSTER", movie.posterUrl)
            }
            startNextActivity(PlayVideoActivity::class.java, bundle)
        }
    }

    private fun setupSpotlightAdapter(){
        binding.rvSpotlight.adapter = topRateAdapter
        topRateAdapter.onClick = { movie ->
            val bundle = Bundle().apply {
                putLong("EXTRA_MOVIE_ID", movie.id)
                putString("EXTRA_MOVIE_TITLE", movie.title)
                putString("EXTRA_MOVIE_POSTER", movie.posterUrl)
            }
            startNextActivity(PlayVideoActivity::class.java, bundle)
        }
    }

    private fun createTagList() : List<TagModel> {
        val tagList = listOf(
            TagModel(1, "#Marriage"),
            TagModel(2, "#Forbidden Love"),
            TagModel(3, "#Celebrity"),
            TagModel(4, "#Destiny"),
            TagModel(5, "#Betrayal"),
            TagModel(6, "#Workplace Romance"),
            TagModel(7, "#Revenge"),
            TagModel(8, "#Fantasy"),
            TagModel(9, "#Sweet Love"),
            TagModel(10, "#Action")
        )
        return tagList

    }


    private fun setupBannerAdapter() {
        bannerAdapter = BannerAdapter()

        // Handle item click
        bannerAdapter.onItemClick = { movie ->
            val bundle = Bundle().apply {
                putLong("EXTRA_MOVIE_ID", movie.id)
                putString("EXTRA_MOVIE_TITLE", movie.title)
                putString("EXTRA_MOVIE_POSTER", movie.posterUrl)
            }
            startNextActivity(PlayVideoActivity::class.java, bundle)
        }

        // Handle Watch Now button click
        bannerAdapter.onWatchNowClick = { movie ->
            val bundle = Bundle().apply {
                putLong("EXTRA_MOVIE_ID", movie.id)
                putString("EXTRA_MOVIE_TITLE", movie.title)
                putString("EXTRA_MOVIE_POSTER", movie.posterUrl)
            }
            startNextActivity(PlayVideoActivity::class.java, bundle)
        }

        // Xử lý Favorite button click trên Banner → toggle yêu thích cho phim, tự động
        // đồng bộ trạng thái yêu thích vào tập 1 của phim đó trong Room (xem MainViewModel.toggleFavoriteMovie)
        bannerAdapter.onFavoriteClick = { movie ->
            viewModel.toggleFavoriteMovie(movie)
        }

        binding.vpBanner.adapter = bannerAdapter
    }

    private fun setupBannerViewPager() {
        val viewPager = binding.vpBanner
        viewPager.offscreenPageLimit = 3
        viewPager.clipToPadding = false
        viewPager.clipChildren = false
        val peekPaddingPx = resources.getDimensionPixelOffset(R.dimen._32sdp)
        val childView = viewPager.getChildAt(0)
        if (childView is RecyclerView) {
            // Độ “ló” hai bên — chỉnh _32sdp / _40sdp cho khớp design
            childView.setPadding(peekPaddingPx, 0, peekPaddingPx, 0)
            childView.clipToPadding = false
            childView.clipChildren = false
            childView.overScrollMode = RecyclerView.OVER_SCROLL_NEVER
        }

        // Đợi ViewPager có width thật rồi tính height 3:4 theo item
        viewPager.post {
            val pagerWidth = viewPager.width
            val itemWidth = pagerWidth - (peekPaddingPx * 2)
            val itemHeight = itemWidth * 4 / 3
            val layoutParams = viewPager.layoutParams
            layoutParams.height = itemHeight
            viewPager.layoutParams = layoutParams
        }

        val compositeTransformer = CompositePageTransformer()

        // Khe giữa card giữa và card hai bên
        val pageMarginPx = resources.getDimensionPixelOffset(R.dimen._12sdp)
        compositeTransformer.addTransformer(MarginPageTransformer(pageMarginPx))

        val scaleAndAlphaTransformer = ViewPager2.PageTransformer { page, position ->
            val absPosition = abs(position)
            var clampedPosition = absPosition
            if (clampedPosition > 1.0f) {
                clampedPosition = 1.0f
            } else if (clampedPosition < 0.0f) {
                clampedPosition = 0.0f
            }

            // Ảnh design gần như cùng kích thước; scale nhẹ cho khỏi “lún”
            val scaleFactor = 0.9f + (1.0f - clampedPosition) * 0.1f
            page.scaleY = scaleFactor
            page.scaleX = 1.0f
            page.alpha = 1.0f
        }
        compositeTransformer.addTransformer(scaleAndAlphaTransformer)

        viewPager.setPageTransformer(compositeTransformer)
        viewPager.registerOnPageChangeCallback(pageChangeCallback)
    }

    private fun startAutoScroll() {
        // Only start if not already running and adapter has items
        if (!isAutoScrollRunning && bannerAdapter.getActualListSize() > 1) {
            isAutoScrollRunning = true
            autoScrollHandler.removeCallbacks(autoScrollRunnable)
            autoScrollHandler.postDelayed(autoScrollRunnable, autoScrollDelayMs)
        }
    }

    private fun stopAutoScroll() {
        if (isAutoScrollRunning) {
            isAutoScrollRunning = false
            autoScrollHandler.removeCallbacks(autoScrollRunnable)
        }
    }

    override fun onResume() {
        super.onResume()
        // Resume auto-scroll when fragment becomes visible
        startAutoScroll()
    }

    override fun onPause() {
        super.onPause()
        // Pause auto-scroll when fragment is hidden/paused to prevent battery drain
        stopAutoScroll()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clean up callbacks and listeners to prevent memory leaks
        stopAutoScroll()
        binding.vpBanner.unregisterOnPageChangeCallback(pageChangeCallback)
    }
}