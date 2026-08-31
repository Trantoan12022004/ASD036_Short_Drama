package com.dramaclips.shortdrama.reel.story.ui.permission

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.View
import android.widget.CompoundButton
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.b9default.a1_common_utils.ad.AdCommon
import com.dramaclips.shortdrama.reel.story.base.BaseActivity
import com.dramaclips.shortdrama.reel.story.base.tap
import com.dramaclips.shortdrama.reel.story.ui.age.AgeConfirmActivity
import com.dramaclips.shortdrama.reel.story.ui.home.MainActivity
import com.dramaclips.shortdrama.reel.story.util.GlobalData
import com.dramaclips.shortdrama.reel.story.util.PermissionManager
import com.dramaclips.shortdrama.reel.story.util.SharedPreUtils
import com.dramaclips.shortdrama.reel.story.databinding.ActivityPermissionBinding
import com.dramaclips.shortdrama.reel.story.util.RemoteKey

class PermissionActivity :
    BaseActivity<ActivityPermissionBinding>(ActivityPermissionBinding::inflate) {

    companion object {
        private const val MAX_PERMISSION_REQUEST_CLICKS = 2
    }

    private val sharedPreUtils = SharedPreUtils.Companion.getInstance()

    private var notificationClickCount = 0
    private var memoryClickCount = 0
    private var writeClickCount = 0

    // Cờ đánh dấu đang cập nhật trạng thái Switch từ code để tránh kích hoạt listener lặp vô tận
    private var isUpdatingSwitchState = false

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            updateSwitchStates()
        }

    override fun initView() {
        AdCommon.loadAndShowAdNativeAdvance(
            lifecycle, RemoteKey.AD_NATIVE_PERMISSION, binding.frAds
        )

        // Lấy số lần đã bấm yêu cầu quyền từ SharedPreferences
        notificationClickCount = sharedPreUtils.getNotificationPermissionClickCount(this)
        memoryClickCount = sharedPreUtils.getMemoryPermissionClickCount(this)
        // Cập nhật trạng thái hiển thị của các switch
        updateSwitchStates()
    }

    override fun bindView() {
        // Xử lý sự kiện khi bấm nút Tiếp tục
        binding.tvContinue.tap {
            goToMain()
        }

        // Lắng nghe sự kiện click và vuốt switch thông báo
        bindPermissionRow(
            switch = binding.swNotification,
            rowLayout = binding.llNotification,
            checkGranted = {
                val isGranted = PermissionManager.checkNotificationPermission(this)
                isGranted
            },
            onRequest = {
                handleNotificationPermission()
            }
        )

        // Lắng nghe sự kiện click và vuốt switch bộ nhớ
        bindPermissionRow(
            switch = binding.swMemory,
            rowLayout = binding.llMemory,
            checkGranted = {
                val isGranted = PermissionManager.checkReadPermission(this)
                isGranted
            },
            onRequest = {
                handleMemoryPermission()
            }
        )

        // Lắng nghe sự kiện click và vuốt switch ghi cài đặt
        bindPermissionRow(
            switch = binding.swWrite,
            rowLayout = binding.llWrite,
            checkGranted = {
                val isGranted = PermissionManager.checkWritePermission(this)
                isGranted
            },
            onRequest = {
                handleWritePermission()
            }
        )
    }

    private fun bindPermissionRow(
        switch: CompoundButton,
        rowLayout: View,
        checkGranted: () -> Boolean,
        onRequest: () -> Unit
    ) {
        // Lắng nghe sự kiện thay đổi trạng thái (bắt được cả khi click và khi vuốt/gạt switch)
        switch.setOnCheckedChangeListener { buttonView, _ ->
            // Nếu đang cập nhật từ code thì bỏ qua không xử lý
            if (isUpdatingSwitchState) {
                return@setOnCheckedChangeListener
            }

            val isGranted = checkGranted()
            if (!isGranted) {
                // Nếu chưa được cấp quyền thì giữ switch ở trạng thái tắt cho đến khi cấp quyền thành công
                isUpdatingSwitchState = true
                buttonView.isChecked = false
                isUpdatingSwitchState = false

                // Gọi hàm yêu cầu quyền
                onRequest()
            } else {
                // Nếu đã được cấp quyền thì giữ switch luôn bật
                isUpdatingSwitchState = true
                buttonView.isChecked = true
                isUpdatingSwitchState = false
            }
        }

        // Xử lý khi người dùng bấm vào toàn bộ dòng item
        rowLayout.setOnClickListener {
            val isGranted = checkGranted()
            if (!isGranted) {
                onRequest()
            }
        }
    }

    private fun getReadPermission(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return Manifest.permission.READ_MEDIA_AUDIO
        } else {
            return Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    private fun handleNotificationPermission() {
        val isGranted = PermissionManager.checkNotificationPermission(this)
        if (!isGranted) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (notificationClickCount < MAX_PERMISSION_REQUEST_CLICKS) {
                    notificationClickCount++
                    sharedPreUtils.setNotificationPermissionClickCount(this, notificationClickCount)
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openNotificationSettings()
                }
            } else {
                openNotificationSettings()
            }
        }
    }

    private fun handleMemoryPermission() {
        val isGranted = PermissionManager.checkReadPermission(this)
        if (!isGranted) {
            if (memoryClickCount < MAX_PERMISSION_REQUEST_CLICKS) {
                memoryClickCount++
                sharedPreUtils.setMemoryPermissionClickCount(this, memoryClickCount)
                val permission = getReadPermission()
                requestPermissionLauncher.launch(permission)
            } else {
                openAppSettings()
            }
        }
    }

    private fun handleWritePermission() {
        val isGranted = PermissionManager.checkWritePermission(this)
        if (!isGranted) {
//            RingtoneHelper.openWriteSettings(this)
        }
    }

    override fun onResume() {
        super.onResume()
        // Cập nhật lại trạng thái switch khi quay lại màn hình
        updateSwitchStates()
    }

    private fun updateSwitchStates() {
        isUpdatingSwitchState = true

        val isNotificationGranted = PermissionManager.checkNotificationPermission(this)
        updateSwitchState(
            switch = binding.swNotification,
            isGranted = isNotificationGranted
        )

        val isMemoryGranted = PermissionManager.checkReadPermission(this)
        updateSwitchState(
            switch = binding.swMemory,
            isGranted = isMemoryGranted
        )

        val isWriteGranted = PermissionManager.checkWritePermission(this)
        updateSwitchState(
            switch = binding.swWrite,
            isGranted = isWriteGranted
        )

        isUpdatingSwitchState = false
    }

    private fun updateSwitchState(switch: CompoundButton, isGranted: Boolean) {
        switch.isChecked = isGranted
        if (isGranted) {
            switch.isEnabled = false
        } else {
            switch.isEnabled = true
        }
    }

    private fun openNotificationSettings() {
        val intent = Intent()
        intent.action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
        intent.putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        startActivity(intent)
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        val uri = Uri.fromParts("package", packageName, null)
        intent.data = uri
        startActivity(intent)
    }

    @OptIn(UnstableApi::class)
    private fun goToMain() {
        // Kiểm tra trạng thái xác nhận độ tuổi
        val isAgeConfirmed = sharedPreUtils.getBoolean(GlobalData.IS_AGE_CONFIRM, false)
        if (isAgeConfirmed) {
            // Đã xác nhận -> Đi thẳng vào MainActivity
            startNextActivity(MainActivity::class.java, null)
        } else {
            // Chưa xác nhận -> Mở màn hình AgeConfirmActivity
            startNextActivity(AgeConfirmActivity::class.java, null)
        }
        finishAffinity()
    }

    override fun onBack() {
        finishAffinity()
    }
}
