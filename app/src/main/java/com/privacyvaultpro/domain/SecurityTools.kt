package com.privacyvaultpro.domain

import java.security.SecureRandom
import kotlin.math.ln
import kotlin.math.log2

object PasswordGenerator {
    private const val upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val lower = "abcdefghijklmnopqrstuvwxyz"
    private const val numbers = "0123456789"
    private const val symbols = "!@#$%^&*()-_=+[]{};:,.?/|~"
    private val random = SecureRandom()

    fun generate(
        length: Int,
        includeUppercase: Boolean,
        includeLowercase: Boolean,
        includeNumbers: Boolean,
        includeSymbols: Boolean
    ): String {
        val pools = buildList {
            if (includeUppercase) add(upper)
            if (includeLowercase) add(lower)
            if (includeNumbers) add(numbers)
            if (includeSymbols) add(symbols)
        }
        require(length in 8..128) { "Password length must be 8..128" }
        require(pools.isNotEmpty()) { "At least one character set is required" }
        val required = pools.map { it[random.nextInt(it.length)] }.toMutableList()
        val all = pools.joinToString("")
        while (required.size < length) required += all[random.nextInt(all.length)]
        return required.shuffled(random).joinToString("")
    }
}

object PasswordStrengthAnalyzer {
    private val common = setOf(
        "password", "123456", "12345678", "qwerty", "admin", "letmein", "welcome",
        "iloveyou", "monkey", "dragon", "abc123", "password1"
    )

    fun analyze(password: String): PasswordAnalysis {
        val recommendations = mutableListOf<String>()
        val charset = listOf(
            password.any(Char::isUpperCase) to 26,
            password.any(Char::isLowerCase) to 26,
            password.any(Char::isDigit) to 10,
            password.any { !it.isLetterOrDigit() } to 33
        ).filter { it.first }.sumOf { it.second }
        val entropy = if (charset == 0) 0.0 else password.length * log2(charset.toDouble())
        var score = entropy.toInt().coerceIn(0, 100)
        val lower = password.lowercase()
        if (password.length < 12) recommendations += "Use at least 12 characters."
        if (!password.any(Char::isUpperCase)) recommendations += "Add uppercase letters."
        if (!password.any(Char::isLowerCase)) recommendations += "Add lowercase letters."
        if (!password.any(Char::isDigit)) recommendations += "Add numbers."
        if (!password.any { !it.isLetterOrDigit() }) recommendations += "Add symbols."
        if (common.any { lower.contains(it) }) {
            score -= 35
            recommendations += "Avoid common password words and patterns."
        }
        if (Regex("(.)\\1{2,}").containsMatchIn(password)) {
            score -= 15
            recommendations += "Avoid repeated characters."
        }
        if (Regex("(0123|1234|2345|3456|4567|5678|6789|abcd|qwer)").containsMatchIn(lower)) {
            score -= 15
            recommendations += "Avoid keyboard or sequential patterns."
        }
        score = score.coerceIn(0, 100)
        val label = when {
            score < 30 -> StrengthLabel.WEAK
            score < 50 -> StrengthLabel.FAIR
            score < 70 -> StrengthLabel.GOOD
            score < 90 -> StrengthLabel.STRONG
            else -> StrengthLabel.EXCELLENT
        }
        return PasswordAnalysis(label, score, entropy, recommendations.ifEmpty { listOf("Password quality is strong.") })
    }
}

fun securityScore(
    passwords: List<PasswordEntry>,
    settings: AppSettings,
    masterPasswordAnalysis: PasswordAnalysis?
): Int {
    val passwordScore = if (passwords.isEmpty()) 20 else passwords.map { PasswordStrengthAnalyzer.analyze(it.password).score }.average().toInt()
    val biometric = if (settings.biometricsEnabled) 10 else 0
    val pin = if (settings.pinSet) 10 else 0
    val backup = if (settings.backupEnabled) 10 else 0
    val master = masterPasswordAnalysis?.score?.let { it / 2 } ?: 25
    return ((passwordScore / 2) + biometric + pin + backup + master).coerceIn(0, 100)
}
