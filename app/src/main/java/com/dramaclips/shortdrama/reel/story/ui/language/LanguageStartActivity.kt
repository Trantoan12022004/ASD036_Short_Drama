package com.dramaclips.shortdrama.reel.story.ui.language

import android.view.Gravity
import android.widget.Toast
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.ui.intro.IntroActivity
import com.dramaclips.shortdrama.reel.story.ui.language.adapter.LanguageAdapter
import com.dramaclips.shortdrama.reel.story.util.InsertListManager
import com.dramaclips.shortdrama.reel.story.util.SystemUtil
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ActivityLanguageStartBinding

class LanguageStartActivity :
    BaseActivity<ActivityLanguageStartBinding>(ActivityLanguageStartBinding::inflate) {

    private var codeLang: String? = null
    private var toast: Toast? = null

    override fun getData() {
        super.getData()

        codeLang = SystemUtil.getPreLanguage(this)
    }

    override fun initView() {
        binding.viewTop.apply {
            tvToolBar.text = getString(R.string.language)
//            setTextColor(tvToolBar, "#FFFFF")
            tvToolBar.gravity = Gravity.START
            ivRight.visible()
        }


        binding.rcvLangStart.apply {
            adapter = LanguageAdapter {
                codeLang = it
            }.apply {
                addListData(InsertListManager.getListLanguage(this@LanguageStartActivity))
                if (codeLang != ""){
                    setCheck(codeLang)
                }
            }
        }
    }

    override fun bindView() {

        binding.viewTop.ivRight.tap {
            SystemUtil.saveLocale(this, codeLang)

            if (codeLang != "") {
                SystemUtil.saveLocale(this, codeLang)
                startNextActivity()
            } else {
                if (toast != null) toast!!.cancel()
                toast = Toast.makeText(
                    this, getString(R.string.please_choose_a_language), Toast.LENGTH_SHORT
                )
                toast!!.show()
            }
        }
    }

    private fun startNextActivity() {
        startNextActivity(IntroActivity::class.java, null)
        finish()
    }

    override fun onBack() {
        finishAffinity()
    }
}
