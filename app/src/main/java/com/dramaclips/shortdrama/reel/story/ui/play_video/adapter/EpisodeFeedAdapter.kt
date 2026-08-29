package com.dramaclips.shortdrama.reel.story.ui.play_video.adapter

import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import com.bumptech.glide.Glide
import com.dramaclips.shortdrama.reel.story.api.SegmentResponse
import com.dramaclips.shortdrama.reel.story.base.BaseAdapter
import com.dramaclips.shortdrama.reel.story.databinding.ItemPlayVideoBinding
import java.util.Locale
import kotlin.collections.iterator

private const val TAG_PLAYER = "DEBUG_PLAYER"
private const val TAG_SUBTITLE = "DEBUG_SUBTITLE"

@OptIn(UnstableApi::class)
class EpisodeFeedAdapter(
    private val players: List<ExoPlayer>,
    private val mediaSourceFactory: MediaSource.Factory
) : BaseAdapter<SegmentResponse, ItemPlayVideoBinding>() {

    private val boundHolders: MutableMap<Int, ViewHolder> = mutableMapOf()
    private var playingPosition: Int = -1

    var onSubtitleCue: ((String) -> Unit)? = null
    var onVideoTap: (() -> Unit)? = null
    var onVideoEnded: ((Int) -> Unit)? = null

    init {
        for (player in players) {
            player.addListener(buildDiagnosticListener(player))
        }
    }

    override fun setBinding(
        inflater: LayoutInflater,
        parent: ViewGroup,
        viewType: Int
    ): ItemPlayVideoBinding {
        val binding = ItemPlayVideoBinding.inflate(inflater, parent, false)
        val subtitleView = binding.playerView.subtitleView
        if (subtitleView != null) {
            subtitleView.visibility = View.GONE
        }
        return binding
    }

    override fun addListData(newList: MutableList<SegmentResponse>) {
        listData.clear()
        listData.addAll(newList)
        notifyDataSetChanged()
    }

    override fun setData(
        binding: ItemPlayVideoBinding,
        item: SegmentResponse,
        layoutPosition: Int
    ) {
        bindThumbnail(binding, item)
    }

    override fun onCLick(
        binding: ItemPlayVideoBinding,
        item: SegmentResponse,
        layoutPosition: Int
    ) {
        binding.playerView.isClickable = false
        binding.playerView.isFocusable = false
        binding.touchOverlay.setOnClickListener {
            val listener = onVideoTap
            if (listener != null) {
                listener()
            }
        }
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        super.onBindViewHolder(holder, position)
        boundHolders[position] = holder
        attachPlayerToVisibleHolder(position)
        // playAt thường chạy trước khi holder bind (mở từ fragment / scrollToPosition)
        if (position == playingPosition) {
            syncPlayingThumbnail()
        }
    }

    override fun onViewRecycled(holder: ViewHolder) {
        holder.binding.ivThumbnail.visibility = View.VISIBLE
        holder.binding.pbLoading.visibility = View.GONE
        holder.binding.playerView.player = null
        var positionToRemove: Int? = null
        for (entry in boundHolders) {
            if (entry.value == holder) {
                positionToRemove = entry.key
            }
        }
        if (positionToRemove != null) {
            boundHolders.remove(positionToRemove)
        }
        super.onViewRecycled(holder)
    }

    fun playAt(position: Int) {
        if (position < 0 || position >= listData.size) {
            return
        }

        playingPosition = position
        val poolSize = players.size
        val playIndex = position % poolSize
        val preloadIndex = (position + 1) % poolSize
        val idleIndex = (position + 2) % poolSize

        val playPlayer = players[playIndex]
        val preloadPlayer = players[preloadIndex]
        val idlePlayer = players[idleIndex]

        Log.d(TAG_PLAYER, "──────── tập " + (position + 1) + " ────────")

        // Máy thứ 3: bỏ video cũ, sẵn sàng vòng sau
        resetPlayer(idlePlayer)

        // Máy 1: phát tập hiện tại (nếu vừa preload thì không load lại)
        bindPlayerToEpisode(playPlayer, listData[position], true)
        attachPlayerToVisibleHolder(position)
        syncPlayingThumbnail()


        // Chỉ một máy có tiếng
        var index = 0
        while (index < players.size) {
            if (players[index] != playPlayer) {
                players[index].playWhenReady = false
            }
            index = index + 1
        }

        // Máy 2: preload tập kế
        val nextPosition = position + 1
        if (nextPosition < listData.size) {
            bindPlayerToEpisode(preloadPlayer, listData[nextPosition], false)
            attachPlayerToVisibleHolder(nextPosition)
        } else {
            resetPlayer(preloadPlayer)
        }

        logBoard(playIndex, preloadIndex, idleIndex, position)
    }

    fun pauseAll() {
        for (player in players) {
            player.playWhenReady = false
        }
    }

    // Re-attach player vào holder hiện tại ở trạng thái pause
    // Dùng khi vào lại Activity sau khi thoát ra (onResume)
    fun resumeAt(position: Int) {
        if (position < 0 || position >= listData.size) {
            return
        }
        // Cập nhật lại playingPosition để các hàm attach hoạt động đúng
        playingPosition = position

        // Re-attach player vào holder đang hiển thị
        attachPlayerToVisibleHolder(position)

        // Đồng bộ trạng thái thumbnail với player
        syncPlayingThumbnail()

        // Giữ trạng thái pause, KHÔNG tự động phát lại
    }

    fun hasData(): Boolean {
        return listData.isNotEmpty()
    }

    fun releaseAll() {
        for (player in players) {
            player.release()
        }
        boundHolders.clear()
    }

    fun getSegmentAt(position: Int): SegmentResponse? {
        if (position < 0 || position >= listData.size) {
            return null
        }
        return listData[position]
    }

    fun getPlayerForPosition(position: Int): ExoPlayer? {
        if (position != playingPosition) {
            return null
        }
        val poolSize = players.size
        if (poolSize == 0) {
            return null
        }
        return players[position % poolSize]
    }

    // play = true → phát; false → chỉ preload
    private fun bindPlayerToEpisode(
        player: ExoPlayer,
        segment: SegmentResponse,
        play: Boolean
    ) {
        val currentTag = player.currentMediaItem?.mediaId
        val sameMedia: Boolean
        if (currentTag == segment.id.toString()) {
            sameMedia = true
        } else {
            sameMedia = false
        }

        val action: String
        if (play) {
            action = "phát   "
        } else {
            action = "preload"
        }

        if (sameMedia) {
            Log.d(TAG_PLAYER, action + " " + playerLabel(player) + " (đã có media)")
        } else {
            Log.d(
                TAG_PLAYER,
                action + " " + playerLabel(player) + " " + shortUrl(segment.url)
            )
            val mediaItem = buildMediaItem(segment)
            val mediaSource = mediaSourceFactory.createMediaSource(mediaItem)
            player.setMediaSource(mediaSource)
            player.prepare()
        }

        player.playWhenReady = play
    }

    private fun resetPlayer(player: ExoPlayer) {
        Log.d(TAG_PLAYER, "reset  " + playerLabel(player) + " (rảnh)")
        detachPlayerFromAllHolders(player)
        player.playWhenReady = false
        player.stop()
        player.clearMediaItems()
    }

    private fun attachPlayerToVisibleHolder(position: Int) {
        val holder = boundHolders[position]
        if (holder == null) {
            return
        }
        if (playingPosition < 0) {
            return
        }
        val poolSize = players.size
        val playIndex = playingPosition % poolSize
        val preloadIndex = (playingPosition + 1) % poolSize
        if (position == playingPosition) {
            holder.binding.playerView.player = players[playIndex]
        } else if (position == playingPosition + 1) {
            holder.binding.playerView.player = players[preloadIndex]
        }
    }

    private fun detachPlayerFromAllHolders(player: ExoPlayer) {
        for (entry in boundHolders) {
            val playerView = entry.value.binding.playerView
            if (playerView.player == player) {
                playerView.player = null
                entry.value.binding.ivThumbnail.visibility = View.VISIBLE
                entry.value.binding.pbLoading.visibility = View.GONE
            }
        }
    }

    private fun playerLabel(player: ExoPlayer): String {
        var index = 0
        var foundIndex = -1
        while (index < players.size) {
            if (players[index] === player) {
                foundIndex = index
                break
            }
            index = index + 1
        }
        if (foundIndex >= 0) {
            return "P" + foundIndex
        }
        return "P?"
    }

    private fun shortUrl(url: String?): String {
        if (url.isNullOrBlank()) {
            return "(không có url)"
        }
        val marker = "/Episode_"
        val markerIndex = url.indexOf(marker)
        if (markerIndex >= 0) {
            return url.substring(markerIndex + 1)
        }
        return url
    }

    private fun logBoard(playIndex: Int, preloadIndex: Int, idleIndex: Int, position: Int) {
        val nextPosition = position + 1
        val message =
            "bảng máy:  P" + playIndex + "=tập " + (position + 1) + "(phát)" +
                    "  P" + preloadIndex + "=tập " + (nextPosition + 1) + "(preload)" +
                    "  P" + idleIndex + "=rảnh"
        Log.d(TAG_PLAYER, message)
    }

    private fun bindThumbnail(binding: ItemPlayVideoBinding, segment: SegmentResponse) {
        val thumbnailList = segment.thumbnails.orEmpty()

        Log.d("DEBUG_PLAYER", "===== THUMBNAILS =====")
        Log.d("DEBUG_PLAYER", "Count: ${thumbnailList.size}")

        thumbnailList.forEachIndexed { index, thumbnail ->
            Log.d("DEBUG_PLAYER", "[$index] $thumbnail")
        }
        binding.ivThumbnail.visibility = View.VISIBLE
        binding.pbLoading.visibility = View.GONE
        var thumbnailUrl: String? = null
        if (thumbnailList != null && thumbnailList.isNotEmpty()) {
            thumbnailUrl = thumbnailList[0].value
        }
        if (!thumbnailUrl.isNullOrBlank()) {
            Glide.with(binding.ivThumbnail.context)
                .load(thumbnailUrl)
                .into(binding.ivThumbnail)
        }
        if (!segment.url.isNullOrBlank()) {
            binding.groupLocked.visibility = View.GONE
        } else {
            binding.groupLocked.visibility = View.VISIBLE
        }
    }

    private fun hideThumbnailAt(position: Int) {
        val holder = boundHolders[position]
        if (holder == null) {
            return
        }
        holder.binding.ivThumbnail.visibility = View.GONE
        holder.binding.pbLoading.visibility = View.GONE
    }

    private fun showThumbnailAt(position: Int) {
        val holder = boundHolders[position]
        if (holder == null) {
            return
        }
        holder.binding.ivThumbnail.visibility = View.VISIBLE

        val segment = getSegmentAt(position)
        val canPlay: Boolean
        if (segment != null && !segment.url.isNullOrBlank()) {
            canPlay = true
        } else {
            canPlay = false
        }

        if (position == playingPosition && canPlay) {
            holder.binding.pbLoading.visibility = View.VISIBLE
            holder.binding.pbLoading.isIndeterminate = true
            holder.binding.pbLoading.bringToFront()
        } else {
            holder.binding.pbLoading.visibility = View.GONE
        }
    }

    // Ẩn poster khi đã có hình video; không thì giữ poster
    private fun syncPlayingThumbnail() {
        if (playingPosition < 0) {
            return
        }
        val poolSize = players.size
        val playPlayer = players[playingPosition % poolSize]
        val isReady = playPlayer.playbackState == Player.STATE_READY
        if (isReady) {
            hideThumbnailAt(playingPosition)
        } else {
            showThumbnailAt(playingPosition)
        }
    }

    private fun buildMediaItem(segment: SegmentResponse): MediaItem {
        val subtitleConfigs = mutableListOf<MediaItem.SubtitleConfiguration>()
        val subtitleList = segment.subtitles

        // Log giai đoạn 1: Lấy dữ liệu subtitle từ API cho tập
        val episodeId = segment.id
        Log.d(TAG_SUBTITLE, "=== [GIAI ĐOẠN 1] Khởi tạo MediaItem cho tập: $episodeId ===")

        if (subtitleList != null) {
            val totalSubtitles = subtitleList.size
            Log.d(TAG_SUBTITLE, "[GIAI ĐOẠN 1] Số lượng subtitle từ API: $totalSubtitles")
            var index = 0
            while (index < subtitleList.size) {
                val subtitle = subtitleList[index]
                val subtitleValue = subtitle.value
                val languageCode = subtitle.languageCode
                val languageName = subtitle.languageName

                if (!subtitleValue.isNullOrBlank()) {
                    val mimeType = resolveSubtitleMimeType(subtitleValue)
                    Log.d(
                        TAG_SUBTITLE,
                        "[GIAI ĐOẠN 1] [$index] Subtitle: Lang=$languageCode ($languageName) | MimeType=$mimeType | URL=$subtitleValue"
                    )
                    val config = MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitleValue))
                        .setMimeType(mimeType)
                        .setLanguage(languageCode)
                        .setLabel(languageName)
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                    subtitleConfigs.add(config)
                } else {
                    Log.w(TAG_SUBTITLE, "[GIAI ĐOẠN 1] [$index] Subtitle bị rỗng URL! Lang=$languageCode")
                }
                index = index + 1
            }
        } else {
            Log.w(TAG_SUBTITLE, "[GIAI ĐOẠN 1] Tập $episodeId không có danh sách subtitles từ API.")
        }
        val builder = MediaItem.Builder()
        builder.setMediaId(segment.id.toString())
        builder.setUri(segment.url)
        builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        builder.setSubtitleConfigurations(subtitleConfigs)
        return builder.build()
    }

    private fun resolveSubtitleMimeType(url: String): String {
        val lowerUrl = url.lowercase(Locale.US)
        if (lowerUrl.contains(".vtt")) {
            return MimeTypes.TEXT_VTT
        }
        return MimeTypes.APPLICATION_SUBRIP
    }

    private fun buildDiagnosticListener(player: ExoPlayer): Player.Listener {
        return object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG_PLAYER, playerLabel(player) + " | LỖI " + error.errorCodeName, error)
                Log.e(TAG_SUBTITLE, playerLabel(player) + " | LỖI Player: " + error.errorCodeName, error)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playingPosition < 0) {
                    return
                }
                val playPlayer = players[playingPosition % players.size]
                if (player != playPlayer) {
                    return
                }

                // Khi phát hết video → gọi callback thông báo cho Activity xử lý
                if (playbackState == Player.STATE_ENDED) {
                    val callback = onVideoEnded
                    if (callback != null) {
                        callback(playingPosition)
                    }
                    return
                }

                syncPlayingThumbnail()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val event: String
                if (isPlaying) {
                    event = "đang phát"
                } else {
                    event = "dừng"
                }
                Log.d(TAG_PLAYER, playerLabel(player) + " | " + event)
            }

            override fun onRenderedFirstFrame() {
                Log.d(TAG_PLAYER, playerLabel(player) + " | hiện hình")
                if (playingPosition < 0) {
                    return
                }
                val playPlayer = players[playingPosition % players.size]
                if (player != playPlayer) {
                    return
                }
                hideThumbnailAt(playingPosition)
            }

            override fun onTracksChanged(tracks: Tracks) {
                val playerTag = playerLabel(player)
                Log.d(TAG_SUBTITLE, "=== [GIAI ĐOẠN 2] Tracks thay đổi trên $playerTag ===")
                val groups = tracks.groups
                var groupIndex = 0
                while (groupIndex < groups.size) {
                    val group = groups[groupIndex]
                    val trackType = group.type
                    if (trackType == C.TRACK_TYPE_TEXT) {
                        val mediaTrackGroup = group.mediaTrackGroup
                        var trackIndex = 0
                        while (trackIndex < mediaTrackGroup.length) {
                            val format = mediaTrackGroup.getFormat(trackIndex)
                            val isTrackSelected = group.isTrackSelected(trackIndex)
                            Log.d(
                                TAG_SUBTITLE,
                                "[GIAI ĐOẠN 2] $playerTag Text Track: Lang=${format.language} | Label=${format.label} | Mime=${format.sampleMimeType} | Selected=$isTrackSelected"
                            )
                            trackIndex = trackIndex + 1
                        }
                    }
                    groupIndex = groupIndex + 1
                }
            }

            override fun onCues(cueGroup: CueGroup) {
                if (playingPosition < 0) {
                    return
                }
                val playPlayer = players[playingPosition % players.size]
                if (player != playPlayer) {
                    return
                }
                val cues = cueGroup.cues
                val playerTag = playerLabel(player)
                val currentPositionMs = player.currentPosition

                val textBuilder = StringBuilder()
                var cueIndex = 0
                while (cueIndex < cues.size) {
                    val cueText = cues[cueIndex].text
                    if (cueText != null && cueText.isNotEmpty()) {
                        if (textBuilder.isNotEmpty()) {
                            textBuilder.append("\n")
                        }
                        textBuilder.append(cueText)
                    }
                    cueIndex = cueIndex + 1
                }
                val finalCueText = textBuilder.toString()
                if (finalCueText.isNotEmpty()) {
                    Log.d(
                        TAG_SUBTITLE,
                        "=== [GIAI ĐOẠN 3] $playerTag Cues tại ${currentPositionMs}ms: \"$finalCueText\""
                    )
                } else {
                    Log.d(
                        TAG_SUBTITLE,
                        "=== [GIAI ĐOẠN 3] $playerTag Cues rỗng (ẩn sub) tại ${currentPositionMs}ms"
                    )
                }

                val callback = onSubtitleCue
                if (callback != null) {
                    callback(finalCueText)
                }
            }
        }
    }
}