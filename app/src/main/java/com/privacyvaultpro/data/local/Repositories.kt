package com.privacyvaultpro.data.local

import android.content.Context
import android.net.Uri
import com.privacyvaultpro.domain.AppSettings
import com.privacyvaultpro.domain.AuthenticatorAccount
import com.privacyvaultpro.domain.PasswordEntry
import com.privacyvaultpro.domain.SecureNote
import com.privacyvaultpro.domain.ThemeMode
import com.privacyvaultpro.domain.VaultFile
import com.privacyvaultpro.domain.VaultPhoto
import com.privacyvaultpro.security.CipherPayload
import com.privacyvaultpro.security.CryptoManager
import com.privacyvaultpro.security.PasswordHashing
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PasswordRepository @Inject constructor(
    private val dao: PasswordDao,
    private val crypto: CryptoManager
) {
    val entries: Flow<List<PasswordEntry>> = dao.observeAll().map { list -> list.map { it.toDomain(crypto) } }
    suspend fun getAll(): List<PasswordEntry> = dao.getAll().map { it.toDomain(crypto) }
    suspend fun save(entry: PasswordEntry): Long = dao.upsert(entry.copy(updatedAt = System.currentTimeMillis()).toEntity(crypto))
    suspend fun delete(id: Long) = dao.delete(id)
    suspend fun duplicate(entry: PasswordEntry) = save(entry.copy(id = 0, website = "${entry.website} Copy", favorite = false))
}

@Singleton
class NotesRepository @Inject constructor(private val dao: NoteDao, private val crypto: CryptoManager) {
    val notes: Flow<List<SecureNote>> = dao.observeAll().map { list -> list.map { it.toDomain(crypto) } }
    suspend fun getAll(): List<SecureNote> = dao.getAll().map { it.toDomain(crypto) }
    suspend fun save(note: SecureNote): Long = dao.upsert(note.copy(updatedAt = System.currentTimeMillis()).toEntity(crypto))
    suspend fun delete(id: Long) = dao.delete(id)
}

@Singleton
class VaultRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileDao: VaultFileDao,
    private val photoDao: VaultPhotoDao,
    private val crypto: CryptoManager
) {
    val files: Flow<List<VaultFile>> = fileDao.observeAll().map { list -> list.map { it.toDomain(crypto) } }
    val photos: Flow<List<VaultPhoto>> = photoDao.observeAll().map { list -> list.map { it.toDomain(crypto) } }
    suspend fun getFiles(): List<VaultFile> = fileDao.getAll().map { it.toDomain(crypto) }
    suspend fun getPhotos(): List<VaultPhoto> = photoDao.getAll().map { it.toDomain(crypto) }

    suspend fun importFile(uri: Uri, displayName: String, mimeType: String, category: String): Long = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Unable to open file")
        val encrypted = crypto.encrypt(bytes, displayName.toByteArray())
        val vaultDir = File(context.filesDir, "vault/files").apply { mkdirs() }
        val file = File(vaultDir, "${System.nanoTime()}.pvp")
        file.writeBytes(encrypted.iv + encrypted.ciphertext)
        fileDao.upsert(VaultFile(displayName = displayName, encryptedPath = file.absolutePath, mimeType = mimeType, sizeBytes = bytes.size.toLong(), category = category).toEntity(crypto))
    }

    suspend fun importPhoto(uri: Uri, displayName: String, album: String, mimeType: String): Long = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Unable to open photo")
        val encrypted = crypto.encrypt(bytes, displayName.toByteArray())
        val vaultDir = File(context.filesDir, "vault/photos").apply { mkdirs() }
        val file = File(vaultDir, "${System.nanoTime()}.pvp")
        file.writeBytes(encrypted.iv + encrypted.ciphertext)
        photoDao.upsert(VaultPhoto(displayName = displayName, encryptedPath = file.absolutePath, album = album, mimeType = mimeType).toEntity(crypto))
    }

    suspend fun exportEncryptedFile(path: String, displayName: String): ByteArray = withContext(Dispatchers.IO) {
        val data = File(path).readBytes()
        require(data.size > 12) { "Vault file is corrupt" }
        crypto.decrypt(CipherPayload(data.copyOfRange(0, 12), data.copyOfRange(12, data.size)), displayName.toByteArray())
    }
}

