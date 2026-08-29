package com.dramaclips.shortdrama.reel.story.dialog.exit

import android.content.Context
import com.dramaclips.shortdrama.reel.story.base.BaseDialog
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.databinding.DialogExitAppBinding

class ExitAppDialog(context: Context, cancelAble: Boolean?, var onClick: () -> Unit) :
    BaseDialog<DialogExitAppBinding>(context, cancelAble == true) {

    override fun setBinding(): DialogExitAppBinding {
        return DialogExitAppBinding.inflate(layoutInflater)
    }

    override fun initView() {}

    override fun bindView() {
        binding.btnCancelQuitApp.tap { dismiss() }

        binding.btnQuitApp.tap {
            dismiss()
            onClick.invoke()
        }
    }

}