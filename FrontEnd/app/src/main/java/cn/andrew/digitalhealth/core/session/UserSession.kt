package cn.andrew.digitalhealth.core.session

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object UserSession {
    private const val PREFS_NAME = "user_session"
    private const val KEY_TOKEN = "token"
    private const val KEY_USER_PHONE = "user_phone"
    private const val ANDROID_KEY_STORE = "AndroidKeyStore"
    private const val SESSION_KEY_ALIAS = "digital_health_session_key"
    private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val ENCRYPTED_PREFIX = "enc_v1:"
    private const val GCM_TAG_LENGTH_BITS = 128

    var token: String = ""
        private set

    var userPhone: String = ""
        private set

    fun initialize(context: Context) {
        val prefs = sessionPrefs(context)
        val storedToken = prefs.getString(KEY_TOKEN, "").orEmpty()
        val storedUserPhone = prefs.getString(KEY_USER_PHONE, "").orEmpty()

        token = decodeStoredValue(storedToken)
        userPhone = decodeStoredValue(storedUserPhone)

        if (isLegacyValue(storedToken) || isLegacyValue(storedUserPhone)) {
            saveSession(context, token, userPhone)
        }
    }

    fun saveSession(context: Context, token: String, userPhone: String) {
        this.token = token
        this.userPhone = userPhone

        sessionPrefs(context)
            .edit()
            .putString(KEY_TOKEN, encodeForStorage(token))
            .putString(KEY_USER_PHONE, encodeForStorage(userPhone))
            .commit()
    }

    fun clearSession(context: Context) {
        token = ""
        userPhone = ""

        sessionPrefs(context)
            .edit()
            .clear()
            .commit()
    }

    fun isLoggedIn(): Boolean = token.isNotBlank()

    private fun sessionPrefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun isLegacyValue(value: String): Boolean {
        return value.isNotBlank() && !value.startsWith(ENCRYPTED_PREFIX)
    }

    private fun encodeForStorage(value: String): String {
        if (value.isBlank()) {
            return ""
        }
        return ENCRYPTED_PREFIX + encrypt(value)
    }

    private fun decodeStoredValue(value: String): String {
        if (value.isBlank()) {
            return ""
        }
        if (!value.startsWith(ENCRYPTED_PREFIX)) {
            return value
        }
        return runCatching {
            decrypt(value.removePrefix(ENCRYPTED_PREFIX))
        }.getOrDefault("")
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        return "${cipher.iv.toBase64()}:${encrypted.toBase64()}"
    }

    private fun decrypt(value: String): String {
        val parts = value.split(":")
        require(parts.size == 2) { "Invalid encrypted session value" }

        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existingEntry = keyStore.getEntry(SESSION_KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existingEntry != null) {
            return existingEntry.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        val keySpec = KeyGenParameterSpec.Builder(
            SESSION_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(keySpec)
        return keyGenerator.generateKey()
    }

    private fun ByteArray.toBase64(): String {
        return Base64.encodeToString(this, Base64.NO_WRAP)
    }
}
