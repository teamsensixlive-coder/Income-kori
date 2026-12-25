package com.example.data.prefs

import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.SecureCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.securityDataStore by preferencesDataStore(name = "incomekori_security_prefs")

data class PayoutPreference(
    val method: String = "bKash",
    val accountNumber: String = "",
)

data class SecuritySettings(
    val hasPin: Boolean = false,
    val payoutPreference: PayoutPreference = PayoutPreference(),
    val biometricEnabled: Boolean = false,
    val verifiedPhone: String = "",
    val lastEmail: String = "",
    val isPinLockedOut: Boolean = false,
    val pinLockoutRemainingSeconds: Long = 0L,
)

/**
 * Hardened device-local security preferences backed by DataStore.
 * - Sensitive strings (payout account, verified phone, last email) are encrypted
 *   with hardware-backed Android Keystore AES-256-GCM.
 * - Payout PINs are hashed with salted PBKDF2 (60,000 iterations) and NEVER stored in plaintext.
 * - Brute-force lockout kicks in after 5 consecutive failed PIN attempts (5-minute cooldown).
 */
class SecurityPreferences(private val context: Context) {

    private object Keys {
        val PIN_HASH = stringPreferencesKey("pin_hash_sha256")
        val PIN_SALT = stringPreferencesKey("pin_salt_b64")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_LOCKOUT_UNTIL_MS = longPreferencesKey("pin_lockout_until_ms")
        val PAYOUT_METHOD = stringPreferencesKey("payout_method")
        val PAYOUT_NUMBER = stringPreferencesKey("payout_number")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val VERIFIED_PHONE = stringPreferencesKey("verified_phone")
        val LAST_EMAIL = stringPreferencesKey("last_email")
    }

    private companion object {
        const val HASH_PREFIX_V2_SHA256 = "v2s256:"
        const val HASH_PREFIX_V2_SHA1 = "v2s1:"
        const val PBKDF2_ITERATIONS = 60_000
        const val KEY_LENGTH_BITS = 256
        const val MAX_PIN_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 5 * 60 * 1000L
    }

    val settingsFlow: Flow<SecuritySettings> = context.securityDataStore.data.map { prefs ->
        val now = System.currentTimeMillis()
        val lockoutUntil = prefs[Keys.PIN_LOCKOUT_UNTIL_MS] ?: 0L
        val remainingSec = if (lockoutUntil > now) (lockoutUntil - now) / 1000L else 0L
        SecuritySettings(
            hasPin = !prefs[Keys.PIN_HASH].isNullOrBlank() && !prefs[Keys.PIN_SALT].isNullOrBlank(),
            payoutPreference = PayoutPreference(
                method = prefs[Keys.PAYOUT_METHOD].orEmpty().ifBlank { "bKash" },
                accountNumber = SecureCrypto.decrypt(prefs[Keys.PAYOUT_NUMBER].orEmpty())
            ),
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            verifiedPhone = SecureCrypto.decrypt(prefs[Keys.VERIFIED_PHONE].orEmpty()),
            lastEmail = SecureCrypto.decrypt(prefs[Keys.LAST_EMAIL].orEmpty()),
            isPinLockedOut = remainingSec > 0L,
            pinLockoutRemainingSeconds = remainingSec
        )
    }

    suspend fun saveOnboardingSetup(
        payoutMethod: String,
        payoutNumber: String,
        rawPin: String,
        verifiedPhone: String,
        email: String,
    ) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val encodedHash = hashPinV2(rawPin, salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)

