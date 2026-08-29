package com.dramaclips.shortdrama.reel.story.ui.policy

import android.annotation.SuppressLint
import com.dramaclips.shortdrama.reel.story.ads.IsNetWork
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.gone
import com.dramaclips.shortdrama.reel.story.base.inVisible
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.base.visible
import com.dramaclips.shortdrama.reel.story.util.SettingManager
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ActivityPolicyBinding

class PolicyActivity : BaseActivity<ActivityPolicyBinding>(ActivityPolicyBinding::inflate) {

    @SuppressLint("SetJavaScriptEnabled")
    override fun initView() {
        binding.viewTop.tvToolBar.text = getString(R.string.privacy_policy)
        binding.viewTop.ivRight.inVisible()
        binding.viewTop.ivLeft.visible()

        if (SettingManager.linkPolicy != "" && IsNetWork.haveNetworkConnection(this)) {
            binding.webView.visible()
            binding.lnNoInternet.gone()

            binding.webView.settings.javaScriptEnabled = true
            binding.webView.loadUrl(SettingManager.linkPolicy)
        } else {
            binding.webView.gone()
            binding.lnNoInternet.visible()
        }
    }

    override fun bindView() {
        binding.viewTop.ivLeft.tap { onBack() }
    }

}