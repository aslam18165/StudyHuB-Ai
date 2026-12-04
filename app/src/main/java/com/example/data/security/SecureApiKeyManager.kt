package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import com.example.data.local.AiProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class ApiKeySnapshot(
    val isSaved: Boolean = false,
    val maskedPreview: String = "সংরক্ষিত নয়",
    val detectedProvider: AiProvider? = null
)

/**
 * Stores the user-provided API key locally using Android Keystore AES-256-GCM encryption.
 * No API key is ever hardcoded in the APK or saved in plain text SharedPreferences.
 */
class SecureApiKeyManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _snapshotFlow = MutableStateFlow(
        ApiKeySnapshot(
            isSaved = prefs.contains(KEY_CIPHER) && prefs.contains(KEY_IV),
            maskedPreview = if (prefs.contains(KEY_CIPHER)) "••••••••" else "সংরক্ষিত নয়"
        )
    )
    val snapshotFlow: StateFlow<ApiKeySnapshot> = _snapshotFlow.asStateFlow()

    init {
        ioScope.launch {
            _snapshotFlow.value = buildSnapshot()
        }
    }

    fun saveApiKey(rawKey: String) {
        val cleaned = sanitizeKey(rawKey)
        if (cleaned.isEmpty()) {
            clearApiKey()
            return
        }

        val (iv, encrypted) = encryptWithRecovery(cleaned)
        val ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val cipherBase64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)

        prefs.edit {
            putString(KEY_IV, ivBase64)
            putString(KEY_CIPHER, cipherBase64)
        }

        _snapshotFlow.value = ApiKeySnapshot(
            isSaved = true,
            maskedPreview = formatMasked(cleaned),
            detectedProvider = detectProviderFromKey(cleaned)
        )
    }

    fun getApiKey(): String? = readDecryptedKey()

    fun clearApiKey() {
        prefs.edit {
            remove(KEY_IV)
            remove(KEY_CIPHER)
        }
        _snapshotFlow.value = ApiKeySnapshot(
            isSaved = false,
            maskedPreview = "সংরক্ষিত নয়",
            detectedProvider = null
        )
    }

    fun getMaskedPreview(): String {
        val key = readDecryptedKey() ?: return "সংরক্ষিত নয়"
        return formatMasked(key)
    }

    private fun buildSnapshot(): ApiKeySnapshot {
        val key = readDecryptedKey()
        return if (key != null) {
            ApiKeySnapshot(
                isSaved = true,
                maskedPreview = formatMasked(key),
                detectedProvider = detectProviderFromKey(key)
            )
        } else {
            ApiKeySnapshot(
                isSaved = false,
                maskedPreview = "সংরক্ষিত নয়",
                detectedProvider = null
            )
        }
    }

    private fun formatMasked(key: String): String {
        return when {
            key.length <= 8 -> "•".repeat(key.length)
            else -> "${key.take(6)}${"•".repeat(6)}${key.takeLast(4)}"
        }
    }

    private fun encryptWithRecovery(plainText: String): Pair<ByteArray, ByteArray> {
        val bytes = plainText.toByteArray(StandardCharsets.UTF_8)
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            cipher.iv to cipher.doFinal(bytes)
        } catch (_: Exception) {
            deleteSecretKeyQuietly()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            cipher.iv to cipher.doFinal(bytes)
        }
    }

    private fun readDecryptedKey(): String? {
        val ivBase64 = prefs.getString(KEY_IV, null) ?: return null
        val cipherBase64 = prefs.getString(KEY_CIPHER, null) ?: return null
        return try {
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val encrypted = Base64.decode(cipherBase64, Base64.NO_WRAP)
            val secretKey = getExistingSecretKey() ?: return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            sanitizeKey(String(cipher.doFinal(encrypted), StandardCharsets.UTF_8))
                .takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun getExistingSecretKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun deleteSecretKeyQuietly() {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        getExistingSecretKey()?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "studyhub_api_key_aes256"
        private const val PREFS_NAME = "studyhub_secure_keystore_prefs"
        private const val KEY_IV = "encrypted_key_iv"
        private const val KEY_CIPHER = "encrypted_key_payload"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        fun sanitizeKey(raw: String): String {
            return raw.filterNot { it == '\n' || it == '\r' }
                .trim()
                .trim('"', '\'', '`')
                .trim()
                .removePrefix("Bearer ")
                .removePrefix("bearer ")
                .trim()
                .trim('"', '\'', '`')
                .trim()
        }

        fun detectProviderFromKey(rawKey: String): AiProvider {
            val key = sanitizeKey(rawKey)
            return when {
                key.startsWith("sk-", ignoreCase = true) -> AiProvider.OPENAI
                key.startsWith("AIza") -> AiProvider.GEMINI
                else -> AiProvider.GEMINI
            }
        }
    }
}
