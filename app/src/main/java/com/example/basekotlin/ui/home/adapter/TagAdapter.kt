package com.example.basekotlin.ui.home.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import com.example.basekotlin.base.BaseAdapter
import com.example.basekotlin.base.tap
import com.example.basekotlin.databinding.ItemTagBinding
import com.example.basekotlin.model.CategoryEntity
import com.example.basekotlin.model.TagModel

class TagAdapter: BaseAdapter<CategoryEntity, ItemTagBinding>() {
    var onClick : ((CategoryEntity) -> Unit)? = null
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
        binding.tvTag.text = item.name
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