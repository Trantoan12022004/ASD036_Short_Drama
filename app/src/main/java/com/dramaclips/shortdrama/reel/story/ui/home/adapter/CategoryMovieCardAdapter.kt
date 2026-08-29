package com.dramaclips.shortdrama.reel.story.ui.home.adapter

import android.animation.AnimatorInflater
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.viewbinding.ViewBinding
import com.bumptech.glide.Glide
import com.dramaclips.shortdrama.reel.story.base.BaseAdapter
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.model.MovieEntity
import com.dramaclips.shortdrama.reel.story.model.resolvePoster
import com.dramaclips.shortdrama.reel.story.model.resolveTitle
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ItemSearchBinding
import com.dramaclips.shortdrama.reel.story.databinding.ItemSearchSkeletonBinding
import java.util.Locale

class CategoryMovieCardAdapter : BaseAdapter<MovieEntity, ViewBinding>() {

    var onClick: ((MovieEntity) -> Unit)? = null
    // Ngôn ngữ hiện tại để resolve tên/poster, set từ Activity/Fragment trước khi addListData
    var lang: String = "en"

    // Cờ loading: true = hiện skeleton, false = hiện data thật
    private var isLoading: Boolean = true

    // Số lượng skeleton item khi đang load
    private val skeletonCount: Int = 12

    companion object {
        const val VIEW_TYPE_SKELETON = 0
        const val VIEW_TYPE_DATA = 1
    }

    override fun setBinding(
        inflater: LayoutInflater,
        parent: ViewGroup,
        viewType: Int
    ): ViewBinding {
        val inflatedBinding: ViewBinding
        if (viewType == VIEW_TYPE_SKELETON) {
            inflatedBinding = ItemSearchSkeletonBinding.inflate(inflater, parent, false)
        } else {
            inflatedBinding = ItemSearchBinding.inflate(inflater, parent, false)
        }
        return inflatedBinding
    }

    override fun addListData(newList: MutableList<MovieEntity>) {
        listData.clear()
        val maxItemCount = 5
        val takeCount: Int
        if (newList.size < maxItemCount) {
            takeCount = newList.size
        } else {
            takeCount = maxItemCount
        }
        val limitedList = newList.subList(0, takeCount)
        listData.addAll(newList)
        isLoading = false
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        val viewType: Int
        if (isLoading) {
            viewType = VIEW_TYPE_SKELETON
        } else {
            viewType = VIEW_TYPE_DATA
        }
        return viewType
    }

    override fun getItemCount(): Int {
        val itemCount: Int
        if (isLoading) {
            itemCount = skeletonCount
        } else {
            itemCount = listData.size
        }
        return itemCount
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val viewType = getItemViewType(position)
        if (viewType == VIEW_TYPE_SKELETON) {
            startSkeletonAnimation(holder.binding)
        } else {
            if (position < 0 || position >= listData.size) {
                return
            }
            val item = listData[position]
            holder.bindData(item)
        }
    }

    override fun setData(binding: ViewBinding, item: MovieEntity, layoutPosition: Int) {
        if (binding !is ItemSearchBinding) {
            return
        }

        val currentContext = binding.root.context

        // Resolve poster URL theo ngôn ngữ hiện tại
        val resolvedPoster = item.resolvePoster(lang)
        if (resolvedPoster.isNotEmpty()) {
            Glide.with(currentContext)
                .load(resolvedPoster)
                .placeholder(R.drawable.card_demo)
                .error(R.drawable.card_demo)
                .into(binding.ivCardMovie)
        } else {
            binding.ivCardMovie.setImageResource(R.drawable.card_demo)
        }

        val viewCountInK = item.viewCount / 1000000.0
        val viewCountText = String.format(Locale.US, "%.1f", viewCountInK)
        binding.tvCountView.text = currentContext.getString(R.string.view, viewCountText)
        // Resolve tên phim theo ngôn ngữ hiện tại
        binding.tvMovieTitle.text = item.resolveTitle(lang)
    }

    override fun onCLick(binding: ViewBinding, item: MovieEntity, layoutPosition: Int) {
        super.onCLick(binding, item, layoutPosition)
        if (binding !is ItemSearchBinding) {
            return
        }

        binding.root.tap {
            val listener = onClick
            if (listener != null) {
                listener(item)
            }
        }
    }

    fun showSkeleton(show: Boolean) {
        isLoading = show
        notifyDataSetChanged()
    }

    private fun startSkeletonAnimation(binding: ViewBinding) {
        if (binding !is ItemSearchSkeletonBinding) {
            return
        }

        val views = listOf(binding.skeletonPoster, binding.skeletonViewCount)
        for (view in views) {
            val animator = AnimatorInflater.loadAnimator(
                view.context, R.animator.skeleton_pulse
            )
            animator.setTarget(view)
            animator.start()
        }
    }
}
