package com.privacyvaultpro.backup

import com.privacyvaultpro.data.local.AuthenticatorRepository
import com.privacyvaultpro.data.local.NotesRepository
import com.privacyvaultpro.data.local.PasswordRepository
import com.privacyvaultpro.data.local.SettingsRepository
import com.privacyvaultpro.data.local.VaultRepository
import com.privacyvaultpro.data.local.toJson
import com.privacyvaultpro.domain.AuthenticatorAccount
import com.privacyvaultpro.domain.PasswordEntry
import com.privacyvaultpro.domain.SecureNote
import com.privacyvaultpro.domain.TotpAlgorithm
import com.privacyvaultpro.security.CipherPayload
import com.privacyvaultpro.security.Hmac
import com.privacyvaultpro.security.PasswordHashing
import com.privacyvaultpro.security.PortableCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    private val passwords: PasswordRepository,
    private val notes: NotesRepository,
    private val vault: VaultRepository,
    private val authenticators: AuthenticatorRepository,
    private val settings: SettingsRepository
) {
    suspend fun export(passphrase: CharArray): ByteArray = withContext(Dispatchers.Default) {
        val salt = PasswordHashing.newSalt()
        val key = PasswordHashing.hash(passphrase, salt)
        val crypto = PortableCryptoManager(key)
        val payload = JSONObject()
            .put("version", 1)
            .put("createdAt", System.currentTimeMillis())
            .put("settings", settings.settings().toJson())
            .put("passwords", JSONArray(passwords.getAll().map { it.toJson() }))
            .put("notes", JSONArray(notes.getAll().map { it.toJson() }))
            .put("files", JSONArray(vault.getFiles().map { it.displayName }))
            .put("photos", JSONArray(vault.getPhotos().map { it.displayName }))
            .put("authenticators", JSONArray(authenticators.getAll().map { it.toJson() }))
            .toString()
        val encrypted = crypto.encrypt(payload.toByteArray(StandardCharsets.UTF_8), "pvp-backup-v1".toByteArray())
        val body = JSONObject()
            .put("format", "privacy-vault-pro-backup")
            .put("version", 1)
            .put("kdf", "PBKDF2WithHmacSHA256")
            .put("salt", salt.toHex())
            .put("iv", encrypted.iv.toHex())
            .put("ciphertext", encrypted.ciphertext.toHex())
        val mac = Hmac.sha256(key, body.toString().toByteArray(StandardCharsets.UTF_8))
        body.put("hmac", mac.toHex()).toString(2).toByteArray(StandardCharsets.UTF_8)
    }

    suspend fun restore(bytes: ByteArray, passphrase: CharArray) = withContext(Dispatchers.Default) {
        val body = JSONObject(bytes.toString(StandardCharsets.UTF_8))
        require(body.getString("format") == "privacy-vault-pro-backup") { "Unsupported backup format" }
        val hmac = body.remove("hmac").toString().hexToBytes()
        val key = PasswordHashing.hash(passphrase, body.getString("salt").hexToBytes())
        require(Hmac.sha256(key, body.toString().toByteArray(StandardCharsets.UTF_8)).contentEquals(hmac)) { "Backup integrity check failed" }
        val crypto = PortableCryptoManager(key)
        val json = crypto.decrypt(
            CipherPayload(body.getString("iv").hexToBytes(), body.getString("ciphertext").hexToBytes()),
            "pvp-backup-v1".toByteArray()
        ).toString(StandardCharsets.UTF_8)
        val root = JSONObject(json)
        val passwordItems = root.getJSONArray("passwords")
        for (i in 0 until passwordItems.length()) passwords.save(passwordItems.getJSONObject(i).toPassword())
        val noteItems = root.getJSONArray("notes")
        for (i in 0 until noteItems.length()) notes.save(noteItems.getJSONObject(i).toNote())
        val authenticatorItems = root.getJSONArray("authenticators")
        for (i in 0 until authenticatorItems.length()) authenticators.save(authenticatorItems.getJSONObject(i).toAuthenticator())
    }
}

private fun PasswordEntry.toJson(): JSONObject = JSONObject()
    .put("website", website).put("username", username).put("password", password).put("email", email)
    .put("notes", notes).put("tags", tags).put("category", category).put("favorite", favorite)

private fun SecureNote.toJson(): JSONObject = JSONObject()
    .put("title", title).put("content", content).put("category", category).put("tags", tags)
    .put("favorite", favorite).put("archived", archived)

private fun AuthenticatorAccount.toJson(): JSONObject = JSONObject()
    .put("issuer", issuer).put("label", label).put("secret", secret).put("algorithm", algorithm.name)
    .put("digits", digits).put("period", period)

private fun JSONObject.toPassword(): PasswordEntry = PasswordEntry(
    website = getString("website"), username = getString("username"), password = getString("password"),
    email = optString("email"), notes = optString("notes"), tags = optString("tags"),
    category = optString("category", "General"), favorite = optBoolean("favorite")
)

private fun JSONObject.toNote(): SecureNote = SecureNote(
    title = getString("title"), content = getString("content"), category = optString("category", "General"),
    tags = optString("tags"), favorite = optBoolean("favorite"), archived = optBoolean("archived")
)

private fun JSONObject.toAuthenticator(): AuthenticatorAccount = AuthenticatorAccount(
    issuer = getString("issuer"), label = getString("label"), secret = getString("secret"),
    algorithm = TotpAlgorithm.valueOf(optString("algorithm", "SHA1")),
    digits = optInt("digits", 6), period = optInt("period", 30)
)

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
private fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
