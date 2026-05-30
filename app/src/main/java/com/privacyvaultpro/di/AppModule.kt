package com.privacyvaultpro.di

import android.content.Context
import androidx.room.Room
import com.privacyvaultpro.data.local.AuthenticatorDao
import com.privacyvaultpro.data.local.NoteDao
import com.privacyvaultpro.data.local.PasswordDao
import com.privacyvaultpro.data.local.PrivacyVaultDatabase
import com.privacyvaultpro.data.local.SettingsDao
import com.privacyvaultpro.data.local.VaultFileDao
import com.privacyvaultpro.data.local.VaultPhotoDao
import com.privacyvaultpro.security.CryptoManager
import com.privacyvaultpro.security.KeystoreCryptoManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CryptoModule {
    @Binds
    @Singleton
    abstract fun bindCryptoManager(impl: KeystoreCryptoManager): CryptoManager
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PrivacyVaultDatabase =
        Room.databaseBuilder(context, PrivacyVaultDatabase::class.java, "privacy_vault_pro.db")
            .build()

    @Provides fun providePasswordDao(db: PrivacyVaultDatabase): PasswordDao = db.passwordDao()
    @Provides fun provideNoteDao(db: PrivacyVaultDatabase): NoteDao = db.noteDao()
    @Provides fun provideFileDao(db: PrivacyVaultDatabase): VaultFileDao = db.fileDao()
    @Provides fun providePhotoDao(db: PrivacyVaultDatabase): VaultPhotoDao = db.photoDao()
    @Provides fun provideAuthenticatorDao(db: PrivacyVaultDatabase): AuthenticatorDao = db.authenticatorDao()
    @Provides fun provideSettingsDao(db: PrivacyVaultDatabase): SettingsDao = db.settingsDao()
}
