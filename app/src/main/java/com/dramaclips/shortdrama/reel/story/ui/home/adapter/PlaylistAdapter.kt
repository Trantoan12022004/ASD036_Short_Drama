package com.dramaclips.shortdrama.reel.story.ui.home.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import com.bumptech.glide.Glide
import com.dramaclips.shortdrama.reel.story.base.BaseAdapter
import com.dramaclips.shortdrama.reel.story.model.WatchedEpisode
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ItemPlaylistBinding

class PlaylistAdapter : BaseAdapter<WatchedEpisode, ItemPlaylistBinding>() {

    var onItemClick: ((WatchedEpisode) -> Unit)? = null
    var onFavoriteClick: ((WatchedEpisode) -> Unit)? = null

    override fun setBinding(
        inflater: LayoutInflater,
        parent: ViewGroup,
        viewType: Int
    ): ItemPlaylistBinding {
        return ItemPlaylistBinding.inflate(inflater, parent, false)
    }

    override fun addListData(newList: MutableList<WatchedEpisode>) {
        listData.clear()
        listData.addAll(newList)
        notifyDataSetChanged()
    }

    override fun setData(binding: ItemPlaylistBinding, item: WatchedEpisode, layoutPosition: Int) {
        // Hiển thị ảnh poster / thumbnail của tập phim
        Glide.with(binding.root.context)
            .load(item.posterUrl)
            .into(binding.ivCardMovie)

        // Hiển thị tên phim
        binding.tvMovieTitle.text = item.movieTitle

        // Hiển thị lượt xem (format K/M)
        binding.tvCountView.text = formatViewCount(item.viewCount)

        // Hiển thị số tập: "episodeNumber/totalEpisode"
        val episodeText: String
        if (item.totalEpisode > 0) {
            episodeText = "${item.episodeNumber}/${item.totalEpisode}"
        } else {
            episodeText = "${item.episodeNumber}"
        }
        binding.tvCount.text = episodeText

        // Icon yêu thích
        val favoriteIcon = if (item.isFavorite) {
            R.drawable.ic_favorite_border_select  // icon đã thích
        } else {
            R.drawable.ic_favorite_border  // icon chưa thích
        }
        binding.ivFavorite.setImageResource(favoriteIcon)
    }

    override fun onCLick(binding: ItemPlaylistBinding, item: WatchedEpisode, layoutPosition: Int) {
        // Click vào item → mở PlayVideoActivity với đúng tập phim
        binding.root.setOnClickListener {
            onItemClick?.invoke(item)
        }
        // Click vào nút favorite → toggle trạng thái yêu thích của tập phim
        binding.ivFavorite.setOnClickListener {
            onFavoriteClick?.invoke(item)
        }
    }

    private fun formatViewCount(count: Long): String {
        if (count >= 1_000_000) {
            val formatted = count / 1_000_000.0
            return String.format("%.1fM", formatted)
        }
        if (count >= 1_000) {
            val formatted = count / 1_000.0
            return String.format("%.1fK", formatted)
        }
        return count.toString()
    }
}
