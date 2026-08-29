package com.dramaclips.shortdrama.reel.story.ui.play_video

import android.net.ConnectivityManager
import android.net.Network
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.dramaclips.shortdrama.reel.story.ads.IsNetWork
import com.dramaclips.shortdrama.reel.story.api.FilmDetailResponse
import com.dramaclips.shortdrama.reel.story.api.SegmentResponse
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.gone
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.dialog.SelectLanguage
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ActivityPlayVideoBinding
import com.dramaclips.shortdrama.reel.story.ui.home.MainViewModel
import com.dramaclips.shortdrama.reel.story.ui.home.no_internet.NoInternetActivityOld
import com.dramaclips.shortdrama.reel.story.ui.play_video.adapter.EpisodeFeedAdapter
import com.dramaclips.shortdrama.reel.story.ui.play_video.adapter.EpisodeNumberAdapter
import com.dramaclips.shortdrama.reel.story.ui.play_video.model.PlayVideoMapper
import com.dramaclips.shortdrama.reel.story.ui.play_video.player.PlayerCacheProvider
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG_PLAY_VIDEO = "DEBUG_PLAYER"
private const val TAG_SUBTITLE = "DEBUG_SUBTITLE"
@OptIn(UnstableApi::class)
class PlayVideoActivity : BaseActivity<ActivityPlayVideoBinding>(ActivityPlayVideoBinding::inflate) {

    private val viewModel: PlayVideoViewModel by viewModels()
    private val viewModel1: MainViewModel by viewModels()

    private var movieId: Long = -1L
    private var initialEpisodeId: Long = -1L

    private var moviePoster: String = ""
    private var movieTitle: String = ""
    // Callback theo dõi trạng thái kết nối mạng theo thời gian thực
    private var networkCallback: ConnectivityManager.NetworkCallback? = null


    // Quản lý hiển thị icon Play/Pause ở giữa màn hình
    private val playPauseIconHandler = Handler(Looper.getMainLooper())
    private val hidePlayPauseRunnable = Runnable {
        binding.ivCenterPlay.gone()
    }

    // Quản lý tự động ẩn glassToolbar và bottomOverlay sau 7s khi phát video
    private val overlayHideHandler = Handler(Looper.getMainLooper())
    private val hideOverlayRunnable = Runnable {
        hideControlsOverlay()
    }

    // Pool 3 ExoPlayer dùng chung cho feed video
    private lateinit var playerPool: List<ExoPlayer>
    private lateinit var feedAdapter: EpisodeFeedAdapter
    private val episodeNumberAdapter = EpisodeNumberAdapter()

    private var currentSnapPosition: Int = 0

    // Cờ đánh dấu đã load chi tiết phim lần đầu tiên hay chưa
    private var isFirstDetailLoad: Boolean = true

    // Trạng thái phát đang chọn, được áp lại cho player mới mỗi khi đổi tập
    private var subtitleEnabled: Boolean = false
    private var currentSpeed: Float = 1.0f
    private var currentQualityHeight: Int = 1080

    // Vòng lặp cập nhật SeekBar theo tiến trình phát thực tế
    private val progressHandler = Handler(Looper.getMainLooper())
    private var isUserSeeking = false

    // Ngưỡng thời gian phát để tính 1 tập là "đã xem gần đây"
    private val recentlyWatchedThresholdMs: Long = 3_000L
    // Vị trí tập đang được theo dõi thời gian xem trong phiên hiện tại
    private var trackedEpisodePosition: Int = -1
    // Đánh dấu tập tại trackedEpisodePosition đã được ghi "đã xem" trong phiên hiện tại chưa
    private var trackedEpisodeMarked: Boolean = false

    private val progressRunnable = object : Runnable {
        override fun run() {
            updateSeekBarProgress()
            checkRecentlyWatchedThreshold()
            progressHandler.postDelayed(this, 500L)
        }
    }

    override fun getData() {
        val bundle = intent.extras
        if (bundle != null) {
            movieId = bundle.getLong("EXTRA_MOVIE_ID", -1L)
            initialEpisodeId = bundle.getLong("EXTRA_EPISODE_ID", -1L)
            moviePoster = bundle.getString("EXTRA_MOVIE_POSTER", "")
            movieTitle = bundle.getString("EXTRA_MOVIE_TITLE", "")
        }
    }

    override fun onStart() {
        super.onStart()
        // Đăng ký lắng nghe sự kiện mạng thời gian thực
        registerNetworkCallback()
    }

    override fun initView() {
        binding.toolbarTitle.text = movieTitle
        setupPlayerPool()
        setupEpisodeFeed()
        setupEpisodeNumberGrid()
        setupSeekBar()
        observeViewModel()

        if (moviePoster.isNotEmpty()) {
            applyScreenBackground(moviePoster)
        }

        if (movieId > 0) {
            viewModel.loadFilmDetail(movieId)
        }
    }

