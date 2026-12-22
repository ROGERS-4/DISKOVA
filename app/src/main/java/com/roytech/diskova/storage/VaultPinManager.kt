package com.roytech.diskova.storage

import android.content.Context
import java.security.MessageDigest

object VaultPinManager {
    private const val PREFS = "diskova_vault_prefs"
    private const val KEY_PIN_HASH = "vault_pin_hash"

    @Volatile
    var isUnlocked: Boolean = false

    private fun hash(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hasPin(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(KEY_PIN_HASH)

    fun setPin(ctx: Context, pin: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PIN_HASH, hash(pin))
            .apply()
        isUnlocked = true
    }

    fun verifyPin(ctx: Context, pin: String): Boolean {
        val stored = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PIN_HASH, null) ?: return false
        val ok = stored == hash(pin)
        if (ok) isUnlocked = true
        return ok
    }

    fun lock() { isUnlocked = false }
}