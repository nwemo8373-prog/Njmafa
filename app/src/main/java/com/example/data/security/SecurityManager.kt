package com.example.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.google.firebase.FirebaseApp
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecurityManager(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences("najm_keystore_vault", Context.MODE_PRIVATE)
    }

    fun isPinConfigured(): Boolean = prefs.contains(KEY_PIN_CIPHER)

    fun savePin(pin: String) {
        if (pin.length < 4) return
        val hashed = hashPin(pin)
        val encrypted = encryptWithKeystore(hashed)
        if (encrypted != null) {
            prefs.edit()
                .putString(KEY_PIN_CIPHER, encrypted.first)
                .putString(KEY_PIN_IV, encrypted.second)
                .apply()
        } else {
            // Fallback for Robolectric/environments without AndroidKeyStore provider
            prefs.edit()
                .putString(KEY_PIN_CIPHER, Base64.encodeToString(hashed, Base64.NO_WRAP))
                .putString(KEY_PIN_IV, "FALLBACK")
                .apply()
        }
    }

    fun verifyPin(pin: String): Boolean {
        val cipherText = prefs.getString(KEY_PIN_CIPHER, null) ?: return false
        val ivText = prefs.getString(KEY_PIN_IV, null) ?: return false
        val candidate = hashPin(pin)
        val stored = if (ivText == "FALLBACK") {
            Base64.decode(cipherText, Base64.NO_WRAP)
        } else {
            decryptWithKeystore(cipherText, ivText) ?: return false
        }
        return MessageDigest.isEqual(candidate, stored)
    }

    fun clearPin() {
        prefs.edit().remove(KEY_PIN_CIPHER).remove(KEY_PIN_IV).apply()
    }

    fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS ||
            manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    fun isKeystoreBacked(): Boolean {
        return runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE)
            ks.load(null)
            true
        }.getOrDefault(false)
    }

    fun authenticateWithBiometric(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }
            },
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("NAJM MUSIC")
            .setSubtitle("Authenticate to unlock your private audio studio")
            .setNegativeButtonText("Use PIN")
            .build()
        prompt.authenticate(promptInfo)
    }

    private fun hashPin(pin: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest("NAJM_SALT::$pin".toByteArray(Charsets.UTF_8))
    }

    private fun getOrCreateAesKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return@runCatching existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        generator.generateKey()
    }.getOrNull()

    private fun encryptWithKeystore(bytes: ByteArray): Pair<String, String>? = runCatching {
        val key = getOrCreateAesKey() ?: return@runCatching null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val encrypted = cipher.doFinal(bytes)
        val iv = cipher.iv
        Base64.encodeToString(encrypted, Base64.NO_WRAP) to Base64.encodeToString(iv, Base64.NO_WRAP)
    }.getOrNull()

    private fun decryptWithKeystore(cipherB64: String, ivB64: String): ByteArray? = runCatching {
        val key = getOrCreateAesKey() ?: return@runCatching null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP))
        cipher.init(Cipher.DECRYPT_MODE, key, spec)
        cipher.doFinal(Base64.decode(cipherB64, Base64.NO_WRAP))
    }.getOrNull()

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "najm_music_pin_key"
        private const val KEY_PIN_CIPHER = "pin_cipher"
        private const val KEY_PIN_IV = "pin_iv"
    }
}

object FirebaseSafetyHelper {
    fun isFirebaseInitialized(context: Context): Boolean {
        return runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
    }

    fun getOptionalWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else null
    }
}