    override fun bindView() {
        binding.btnBack.tap {
            onBack()
        }
        binding.btnFavorite.tap {
            val episodeId = getCurrentEpisodeId()
            if (episodeId != null && episodeId > 0L) {
                viewModel1.toggleFavorite(episodeId)
            }
        }

        // Không dùng tap() (có scale animation) vì ẩn parent LiquidGlass ngay lúc đang animate sẽ crash native
        binding.btnEpisodeList.tap {
            toggleGroup(binding.bottomEpisode)
        }

        binding.ivCenterPlay.tap {
            togglePlayPause()
        }

        binding.btnSpeed.tap {
            toggleGroup(binding.groupSpeedOptions)
        }

        binding.btnQuality.tap {
            toggleGroup(binding.groupQualityOptions)
        }

        binding.btnSubtitle.tap {
            onSubtitleButtonClicked()
        }

        setupSpeedOptionClicks()
        setupQualityOptionClicks()

        episodeNumberAdapter.onEpisodeClick = { item ->
            closeAllOptionGroups()
            playEpisode(item.number, smoothScroll = false)
        }
    }



    private fun setupPlayerPool() {
        val cacheDataSourceFactory = PlayerCacheProvider.buildCacheDataSourceFactory(this)
        // DefaultMediaSourceFactory mới merge được sidecar SRT/VTT vào HLS
        val mediaSourceFactory = DefaultMediaSourceFactory(cacheDataSourceFactory)

        val poolSize = 3
        val builtPlayers = mutableListOf<ExoPlayer>()
        var index = 0
        while (index < poolSize) {
            val trackSelector = DefaultTrackSelector(this)
            // Tắt text track mặc định, chỉ bật khi user nhấn btnSubtitle
            val paramsBuilder = trackSelector.buildUponParameters()
            paramsBuilder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            trackSelector.parameters = paramsBuilder.build()

            // Truyền mediaSourceFactory để subtitle pipeline đồng bộ giữa source và renderer
            val player = ExoPlayer.Builder(this)
                .setMediaSourceFactory(mediaSourceFactory)
                .setTrackSelector(trackSelector)
                .build()
            builtPlayers.add(player)
            index = index + 1
        }
        playerPool = builtPlayers

        feedAdapter = EpisodeFeedAdapter(playerPool, mediaSourceFactory)
        feedAdapter.onSubtitleCue = { cueText ->
            updateSubtitleOverlay(cueText)
        }
        feedAdapter.onVideoTap = {
            onVideoTapAction()
        }
        feedAdapter.onVideoEnded = { position ->
            handleVideoEnded(position)
        }
    }

