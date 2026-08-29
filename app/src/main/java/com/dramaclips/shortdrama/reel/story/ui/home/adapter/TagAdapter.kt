package com.dramaclips.shortdrama.reel.story.ui.home.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import com.dramaclips.shortdrama.reel.story.base.BaseAdapter
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.model.CategoryEntity
import com.dramaclips.shortdrama.reel.story.model.resolveName
import com.dramaclips.shortdrama.reel.story.databinding.ItemTagBinding

class TagAdapter: BaseAdapter<CategoryEntity, ItemTagBinding>() {
    var onClick : ((CategoryEntity) -> Unit)? = null
    // Ngôn ngữ hiện tại để resolve tên thể loại, set từ Fragment trước khi addListData
    var lang: String = "en"
    override fun setBinding(
        inflater: LayoutInflater,
        parent: ViewGroup,
        viewType: Int
    ): ItemTagBinding {
        return ItemTagBinding.inflate(inflater, parent, false)
    }

    override fun addListData(newList: MutableList<CategoryEntity>) {
        listData.clear()
        listData.addAll(newList)
        notifyDataSetChanged()
    }

    override fun setData(
        binding: ItemTagBinding,
        item: CategoryEntity,
        layoutPosition: Int
    ) {
        // Resolve tên thể loại theo ngôn ngữ hiện tại
        binding.tvTag.text = item.resolveName(lang)
    }

    override fun onCLick(binding: ItemTagBinding, item: CategoryEntity, layoutPosition: Int) {
        super.onCLick(binding, item, layoutPosition)
        binding.root.tap {
            val listener = onClick
            if (listener != null) {
                listener(item)
            }
        }
    }
}