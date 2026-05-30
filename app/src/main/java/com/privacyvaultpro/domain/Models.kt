package com.privacyvaultpro.domain

enum class ThemeMode { LIGHT, DARK, AMOLED }
enum class StrengthLabel { WEAK, FAIR, GOOD, STRONG, EXCELLENT }
enum class TotpAlgorithm { SHA1, SHA256, SHA512 }

data class PasswordEntry(
    val id: Long = 0,
    val website: String,
    val username: String,
    val password: String,
    val email: String = "",
    val notes: String = "",
    val tags: String = "",
    val category: String = "General",
    val favorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val passwordHistory: List<String> = emptyList()
)

data class SecureNote(
    val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "General",
    val tags: String = "",
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class VaultFile(
    val id: Long = 0,
    val displayName: String,
    val encryptedPath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val category: String = "Files",
    val createdAt: Long = System.currentTimeMillis()
)

data class VaultPhoto(
    val id: Long = 0,
    val displayName: String,
    val encryptedPath: String,
    val album: String = "Private",
    val mimeType: String = "image/jpeg",
    val createdAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false
)

data class AuthenticatorAccount(
    val id: Long = 0,
    val issuer: String,
    val label: String,
    val secret: String,
    val algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
    val digits: Int = 6,
    val period: Int = 30,
    val createdAt: Long = System.currentTimeMillis()
)

data class AppSettings(
    val masterPasswordSet: Boolean = false,
    val pinSet: Boolean = false,
    val biometricsEnabled: Boolean = false,
    val screenshotProtection: Boolean = true,
    val lockOnBackground: Boolean = true,
    val autoLockMinutes: Int = 5,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val backupEnabled: Boolean = false
)

data class PasswordAnalysis(
    val label: StrengthLabel,
    val score: Int,
    val entropyBits: Double,
    val recommendations: List<String>
)
