package com.dramaclips.shortdrama.reel.story.ui.splash

import android.os.Handler
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.ui.language.LanguageStartActivityOld
import com.dramaclips.shortdrama.reel.story.util.SharedPreUtils
import com.dramaclips.shortdrama.reel.story.databinding.ActivitySplashOldBinding

class SplashActivityOld : BaseActivity<ActivitySplashOldBinding>(ActivitySplashOldBinding::inflate) {


    override fun initView() {
        SharedPreUtils.Companion.getInstance().setCountOpenApp(this)

        Handler(mainLooper).postDelayed({
            startNextActivity()
        }, 1500)
    }

    private fun startNextActivity() {
        startNextActivity(LanguageStartActivityOld::class.java, null)
        finishAffinity()
    }

    override fun onBack() {}
}