@Singleton
class AuthenticatorRepository @Inject constructor(private val dao: AuthenticatorDao, private val crypto: CryptoManager) {
    val accounts: Flow<List<AuthenticatorAccount>> = dao.observeAll().map { list -> list.map { it.toDomain(crypto) } }
    suspend fun getAll(): List<AuthenticatorAccount> = dao.getAll().map { it.toDomain(crypto) }
    suspend fun save(account: AuthenticatorAccount): Long = dao.upsert(account.toEntity(crypto))
    suspend fun delete(id: Long) = dao.delete(id)
}

@Singleton
class SettingsRepository @Inject constructor(private val dao: SettingsDao) {
    suspend fun settings(): AppSettings {
        val map = dao.getAll().associate { it.key to it.value.toString(StandardCharsets.UTF_8) }
        return AppSettings(
            masterPasswordSet = map["master_set"].toBoolean(),
            pinSet = map["pin_set"].toBoolean(),
            biometricsEnabled = map["biometrics"].toBoolean(),
            screenshotProtection = map["screenshots"]?.toBooleanStrictOrNull() ?: true,
            lockOnBackground = map["lock_background"]?.toBooleanStrictOrNull() ?: true,
            autoLockMinutes = map["auto_lock"]?.toIntOrNull() ?: 5,
            themeMode = map["theme"]?.let { ThemeMode.valueOf(it) } ?: ThemeMode.DARK,
            backupEnabled = map["backup_enabled"].toBoolean()
        )
    }

    suspend fun save(settings: AppSettings) {
        put("master_set", settings.masterPasswordSet.toString())
        put("pin_set", settings.pinSet.toString())
        put("biometrics", settings.biometricsEnabled.toString())
        put("screenshots", settings.screenshotProtection.toString())
        put("lock_background", settings.lockOnBackground.toString())
        put("auto_lock", settings.autoLockMinutes.toString())
        put("theme", settings.themeMode.name)
        put("backup_enabled", settings.backupEnabled.toString())
    }

    suspend fun setMasterPassword(password: CharArray) {
        val salt = PasswordHashing.newSalt()
        val hash = PasswordHashing.hash(password, salt)
        put("master_salt", salt.toHex())
        put("master_hash", hash.toHex())
        put("master_set", "true")
    }

    suspend fun setPin(pin: CharArray) {
        val salt = PasswordHashing.newSalt()
        val hash = PasswordHashing.hash(pin, salt)
        put("pin_salt", salt.toHex())
        put("pin_hash", hash.toHex())
        put("pin_set", "true")
    }

    suspend fun verifyMasterPassword(password: CharArray): Boolean {
        val salt = dao.get("master_salt")?.value?.toString(StandardCharsets.UTF_8)?.hexToBytes() ?: return false
        val expected = dao.get("master_hash")?.value?.toString(StandardCharsets.UTF_8)?.hexToBytes() ?: return false
        return PasswordHashing.constantTimeEquals(PasswordHashing.hash(password, salt), expected)
    }

    suspend fun verifyPin(pin: CharArray): Boolean {
        val salt = dao.get("pin_salt")?.value?.toString(StandardCharsets.UTF_8)?.hexToBytes() ?: return false
        val expected = dao.get("pin_hash")?.value?.toString(StandardCharsets.UTF_8)?.hexToBytes() ?: return false
        return PasswordHashing.constantTimeEquals(PasswordHashing.hash(pin, salt), expected)
    }

    private suspend fun put(key: String, value: String) = dao.put(SettingEntity(key, value.toByteArray(StandardCharsets.UTF_8)))
}

fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
fun String.hexToBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()

fun AppSettings.toJson(): JSONObject = JSONObject()
    .put("masterPasswordSet", masterPasswordSet)
    .put("pinSet", pinSet)
    .put("biometricsEnabled", biometricsEnabled)
    .put("screenshotProtection", screenshotProtection)
    .put("lockOnBackground", lockOnBackground)
    .put("autoLockMinutes", autoLockMinutes)
    .put("themeMode", themeMode.name)
    .put("backupEnabled", backupEnabled)
