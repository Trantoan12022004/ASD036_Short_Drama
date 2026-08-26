package com.example.basekotlin.ui.age

import com.example.basekotlin.base.BaseActivity
import com.example.basekotlin.base.tap
import com.example.basekotlin.databinding.ActivityAgeRestrictionBinding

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