    private fun setupEpisodeFeed() {
        val layoutManager = LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        binding.rvEpisodes.layoutManager = layoutManager
        binding.rvEpisodes.adapter = feedAdapter

        val snapHelper = PagerSnapHelper()
        snapHelper.attachToRecyclerView(binding.rvEpisodes)

        binding.rvEpisodes.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    val snapView = snapHelper.findSnapView(layoutManager)
                    if (snapView != null) {
                        val position = layoutManager.getPosition(snapView)
                        if (position != currentSnapPosition) {
                            currentSnapPosition = position
                            feedAdapter.playAt(position)
                            applyAllPlaybackSettings()
                            viewModel.setCurrentEpisodeIndex(position)
                            episodeNumberAdapter.currentIndex = position
                            updateEpisodeInfoText(position)
                            updateFavoriteIcon()
                            hideCenterPlayIcon()
                            showControlsOverlay()
                        }
                    }
                }
            }
        })
    }

    private fun setupEpisodeNumberGrid() {
        binding.rvEpisodeNumbers.adapter = episodeNumberAdapter
    }

    // Giới hạn chiều cao lưới tập: RecyclerView wrap_content với nhiều tập sẽ cao quá,
    // LiquidGlass capture bitmap lớn dễ native crash và app tự mở lại
    private fun applyEpisodeGridMaxHeight(itemCount: Int) {
        val columnCount = 6
        val maxVisibleRows = 5
        val rowCount = (itemCount + columnCount - 1) / columnCount
        val density = resources.displayMetrics.density
        val estimatedRowHeight = (40f * density).toInt()
        val layoutParams = binding.rvEpisodeNumbers.layoutParams
        if (rowCount > maxVisibleRows) {
            layoutParams.height = estimatedRowHeight * maxVisibleRows
        } else {
            layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
        }
        binding.rvEpisodeNumbers.layoutParams = layoutParams
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.filmDetail.collect { detail ->
                        if (detail != null) {
                            onFilmDetailLoaded(detail)
                        }
                    }
                }

                // Icon tim tự cập nhật mỗi khi danh sách yêu thích trong Room thay đổi
                launch {
                    viewModel1.favorites.collect {
                        updateFavoriteIcon()
                    }
                }
            }
        }
    }

    private fun applyScreenBackground(url: String?) {

        Glide.with(this)
            .load(url)
            .error(R.drawable.card_demo)
            .centerCrop()
            .into(binding.ivScreenBackground)
    }

    private fun onFilmDetailLoaded(detail: FilmDetailResponse) {
        val episodeList = detail.episodes
        if (episodeList != null) {
            feedAdapter.addListData(episodeList.toMutableList())
        }

        val numberList = PlayVideoMapper.buildEpisodeNumberList(detail)
        episodeNumberAdapter.addListData(numberList.toMutableList())
        applyEpisodeGridMaxHeight(numberList.size)

        if (isFirstDetailLoad) {
            isFirstDetailLoad = false

            // Xác định vị trí tập cần phát ban đầu
            var targetPosition = 0
            if (initialEpisodeId > 0L && episodeList != null) {
                var index = 0
                while (index < episodeList.size) {
                    val segment = episodeList[index]
                    if (segment.id == initialEpisodeId) {
                        targetPosition = index
                        break
                    }
                    index = index + 1
                }
            }

            // Cập nhật trạng thái tập đang chọn
            currentSnapPosition = targetPosition
            viewModel.setCurrentEpisodeIndex(targetPosition)
            episodeNumberAdapter.currentIndex = targetPosition
            updateEpisodeInfoText(targetPosition)
            updateFavoriteIcon()
            hideCenterPlayIcon()

            // Cuộn feed đến đúng tập phim
            binding.rvEpisodes.scrollToPosition(targetPosition)

            // Bắt đầu phát video sau khi RecyclerView hoàn thành layout
            binding.rvEpisodes.post {
                if (isDestroyed || isFinishing) {
                    return@post
                }
                feedAdapter.playAt(targetPosition)
                applyAllPlaybackSettings()
                showControlsOverlay()
            }
        } else {
            // Khi API cập nhật thêm các tập mới về trong lúc đang xem:
            // Cập nhật lại text số tập và highlight tập hiện tại mà không phát lại video
            updateEpisodeInfoText(currentSnapPosition)
            updateFavoriteIcon()
            episodeNumberAdapter.currentIndex = currentSnapPosition
        }
    }


    private fun updateEpisodeInfoText(position: Int) {
        val detail = viewModel.filmDetail.value
        var total = 0
        if (detail != null && detail.totalEpisode != null) {
            total = detail.totalEpisode
        }
        val text = getString(R.string.episode_format, position + 1, total)
        binding.tvEpisodeNameIndex.text = text
    }

    private fun toggleGroup(group: View) {
        if (group.visibility == View.VISIBLE) {
            closeAllOptionGroups()
        } else {
            openOptionGroup(group)
        }
    }

    private fun openOptionGroup(group: View) {
        cancelHideControlsOverlay()
        binding.groupSpeedOptions.visibility = View.GONE
        binding.groupQualityOptions.visibility = View.GONE

        if (group == binding.bottomEpisode) {
            cancelOverlayButtonAnimation()
            // Ẩn overlay trước, đợi 1 frame rồi mới hiện panel tập
            // để LiquidGlass không snapshot overlay đang bị detach (gây native crash)
            binding.bottomOverlay.visibility = View.GONE
            binding.root.post {
                if (isDestroyed || isFinishing) {
                    return@post
                }
                binding.bottomEpisode.visibility = View.VISIBLE
            }
        } else {
            binding.bottomEpisode.visibility = View.GONE
            binding.bottomOverlay.visibility = View.VISIBLE
            binding.groupEpisodeInfo.gone()
            group.visibility = View.VISIBLE
        }
    }

    // Hủy scale animation của nút trong overlay trước khi ẩn parent LiquidGlass
    private fun cancelOverlayButtonAnimation() {
        binding.btnEpisodeList.animate().cancel()
        binding.btnEpisodeList.scaleX = 1f
        binding.btnEpisodeList.scaleY = 1f
        binding.btnEpisodeList.alpha = 1f
        binding.btnEpisodeList.translationY = 0f
    }

    // Đóng toàn bộ panel (tốc độ/chất lượng/chọn tập) và đưa UI về trạng thái mặc định
    private fun closeAllOptionGroups() {
        binding.groupSpeedOptions.visibility = View.GONE
        binding.groupQualityOptions.visibility = View.GONE
        binding.bottomEpisode.visibility = View.GONE
        binding.bottomOverlay.visibility = View.VISIBLE
        binding.groupEpisodeInfo.visible()
        scheduleHideControlsOverlay()
    }

    private fun setupSpeedOptionClicks() {
        val speedOptions = listOf(
            Pair(binding.btnSpeed1x, 1.0f),
            Pair(binding.btnSpeed125x, 1.25f),
            Pair(binding.btnSpeed15x, 1.5f),
            Pair(binding.btnSpeed20x, 2.0f)
        )

        for (option in speedOptions) {
            val textView = option.first
            val speedValue = option.second
            textView.tap {
                applyPlaybackSpeed(speedValue)
                highlightSelectedOption(textView, speedOptions.map { it.first })
                closeAllOptionGroups()
            }
        }

        // Highlight màu lựa chọn tốc độ mặc định ban đầu
        highlightSpeedOption(currentSpeed, speedOptions)
    }

    private fun applyPlaybackSpeed(speed: Float) {
        currentSpeed = speed
        val currentPlayer = getCurrentPlayer()
        if (currentPlayer != null) {
            currentPlayer.setPlaybackSpeed(speed)
        }
    }

    private fun setupQualityOptionClicks() {
        val qualityOptions = listOf(
            Pair(binding.btn2k, 1440),
            Pair(binding.btnFullhd, 1080),
            Pair(binding.btnHd, 720),
            Pair(binding.btn540, 540),
            Pair(binding.btn360, 360)
        )

        for (option in qualityOptions) {
            val textView = option.first
            val height = option.second
            textView.tap {
                applyQuality(height)
                highlightSelectedOption(textView, qualityOptions.map { it.first })
                closeAllOptionGroups()
            }
        }

        // Highlight màu lựa chọn chất lượng mặc định ban đầu
        highlightQualityOption(currentQualityHeight, qualityOptions)
    }

    private fun applyQuality(height: Int) {
        currentQualityHeight = height
        val currentPlayer = getCurrentPlayer()
        if (currentPlayer != null) {
            val trackSelector = currentPlayer.trackSelector
            if (trackSelector is DefaultTrackSelector) {
                val parameters = trackSelector.parameters
                    .buildUpon()
                    .setMaxVideoSize(Int.MAX_VALUE, height)
                    .setForceHighestSupportedBitrate(true)
                    .build()
                trackSelector.parameters = parameters
            }
        }
    }

    private fun highlightSelectedOption(
        selected: TextView,
        all: List<TextView>
    ) {
        for (textView in all) {
            if (textView == selected) {
                textView.setTextColor(ContextCompat.getColor(this, R.color.color_main))
            } else {
                textView.setTextColor(ContextCompat.getColor(this, android.R.color.white))
            }
        }
    }

    // Đánh dấu highlight cho tốc độ tương ứng với selectedSpeed
    private fun highlightSpeedOption(
        selectedSpeed: Float,
        speedOptions: List<Pair<TextView, Float>>
    ) {
        val allTextViews = mutableListOf<TextView>()
        var targetTextView: TextView? = null
        for (option in speedOptions) {
            val textView = option.first
            val speedValue = option.second
            allTextViews.add(textView)
            if (speedValue == selectedSpeed) {
                targetTextView = textView
            }
        }
        if (targetTextView != null) {
            highlightSelectedOption(targetTextView, allTextViews)
        }
    }

    // Đánh dấu highlight cho chất lượng tương ứng với selectedHeight
    private fun highlightQualityOption(
        selectedHeight: Int,
        qualityOptions: List<Pair<TextView, Int>>
    ) {
        val allTextViews = mutableListOf<TextView>()
        var targetTextView: TextView? = null
        for (option in qualityOptions) {
            val textView = option.first
            val heightValue = option.second
            allTextViews.add(textView)
            if (heightValue == selectedHeight) {
                targetTextView = textView
            }
        }
        if (targetTextView != null) {
            highlightSelectedOption(targetTextView, allTextViews)
        }
    }

    /**
     * Xử lý sự kiện khi ấn nút Subtitle
     */
    private fun onSubtitleButtonClicked() {
        val hasSubtitle = hasMovieSubtitle()
        if (hasSubtitle) {
            // Phim có hỗ trợ phụ đề -> Mở dialog chọn ngôn ngữ
            val dialog = SelectLanguage(
                context = this,
                isSubtitleEnabled = subtitleEnabled,
                onSelect = { isSelected ->
                    subtitleEnabled = isSelected
                    Log.d(
                        TAG_SUBTITLE,
                        "=== User chọn Subtitle từ Dialog: subtitleEnabled=$subtitleEnabled ==="
                    )
                    updateSubtitleButtonIcon()
                    applySubtitleState()
                    if (!subtitleEnabled) {
                        clearSubtitleOverlay()
                    }
                }
            )
            dialog.show()
        } else {
            // Phim không hỗ trợ phụ đề -> Hiển thị Toast thông báo
            Toast.makeText(
                this,
                getString(R.string.no_subtitles_available),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Kiểm tra xem phim hoặc tập hiện tại có phụ đề hay không
     */
    private fun hasMovieSubtitle(): Boolean {
        val detail = viewModel.filmDetail.value
        if (detail != null && detail.subtitle == true) {
            return true
        }
        val currentSegment = feedAdapter.getSegmentAt(currentSnapPosition)
        if (currentEpisodeHasSubtitle(currentSegment)) {
            return true
        }
        val episodeList = detail?.episodes
        if (!episodeList.isNullOrEmpty()) {
            for (segment in episodeList) {
                if (currentEpisodeHasSubtitle(segment)) {
                    return true
                }
            }
        }
        return false
    }

    // Đổi icon nút phụ đề giữa trạng thái bật (ic_subtitles_select) và tắt (ic_subtitles)
    private fun updateSubtitleButtonIcon() {
        if (subtitleEnabled) {
            binding.btnSubtitle.setImageResource(R.drawable.ic_subtitles_select)
        } else {
            binding.btnSubtitle.setImageResource(R.drawable.ic_subtitles)
        }
    }

    // Gọi lại toàn bộ setting (speed, quality, subtitle) mỗi khi đổi tập,
    // vì mỗi ExoPlayer trong pool có DefaultTrackSelector riêng
    private fun applyAllPlaybackSettings() {
        applyPlaybackSpeed(currentSpeed)
        applyQuality(currentQualityHeight)
        clearSubtitleOverlay()
        // Đồng bộ icon nút subtitle và state khi đổi tập
        updateSubtitleButtonIcon()
        applySubtitleState()
    }

    private fun applySubtitleState() {
        val currentPlayer = getCurrentPlayer()
        if (currentPlayer == null) {
            Log.w(TAG_SUBTITLE, "applySubtitleState: currentPlayer đang null tại vị trí $currentSnapPosition")
            return
        }
        val trackSelector = currentPlayer.trackSelector
        if (trackSelector !is DefaultTrackSelector) {
            Log.w(TAG_SUBTITLE, "applySubtitleState: trackSelector không phải DefaultTrackSelector")
            return
        }

        val segment = feedAdapter.getSegmentAt(currentSnapPosition)
        val hasSubtitle = currentEpisodeHasSubtitle(segment)
        val builder = trackSelector.parameters.buildUpon()
        if (subtitleEnabled && hasSubtitle) {
            val languageCode = pickSubtitleLanguage(segment)
            Log.d(
                TAG_SUBTITLE,
                "=== [GIAI ĐOẠN 2] BẬT Text Track: Tập $currentSnapPosition | Ngôn ngữ ưu tiên: $languageCode ==="
            )
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setSelectUndeterminedTextLanguage(true)
            if (languageCode != null) {
                builder.setPreferredTextLanguage(languageCode)
            }
        } else {
            Log.d(
                TAG_SUBTITLE,
                "=== [GIAI ĐOẠN 2] TẮT Text Track: Tập $currentSnapPosition | subtitleEnabled=$subtitleEnabled, hasSubtitle=$hasSubtitle ==="
            )
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            clearSubtitleOverlay()
        }
        trackSelector.parameters = builder.build()

        // Force seek tại vị trí hiện tại để TextRenderer nhận lại subtitle data
        if (subtitleEnabled && hasSubtitle) {
            val currentPos = currentPlayer.currentPosition
            Log.d(TAG_SUBTITLE, "Force seek tại vị trí ${currentPos}ms để refresh TextRenderer")
            currentPlayer.seekTo(currentPos)
        }

        Log.d(
            TAG_PLAY_VIDEO,
            "applySubtitleState enabled=$subtitleEnabled hasSubtitle=$hasSubtitle position=$currentSnapPosition"
        )
    }

    private fun currentEpisodeHasSubtitle(segment: SegmentResponse?): Boolean {
        if (segment == null) {
            return false
        }
        val subtitles = segment.subtitles
        if (subtitles.isNullOrEmpty()) {
            return false
        }
        var hasValue = false
        for (subtitle in subtitles) {
            if (!subtitle.value.isNullOrBlank()) {
                hasValue = true
            }
        }
        return hasValue
    }

    private fun updateSubtitleOverlay(cueText: String) {
        if (!subtitleEnabled) {
            Log.d(TAG_SUBTITLE, "[GIAI ĐOẠN 4] Bỏ qua hiển thị UI vì subtitleEnabled = false")
            clearSubtitleOverlay()
            return
        }
        if (cueText.isEmpty()) {
            Log.d(TAG_SUBTITLE, "[GIAI ĐOẠN 4] Xóa UI Overlay (cueText rỗng)")
            clearSubtitleOverlay()
        } else {
            Log.d(TAG_SUBTITLE, "[GIAI ĐOẠN 4] Cập nhật UI Subtitle TextView: \"$cueText\"")
            binding.tvSub.text = cueText
            binding.subTitle.visible()
        }
    }

    private fun clearSubtitleOverlay() {
        binding.tvSub.text = ""
        binding.subTitle.gone()
    }

    // Ưu tiên phụ đề trùng ngôn ngữ máy, nếu không có thì lấy ngôn ngữ đầu tiên có sẵn
    private fun pickSubtitleLanguage(segment: SegmentResponse?): String? {
        if (segment == null) {
            return null
        }
        val subtitles = segment.subtitles
        if (subtitles.isNullOrEmpty()) {
            return null
        }

        val deviceLanguage = Locale.getDefault().language
        for (subtitle in subtitles) {
            if (subtitle.languageCode == deviceLanguage) {
                return deviceLanguage
            }
        }
        return subtitles[0].languageCode
    }

    private fun setupSeekBar() {
        binding.seekBar.max = 1000

        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val currentPlayer = getCurrentPlayer()
                    if (currentPlayer != null) {
                        val duration = currentPlayer.duration
                        if (duration > 0) {
                            val positionMs = duration * progress / seekBar.max
                            binding.tvCurrentTime.text = formatTime(positionMs)
                        }
                    }
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {
                isUserSeeking = true
                cancelHideControlsOverlay()
            }

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                val currentPlayer = getCurrentPlayer()
                if (currentPlayer != null) {
                    val duration = currentPlayer.duration
                    if (duration > 0) {
                        val targetPositionMs = duration * seekBar.progress / seekBar.max
                        currentPlayer.seekTo(targetPositionMs)
                    }
                }
                isUserSeeking = false
                scheduleHideControlsOverlay()
            }
        })
    }

    private fun updateSeekBarProgress() {
        if (isUserSeeking) {
            return
        }

        val currentPlayer = getCurrentPlayer()
        if (currentPlayer == null) {
            return
        }

        val duration = currentPlayer.duration
        if (duration <= 0) {
            return
        }

        val currentPosition = currentPlayer.currentPosition
        val progress = (currentPosition * binding.seekBar.max / duration).toInt()
        binding.seekBar.progress = progress
        binding.tvCurrentTime.text = formatTime(currentPosition)
        binding.tvTotalTime.text = formatTime(duration)
    }

    // Kiểm tra tập đang phát đã vượt ngưỡng "đã xem" (3 giây) hay chưa, nếu có thì đánh dấu 1 lần
    // duy nhất cho mỗi lượt xem (không ghi DB liên tục mỗi tick 500ms của progressRunnable)
    private fun checkRecentlyWatchedThreshold() {
        if (trackedEpisodePosition != currentSnapPosition) {
            trackedEpisodePosition = currentSnapPosition
            trackedEpisodeMarked = false
        }
        if (trackedEpisodeMarked) {
            return
        }
        val currentPlayer = getCurrentPlayer()
        if (currentPlayer == null) {
            return
        }
        if (currentPlayer.currentPosition >= recentlyWatchedThresholdMs) {
            trackedEpisodeMarked = true
            markCurrentEpisodeAsWatched(currentSnapPosition)
        }
    }

    // Đánh dấu tập tại vị trí `position` là "đã xem gần đây" trong Room DB. Metadata đầy đủ
    // (title/poster/totalEpisode...) đã được PlayVideoViewModel cache sẵn khi tải chi tiết phim,
    // nên ở đây chỉ cần xác định đúng episodeId rồi cập nhật lastWatchedAt.
    private fun markCurrentEpisodeAsWatched(position: Int) {
        val detail = viewModel.filmDetail.value
        val episodeList = detail?.episodes
        val currentSegment: SegmentResponse?
        if (!episodeList.isNullOrEmpty() && position >= 0 && position < episodeList.size) {
            currentSegment = episodeList[position]
        } else {
            currentSegment = null
        }

        val episodeId = currentSegment?.id
        if (episodeId == null || episodeId <= 0L) {
            Log.w(TAG_PLAY_VIDEO, "Không có episodeId hợp lệ để đánh dấu đã xem tại vị trí $position")
            return
        }

        viewModel.markEpisodeAsRecentlyWatched(episodeId)
    }

    private fun formatTime(millis: Long): String {
        val totalSeconds = millis / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    private fun getCurrentPlayer(): ExoPlayer? {
        return feedAdapter.getPlayerForPosition(currentSnapPosition)
    }

    private fun getCurrentEpisodeId(): Long? {
        val segment = feedAdapter.getSegmentAt(currentSnapPosition)
        return segment?.id
    }

    // Cập nhật icon tim theo trạng thái yêu thích của tập đang xem (currentSnapPosition)
    private fun updateFavoriteIcon() {
        val episodeId = getCurrentEpisodeId()
        val favoriteList = viewModel1.favorites.value
        var isFavorite = false
        for (episode in favoriteList) {
            if (episode.episodeId == episodeId) {
                isFavorite = true
                break
            }
        }
        if (isFavorite) {
            binding.btnFavorite.setImageResource(R.drawable.ic_favorite_select)
        } else {
            binding.btnFavorite.setImageResource(R.drawable.ic_favorite3)
        }
    }

    /**
     * Xử lý sự kiện khi tap vào màn hình video
     */
    private fun onVideoTapAction() {
        val isEpisodePanelOpen = binding.bottomEpisode.visibility == View.VISIBLE
        val isSpeedPanelOpen = binding.groupSpeedOptions.visibility == View.VISIBLE
        val isQualityPanelOpen = binding.groupQualityOptions.visibility == View.VISIBLE
        if (isEpisodePanelOpen || isSpeedPanelOpen || isQualityPanelOpen) {
            closeAllOptionGroups()
            return
        }

        val isToolbarHidden = binding.glassToolbar.visibility != View.VISIBLE
        val isOverlayHidden = binding.bottomOverlay.visibility != View.VISIBLE
        if (isToolbarHidden || isOverlayHidden) {
            // Nếu toolbar/overlay đang ẩn, hiện lại và đếm ngược 7s để tự ẩn
            showControlsOverlay()
            return
        }

        // Nếu toolbar/overlay đang hiện thì thực hiện Play/Pause
        togglePlayPause()
    }

    // Hiển thị toolbar và bottomOverlay, đồng thời đặt lịch tự động ẩn sau 7s nếu video đang phát
    private fun showControlsOverlay() {
        binding.glassToolbar.visible()
        binding.bottomOverlay.visible()
        scheduleHideControlsOverlay()
    }

    // Ẩn toolbar và bottomOverlay
    private fun hideControlsOverlay() {
        val isEpisodeOpen = binding.bottomEpisode.visibility == View.VISIBLE
        val isSpeedOpen = binding.groupSpeedOptions.visibility == View.VISIBLE
        val isQualityOpen = binding.groupQualityOptions.visibility == View.VISIBLE
        if (isEpisodeOpen || isSpeedOpen || isQualityOpen || isUserSeeking) {
            return
        }
        binding.glassToolbar.gone()
        binding.bottomOverlay.gone()
    }

    // Đặt lịch ẩn sau 7s nếu video đang phát
    private fun scheduleHideControlsOverlay() {
        cancelHideControlsOverlay()
        val currentPlayer = getCurrentPlayer()
        if (currentPlayer != null) {
            if (currentPlayer.playWhenReady) {
                overlayHideHandler.postDelayed(hideOverlayRunnable, 7000L)
            }
        }
    }

    // Hủy lịch ẩn
    private fun cancelHideControlsOverlay() {
        overlayHideHandler.removeCallbacks(hideOverlayRunnable)
    }

    private fun togglePlayPause() {
        // Đang mở panel chọn tập / tốc độ / chất lượng thì tap video chỉ đóng panel
        val isEpisodePanelOpen = binding.bottomEpisode.visibility == View.VISIBLE
        val isSpeedPanelOpen = binding.groupSpeedOptions.visibility == View.VISIBLE
        val isQualityPanelOpen = binding.groupQualityOptions.visibility == View.VISIBLE
        if (isEpisodePanelOpen || isSpeedPanelOpen || isQualityPanelOpen) {
            closeAllOptionGroups()
            return
        }

        val currentPlayer = getCurrentPlayer()
        if (currentPlayer == null) {
            return
        }

        val segment = feedAdapter.getSegmentAt(currentSnapPosition)
        if (segment == null || segment.url.isNullOrBlank()) {
            return
        }

        if (currentPlayer.playWhenReady) {
            // Tạm dừng video: Hiện lại toolbar, bottomOverlay và hủy lịch tự ẩn
            currentPlayer.playWhenReady = false
            binding.ivCenterPlay.visible()
            binding.ivPausePlay.setImageResource(R.drawable.play_arrow1)
            binding.glassToolbar.visible()
            binding.bottomOverlay.visible()
            cancelHideControlsOverlay()
        } else {
            // Tiếp tục phát: Nếu video đã kết thúc thì seek về đầu
            if (currentPlayer.playbackState == Player.STATE_ENDED) {
                currentPlayer.seekTo(0)
            }
            currentPlayer.playWhenReady = true
            binding.ivPausePlay.setImageResource(R.drawable.ic_pause)
            // Hiển thị icon
            binding.ivCenterPlay.visible()
            // Tự động ẩn sau khoảng thời gian quy định
            playPauseIconHandler.postDelayed(hidePlayPauseRunnable, 600L)
            scheduleHideControlsOverlay()
        }
    }

    /**
     * Xử lý sự kiện khi video của một tập phát xong
     */
    private fun handleVideoEnded(position: Int) {
        val totalEpisodes = feedAdapter.itemCount
        val nextPosition = position + 1

        if (nextPosition < totalEpisodes) {
            // Chưa phải tập cuối cùng: Tự động nhảy sang tập kế tiếp
            playEpisode(nextPosition, smoothScroll = true)
        } else {
            // Là tập cuối cùng (ví dụ 50/50): Tạm dừng video và hiển thị icon Play
            val currentPlayer = getCurrentPlayer()
            if (currentPlayer != null) {
                currentPlayer.seekTo(0)
                currentPlayer.playWhenReady = false
            }
            binding.ivCenterPlay.visible()
            binding.ivPausePlay.setImageResource(R.drawable.play_arrow1)
            binding.seekBar.progress = 0
            binding.tvCurrentTime.text = formatTime(0)
            binding.glassToolbar.visible()
            binding.bottomOverlay.visible()
            cancelHideControlsOverlay()
        }
    }

    /**
     * Chuyển đến tập chỉ định và bắt đầu phát video
     */
    private fun playEpisode(position: Int, smoothScroll: Boolean = false) {
        if (position < 0 || position >= feedAdapter.itemCount) {
            return
        }
        if (smoothScroll) {
            binding.rvEpisodes.smoothScrollToPosition(position)
        } else {
            binding.rvEpisodes.scrollToPosition(position)
        }
        currentSnapPosition = position
        viewModel.setCurrentEpisodeIndex(position)
        episodeNumberAdapter.currentIndex = position
        updateEpisodeInfoText(position)
        updateFavoriteIcon()
        hideCenterPlayIcon()

        // Đợi RecyclerView cập nhật layout rồi mới phát video
        binding.rvEpisodes.post {
            if (isDestroyed || isFinishing) {
                return@post
            }
            feedAdapter.playAt(position)
            applyAllPlaybackSettings()
            showControlsOverlay()
        }
    }

    private fun hideCenterPlayIcon() {
        binding.ivCenterPlay.gone()
    }


    override fun onStop() {
        super.onStop()
        // Hủy đăng ký lắng nghe mạng khi màn hình không còn hiển thị
        unregisterNetworkCallback()
    }

    override fun onResume() {
        super.onResume()
        progressHandler.post(progressRunnable)
        // Kiểm tra kết nối mạng khi quay lại màn hình
        checkInternetConnection()
        if (feedAdapter.hasData()) {
            binding.rvEpisodes.post {
                if (isDestroyed || isFinishing) {
                    return@post
                }
                feedAdapter.resumeAt(currentSnapPosition)
            }
        }
    }

    /**
     * Đăng ký NetworkCallback để phát hiện mất mạng ngay trong lúc đang phát video
     */
    private fun registerNetworkCallback() {
        val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (connectivityManager == null) {
            return
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) {
                super.onLost(network)
                handleNetworkLost()
            }
            override fun onUnavailable() {
                super.onUnavailable()
                handleNetworkLost()
            }
        }
        networkCallback = callback
        try {
            connectivityManager.registerDefaultNetworkCallback(callback)
        } catch (exception: Exception) {
            // Xử lý ngoại lệ nếu thiết bị không hỗ trợ hoặc lỗi đăng ký
        }
    }
    /**
     * Xử lý khi mất mạng: chuyển sang NoInternetActivity ngay lập tức
     */
    private fun handleNetworkLost() {
        val isConnected = IsNetWork.haveNetworkConnection(this@PlayVideoActivity)
        if (!isConnected) {
            runOnUiThread {
                val isActivityAlive = !isFinishing && !isDestroyed
                if (isActivityAlive) {
                    startNextActivity(NoInternetActivityOld::class.java, null)
                }
            }
        }
    }
    /**
     * Hủy đăng ký callback mạng an toàn
     */
    private fun unregisterNetworkCallback() {
        val callback = networkCallback
        if (callback != null) {
            val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager
            try {
                connectivityManager?.unregisterNetworkCallback(callback)
            } catch (exception: Exception) {
                // Tránh crash khi callback chưa được đăng ký
            }
            networkCallback = null
        }
    }
    /**
     * Kiểm tra trạng thái mạng, nếu không có mạng thì mở NoInternetActivity
     */
    private fun checkInternetConnection() {
        val isConnected = IsNetWork.haveNetworkConnection(this)
        if (!isConnected) {
            // Chuyển sang màn hình NoInternetActivity
            startNextActivity(NoInternetActivityOld::class.java, null)
        }
    }

    override fun onPause() {
        super.onPause()
        cancelHideControlsOverlay()
        // Dừng tất cả player khi thoát khỏi màn hình
        feedAdapter.pauseAll()
        // Hiển thị icon play để user biết video đang bị pause
        binding.ivCenterPlay.visible()
        binding.ivPausePlay.setImageResource(R.drawable.play_arrow1)
        progressHandler.removeCallbacks(progressRunnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelHideControlsOverlay()
        progressHandler.removeCallbacks(progressRunnable)
        feedAdapter.releaseAll()
    }
}