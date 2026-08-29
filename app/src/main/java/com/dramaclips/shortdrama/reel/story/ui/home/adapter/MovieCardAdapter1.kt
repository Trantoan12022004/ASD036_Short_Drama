package com.dramaclips.shortdrama.reel.story.ui.home.adapter

import android.animation.AnimatorInflater
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.viewbinding.ViewBinding
import com.bumptech.glide.Glide
import com.dramaclips.shortdrama.reel.story.base.BaseAdapter
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.model.MovieCard
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ItemTrendingMiniBinding
import com.dramaclips.shortdrama.reel.story.databinding.ItemTrendingMiniSkeletonBinding
import java.util.Locale

class MovieCardAdapter1 : BaseAdapter<MovieCard, ViewBinding>() {

    var onClick: ((MovieCard) -> Unit)? = null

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
            inflatedBinding = ItemTrendingMiniSkeletonBinding.inflate(inflater, parent, false)
        } else {
            inflatedBinding = ItemTrendingMiniBinding.inflate(inflater, parent, false)
        }
        return inflatedBinding
    }

    override fun addListData(newList: MutableList<MovieCard>) {
        val maxItemCount = 5
        val takeCount: Int
        if (newList.size < maxItemCount) {
            takeCount = newList.size
        } else {
            takeCount = maxItemCount
        }
        val limitedList = newList.subList(0, takeCount)

        // Nếu danh sách hiện tại không ở chế độ loading và cùng danh sách phim thì không cần re-bind
        if (!isLoading && listData.size == limitedList.size) {
            var hasDifference = false
            for (index in 0 until listData.size) {
                val currentMovie = listData[index]
                val newMovie = limitedList[index]
                if (currentMovie.id != newMovie.id || currentMovie.viewCount != newMovie.viewCount) {
                    hasDifference = true
                    break
                }
            }
            if (!hasDifference) {
                return
            }
        }

        listData.clear()
        listData.addAll(limitedList)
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

    override fun setData(binding: ViewBinding, item: MovieCard, layoutPosition: Int) {
        if (binding !is ItemTrendingMiniBinding) {
            return
        }

        val currentContext = binding.root.context

        if (item.posterUrl.isNotEmpty()) {
            Glide.with(currentContext)
                .load(item.posterUrl)
                .placeholder(R.drawable.card_demo)
                .error(R.drawable.card_demo)
                .into(binding.ivCardMovie)
        } else {
            binding.ivCardMovie.setImageResource(R.drawable.card_demo)
        }

        val viewCountInK = item.viewCount / 1000000.0
        val viewCountText = String.format(Locale.US, "%.1f", viewCountInK)
        binding.tvCountView.text = currentContext.getString(R.string.view, viewCountText)
        binding.tvMovieTitle.text = item.title
    }

    override fun onCLick(binding: ViewBinding, item: MovieCard, layoutPosition: Int) {
        super.onCLick(binding, item, layoutPosition)
        if (binding !is ItemTrendingMiniBinding) {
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
        if (binding !is ItemTrendingMiniSkeletonBinding) {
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
