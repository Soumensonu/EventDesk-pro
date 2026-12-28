package com.example.core.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the user's Gemini API key locally encrypted with Android Keystore (AES-256-GCM)
 * inside private SharedPreferences. No API key or model ID is ever hardcoded.
 */
class AiConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSnapshot(): AiSettingsSnapshot {
        val rawKey = getApiKey()
        return AiSettingsSnapshot(
            isEnabled = prefs.getBoolean(KEY_AI_ENABLED, false),
            hasApiKey = rawKey.isNotBlank(),
            maskedApiKey = maskKey(rawKey),
            selectedModelId = getSelectedModelId(),
            availableModels = getCachedModels(),
            responseLanguage = getResponseLanguage()
        )
    }

    fun isAiEnabled(): Boolean = prefs.getBoolean(KEY_AI_ENABLED, false)

    fun setAiEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AI_ENABLED, enabled).apply()
    }

    fun saveApiKey(plainKey: String): Boolean {
        val trimmed = plainKey.trim()
        if (trimmed.isBlank()) return false
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            prefs.edit()
                .putString(KEY_API_KEY_IV, ivB64)
                .putString(KEY_API_KEY_CIPHER, dataB64)
                .apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getApiKey(): String {
        val ivB64 = prefs.getString(KEY_API_KEY_IV, null) ?: return ""
        val dataB64 = prefs.getString(KEY_API_KEY_CIPHER, null) ?: return ""
        return try {
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val encrypted = Base64.decode(dataB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec)
            String(cipher.doFinal(encrypted), Charsets.UTF_8).trim()
        } catch (_: Exception) {
            ""
        }
    }

    fun clearApiKey() {
        prefs.edit()
            .remove(KEY_API_KEY_IV)
            .remove(KEY_API_KEY_CIPHER)
            .putBoolean(KEY_AI_ENABLED, false)
            .apply()
    }

    fun getSelectedModelId(): String = prefs.getString(KEY_SELECTED_MODEL, "").orEmpty().trim()

    fun saveSelectedModelId(modelId: String) {
        val cleaned = modelId.trim().removePrefix("models/")
        prefs.edit().putString(KEY_SELECTED_MODEL, cleaned).apply()
    }

    fun getCachedModels(): List<String> {
        val raw = prefs.getString(KEY_CACHED_MODELS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val m = arr.optString(i).trim().removePrefix("models/")
                    if (m.isNotBlank()) add(m)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCachedModels(models: List<String>) {
        val arr = JSONArray()
        models.map { it.trim().removePrefix("models/") }
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { arr.put(it) }
        prefs.edit().putString(KEY_CACHED_MODELS, arr.toString()).apply()
    }

    fun getResponseLanguage(): AiResponseLanguage {
        val saved = prefs.getString(KEY_RESPONSE_LANG, AiResponseLanguage.FOLLOW_APP.name)
        return AiResponseLanguage.entries.firstOrNull { it.name == saved } ?: AiResponseLanguage.FOLLOW_APP
    }

    fun saveResponseLanguage(language: AiResponseLanguage) {
        prefs.edit().putString(KEY_RESPONSE_LANG, language.name).apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun maskKey(key: String): String {
        val trimmed = key.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.length <= 6) "••••••" else "••••••••${trimmed.takeLast(4)}"
    }

    companion object {
        private const val PREFS_NAME = "eventdesk_ai_secure_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "eventdesk_gemini_api_key_aes256"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128

        private const val KEY_AI_ENABLED = "ai_enabled"
        private const val KEY_API_KEY_IV = "api_key_iv"
        private const val KEY_API_KEY_CIPHER = "api_key_cipher"
        private const val KEY_SELECTED_MODEL = "selected_model_id"
        private const val KEY_CACHED_MODELS = "cached_models_json"
        private const val KEY_RESPONSE_LANG = "response_language"
    }
}
