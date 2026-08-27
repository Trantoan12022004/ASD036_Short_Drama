package com.example.basekotlin.dialog

import android.content.Context
import com.example.basekotlin.base.BaseDialog
import com.example.basekotlin.base.tap
import com.example.basekotlin.databinding.DialogSelectLanguageBinding

class SelectLanguage(
    context: Context,
    private val isSubtitleEnabled: Boolean = false,
    private val onSelect: (isSelected: Boolean) -> Unit
) : BaseDialog<DialogSelectLanguageBinding>(context, true) {

    // Trạng thái chọn ngôn ngữ tiếng Anh
    private var isEnglishSelected: Boolean = false

    override fun setBinding(): DialogSelectLanguageBinding {
        return DialogSelectLanguageBinding.inflate(layoutInflater)
    }

    override fun initView() {
        super.initView()
        // Đồng bộ trạng thái checkbox theo cấu hình hiện tại
        isEnglishSelected = isSubtitleEnabled
        binding.rbEnglish.isChecked = isEnglishSelected
    }

    override fun bindView() {
        super.bindView()

        // Bấm vào cả dòng English để chọn / bỏ chọn
        binding.subEn.tap {
            isEnglishSelected = !isEnglishSelected
            binding.rbEnglish.isChecked = isEnglishSelected
        }

        // Bấm trực tiếp vào RadioButton
        binding.rbEnglish.setOnClickListener {
            isEnglishSelected = binding.rbEnglish.isChecked
        }

        // Bấm nút đóng dialog (icon X)
        binding.btnClose.tap {
            dismiss()
        }

        // Bấm nút Done: xác nhận lựa chọn
        binding.btnDone.tap {
            onSelect(isEnglishSelected)
            dismiss()
        }
    }
}