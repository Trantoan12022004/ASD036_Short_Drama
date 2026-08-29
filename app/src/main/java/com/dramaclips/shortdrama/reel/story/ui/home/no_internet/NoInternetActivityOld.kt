package com.dramaclips.shortdrama.reel.story.ui.home.no_internet

import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.dramaclips.shortdrama.reel.story.ads.IsNetWork
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.databinding.ActivityNoInternetOldBinding

class NoInternetActivityOld : BaseActivity<ActivityNoInternetOldBinding>(ActivityNoInternetOldBinding::inflate) {

    override fun bindView() {
        // Bắt sự kiện khi người dùng nhấn nút Thử lại (Try Again)
        binding.btnTryAgain.tap {
            handleTryAgain()
        }
    }

    override fun onResume() {
        super.onResume()
        // Kiểm tra kết nối mạng khi người dùng quay lại từ màn hình cài đặt
        val hasInternet = IsNetWork.haveNetworkConnection(this)
        if (hasInternet) {
            // Đã có internet -> Đóng màn hình này để quay về MainActivity
            finishThisActivity()
        }
    }

    /**
     * Xử lý sự kiện khi ấn Try Again
     */
    private fun handleTryAgain() {
        // Kiểm tra trạng thái mạng hiện tại
        val hasInternet = IsNetWork.haveNetworkConnection(this)
        if (hasInternet) {
            // Nếu đã có mạng thì quay về màn hình trước (MainActivity)
            finishThisActivity()
        } else {
            // Nếu chưa có mạng thì mở cài đặt mạng để người dùng bật
            openNetworkSettings()
        }
    }

    /**
     * Mở màn hình cài đặt mạng hệ thống (Wi-Fi / Dữ liệu di động)
     */
    private fun openNetworkSettings() {
        val networkIntent: Intent
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+ mở Internet Connectivity Panel tiện lợi
            networkIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            // Android cũ hơn mở cài đặt Wi-Fi
            networkIntent = Intent(Settings.ACTION_WIFI_SETTINGS)
        }

        try {
            startActivity(networkIntent)
        } catch (exception: Exception) {
            // Dự phòng mở cài đặt kết nối không dây chung nếu thiết bị không hỗ trợ intent trên
            val fallbackIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
            try {
                startActivity(fallbackIntent)
            } catch (e: Exception) {
                // Xử lý khi không thể mở cài đặt
            }
        }
    }

    override fun onBack() {
        // Thoát ứng dụng nếu người dùng bấm back khi không có kết nối internet
        finishAffinity()
    }
}