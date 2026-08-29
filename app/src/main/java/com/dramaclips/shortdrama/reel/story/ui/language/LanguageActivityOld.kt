package com.dramaclips.shortdrama.reel.story.ui.language

import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.ui.home.MainActivity
import com.dramaclips.shortdrama.reel.story.ui.language.adapter.LanguageAdapterOld
import com.dramaclips.shortdrama.reel.story.util.InsertListManager
import com.dramaclips.shortdrama.reel.story.util.SystemUtil
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ActivityLanguageOldBinding

class LanguageActivityOld : BaseActivity<ActivityLanguageOldBinding>(ActivityLanguageOldBinding::inflate) {

    private var codeLang: String? = null

    override fun initView() {
        codeLang = SystemUtil.getPreLanguage(this)
        binding.viewTop.tvToolBar.text = getString(R.string.language)

        binding.rcvLang.apply {
            adapter = LanguageAdapterOld { codeLang = it }.apply {
                addListData(InsertListManager.getListLanguage(this@LanguageActivityOld))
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