        context.securityDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = saltB64
            prefs[Keys.PIN_HASH] = encodedHash
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
            prefs[Keys.PAYOUT_METHOD] = payoutMethod.trim().ifBlank { "bKash" }
            prefs[Keys.PAYOUT_NUMBER] = SecureCrypto.encrypt(payoutNumber.trim())
            prefs[Keys.BIOMETRIC_ENABLED] = true
            if (verifiedPhone.isNotBlank()) {
                prefs[Keys.VERIFIED_PHONE] = SecureCrypto.encrypt(verifiedPhone.trim())
            }
            if (email.isNotBlank()) {
                prefs[Keys.LAST_EMAIL] = SecureCrypto.encrypt(email.trim())
            }
        }
    }

    suspend fun saveLastEmail(email: String) {
        if (email.isBlank()) return
        context.securityDataStore.edit { prefs ->
            prefs[Keys.LAST_EMAIL] = SecureCrypto.encrypt(email.trim())
        }
    }

    suspend fun saveVerifiedPhone(phone: String) {
        if (phone.isBlank()) return
        context.securityDataStore.edit { prefs ->
            prefs[Keys.VERIFIED_PHONE] = SecureCrypto.encrypt(phone.trim())
        }
    }

    suspend fun savePayoutPreference(method: String, accountNumber: String) {
        context.securityDataStore.edit { prefs ->
            prefs[Keys.PAYOUT_METHOD] = method.trim().ifBlank { "bKash" }
            prefs[Keys.PAYOUT_NUMBER] = SecureCrypto.encrypt(accountNumber.trim())
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.securityDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setPin(rawPin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val encodedHash = hashPinV2(rawPin, salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        context.securityDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = saltB64
            prefs[Keys.PIN_HASH] = encodedHash
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun verifyPin(rawPin: String): Boolean {
        val prefs = context.securityDataStore.data.first()
        val now = System.currentTimeMillis()
        val lockoutUntil = prefs[Keys.PIN_LOCKOUT_UNTIL_MS] ?: 0L
        if (lockoutUntil > now) {
            return false
        }

        val storedHash = prefs[Keys.PIN_HASH] ?: return false
        val storedSaltB64 = prefs[Keys.PIN_SALT] ?: return false

        val (isValid, needsUpgrade) = try {
            val salt = Base64.decode(storedSaltB64, Base64.NO_WRAP)
            when {
                storedHash.startsWith(HASH_PREFIX_V2_SHA256) -> {
                    val expected = Base64.decode(storedHash.removePrefix(HASH_PREFIX_V2_SHA256), Base64.NO_WRAP)
                    val actual = pbkdf2(rawPin, salt, "PBKDF2WithHmacSHA256")
                    MessageDigest.isEqual(expected, actual) to false
                }
                storedHash.startsWith(HASH_PREFIX_V2_SHA1) -> {
                    val expected = Base64.decode(storedHash.removePrefix(HASH_PREFIX_V2_SHA1), Base64.NO_WRAP)
                    val actual = pbkdf2(rawPin, salt, "PBKDF2WithHmacSHA1")
                    val upgrade = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    MessageDigest.isEqual(expected, actual) to upgrade
                }
                else -> {
                    // Legacy v1 SHA-256 verification — transparently upgrade to PBKDF2 upon success
                    val expected = Base64.decode(storedHash, Base64.NO_WRAP)
                    val actual = legacySha256(rawPin, salt)
                    MessageDigest.isEqual(expected, actual) to true
                }
            }
        } catch (_: Exception) {
            false to false
        }

        if (isValid) {
            context.securityDataStore.edit { mutable ->
                mutable[Keys.PIN_FAILED_ATTEMPTS] = 0
                mutable[Keys.PIN_LOCKOUT_UNTIL_MS] = 0L
                if (needsUpgrade) {
                    val newSalt = ByteArray(16).also { SecureRandom().nextBytes(it) }
                    mutable[Keys.PIN_SALT] = Base64.encodeToString(newSalt, Base64.NO_WRAP)
                    mutable[Keys.PIN_HASH] = hashPinV2(rawPin, newSalt)
                }
            }
            return true
        }

        val failedCount = (prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0) + 1
        context.securityDataStore.edit { mutable ->
            mutable[Keys.PIN_FAILED_ATTEMPTS] = failedCount
            if (failedCount >= MAX_PIN_ATTEMPTS) {
                mutable[Keys.PIN_LOCKOUT_UNTIL_MS] = now + LOCKOUT_DURATION_MS
            }
        }
        return false
    }

    private fun hashPinV2(rawPin: String, salt: ByteArray): String {
        val useSha256 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        val algo = if (useSha256) "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
        val prefix = if (useSha256) HASH_PREFIX_V2_SHA256 else HASH_PREFIX_V2_SHA1
        val derived = pbkdf2(rawPin, salt, algo)
        return prefix + Base64.encodeToString(derived, Base64.NO_WRAP)
    }

    private fun pbkdf2(rawPin: String, salt: ByteArray, algorithm: String): ByteArray {
        val spec = PBEKeySpec(rawPin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun legacySha256(rawPin: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        var current = digest.digest(rawPin.toByteArray(Charsets.UTF_8))
        repeat(1000) {
            digest.reset()
            digest.update(salt)
            current = digest.digest(current)
        }
        return current
    }
}
