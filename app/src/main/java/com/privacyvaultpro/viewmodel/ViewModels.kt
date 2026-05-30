package com.privacyvaultpro.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.privacyvaultpro.backup.BackupManager
import com.privacyvaultpro.data.local.AuthenticatorRepository
import com.privacyvaultpro.data.local.NotesRepository
import com.privacyvaultpro.data.local.PasswordRepository
import com.privacyvaultpro.data.local.SettingsRepository
import com.privacyvaultpro.data.local.VaultRepository
import com.privacyvaultpro.domain.AppSettings
import com.privacyvaultpro.domain.AuthenticatorAccount
import com.privacyvaultpro.domain.PasswordEntry
import com.privacyvaultpro.domain.PasswordGenerator
import com.privacyvaultpro.domain.PasswordStrengthAnalyzer
import com.privacyvaultpro.domain.SecureNote
import com.privacyvaultpro.domain.StrengthLabel
import com.privacyvaultpro.domain.ThemeMode
import com.privacyvaultpro.domain.TotpAlgorithm
import com.privacyvaultpro.domain.VaultFile
import com.privacyvaultpro.domain.VaultPhoto
import com.privacyvaultpro.domain.securityScore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppUiState(
    val initialized: Boolean = false,
    val locked: Boolean = true,
    val authenticated: Boolean = false,
    val masterPasswordSet: Boolean = false,
    val pinSet: Boolean = false,
    val biometricsEnabled: Boolean = false,
    val screenshotProtection: Boolean = true,
    val lockOnBackground: Boolean = true,
    val autoLockMinutes: Int = 5,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val message: String? = null
)

@HiltViewModel
class AppViewModel @Inject constructor(private val settingsRepository: SettingsRepository) : ViewModel() {
    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state
    private var lockJob: Job? = null

    init { refresh() }

    fun refresh() = viewModelScope.launch {
        val settings = settingsRepository.settings()
        _state.value = settings.toUiState().copy(initialized = true, locked = settings.masterPasswordSet)
    }

    fun completeOnboarding(master: String, pin: String, biometrics: Boolean) = viewModelScope.launch {
        require(master.length >= 8) { "Master password must be at least 8 characters." }
        require(pin.length >= 4) { "PIN must be at least 4 digits." }
        settingsRepository.setMasterPassword(master.toCharArray())
        settingsRepository.setPin(pin.toCharArray())
        val updated = settingsRepository.settings().copy(biometricsEnabled = biometrics)
        settingsRepository.save(updated)
        _state.value = updated.toUiState().copy(initialized = true, locked = false, authenticated = true)
        scheduleAutoLock()
    }

    fun authenticate(secret: String, isPin: Boolean = false) = viewModelScope.launch {
        val ok = if (isPin) settingsRepository.verifyPin(secret.toCharArray()) else settingsRepository.verifyMasterPassword(secret.toCharArray())
        if (ok) {
            _state.update { it.copy(locked = false, authenticated = true, message = null) }
            scheduleAutoLock()
        } else {
            _state.update { it.copy(message = "Authentication failed") }
        }
    }

    fun biometricUnlock() {
        _state.update { it.copy(locked = false, authenticated = true) }
        scheduleAutoLock()
    }

    fun lock() {
        lockJob?.cancel()
        _state.update { it.copy(locked = true, authenticated = false) }
    }

    fun touchSession() = scheduleAutoLock()

    fun saveSettings(settings: AppSettings) = viewModelScope.launch {
        settingsRepository.save(settings)
        _state.update {
            settings.toUiState().copy(initialized = true, locked = it.locked, authenticated = it.authenticated)
        }
        scheduleAutoLock()
    }

    private fun scheduleAutoLock() {
        lockJob?.cancel()
        val minutes = _state.value.autoLockMinutes.coerceAtLeast(1)
        lockJob = viewModelScope.launch {
            delay(minutes * 60_000L)
            lock()
        }
    }
}

private fun AppSettings.toUiState() = AppUiState(
    masterPasswordSet = masterPasswordSet,
    pinSet = pinSet,
    biometricsEnabled = biometricsEnabled,
    screenshotProtection = screenshotProtection,
    lockOnBackground = lockOnBackground,
    autoLockMinutes = autoLockMinutes,
    themeMode = themeMode
)

