package com.dramaclips.shortdrama.reel.story

import android.content.Intent
import android.util.Log
import com.b9ads.admob.AdsHelper
import com.b9ads.admob.B9AdApplication
import com.b9ads.admob.interstitialAds.InterManager
import com.b9ads.fan.interstitialAds.InterFanManager
import com.b9default.a1_common_utils.data.RemoteConfigManager
import com.b9default.a1_common_utils.model_remote_config.app.RemoteConfigAppAllModel
import com.b9default.a1_common_utils.model_remote_config.screens.RemoteConfigScreenWelcomebackModel
import com.b9default.a8_app_utils.SharePrefUtils
import com.b9default.ui.ads.NativeFullActivity
import com.b9default.ui.no_internet.NoInternetActivity
import com.b9default.ui.splash.SplashActivity
import com.b9default.ui.welcomeback.WelcomeBackActivity
import com.b9utils.util.remoteconfig.RemoteConfigOrigin
import com.dramaclips.shortdrama.reel.story.data.local.repository.SyncRepository
import com.dramaclips.shortdrama.reel.story.ui.home.no_internet.NoInternetActivityOld
import com.dramaclips.shortdrama.reel.story.util.SharedPreUtils
import com.dramaclips.shortdrama.reel.story.util.SystemUtil
import com.facebook.ads.AdSettings
import com.facebook.ads.AudienceNetworkAds
import com.google.android.gms.ads.MobileAds
import com.google.firebase.Firebase
import com.google.firebase.initialize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch


class MyApplication : B9AdApplication() {

    private val tag = "MyApplicationTag"
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        private const val TAG = "MyApplication"

    }

    override fun onCreate() {
        super.onCreate()

        SharedPreUtils.init(this)

        SharePrefUtils.init(this)

        //firebase init
        Firebase.initialize(this)

        //init Admob sdk
        MobileAds.initialize(this)

        // FAN
        AudienceNetworkAds.initialize(this)
        AdSettings.setTestMode(BuildConfig.DEBUG)
        AdSettings.setIntegrationErrorMode(AdSettings.IntegrationErrorMode.INTEGRATION_ERROR_CALLBACK_MODE)

        InterFanManager.setNativeFullActivity(NativeFullActivity::class.java.name)
        InterManager.setNativeFullActivity(NativeFullActivity::class.java.name)
        AdsHelper.setOriginalSignature(BuildConfig.KEYSTORE_SHA256)

        // Gọi đồng bộ catalog và episodes ngay từ khi khởi động app
        syncCatalogOnAppStart()
    }

    // Khởi chạy đồng bộ dữ liệu phim ngầm từ API lưu vào Room DB
    private fun syncCatalogOnAppStart() {
        applicationScope.launch {
            try {
                val codeLang = SystemUtil.getPreLanguage(this@MyApplication)
                val syncRepository = SyncRepository(this@MyApplication)
                val result = syncRepository.syncIfNeeded(preferredLang = codeLang)
                if (result.isSuccess) {
                    Log.d(TAG, "Đồng bộ dữ liệu khi khởi động app thành công")
                } else {
                    val exception = result.exceptionOrNull()
                    val message = exception?.message
                    Log.e(TAG, "Đồng bộ dữ liệu khi khởi động app thất bại: $message")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi xảy ra trong quá trình đồng bộ nền", e)
            }
        }
    }


    //Ghi đè lại phương thức gắn adjust
    override fun getAppTokenAdjust(): String {
        return getString(R.string.adjust_token)
    }

    //Ghi đè lại phương thức gắn adjust token event
    override fun getTokenEventAdjust(): String {
        return getString(R.string.adjust_token_event)
    }

    //Ghi đè lại phương thức gắn fb id
    override fun getFacebookId(): String {
        return getString(R.string.facebook_app_id)
    }

    override fun showWelcombackScreen() {

        if (currentActivity is SplashActivity) {
            return
        }

        if (currentActivity is WelcomeBackActivity) {
            return
        }

        if (currentActivity is NoInternetActivity) {
            return
        }

        if (currentActivity is NoInternetActivityOld) {
            return
        }

//        if (currentActivity is NativeCollapAndBannerActivity) {
//            return
//        }

        val remoteConfigScreenWelcomebackModelPlus = RemoteConfigOrigin.getConfigObject(
            this@MyApplication,
            RemoteConfigManager.getKeyScreenWelcomeback(),
            RemoteConfigScreenWelcomebackModel::class.java
        )
        if (remoteConfigScreenWelcomebackModelPlus == null)
            return

        val remoteConfigAppAllModelPlus = RemoteConfigOrigin.getConfigObject(
            this@MyApplication,
            RemoteConfigManager.getKeyAppConfig(),
            RemoteConfigAppAllModel::class.java
        )

        if (remoteConfigAppAllModelPlus == null)
            return

        //not show all
        if (remoteConfigAppAllModelPlus.isShowWellcomebackScreen == false)
            return

        //not show in setting screen
        val notShowScreenList: List<String> =
            (remoteConfigScreenWelcomebackModelPlus.notShowScreen ?: "").lowercase().split(",")
        var screenNamePlus = currentActivity?.javaClass?.simpleName?.lowercase()
        screenNamePlus = screenNamePlus?.replace("activity", "")
        Log.v(tag, "screenName: $screenNamePlus")
        Log.v(tag, "notShowScreenList: $notShowScreenList")
        if (screenNamePlus in notShowScreenList) {
            Log.v(tag, "not show welcome back")
            return
        }

        val intent =
            Intent(this@MyApplication, WelcomeBackActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)

    }
}