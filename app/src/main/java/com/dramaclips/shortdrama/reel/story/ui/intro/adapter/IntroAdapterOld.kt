package com.dramaclips.shortdrama.reel.story.ui.intro.adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import com.bumptech.glide.Glide
import com.dramaclips.shortdrama.reel.story.base.BaseAdapter
import com.dramaclips.shortdrama.reel.story.model.IntroModel
import com.dramaclips.shortdrama.reel.story.databinding.ItemIntroOldBinding

class IntroAdapterOld : BaseAdapter<IntroModel, ItemIntroOldBinding>() {

    override fun setBinding(
        inflater: LayoutInflater,
        parent: ViewGroup,
        viewType: Int,
    ): ItemIntroOldBinding {
        return ItemIntroOldBinding.inflate(inflater, parent, false)
    }

    override fun addListData(newList: MutableList<IntroModel>) {
        listData.clear()
        listData.addAll(newList)
        notifyDataSetChanged()
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    override fun setData(binding: ItemIntroOldBinding, item: IntroModel, layoutPosition: Int) {
        binding.tvTitle.text = context!!.getString(item.title)
        binding.tvContent.text = context!!.getString(item.content)
        context?.let { Glide.with(it).load(it.getDrawable(item.image)).into(binding.ivIntro) }
    }

    override fun getItemCount(): Int = listData.size

}