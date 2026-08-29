package com.dramaclips.shortdrama.reel.story.ui.about

import android.annotation.SuppressLint
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.inVisible
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.ui.policy.PolicyActivity
import com.dramaclips.shortdrama.reel.story.BuildConfig
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ActivityAboutBinding

class AboutActivity : BaseActivity<ActivityAboutBinding>(ActivityAboutBinding::inflate) {

    @SuppressLint("SetTextI18n")
    override fun initView() {
        binding.viewTop.tvToolBar.text = getString(R.string.about)
        binding.viewTop.ivRight.inVisible()
        binding.viewTop.ivLeft.visible()

        binding.tvVersion.text = getString(R.string.version) + " ${BuildConfig.VERSION_NAME}"
    }

    override fun bindView() {
        binding.viewTop.ivLeft.tap { onBack() }

        binding.tvPolicy.tap { startNextActivity(PolicyActivity::class.java, null) }
    }

}