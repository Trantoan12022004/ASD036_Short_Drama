package com.dramaclips.shortdrama.reel.story.ui.intro

import android.annotation.SuppressLint
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.CompositePageTransformer
import androidx.viewpager2.widget.MarginPageTransformer
import androidx.viewpager2.widget.ViewPager2
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.tapNoHandle
import com.dramaclips.shortdrama.reel.story.model.IntroModel
import com.dramaclips.shortdrama.reel.story.ui.intro.adapter.IntroAdapterOld
import com.dramaclips.shortdrama.reel.story.ui.permission.PermissionActivity
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ActivityIntroOldBinding
import kotlin.math.abs

class IntroActivityOld : BaseActivity<ActivityIntroOldBinding>(ActivityIntroOldBinding::inflate) {

    // Danh sách các ImageView hiển thị chấm tròn indicator
    private var dots: Array<ImageView>? = null
    // Danh sách dữ liệu các trang Intro
    private var listIntro: ArrayList<IntroModel> = ArrayList()

    override fun initView() {
        // Khởi tạo mảng indicator với đầy đủ 4 chấm tròn
        dots = arrayOf(
            binding.ivCircle01,
            binding.ivCircle02,
            binding.ivCircle03,
            binding.ivCircle04
        )

        // Thêm dữ liệu 4 trang Intro
        listIntro.add(
            IntroModel(
                R.string.title_intro_01, R.string.content_intro_01, R.drawable.intro_1
            )
        )
        listIntro.add(
            IntroModel(
                R.string.title_intro_02, R.string.content_intro_02, R.drawable.intro_2
            )
        )
        listIntro.add(
            IntroModel(
                R.string.title_intro_03, R.string.content_intro_03, R.drawable.intro_3
            )
        )
        listIntro.add(
            IntroModel(
                R.string.title_intro_04, R.string.content_intro_04, R.drawable.intro_4
            )
        )

        // Gán adapter cho ViewPager2
        val introAdapterOld = IntroAdapterOld()
        introAdapterOld.addListData(listIntro)
        binding.viewPager2.adapter = introAdapterOld
    }

    override fun bindView() {
        // Thiết lập cấu hình hiển thị cho ViewPager2
        binding.viewPager2.clipToPadding = false
        binding.viewPager2.clipChildren = false
        binding.viewPager2.offscreenPageLimit = 3
        binding.viewPager2.getChildAt(0).overScrollMode = RecyclerView.OVER_SCROLL_ALWAYS

        val compositePageTransformer = CompositePageTransformer()
        compositePageTransformer.addTransformer(MarginPageTransformer(100))
        compositePageTransformer.addTransformer { page, position ->
            val r = 1 - abs(position)
            page.scaleY = 0.8f + r * 0.2f
            val absPosition = abs(position)
            page.alpha = 1.0f - (1.0f - 0.3f) * absPosition
        }
        binding.viewPager2.setPageTransformer(compositePageTransformer)

        // Lắng nghe sự kiện đổi trang trên ViewPager2
        binding.viewPager2.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            @SuppressLint("SetTextI18n")
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                // Cập nhật trạng thái indicator theo vị trí hiện tại
                changeContentInit(position)

                // Kiểm tra xem có phải trang cuối cùng (trang thứ 4 - index 3) hay không
                val lastIndex = listIntro.size - 1
                if (position == lastIndex) {
                    binding.btnNext.tapNoHandle {
                        startNextActivity()
                    }
                } else {
                    binding.btnNext.tapNoHandle {
                        val nextPosition = binding.viewPager2.currentItem + 1
                        binding.viewPager2.currentItem = nextPosition
                    }
                }
            }
        })
    }

    private fun startNextActivity() {
        // Chuyển sang màn hình xin quyền
        startNextActivity(PermissionActivity::class.java, null)
        finish()
    }

    // Cập nhật trạng thái chọn/chưa chọn của các chấm tròn indicator
    private fun changeContentInit(position: Int) {
        val dotsArray = dots
        if (dotsArray != null) {
            val totalDots = dotsArray.size
            for (i in 0 until totalDots) {
                val dotImageView = dotsArray[i]
                if (i == position) {
                    dotImageView.setImageResource(R.drawable.ic_intro_s)
                } else {
                    dotImageView.setImageResource(R.drawable.ic_intro_sn)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        changeContentInit(binding.viewPager2.currentItem)
    }

    override fun onBack() {
        finishAffinity()
    }
}
