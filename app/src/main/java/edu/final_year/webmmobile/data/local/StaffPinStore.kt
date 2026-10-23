package edu.final_year.webmmobile.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val Context.staffPinDataStore by preferencesDataStore(name = "staff_pin_prefs")

/**
 * Caches each staff member's PIN as a salted hash, on this device only, so the
 * till can unlock offline without the backend ever having to return a PIN.
 * Staff names/roles always restore from the backend on a new device; PINs
 * don't travel with them and must be re-set here once, same as pairing a printer.
 */
class StaffPinStore(private val context: Context) {

    private fun keyFor(staffId: String) = stringPreferencesKey("pin_$staffId")

    suspend fun setPin(staffId: String, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val encoded = "${encode(salt)}:${encode(hash(pin, salt))}"
        context.staffPinDataStore.edit { it[keyFor(staffId)] = encoded }
    }

    suspend fun verifyPin(staffId: String, pin: String): Boolean {
        val stored = context.staffPinDataStore.data.first()[keyFor(staffId)] ?: return false
        val parts = stored.split(":")
        if (parts.size != 2) return false
        val salt = decode(parts[0])
        val expected = decode(parts[1])
        return expected.contentEquals(hash(pin, salt))
    }

    suspend fun removePin(staffId: String) {
        context.staffPinDataStore.edit { it.remove(keyFor(staffId)) }
    }

    private fun hash(pin: String, salt: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").apply { update(salt) }.digest(pin.toByteArray())

    private fun encode(bytes: ByteArray) = Base64.getEncoder().encodeToString(bytes)
    private fun decode(value: String) = Base64.getDecoder().decode(value)
}
