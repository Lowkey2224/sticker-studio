package com.lowkey.stickerstudio.data.telegram

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

interface TelegramTokenStore {
    fun readToken(): String?
    fun saveToken(token: String)
    fun clearToken()
    fun readOwnerUserId(): Long?
    fun saveOwnerUserId(userId: Long)
    fun clearOwnerUserId()
}

class EncryptedTelegramTokenStore(context: Context) : TelegramTokenStore {
    private val appContext = context.applicationContext
    private val masterKey by lazy {
        MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }
    private val preferences by lazy {
        EncryptedSharedPreferences.create(
            appContext,
            PreferencesName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override fun readToken(): String? = preferences.getString(TokenKey, null)

    override fun saveToken(token: String) {
        require(token.isNotBlank()) { "Token must not be blank" }
        preferences.edit().putString(TokenKey, token).apply()
    }

    override fun clearToken() {
        preferences.edit().remove(TokenKey).apply()
    }

    override fun readOwnerUserId(): Long? =
        preferences.getLong(OwnerUserIdKey, 0L).takeIf { it > 0L }

    override fun saveOwnerUserId(userId: Long) {
        require(userId > 0L) { "User ID must be positive" }
        preferences.edit().putLong(OwnerUserIdKey, userId).apply()
    }

    override fun clearOwnerUserId() {
        preferences.edit().remove(OwnerUserIdKey).apply()
    }

    private companion object {
        const val PreferencesName = "telegram_credentials"
        const val TokenKey = "bot_token"
        const val OwnerUserIdKey = "owner_user_id"
    }
}
