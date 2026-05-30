package com.privacyvaultpro.totp

import com.privacyvaultpro.domain.TotpAlgorithm
import java.nio.ByteBuffer
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

object Base32 {
    private const val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun decode(input: String): ByteArray {
        val clean = input.uppercase(Locale.US).replace("=", "").filterNot(Char::isWhitespace)
        var buffer = 0
        var bitsLeft = 0
        val output = ArrayList<Byte>()
        for (char in clean) {
            val value = alphabet.indexOf(char)
            require(value >= 0) { "Invalid Base32 character: $char" }
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                output += ((buffer shr (bitsLeft - 8)) and 0xff).toByte()
                bitsLeft -= 8
            }
        }
        return output.toByteArray()
    }
}

object TotpGenerator {
    fun code(
        secretBase32: String,
        timeMillis: Long = System.currentTimeMillis(),
        periodSeconds: Int = 30,
        digits: Int = 6,
        algorithm: TotpAlgorithm = TotpAlgorithm.SHA1
    ): String {
        val counter = timeMillis / 1000 / periodSeconds
        val data = ByteBuffer.allocate(8).putLong(counter).array()
        val key = Base32.decode(secretBase32)
        val macName = when (algorithm) {
            TotpAlgorithm.SHA1 -> "HmacSHA1"
            TotpAlgorithm.SHA256 -> "HmacSHA256"
            TotpAlgorithm.SHA512 -> "HmacSHA512"
        }
        val mac = Mac.getInstance(macName)
        mac.init(SecretKeySpec(key, macName))
        val hash = mac.doFinal(data)
        val offset = hash.last().toInt() and 0x0f
        val binary = ((hash[offset].toInt() and 0x7f) shl 24) or
            ((hash[offset + 1].toInt() and 0xff) shl 16) or
            ((hash[offset + 2].toInt() and 0xff) shl 8) or
            (hash[offset + 3].toInt() and 0xff)
        val modulo = 10.0.pow(digits).toInt()
        return (binary % modulo).toString().padStart(digits, '0')
    }

    fun remainingSeconds(timeMillis: Long = System.currentTimeMillis(), periodSeconds: Int = 30): Int =
        periodSeconds - ((timeMillis / 1000) % periodSeconds).toInt()
}
