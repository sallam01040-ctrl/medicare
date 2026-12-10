package com.medicare.android.data.local

import android.content.Context
import com.medicare.android.BuildConfig
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "medicare_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

object KeystoreTokenCipher {
    private const val ALIAS = "medicare_token_aes_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getKey(ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    fun encrypt(plainText: String): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val enc = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(1 + iv.size + enc.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(enc, 0, combined, 1 + iv.size, enc.size)
            "enc:" + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            plainText
        }
    }

    fun decrypt(stored: String): String {
        if (!stored.startsWith("enc:")) return stored
        return try {
            val combined = Base64.decode(stored.removePrefix("enc:"), Base64.NO_WRAP)
            val ivLen = combined[0].toInt() and 0xFF
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val enc = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(enc), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }
}

class SessionPreferences(private val context: Context) {

    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val BASE_URL = stringPreferencesKey("base_url")
    }

    companion object {
        const val DEFAULT_BASE_URL: String = BuildConfig.DEFAULT_API_BASE_URL
    }

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val languageFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE] ?: "en"
    }

    val baseUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        val stored = prefs[Keys.BASE_URL]?.trim().orEmpty()
        when {
            stored.isBlank() -> DEFAULT_BASE_URL
            !BuildConfig.DEBUG && stored.startsWith("http://", ignoreCase = true) -> DEFAULT_BASE_URL
            else -> if (stored.endsWith("/")) stored else "$stored/"
        }
    }

    val hasSessionFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        !prefs[Keys.ACCESS_TOKEN].isNullOrBlank()
    }

    suspend fun getAccessToken(): String? {
        val raw = context.dataStore.data.first()[Keys.ACCESS_TOKEN] ?: return null
        return KeystoreTokenCipher.decrypt(raw).ifBlank { null }
    }

    suspend fun getRefreshToken(): String? {
        val raw = context.dataStore.data.first()[Keys.REFRESH_TOKEN] ?: return null
        return KeystoreTokenCipher.decrypt(raw).ifBlank { null }
    }

    suspend fun getLanguage(): String = languageFlow.first()

    suspend fun getBaseUrl(): String = baseUrlFlow.first()

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = KeystoreTokenCipher.encrypt(accessToken)
            prefs[Keys.REFRESH_TOKEN] = KeystoreTokenCipher.encrypt(refreshToken)
        }
    }

    suspend fun clearTokens() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(lang: String) {
        val normalized = if (lang == "ar") "ar" else "en"
        context.dataStore.edit { prefs -> prefs[Keys.LANGUAGE] = normalized }
    }

    suspend fun setBaseUrl(url: String) {
        val cleaned = url.trim().let { if (it.endsWith("/")) it else "$it/" }
        context.dataStore.edit { prefs -> prefs[Keys.BASE_URL] = cleaned }
    }
}
