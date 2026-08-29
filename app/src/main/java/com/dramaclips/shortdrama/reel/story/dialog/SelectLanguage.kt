package com.dramaclips.shortdrama.reel.story.dialog

import android.content.Context
import com.dramaclips.shortdrama.reel.story.base.BaseDialog
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.DialogSelectLanguageBinding

class SelectLanguage(
    context: Context,
    private val isSubtitleEnabled: Boolean = false,
    private val onSelect: (isSelected: Boolean) -> Unit
) : BaseDialog<DialogSelectLanguageBinding>(context, true) {

    // Biến lưu trạng thái ngôn ngữ được chọn
    private var isEnglishSelected: Boolean = false

    override fun setBinding(): DialogSelectLanguageBinding {
        return DialogSelectLanguageBinding.inflate(layoutInflater)
    }

    init {
        // Đồng bộ trạng thái và hiển thị UI sau khi tham số constructor đã sẵn sàng
        isEnglishSelected = isSubtitleEnabled
        updateEnglishRadio()
    }

    override fun initView() {
        super.initView()
        // Không cập nhật UI phụ thuộc vào tham số lớp con ở đây vì BaseDialog gọi trước khi lớp con khởi tạo
    }

    override fun bindView() {
        super.bindView()

        // Xử lý sự kiện click vào dòng Subtitle English
        binding.subEn.tap {
            toggleLanguageSelection()
        }

        // Xử lý nút đóng dialog không lưu
        binding.btnClose.tap {
            dismiss()
        }

        // Xử lý nút Done để lưu lựa chọn và đóng dialog
        binding.btnDone.tap {
            onSelect(isEnglishSelected)
            dismiss()
        }
    }

    // Đảo trạng thái chọn ngôn ngữ
    private fun toggleLanguageSelection() {
        isEnglishSelected = !isEnglishSelected
        updateEnglishRadio()
    }

    // Cập nhật icon Radio theo trạng thái chọn
    private fun updateEnglishRadio() {
        if (isEnglishSelected) {
            binding.rbEnglish.setImageResource(R.drawable.ic_radio_checked)
        } else {
            binding.rbEnglish.setImageResource(R.drawable.ic_radio_unchecked)
        }
    }
}