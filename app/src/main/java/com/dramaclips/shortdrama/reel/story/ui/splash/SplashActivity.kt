package com.dramaclips.shortdrama.reel.story.ui.splash

import android.os.Handler
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.ui.language.LanguageStartActivity
import com.dramaclips.shortdrama.reel.story.util.SharedPreUtils
import com.dramaclips.shortdrama.reel.story.databinding.ActivitySplashBinding

class SplashActivity : BaseActivity<ActivitySplashBinding>(ActivitySplashBinding::inflate) {


    override fun initView() {
        SharedPreUtils.Companion.getInstance().setCountOpenApp(this)

        Handler(mainLooper).postDelayed({
            startNextActivity()
        }, 1500)
    }

    private fun startNextActivity() {
        startNextActivity(LanguageStartActivity::class.java, null)
        finishAffinity()
    }

    override fun onBack() {}
}