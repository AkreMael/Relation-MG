package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private val Context.securityCodeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "relation_mg_security_code"
)

class SecurityCodeManager(private val context: Context) {

    suspend fun isEnabled(userId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        val prefs = context.securityCodeDataStore.data.first()
        val hasHash = !prefs[hashKey(userId)].isNullOrBlank()
        val hasSalt = !prefs[saltKey(userId)].isNullOrBlank()
        hasHash && hasSalt
    }

    suspend fun setSecurityCode(userId: String, pin: String) = withContext(Dispatchers.IO) {
        require(userId.isNotBlank()) { "Identifiant utilisateur requis." }
        require(pin.length == 4 && pin.all { it.isDigit() }) {
            "Le code de sécurité doit contenir exactement 4 chiffres."
        }
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derivedHash = deriveHash(pin, salt)
        val encodedSalt = Base64.encodeToString(salt, Base64.NO_WRAP)
        val encodedHash = Base64.encodeToString(derivedHash, Base64.NO_WRAP)

        context.securityCodeDataStore.edit { prefs ->
            prefs[saltKey(userId)] = encodedSalt
            prefs[hashKey(userId)] = encodedHash
        }
    }

    suspend fun verifySecurityCode(userId: String, pin: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || pin.length != 4 || !pin.all { it.isDigit() }) {
            return@withContext false
        }
        val prefs = context.securityCodeDataStore.data.first()
        val encodedSalt = prefs[saltKey(userId)] ?: return@withContext false
        val encodedHash = prefs[hashKey(userId)] ?: return@withContext false

        val salt = runCatching { Base64.decode(encodedSalt, Base64.NO_WRAP) }.getOrNull()
            ?: return@withContext false
        val expectedHash = runCatching { Base64.decode(encodedHash, Base64.NO_WRAP) }.getOrNull()
            ?: return@withContext false

        val actualHash = deriveHash(pin, salt)
        MessageDigest.isEqual(expectedHash, actualHash)
    }

    suspend fun clearSecurityCode(userId: String) = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext
        context.securityCodeDataStore.edit { prefs ->
            prefs.remove(saltKey(userId))
            prefs.remove(hashKey(userId))
        }
    }

    private fun deriveHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun saltKey(userId: String) = stringPreferencesKey("pin_salt_$userId")
    private fun hashKey(userId: String) = stringPreferencesKey("pin_hash_$userId")

    private companion object {
        const val ALGORITHM = "PBKDF2WithHmacSHA256"
        const val ITERATIONS = 65_536
        const val KEY_LENGTH_BITS = 256
        const val SALT_BYTES = 16
    }
}
