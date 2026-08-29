package com.dramaclips.shortdrama.reel.story.ui.language.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import com.bumptech.glide.Glide
import com.dramaclips.shortdrama.reel.story.base.BaseAdapter
import com.dramaclips.shortdrama.reel.story.base.gone
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.model.LanguageModel
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ItemLanguageOldBinding

class LanguageAdapterOld(var onClick: (String) -> Unit) :
    BaseAdapter<LanguageModel, ItemLanguageOldBinding>() {

    override fun setBinding(
        inflater: LayoutInflater,
        parent: ViewGroup,
        viewType: Int,
    ): ItemLanguageOldBinding {
        return ItemLanguageOldBinding.inflate(inflater, parent, false)
    }

    override fun addListData(newList: MutableList<LanguageModel>) {
        listData.clear()
        listData.addAll(newList)
        notifyDataSetChanged()
    }

    override fun setData(binding: ItemLanguageOldBinding, item: LanguageModel, layoutPosition: Int) {
        binding.rdbCheck.gone()
        binding.tvLang.text = item.name

        if (item.active) {
            binding.layoutItem.setBackgroundResource(R.drawable.bg_lang_item_s)
        } else {
            binding.layoutItem.setBackgroundResource(R.drawable.bg_lang_item_sn)
        }

        context?.let {
            Glide.with(it).asBitmap().load(item.image).into(binding.icLang)
        }
    }

    override fun getItemCount(): Int = listData.size

    override fun onCLick(binding: ItemLanguageOldBinding, item: LanguageModel, layoutPosition: Int) {
        super.onCLick(binding, item, layoutPosition)
        binding.layoutItem.tap {
            setCheck(item.code)
            onClick(item.code)
        }
    }

    fun setCheck(code: String?) {
        for (item in listData) {
            item.active = item.code == code
        }
        notifyDataSetChanged()
    }

}
