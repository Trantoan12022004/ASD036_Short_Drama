package com.dramaclips.shortdrama.reel.story.ui.home
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.viewpager2.widget.ViewPager2
import com.b9ads.admob.bannerAds.collapsible.BannerGravity
import com.b9default.a1_common_utils.ad.AdCommon
import com.b9default.a1_common_utils.model_remote_config.ads.RemoteConfigAdNativeCollap
import com.b9utils.util.remoteconfig.RemoteConfigOrigin
import com.dramaclips.shortdrama.reel.story.ads.IsNetWork
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.ui.home.no_internet.NoInternetActivityOld
import com.dramaclips.shortdrama.reel.story.ui.home.search.SearchActivity
import com.dramaclips.shortdrama.reel.story.R
import com.dramaclips.shortdrama.reel.story.databinding.ActivityMainBinding
import com.dramaclips.shortdrama.reel.story.util.RemoteKey

class MainActivity : BaseActivity<ActivityMainBinding>(ActivityMainBinding::inflate) {

    private val tabLayouts = mutableListOf<LinearLayout>()
    private val tabIcons = mutableListOf<ImageView>()
    private val tabTexts = mutableListOf<TextView>()
    private var currentTab = 0


    override fun initView() {
        val nativeCollapModel = RemoteConfigOrigin.getConfigObject(
            this,
            RemoteKey.AD_NATIVE_COLLAP,
            RemoteConfigAdNativeCollap::class.java
        )
        AdCommon.loadAndShowNativeCollapse(
            lifecycle,
            RemoteKey.AD_NATIVE_COLLAP,
            binding.frAds,
            nativeCollapModel
        )
        AdCommon.loadAndShowAdBanner(
            lifecycle,
            RemoteKey.AD_NATIVE_COLLAP,
            binding.frBanner,
            BannerGravity.BOTTOM,
            nativeCollapModel?.banner
        )

        // Setup Tabs
        tabLayouts.addAll(listOf(binding.viewBottom.tabCinemix, binding.viewBottom.tabPlaylist, binding.viewBottom.tabSettings))
        tabIcons.addAll(listOf(binding.viewBottom.ivCinemix, binding.viewBottom.ivPlaylist, binding.viewBottom.ivSettings))
        tabTexts.addAll(listOf(binding.viewBottom.tvCinemix, binding.viewBottom.tvPlaylist, binding.viewBottom.tvSettings))
        val adapter = MainPagerAdapter(this)
        binding.viewPager.adapter = adapter
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                selectTab(position)
            }
        })
        binding.viewPager.isUserInputEnabled = false

        tabLayouts.forEachIndexed { index, layout ->
            layout.setOnClickListener {
                binding.viewPager.setCurrentItem(index, false)
            }
        }

        selectTab(0)
    }

    override fun onResume() {
        super.onResume()
        // Kiểm tra kết nối Internet khi màn hình MainActivity hiển thị
        checkInternetConnection()
    }

    /**
     * Kiểm tra trạng thái mạng, nếu không có mạng thì mở NoInternetActivity
     */
    private fun checkInternetConnection() {
        val isConnected = IsNetWork.haveNetworkConnection(this)
        if (!isConnected) {
            // Chuyển sang màn hình NoInternetActivity
            startNextActivity(NoInternetActivityOld::class.java, null)
        }
    }

    override fun bindView() {
        binding.viewTop.btnSearch.tap {
            startNextActivity(SearchActivity::class.java, null)
        }
    }



    private fun selectTab(position: Int) {
        if (position == currentTab && tabTexts[position].visibility == View.VISIBLE) return
        currentTab = position
        // Xử lý ẩn/hiện view_top: Chỉ hiển thị ở Tab 0, ẩn khi ở Tab 1 và Tab 2
        if (position == 0) {
            binding.viewTop.root.visibility = View.VISIBLE
        } else {
            binding.viewTop.root.visibility = View.GONE
        }

        val selectedColor = ContextCompat.getColor(this, R.color.white)
        val unselectedColor = 0xFF998E9E.toInt()
        val bgselectedColor = R.drawable.bg_btn_nav

        tabLayouts.forEachIndexed { index, layout ->
            val isSelected = index == position

            // === THÊM XỬ LÝ BACKGROUND TẠI ĐÂY ===
            if (isSelected) {
                layout.setBackgroundResource(bgselectedColor)
            } else {
                layout.setBackgroundResource(0) // Xóa background khi bỏ chọn (hoặc dùng layout.background = null)
            }

            // Set màu Icon
            tabIcons[index].setColorFilter(if (isSelected) selectedColor else unselectedColor)

            // Xử lý hiển thị & Animation cho TextView
            val textView = tabTexts[index]
            if (isSelected) {
                textView.visibility = View.VISIBLE
                AnimatorSet().apply {
                    playTogether(
                        ObjectAnimator.ofFloat(textView, "alpha", 0f, 1f),
                        ObjectAnimator.ofFloat(textView, "translationX", -20f, 0f)
                    )
                    duration = 250
                    start()
                }
            } else {
                ObjectAnimator.ofFloat(textView, "alpha", 1f, 0f).apply {
                    duration = 150
                    addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) {
                            textView.visibility = View.GONE
                        }
                    })
                    start()
                }
            }
        }
    }
}
