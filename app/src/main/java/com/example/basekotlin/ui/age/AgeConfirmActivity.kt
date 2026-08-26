package com.example.basekotlin.ui.age

import com.example.basekotlin.base.BaseActivity
import com.example.basekotlin.base.tap
import com.example.basekotlin.databinding.ActivityAgeConfirmBinding
import com.example.basekotlin.ui.home.MainActivity
import com.example.basekotlin.util.GlobalData
import com.example.basekotlin.util.SharedPreUtils

class AgeConfirmActivity : BaseActivity<ActivityAgeConfirmBinding>(ActivityAgeConfirmBinding::inflate) {

    override fun bindView() {
        binding.btnAgree.tap {
            SharedPreUtils.getInstance().setBoolean(GlobalData.IS_AGE_CONFIRM, true)
            startNextActivity(MainActivity::class.java, null)
            finishAffinity()
        }
        binding.btnDeny.tap {
            startNextActivity(AgeRestrictionActivity::class.java, null)
            finishAffinity()
        }
    }

    override fun onBack() {
        finishAffinity()
    }
}