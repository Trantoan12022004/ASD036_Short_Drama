package com.dramaclips.shortdrama.reel.story.ui.setting

import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.gone
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.ui.about.AboutActivity
import com.dramaclips.shortdrama.reel.story.ui.language.LanguageActivityOld
import com.dramaclips.shortdrama.reel.story.util.InsertListManager
import com.dramaclips.shortdrama.reel.story.util.SharedPreUtils
import com.dramaclips.shortdrama.reel.story.util.SystemUtil
import com.dramaclips.shortdrama.reel.story.util.rateApp
import com.dramaclips.shortdrama.reel.story.util.shareApp
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ActivitySettingsBinding

class SettingActivity : BaseActivity<ActivitySettingsBinding>(ActivitySettingsBinding::inflate) {


    override fun getData() {
        val codeLang = SystemUtil.getPreLanguage(this)
        binding.tvLang.text = InsertListManager.getListLanguage(this@SettingActivity).find { it.code == codeLang }?.name ?: ""

        if (SharedPreUtils.Companion.getInstance().isRated(this)) {
            binding.btnRateUs.gone()
        }
    }

    override fun initView() {
        binding.viewTop.tvToolBar.text = getString(R.string.settings)
        // binding.viewTop.tvToolBar.isAllCaps = true
        binding.viewTop.ivRight.gone()
        binding.viewTop.ivLeft.visible()

    }

    override fun bindView() {

        binding.btnLanguage.tap { startNextActivity(LanguageActivityOld::class.java, null) }

        binding.btnShare.tap { shareApp() }

        binding.btnRateUs.tap { rateApp(binding.btnRateUs) }
        binding.viewTop.ivLeft.tap{
            onBack()
        }

        binding.btnAbout.tap { startNextActivity(AboutActivity::class.java, null) }
    }


}