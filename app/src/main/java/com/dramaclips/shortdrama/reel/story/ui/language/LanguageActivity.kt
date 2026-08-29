package com.dramaclips.shortdrama.reel.story.ui.language

import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.ui.home.MainActivity
import com.dramaclips.shortdrama.reel.story.ui.language.adapter.LanguageAdapter
import com.dramaclips.shortdrama.reel.story.util.InsertListManager
import com.dramaclips.shortdrama.reel.story.util.SystemUtil
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ActivityLanguageBinding

class LanguageActivity : BaseActivity<ActivityLanguageBinding>(ActivityLanguageBinding::inflate) {

    private var codeLang: String? = null

    override fun initView() {
        codeLang = SystemUtil.getPreLanguage(this)
        binding.viewTop.tvToolBar.text = getString(R.string.language)

        binding.rcvLang.apply {
            adapter = LanguageAdapter { codeLang = it }.apply {
                addListData(InsertListManager.getListLanguage(this@LanguageActivity))
                setCheck(codeLang)
            }

        }
    }

    override fun bindView() {
        binding.viewTop.ivLeft.visible()
        binding.viewTop.ivLeft.tap { onBack() }
        binding.viewTop.ivRight.setImageResource(R.drawable.ic_check1)
        binding.viewTop.ivRight.tap {
            SystemUtil.saveLocale(this, codeLang)

            onNextActivity()
        }
    }

    private fun onNextActivity() {
        startNextActivity(MainActivity::class.java, null)
        finishAffinity()
    }

}
