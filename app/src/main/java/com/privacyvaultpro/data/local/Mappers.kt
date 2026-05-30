package com.privacyvaultpro.data.local

import com.privacyvaultpro.domain.AuthenticatorAccount
import com.privacyvaultpro.domain.PasswordEntry
import com.privacyvaultpro.domain.SecureNote
import com.privacyvaultpro.domain.TotpAlgorithm
import com.privacyvaultpro.domain.VaultFile
import com.privacyvaultpro.domain.VaultPhoto
import com.privacyvaultpro.security.CipherPayload
import com.privacyvaultpro.security.CryptoManager
import org.json.JSONArray
import java.nio.charset.StandardCharsets

private fun CryptoManager.enc(text: String, aad: String): Pair<ByteArray, ByteArray> {
    val payload = encrypt(text.toByteArray(StandardCharsets.UTF_8), aad.toByteArray())
    return payload.iv to payload.ciphertext
}

private fun CryptoManager.dec(iv: ByteArray, data: ByteArray, aad: String): String =
    decrypt(CipherPayload(iv, data), aad.toByteArray()).toString(StandardCharsets.UTF_8)

fun PasswordEntry.toEntity(crypto: CryptoManager): PasswordEntity {
    val website = crypto.enc(website, "password.website")
    val username = crypto.enc(username, "password.username")
    val password = crypto.enc(password, "password.password")
    val email = crypto.enc(email, "password.email")
    val notes = crypto.enc(notes, "password.notes")
    val history = crypto.enc(JSONArray(passwordHistory).toString(), "password.history")
    return PasswordEntity(
        id, website.first, website.second, username.first, username.second, password.first, password.second,
        email.first, email.second, notes.first, notes.second, tags, category, favorite, createdAt, updatedAt,
        history.first, history.second
    )
}

fun PasswordEntity.toDomain(crypto: CryptoManager): PasswordEntry {
    val rawHistory = crypto.dec(historyIv, history, "password.history")
    return PasswordEntry(
        id = id,
        website = crypto.dec(websiteIv, website, "password.website"),
        username = crypto.dec(usernameIv, username, "password.username"),
        password = crypto.dec(passwordIv, password, "password.password"),
        email = crypto.dec(emailIv, email, "password.email"),
        notes = crypto.dec(notesIv, notes, "password.notes"),
        tags = tags,
        category = category,
        favorite = favorite,
        createdAt = createdAt,
        updatedAt = updatedAt,
        passwordHistory = List(JSONArray(rawHistory).length()) { i -> JSONArray(rawHistory).getString(i) }
    )
}

fun SecureNote.toEntity(crypto: CryptoManager): NoteEntity {
    val title = crypto.enc(title, "note.title")
    val content = crypto.enc(content, "note.content")
    return NoteEntity(id, title.first, title.second, content.first, content.second, category, tags, favorite, archived, createdAt, updatedAt)
}

fun NoteEntity.toDomain(crypto: CryptoManager): SecureNote = SecureNote(
    id, crypto.dec(titleIv, title, "note.title"), crypto.dec(contentIv, content, "note.content"),
    category, tags, favorite, archived, createdAt, updatedAt
)

fun VaultFile.toEntity(crypto: CryptoManager): VaultFileEntity {
    val name = crypto.enc(displayName, "file.name")
    return VaultFileEntity(id, name.first, name.second, encryptedPath, mimeType, sizeBytes, category, createdAt)
}

fun VaultFileEntity.toDomain(crypto: CryptoManager): VaultFile =
    VaultFile(id, crypto.dec(nameIv, displayName, "file.name"), encryptedPath, mimeType, sizeBytes, category, createdAt)

fun VaultPhoto.toEntity(crypto: CryptoManager): VaultPhotoEntity {
    val name = crypto.enc(displayName, "photo.name")
    return VaultPhotoEntity(id, name.first, name.second, encryptedPath, album, mimeType, createdAt, deleted)
}

fun VaultPhotoEntity.toDomain(crypto: CryptoManager): VaultPhoto =
    VaultPhoto(id, crypto.dec(nameIv, displayName, "photo.name"), encryptedPath, album, mimeType, createdAt, deleted)

fun AuthenticatorAccount.toEntity(crypto: CryptoManager): AuthenticatorEntity {
    val issuer = crypto.enc(issuer, "totp.issuer")
    val label = crypto.enc(label, "totp.label")
    val secret = crypto.enc(secret, "totp.secret")
    return AuthenticatorEntity(id, issuer.first, issuer.second, label.first, label.second, secret.first, secret.second, algorithm.name, digits, period, createdAt)
}

fun AuthenticatorEntity.toDomain(crypto: CryptoManager): AuthenticatorAccount = AuthenticatorAccount(
    id,
    crypto.dec(issuerIv, issuer, "totp.issuer"),
    crypto.dec(labelIv, label, "totp.label"),
    crypto.dec(secretIv, secret, "totp.secret"),
    TotpAlgorithm.valueOf(algorithm),
    digits,
    period,
    createdAt
)
