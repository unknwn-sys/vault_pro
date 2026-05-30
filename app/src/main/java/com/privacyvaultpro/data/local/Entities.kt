package com.privacyvaultpro.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "passwords")
data class PasswordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val websiteIv: ByteArray,
    val website: ByteArray,
    val usernameIv: ByteArray,
    val username: ByteArray,
    val passwordIv: ByteArray,
    val password: ByteArray,
    val emailIv: ByteArray,
    val email: ByteArray,
    val notesIv: ByteArray,
    val notes: ByteArray,
    val tags: String,
    val category: String,
    val favorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val historyIv: ByteArray,
    val history: ByteArray
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titleIv: ByteArray,
    val title: ByteArray,
    val contentIv: ByteArray,
    val content: ByteArray,
    val category: String,
    val tags: String,
    val favorite: Boolean,
    val archived: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "vault_files")
data class VaultFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameIv: ByteArray,
    val displayName: ByteArray,
    val encryptedPath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val category: String,
    val createdAt: Long
)

@Entity(tableName = "vault_photos")
data class VaultPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameIv: ByteArray,
    val displayName: ByteArray,
    val encryptedPath: String,
    val album: String,
    val mimeType: String,
    val createdAt: Long,
    val deleted: Boolean
)

@Entity(tableName = "authenticator_accounts")
data class AuthenticatorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val issuerIv: ByteArray,
    val issuer: ByteArray,
    val labelIv: ByteArray,
    val label: ByteArray,
    val secretIv: ByteArray,
    val secret: ByteArray,
    val algorithm: String,
    val digits: Int,
    val period: Int,
    val createdAt: Long
)

@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val key: String,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB) val value: ByteArray
)

@Dao
interface PasswordDao {
    @Query("SELECT * FROM passwords ORDER BY favorite DESC, updatedAt DESC")
    fun observeAll(): Flow<List<PasswordEntity>>

    @Query("SELECT * FROM passwords")
    suspend fun getAll(): List<PasswordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PasswordEntity): Long

    @Query("DELETE FROM passwords WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY favorite DESC, updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAll(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NoteEntity): Long

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface VaultFileDao {
    @Query("SELECT * FROM vault_files ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VaultFileEntity>>

    @Query("SELECT * FROM vault_files")
    suspend fun getAll(): List<VaultFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VaultFileEntity): Long

    @Query("DELETE FROM vault_files WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface VaultPhotoDao {
    @Query("SELECT * FROM vault_photos WHERE deleted = 0 ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VaultPhotoEntity>>

    @Query("SELECT * FROM vault_photos")
    suspend fun getAll(): List<VaultPhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VaultPhotoEntity): Long
}

@Dao
interface AuthenticatorDao {
    @Query("SELECT * FROM authenticator_accounts ORDER BY issuer, label")
    fun observeAll(): Flow<List<AuthenticatorEntity>>

    @Query("SELECT * FROM authenticator_accounts")
    suspend fun getAll(): List<AuthenticatorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AuthenticatorEntity): Long

    @Query("DELETE FROM authenticator_accounts WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE key = :key")
    suspend fun get(key: String): SettingEntity?

    @Query("SELECT * FROM settings")
    suspend fun getAll(): List<SettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: SettingEntity)
}

class Converters {
    @TypeConverter fun fromBoolean(value: Boolean): Int = if (value) 1 else 0
    @TypeConverter fun toBoolean(value: Int): Boolean = value != 0
}

@Database(
    entities = [
        PasswordEntity::class,
        NoteEntity::class,
        VaultFileEntity::class,
        VaultPhotoEntity::class,
        AuthenticatorEntity::class,
        SettingEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class PrivacyVaultDatabase : RoomDatabase() {
    abstract fun passwordDao(): PasswordDao
    abstract fun noteDao(): NoteDao
    abstract fun fileDao(): VaultFileDao
    abstract fun photoDao(): VaultPhotoDao
    abstract fun authenticatorDao(): AuthenticatorDao
    abstract fun settingsDao(): SettingsDao
}