data class VaultUiState(
    val passwords: List<PasswordEntry> = emptyList(),
    val notes: List<SecureNote> = emptyList(),
    val files: List<VaultFile> = emptyList(),
    val photos: List<VaultPhoto> = emptyList(),
    val authenticators: List<AuthenticatorAccount> = emptyList(),
    val search: String = "",
    val backupMessage: String? = null,
    val generatedPassword: String = "",
    val securityScore: Int = 0
) {
    val weakPasswordCount = passwords.count { PasswordStrengthAnalyzer.analyze(it.password).label in setOf(StrengthLabel.WEAK, StrengthLabel.FAIR) }
    val strongPasswordCount = passwords.count { PasswordStrengthAnalyzer.analyze(it.password).label in setOf(StrengthLabel.STRONG, StrengthLabel.EXCELLENT) }
}

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val passwordRepository: PasswordRepository,
    private val notesRepository: NotesRepository,
    private val vaultRepository: VaultRepository,
    private val authenticatorRepository: AuthenticatorRepository,
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager
) : ViewModel() {
    private val localState = MutableStateFlow(VaultUiState())
    private val settingsState = MutableStateFlow(AppSettings())

    private data class VaultCollections(
        val passwords: List<PasswordEntry>,
        val notes: List<SecureNote>,
        val files: List<VaultFile>,
        val photos: List<VaultPhoto>
    )

    private val collections = combine(
        passwordRepository.entries,
        notesRepository.notes,
        vaultRepository.files,
        vaultRepository.photos
    ) { passwords, notes, files, photos ->
        VaultCollections(passwords, notes, files, photos)
    }

    val state: StateFlow<VaultUiState> = combine(
        collections,
        authenticatorRepository.accounts,
        localState,
        settingsState
    ) { collections, auth, local, settings ->
        local.copy(
            passwords = collections.passwords,
            notes = collections.notes,
            files = collections.files,
            photos = collections.photos,
            authenticators = auth,
            securityScore = securityScore(collections.passwords, settings, null)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VaultUiState())

    init {
        viewModelScope.launch { settingsState.value = settingsRepository.settings() }
    }

    fun search(query: String) = localState.update { it.copy(search = query) }

    fun savePassword(entry: PasswordEntry) = viewModelScope.launch { passwordRepository.save(entry) }
    fun deletePassword(id: Long) = viewModelScope.launch { passwordRepository.delete(id) }
    fun duplicatePassword(entry: PasswordEntry) = viewModelScope.launch { passwordRepository.duplicate(entry) }

    fun saveNote(note: SecureNote) = viewModelScope.launch { notesRepository.save(note) }
    fun deleteNote(id: Long) = viewModelScope.launch { notesRepository.delete(id) }

    fun saveAuthenticator(account: AuthenticatorAccount) = viewModelScope.launch { authenticatorRepository.save(account) }
    fun deleteAuthenticator(id: Long) = viewModelScope.launch { authenticatorRepository.delete(id) }

    fun generatePassword(length: Int, upper: Boolean, lower: Boolean, numbers: Boolean, symbols: Boolean) {
        localState.update { it.copy(generatedPassword = PasswordGenerator.generate(length, upper, lower, numbers, symbols)) }
    }

    fun exportBackup(passphrase: String, onReady: (ByteArray) -> Unit) = viewModelScope.launch {
        runCatching { backupManager.export(passphrase.toCharArray()) }
            .onSuccess { bytes ->
                localState.update { it.copy(backupMessage = "Encrypted backup created") }
                onReady(bytes)
            }
            .onFailure { error -> localState.update { it.copy(backupMessage = error.message ?: "Backup failed") } }
    }

    fun restoreBackup(bytes: ByteArray, passphrase: String) = viewModelScope.launch {
        runCatching { backupManager.restore(bytes, passphrase.toCharArray()) }
            .onSuccess { localState.update { it.copy(backupMessage = "Backup restored") } }
            .onFailure { error -> localState.update { it.copy(backupMessage = error.message ?: "Restore failed") } }
    }

    fun addSampleSecureData() = viewModelScope.launch {
        if (passwordRepository.getAll().isEmpty()) {
            passwordRepository.save(PasswordEntry(website = "Example Login", username = "private.user", password = PasswordGenerator.generate(20, true, true, true, true), tags = "sample", favorite = true))
            notesRepository.save(SecureNote(title = "Recovery Checklist", content = "Store recovery codes offline and rotate passwords regularly.", favorite = true))
            authenticatorRepository.save(AuthenticatorAccount(issuer = "Vault", label = "offline", secret = "JBSWY3DPEHPK3PXP", algorithm = TotpAlgorithm.SHA1))
        }
    }
}
