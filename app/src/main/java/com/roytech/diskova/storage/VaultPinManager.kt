package com.roytech.diskova.storage

import android.content.Context
import java.security.MessageDigest

object VaultPinManager {
    private const val PREFS = "diskova_vault_prefs"
    private const val KEY_PIN_HASH = "vault_pin_hash"
    private const val KEY_DECOY_HASH = "vault_decoy_hash"
    private const val KEY_FLAG_SECURE = "vault_flag_secure"
    private const val KEY_PANIC_WIPE = "vault_panic_wipe"
    private const val KEY_FAIL_COUNT = "vault_fail_count"

    @Volatile
    var isUnlocked: Boolean = false

    @Volatile
    var isDecoy: Boolean = false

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
            .putInt(KEY_FAIL_COUNT, 0)
            .apply()
        isUnlocked = true
        isDecoy = false
    }

    fun setDecoyPin(ctx: Context, pin: String?) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (pin.isNullOrBlank()) prefs.remove(KEY_DECOY_HASH)
        else prefs.putString(KEY_DECOY_HASH, hash(pin))
        prefs.apply()
    }

    fun hasDecoyPin(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(KEY_DECOY_HASH)

    fun setFlagSecure(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_FLAG_SECURE, enabled)
            .apply()
    }

    fun isFlagSecureEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_FLAG_SECURE, true)

    fun setPanicWipe(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PANIC_WIPE, enabled)
            .apply()
    }

    fun isPanicWipeEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_PANIC_WIPE, false)

    /** Returns 1 = real unlock, 2 = decoy unlock, 0 = wrong pin */
    fun verifyPin(ctx: Context, pin: String): Int {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_PIN_HASH, null)
        val decoy = prefs.getString(KEY_DECOY_HASH, null)
        val h = hash(pin)

        if (stored != null && stored == h) {
            isUnlocked = true
            isDecoy = false
            prefs.edit().putInt(KEY_FAIL_COUNT, 0).apply()
            return 1
        }
        if (decoy != null && decoy == h) {
            isUnlocked = true
            isDecoy = true
            prefs.edit().putInt(KEY_FAIL_COUNT, 0).apply()
            return 2
        }
        val fails = prefs.getInt(KEY_FAIL_COUNT, 0) + 1
        prefs.edit().putInt(KEY_FAIL_COUNT, fails).apply()
        return 0
    }

    fun shouldPanicWipe(ctx: Context): Boolean {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return isPanicWipeEnabled(ctx) && prefs.getInt(KEY_FAIL_COUNT, 0) >= 5
    }

    fun resetFailCount(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_FAIL_COUNT, 0)
            .apply()
    }

    fun lock() {
        isUnlocked = false
        isDecoy = false
    }
}