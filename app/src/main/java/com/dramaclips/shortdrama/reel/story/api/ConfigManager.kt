package com.dramaclips.shortdrama.reel.story.api

import android.content.Context
import java.util.Properties

class ConfigManager(private val context: Context) {
    private val properties = Properties()

    init {
        try {
            context.assets.open("api_config.properties").use { inputStream ->
                properties.load(inputStream)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getBaseUrl(): String {
        return properties.getProperty("base_url", "https://example.com/")
    }

    fun getApiKeyToken(): String {
        return properties.getProperty("X_Api_Key_Token", "")
    }

    fun getApiKeyEncryption(): Boolean {
        return properties.getProperty("api_key_encryption", "true").toBoolean()
    }

    fun getPackageName(): String {
        return properties.getProperty("X_Package_Name", context.packageName)
    }
}
