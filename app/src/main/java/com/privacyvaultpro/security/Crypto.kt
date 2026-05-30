package com.privacyvaultpro.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

data class CipherPayload(val iv: ByteArray, val ciphertext: ByteArray)

interface CryptoManager {
    fun encrypt(plaintext: ByteArray, aad: ByteArray = ByteArray(0)): CipherPayload
    fun decrypt(payload: CipherPayload, aad: ByteArray = ByteArray(0)): ByteArray
}

@Singleton
class KeystoreCryptoManager @Inject constructor() : CryptoManager {
    private val alias = "privacy_vault_pro_master_aes_gcm"
    private val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    override fun encrypt(plaintext: ByteArray, aad: ByteArray): CipherPayload {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        return CipherPayload(cipher.iv, cipher.doFinal(plaintext))
    }

    override fun decrypt(payload: CipherPayload, aad: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, payload.iv))
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        return cipher.doFinal(payload.ciphertext)
    }

    private fun getOrCreateKey(): SecretKey {
        keyStore.getKey(alias, null)?.let { return it as SecretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}

class PortableCryptoManager(private val secret: ByteArray) : CryptoManager {
    private val random = SecureRandom()
    private val key = SecretKeySpec(MessageDigest.getInstance("SHA-256").digest(secret), "AES")

    override fun encrypt(plaintext: ByteArray, aad: ByteArray): CipherPayload {
        val iv = ByteArray(12).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        return CipherPayload(iv, cipher.doFinal(plaintext))
    }

    override fun decrypt(payload: CipherPayload, aad: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, payload.iv))
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        return cipher.doFinal(payload.ciphertext)
    }
}

object PasswordHashing {
    private const val iterations = 210_000
    private const val keyBits = 256
    private val random = SecureRandom()

    fun newSalt(): ByteArray = ByteArray(32).also(random::nextBytes)

    fun hash(secret: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret, salt, iterations, keyBits)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean = MessageDigest.isEqual(a, b)
}

object Hmac {
    fun sha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }
}
