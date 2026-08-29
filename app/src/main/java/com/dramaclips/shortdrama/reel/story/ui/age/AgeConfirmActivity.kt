package com.dramaclips.shortdrama.reel.story.ui.age

import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.ui.home.MainActivity
import com.dramaclips.shortdrama.reel.story.util.GlobalData
import com.dramaclips.shortdrama.reel.story.util.SharedPreUtils
import com.dramaclips.shortdrama.reel.story.databinding.ActivityAgeConfirmBinding

class AgeConfirmActivity : BaseActivity<ActivityAgeConfirmBinding>(ActivityAgeConfirmBinding::inflate) {

    override fun getData() {
        super.getData()
        // Kiểm tra xem người dùng đã từng xác nhận độ tuổi trước đó chưa
        val isAgeConfirmed = SharedPreUtils.Companion.getInstance().getBoolean(GlobalData.IS_AGE_CONFIRM, false)
        if (isAgeConfirmed) {
            // Nếu đã xác nhận rồi thì bỏ qua màn này và chuyển thẳng vào MainActivity
            startNextActivity(MainActivity::class.java, null)
            finishAffinity()
        }
    }

    override fun bindView() {
        // Người dùng chọn trên 12 tuổi (Đồng ý)
        binding.btnAgree.tap {
            // Lưu trạng thái đã xác nhận vào SharedPreferences
            SharedPreUtils.Companion.getInstance().setBoolean(GlobalData.IS_AGE_CONFIRM, true)
            startNextActivity(MainActivity::class.java, null)
            finishAffinity()
        }

        // Người dùng chọn chưa đủ 12 tuổi (Từ chối)
        binding.btnDeny.tap {
            startNextActivity(AgeRestrictionActivity::class.java, null)
            finishAffinity()
        }
    }

    override fun onBack() {
        finishAffinity()
    }
}