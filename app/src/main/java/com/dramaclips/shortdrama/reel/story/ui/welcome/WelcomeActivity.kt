package com.dramaclips.shortdrama.reel.story.ui.welcome

import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.databinding.ActivityWelcomeBinding

class WelcomeActivity : BaseActivity<ActivityWelcomeBinding>(ActivityWelcomeBinding::inflate) {

    override fun initView() {
        // Có thể thêm hiệu ứng animation cho icon kim cương ở đây nếu muốn
    }

    override fun bindView() {
        binding.tvContinue.tap {
            finishThisActivity()
        }
    }

    override fun onBack() {
        finishAffinity()
    }
}