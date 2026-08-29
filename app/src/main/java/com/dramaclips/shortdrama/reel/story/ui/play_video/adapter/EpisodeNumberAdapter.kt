package com.dramaclips.shortdrama.reel.story.ui.play_video.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import com.dramaclips.shortdrama.reel.story.base.BaseAdapter
import com.dramaclips.shortdrama.reel.story.base.gone
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.ui.play_video.model.EpisodeNumberItem
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ItemNumberBinding

class EpisodeNumberAdapter : BaseAdapter<EpisodeNumberItem, ItemNumberBinding>(){

    var onEpisodeClick: ((EpisodeNumberItem) -> Unit)? = null
    // Vị trí tập đang phát để tô đậm ô tương ứng
    var currentIndex: Int = 0
        set(value) {
            field = value
            notifyDataSetChanged()
        }
    override fun setBinding(
        inflater: LayoutInflater,
        parent: ViewGroup,
        viewType: Int
    ): ItemNumberBinding {
        return ItemNumberBinding.inflate(inflater, parent, false)
    }

    override fun addListData(newList: MutableList<EpisodeNumberItem>) {
        listData.clear()
        listData.addAll(newList)
        notifyDataSetChanged()
    }

    override fun setData(
        binding: ItemNumberBinding,
        item: EpisodeNumberItem,
        layoutPosition: Int
    ) {
        val context = binding.root.context
        val displayNumber = item.number + 1

        if (item.hasVideoUrl) {
            binding.tvNumber.visible()
            binding.ivLock.gone()
            binding.tvNumber.text = displayNumber.toString()
        } else {
            binding.tvNumber.gone()
            binding.ivLock.visible()
        }

        // Tô đậm màu chữ cho tập đang phát
        if (item.number == currentIndex) {
            binding.tvNumber.setTextColor(ContextCompat.getColor(context, R.color.primary_70))
        } else {
            binding.tvNumber.setTextColor(ContextCompat.getColor(context, R.color.white))
        }

    }

    override fun onCLick(binding: ItemNumberBinding, item: EpisodeNumberItem, layoutPosition: Int) {
        super.onCLick(binding, item, layoutPosition)
        binding.root.tap {
            if (item.hasVideoUrl) {
                val listener = onEpisodeClick
                if (listener != null) {
                    listener(item)
                }
            }
        }
    }
}