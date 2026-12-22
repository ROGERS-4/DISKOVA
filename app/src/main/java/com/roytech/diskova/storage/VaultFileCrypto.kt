package com.roytech.diskova.storage

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object VaultFileCrypto {
    private const val KEY_ALIAS = "diskova_vault_files_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_LENGTH = 12
    private const val TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    /** Encrypts source file into target .enc file and returns the encrypted File. */
    fun encryptFile(source: File, vaultDir: File): File? {
        if (!source.exists()) return null
        return try {
            val dest = File(vaultDir, "${source.name}.enc")
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherText = cipher.doFinal(source.readBytes())

            FileOutputStream(dest).use { out ->
                out.write(iv)
                out.write(cipherText)
            }
            if (dest.exists() && dest.length() > 0) dest else null
        } catch (_: Exception) {
            null
        }
    }

    /** Decrypts a .enc file into a temporary cache file so the player/viewer can open it. */
    fun decryptToCache(context: Context, encrypted: File, cacheName: String): File? {
        if (!encrypted.exists()) return null
        return try {
            val bytes = encrypted.readBytes()
            if (bytes.size <= IV_LENGTH) return null
            val iv = bytes.copyOfRange(0, IV_LENGTH)
            val ct = bytes.copyOfRange(IV_LENGTH, bytes.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
            val plain = cipher.doFinal(ct)

            val cacheDir = File(context.cacheDir, "vault_tmp").apply { mkdirs() }
            val out = File(cacheDir, cacheName)
            FileOutputStream(out).use { it.write(plain) }
            out
        } catch (_: Exception) {
            null
        }
    }

    fun wipeDecryptedCache(context: Context) {
        try {
            File(context.cacheDir, "vault_tmp").deleteRecursively()
        } catch (_: Exception) {
        }
    }
}