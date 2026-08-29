package com.dramaclips.shortdrama.reel.story.ui.home.adapter

import android.animation.AnimatorInflater
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.viewbinding.ViewBinding
import com.bumptech.glide.Glide
import com.dramaclips.shortdrama.reel.story.base.BaseAdapter
import com.dramaclips.shortdrama.reel.story.model.MovieCard
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ItemTrendingExpandBinding
import com.dramaclips.shortdrama.reel.story.databinding.ItemTrendingExpandSkeletonBinding
import java.util.Locale

class BannerAdapter : BaseAdapter<MovieCard, ViewBinding>() {

    var onItemClick: ((MovieCard) -> Unit)? = null
    var onWatchNowClick: ((MovieCard) -> Unit)? = null
    var onFavoriteClick: ((MovieCard) -> Unit)? = null

    // Cờ loading: true = hiện skeleton, false = hiện data thật
    private var isLoading: Boolean = true

    // Số lượng skeleton item khi đang load
    private val skeletonCount: Int = 3

    companion object {
        const val VIEW_TYPE_SKELETON = 0
        const val VIEW_TYPE_DATA = 1
        const val PAYLOAD_FAVORITE = "PAYLOAD_FAVORITE"
    }

    override fun setBinding(
        inflater: LayoutInflater,
        parent: ViewGroup,
        viewType: Int
    ): ViewBinding {
        val inflatedBinding: ViewBinding
        if (viewType == VIEW_TYPE_SKELETON) {
            inflatedBinding = ItemTrendingExpandSkeletonBinding.inflate(inflater, parent, false)
        } else {
            inflatedBinding = ItemTrendingExpandBinding.inflate(inflater, parent, false)
        }
        return inflatedBinding
    }

    override fun addListData(newList: MutableList<MovieCard>) {
        if (listData.isEmpty() || isLoading) {
            // Lần đầu load dữ liệu hoặc chuyển từ skeleton sang data thật
            listData.clear()
            listData.addAll(newList)
            isLoading = false
            notifyDataSetChanged()
        } else {
            // Cập nhật ngầm dữ liệu để tránh reload toàn bộ Glide ảnh poster
            listData.clear()
            listData.addAll(newList)
            notifyItemRangeChanged(0, itemCount, PAYLOAD_FAVORITE)
        }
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
        } else if (listData.isNotEmpty()) {
            // Infinite scroll cho ViewPager2
            itemCount = Int.MAX_VALUE
        } else {
            itemCount = 0
        }
        return itemCount
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        // Nếu có payload yêu cầu cập nhật favorite và đang không ở chế độ skeleton
        if (payloads.isNotEmpty() && !isLoading && listData.isNotEmpty()) {
            val listSize = listData.size
            val actualPosition = position % listSize
            val item = listData[actualPosition]
            val binding = holder.binding
            if (binding is ItemTrendingExpandBinding) {
                // Chỉ cập nhật lại icon favorite mà không reload poster Glide
                updateFavoriteIcon(binding.btnFavorite, item.isFavorite)
                return
            }
        }
        super.onBindViewHolder(holder, position, payloads)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val viewType = getItemViewType(position)
        if (viewType == VIEW_TYPE_SKELETON) {
            startSkeletonAnimation(holder.binding)
        } else {
            val listSize = listData.size
            if (listSize == 0) {
                return
            }
            // Tính vị trí thực trong list (infinite scroll)
            val actualPosition = position % listSize
            val item = listData[actualPosition]
            holder.bindData(item)
        }
    }

    override fun setData(binding: ViewBinding, item: MovieCard, layoutPosition: Int) {
        if (binding !is ItemTrendingExpandBinding) {
            return
        }

        val currentContext = binding.root.context

        // Load ảnh poster bằng Glide
        if (item.posterUrl.isNotEmpty()) {
            Glide.with(currentContext)
                .load(item.posterUrl)
                .placeholder(R.drawable.card_demo)
                .error(R.drawable.card_demo)
                .into(binding.ivCardMovie)
        } else {
            binding.ivCardMovie.setImageResource(R.drawable.card_demo)
        }

        // Bind rating
        val ratingText = String.format(Locale.US, "%.1f", item.rating)
        binding.tvRating.text = ratingText

        // Bind icon yêu thích
        updateFavoriteIcon(binding.btnFavorite, item.isFavorite)
    }

    override fun onCLick(binding: ViewBinding, item: MovieCard, layoutPosition: Int) {
        super.onCLick(binding, item, layoutPosition)
        if (binding !is ItemTrendingExpandBinding) {
            return
        }

        binding.btnWatchNow.setOnClickListener {
            val listener = onWatchNowClick
            if (listener != null) {
                listener(item)
            }
        }

        // Click Favorite: Optimistic UI update + bounce animation ngay lập tức
        binding.btnFavorite.setOnClickListener {
            // Đảo trạng thái trong model item
            val nextFavoriteState = !item.isFavorite
            item.isFavorite = nextFavoriteState
            // Cập nhật icon ngay tức thì
            updateFavoriteIcon(binding.btnFavorite, nextFavoriteState)
            // Hiệu ứng nảy mượt mà
            animateBounce(binding.btnFavorite)
            // Gửi callback cập nhật DB
            val listener = onFavoriteClick
            if (listener != null) {
                listener(item)
            }
        }

        binding.root.setOnClickListener {
            val listener = onItemClick
            if (listener != null) {
                listener(item)
            }
        }
    }

    private fun updateFavoriteIcon(view: ImageView, isFavorite: Boolean) {
        val favoriteIcon: Int
        if (isFavorite) {
            favoriteIcon = R.drawable.ic_favorite_select
        } else {
            favoriteIcon = R.drawable.ic_favorite
        }
        view.setImageResource(favoriteIcon)
    }

    private fun animateBounce(view: View) {
        view.animate()
            .scaleX(1.2f)
            .scaleY(1.2f)
            .setDuration(100L)
            .withEndAction {
                view.animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .setDuration(100L)
                    .start()
            }
            .start()
    }

    fun showSkeleton(show: Boolean) {
        isLoading = show
        notifyDataSetChanged()
    }

    fun getActualListSize(): Int {
        return listData.size
    }

    private fun startSkeletonAnimation(binding: ViewBinding) {
        if (binding !is ItemTrendingExpandSkeletonBinding) {
            return
        }

        val views = listOf(
            binding.skeletonPoster,
            binding.skeletonTag,
            binding.skeletonRating,
            binding.skeletonWatchNow,
            binding.skeletonFavorite
        )
        for (view in views) {
            val animator = AnimatorInflater.loadAnimator(
                view.context, R.animator.skeleton_pulse
            )
            animator.setTarget(view)
            animator.start()
        }
    }
}
