package com.example.capstoneandroidexpert.core.utils

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Menyediakan passphrase untuk SQLCipher.
 *
 * Key yang dibuat di AndroidKeyStore tidak bisa diekstrak (`SecretKey.getEncoded()` selalu null),
 * jadi key tersebut TIDAK dipakai langsung sebagai passphrase. Perannya dipisah:
 *  1. Passphrase database: 32 byte acak dari [SecureRandom], dipakai SQLCipher.
 *  2. Wrapping key: key AES-256 di AndroidKeyStore yang hanya dipakai untuk mengenkripsi
 *     (AES/GCM) passphrase itu sebelum disimpan di SharedPreferences privat.
 *
 * Passphrase mentah tidak pernah ditulis ke disk. Untuk membukanya, perangkat harus bisa
 * memakai wrapping key yang terikat ke Keystore perangkat ini.
 */
object SecureKeyManager {

    const val DATABASE_NAME = "Movie.db"

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val WRAPPING_KEY_ALIAS = "capstone_db_wrapping_key"
    private const val PREFS_NAME = "secure_db_prefs"
    private const val PREF_WRAPPED_PASSPHRASE = "wrapped_passphrase"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_SIZE_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val PASSPHRASE_BYTES = 32

    /**
     * Mengembalikan passphrase database. Dibuat saat pertama kali dipanggil dan dibuka kembali
     * dari penyimpanan pada pemanggilan berikutnya.
     *
     * Jika passphrase tersimpan tidak bisa dibuka lagi (misalnya key Keystore hilang setelah
     * pemulihan perangkat), data lama memang tidak bisa dibaca. Karena itu database lama
     * dihapus lalu dibuat ulang. Isinya hanya cache daftar film dan favorit lokal.
     */
    @Synchronized
    fun getOrCreateDatabasePassphrase(context: Context): ByteArray {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(PREF_WRAPPED_PASSPHRASE, null)

        if (stored != null) {
            try {
                return unwrap(Base64.decode(stored, Base64.NO_WRAP))
            } catch (e: GeneralSecurityException) {
                resetStorage(context, prefs)
            } catch (e: IllegalArgumentException) {
                resetStorage(context, prefs)
            }
        }

        val passphrase = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
        val wrapped = Base64.encodeToString(wrap(passphrase), Base64.NO_WRAP)
        // commit() agar tersimpan sebelum database dibuat dengan passphrase ini. Hasilnya diperiksa,
        // sedangkan SharedPreferences.edit {} dari KTX membuang hasil tersebut.
        @Suppress("UseKtx")
        val saved = prefs.edit().putString(PREF_WRAPPED_PASSPHRASE, wrapped).commit()
        check(saved) {
            "Gagal menyimpan passphrase database"
        }
        return passphrase
    }

    private fun wrap(passphrase: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateWrappingKey())
        return cipher.iv + cipher.doFinal(passphrase)
    }

    private fun unwrap(payload: ByteArray): ByteArray {
        if (payload.size <= GCM_IV_BYTES) throw GeneralSecurityException("Payload terlalu pendek")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateWrappingKey(),
            GCMParameterSpec(GCM_TAG_BITS, payload.copyOfRange(0, GCM_IV_BYTES)),
        )
        return cipher.doFinal(payload, GCM_IV_BYTES, payload.size - GCM_IV_BYTES)
    }

    private fun getOrCreateWrappingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (keyStore.getKey(WRAPPING_KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(
                WRAPPING_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build(),
        )
        return generator.generateKey()
    }

    private fun resetStorage(context: Context, prefs: android.content.SharedPreferences) {
        prefs.edit { remove(PREF_WRAPPED_PASSPHRASE) }
        context.applicationContext.deleteDatabase(DATABASE_NAME)
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        if (keyStore.containsAlias(WRAPPING_KEY_ALIAS)) keyStore.deleteEntry(WRAPPING_KEY_ALIAS)
    }
}
