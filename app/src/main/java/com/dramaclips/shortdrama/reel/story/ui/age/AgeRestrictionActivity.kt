package com.dramaclips.shortdrama.reel.story.ui.age

import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.databinding.ActivityAgeRestrictionBinding

class AgeRestrictionActivity : BaseActivity<ActivityAgeRestrictionBinding>(ActivityAgeRestrictionBinding::inflate) {
    override fun bindView() {
        binding.btnTryAgain.tap {
            startNextActivity(AgeConfirmActivity::class.java, null)
            finishAffinity()
        }
    }

    override fun onBack() {
        finishAffinity()
    }

}