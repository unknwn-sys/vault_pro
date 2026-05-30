package com.privacyvaultpro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.privacyvaultpro.domain.AppSettings
import com.privacyvaultpro.domain.AuthenticatorAccount
import com.privacyvaultpro.domain.PasswordEntry
import com.privacyvaultpro.domain.PasswordStrengthAnalyzer
import com.privacyvaultpro.domain.SecureNote
import com.privacyvaultpro.domain.ThemeMode
import com.privacyvaultpro.totp.TotpGenerator
import com.privacyvaultpro.viewmodel.AppUiState
import com.privacyvaultpro.viewmodel.AppViewModel
import com.privacyvaultpro.viewmodel.VaultUiState
import com.privacyvaultpro.viewmodel.VaultViewModel
import kotlinx.coroutines.delay

@Composable
fun SplashScreen() {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text("Privacy Vault Pro", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        CircularProgressIndicator()
    }
}

@Composable
fun OnboardingScreen(app: AppViewModel) {
    var master by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var biometrics by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Create your vault", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Everything stays offline and encrypted on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(master, { master = it }, label = { Text("Master password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(12) }, label = { Text("Backup PIN") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
            Text("Enable biometrics", modifier = Modifier.weight(1f))
            Switch(checked = biometrics, onCheckedChange = { biometrics = it })
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = { app.completeOnboarding(master, pin, biometrics) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Save, null)
            Spacer(Modifier.width(8.dp))
            Text("Initialize Secure Storage")
        }
    }
}

@Composable
fun UnlockScreen(app: AppViewModel, state: AppUiState) {
    var secret by remember { mutableStateOf("") }
    var pinMode by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.primary)
        Text("Vault locked", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(secret, { secret = it }, label = { Text(if (pinMode) "PIN" else "Master password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        state.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(12.dp))
        Button(onClick = { app.authenticate(secret, pinMode) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.LockOpen, null)
            Spacer(Modifier.width(8.dp))
            Text("Unlock")
        }
        TextButton(onClick = { pinMode = !pinMode }) { Text(if (pinMode) "Use master password" else "Use PIN") }
        if (state.biometricsEnabled) TextButton(onClick = { app.biometricUnlock() }) { Text("Unlock with device biometrics") }
    }
}

@Composable
fun DashboardScreen(padding: PaddingValues, state: VaultUiState, nav: NavHostController, app: AppViewModel) {
    Screen(padding) {
        Header("Security Dashboard", "Offline personal security suite")
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Security Score", style = MaterialTheme.typography.titleMedium)
                Text("${state.securityScore}/100", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(progress = { state.securityScore / 100f }, modifier = Modifier.fillMaxWidth())
            }
        }
        StatGrid(state)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { nav.navigate("passwords") }) { Text("Add Password") }
            Button(onClick = { nav.navigate("backup") }) { Text("Backup") }
            IconButton(onClick = { app.lock() }) { Icon(Icons.Outlined.Lock, "Lock") }
        }
    }
}

@Composable
private fun StatGrid(state: VaultUiState) {
    val stats = listOf(
        "Passwords" to state.passwords.size,
        "Weak" to state.weakPasswordCount,
        "Strong" to state.strongPasswordCount,
        "Notes" to state.notes.size,
        "Files" to state.files.size,
        "Photos" to state.photos.size,
        "Codes" to state.authenticators.size
    )
    LazyVerticalGrid(columns = GridCells.Adaptive(140.dp), modifier = Modifier.height(220.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(stats) { (label, value) ->
            Card { Column(Modifier.padding(16.dp)) { Text(label); Text("$value", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) } }
        }
    }
}

@Composable
fun PasswordsScreen(padding: PaddingValues, state: VaultUiState, vm: VaultViewModel) {
    var editing by remember { mutableStateOf<PasswordEntry?>(null) }
    Scaffold(
        floatingActionButton = { ExtendedFloatingActionButton(onClick = { editing = PasswordEntry(website = "", username = "", password = "") }, icon = { Icon(Icons.Outlined.Add, null) }, text = { Text("Add") }) }
    ) { inner ->
        Screen(PaddingValues(top = padding.calculateTopPadding() + inner.calculateTopPadding(), bottom = padding.calculateBottomPadding() + inner.calculateBottomPadding())) {
            Header("Password Manager", "Encrypted credentials, generator, strength checks")
            Search(state.search, vm::search)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.passwords.filter { it.website.contains(state.search, true) || it.username.contains(state.search, true) }) { entry ->
                    val analysis = PasswordStrengthAnalyzer.analyze(entry.password)
                    SecretListItem(entry.website, entry.username, "${analysis.label} • ${entry.category}", entry.password, onEdit = { editing = entry }, onDelete = { vm.deletePassword(entry.id) }, onDuplicate = { vm.duplicatePassword(entry) })
                }
            }
        }
    }
    editing?.let { PasswordDialog(it, vm, onClose = { editing = null }) }
}

@Composable
fun NotesScreen(padding: PaddingValues, state: VaultUiState, vm: VaultViewModel) {
    var editing by remember { mutableStateOf<SecureNote?>(null) }
    Scaffold(floatingActionButton = { ExtendedFloatingActionButton(onClick = { editing = SecureNote(title = "", content = "") }, icon = { Icon(Icons.Outlined.Add, null) }, text = { Text("Add") }) }) { inner ->
        Screen(PaddingValues(top = padding.calculateTopPadding() + inner.calculateTopPadding(), bottom = padding.calculateBottomPadding() + inner.calculateBottomPadding())) {
            Header("Secure Notes", "Encrypted notes, favorites, archive")
            Search(state.search, vm::search)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.notes.filter { it.title.contains(state.search, true) || it.content.contains(state.search, true) }) { note ->
                    ListCard(note.title, note.category, note.content.take(96), onClick = { editing = note }, onDelete = { vm.deleteNote(note.id) })
                }
            }
        }
    }
    editing?.let { NoteDialog(it, vm, onClose = { editing = null }) }
}

@Composable
fun FileVaultScreen(padding: PaddingValues, state: VaultUiState) {
    Screen(padding) {
        Header("Secure File Vault", "Encrypted PDF, TXT, DOCX, ZIP, CSV, JSON and other files")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.files) { file -> ListCard(file.displayName, file.category, "${file.mimeType} • ${file.sizeBytes} bytes") }
        }
    }
}

@Composable
fun PhotoVaultScreen(padding: PaddingValues, state: VaultUiState) {
    Screen(padding) {
        Header("Secure Photo Vault", "Encrypted gallery with album support")
        LazyVerticalGrid(columns = GridCells.Adaptive(150.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.photos) { photo -> Card { Column(Modifier.padding(16.dp)) { Text(photo.displayName, fontWeight = FontWeight.Bold); Text(photo.album) } } }
        }
    }
}

@Composable
fun AuthScreen(padding: PaddingValues, state: VaultUiState, vm: VaultViewModel) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var showAdd by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    Scaffold(floatingActionButton = { ExtendedFloatingActionButton(onClick = { showAdd = true }, icon = { Icon(Icons.Outlined.Add, null) }, text = { Text("Add") }) }) { inner ->
        Screen(PaddingValues(top = padding.calculateTopPadding() + inner.calculateTopPadding(), bottom = padding.calculateBottomPadding() + inner.calculateBottomPadding())) {
            Header("Offline Authenticator", "RFC 6238 TOTP without network access")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.authenticators) { account ->
                    val code = TotpGenerator.code(account.secret, now, account.period, account.digits, account.algorithm)
                    ListCard("${account.issuer} • ${account.label}", "${TotpGenerator.remainingSeconds(now, account.period)}s", code, onDelete = { vm.deleteAuthenticator(account.id) })
                }
            }
        }
    }
    if (showAdd) AuthDialog(vm) { showAdd = false }
}

@Composable
fun BackupScreen(padding: PaddingValues, state: VaultUiState, vm: VaultViewModel) {
    var passphrase by remember { mutableStateOf("") }
    var exported by remember { mutableStateOf("") }
    Screen(padding) {
        Header("Encrypted Backup", "Single offline backup file with integrity checking")
        OutlinedTextField(passphrase, { passphrase = it }, label = { Text("Backup passphrase") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.exportBackup(passphrase) { exported = it.decodeToString() } }) { Icon(Icons.Outlined.Download, null); Spacer(Modifier.width(8.dp)); Text("Export") }
            Button(onClick = { vm.restoreBackup(exported.encodeToByteArray(), passphrase) }, enabled = exported.isNotBlank()) { Icon(Icons.Outlined.Upload, null); Spacer(Modifier.width(8.dp)); Text("Restore") }
        }
        state.backupMessage?.let { Text(it) }
        if (exported.isNotBlank()) OutlinedTextField(exported, { exported = it }, label = { Text("Encrypted backup data") }, modifier = Modifier.fillMaxWidth().height(220.dp))
    }
}

@Composable
fun SettingsScreen(padding: PaddingValues, state: AppUiState, app: AppViewModel, onBackup: () -> Unit) {
    var autoLock by remember(state.autoLockMinutes) { mutableIntStateOf(state.autoLockMinutes) }
    Screen(padding) {
        Header("Settings", "Security, privacy, theme and backup")
        SettingSwitch("Screenshot protection", state.screenshotProtection) {
            app.saveSettings(state.toSettings().copy(screenshotProtection = it))
        }
        SettingSwitch("Lock in background", state.lockOnBackground) {
            app.saveSettings(state.toSettings().copy(lockOnBackground = it))
        }
        Text("Auto-lock: $autoLock minutes")
        Slider(value = autoLock.toFloat(), onValueChange = { autoLock = it.toInt().coerceIn(1, 30) }, onValueChangeFinished = { app.saveSettings(state.toSettings().copy(autoLockMinutes = autoLock)) }, valueRange = 1f..30f, steps = 28)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                AssistChip(onClick = { app.saveSettings(state.toSettings().copy(themeMode = mode)) }, label = { Text(mode.name.lowercase().replaceFirstChar(Char::uppercase)) })
            }
        }
        Button(onClick = onBackup) { Text("Backup and Restore") }
        Button(onClick = { app.lock() }) { Icon(Icons.Outlined.Lock, null); Spacer(Modifier.width(8.dp)); Text("Lock now") }
    }
}

@Composable
private fun PasswordDialog(entry: PasswordEntry, vm: VaultViewModel, onClose: () -> Unit) {
    var website by remember { mutableStateOf(entry.website) }
    var username by remember { mutableStateOf(entry.username) }
    var password by remember { mutableStateOf(entry.password) }
    var notes by remember { mutableStateOf(entry.notes) }
    var length by remember { mutableIntStateOf(20) }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = { vm.savePassword(entry.copy(website = website, username = username, password = password, notes = notes, passwordHistory = entry.passwordHistory + entry.password)); onClose() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
        title = { Text("Password Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(website, { website = it }, label = { Text("Website") })
                OutlinedTextField(username, { username = it }, label = { Text("Username") })
                OutlinedTextField(password, { password = it }, label = { Text("Password") })
                Text("Generator length: $length")
                Slider(length.toFloat(), { length = it.toInt() }, valueRange = 8f..128f)
                Button(onClick = { password = com.privacyvaultpro.domain.PasswordGenerator.generate(length, true, true, true, true) }) { Icon(Icons.Outlined.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Generate") }
                Text("Strength: ${PasswordStrengthAnalyzer.analyze(password).label}")
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") })
            }
        }
    )
}

@Composable
private fun NoteDialog(note: SecureNote, vm: VaultViewModel, onClose: () -> Unit) {
    var title by remember { mutableStateOf(note.title) }
    var content by remember { mutableStateOf(note.content) }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = { vm.saveNote(note.copy(title = title, content = content)); onClose() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
        title = { Text("Secure Note") },
        text = { Column { OutlinedTextField(title, { title = it }, label = { Text("Title") }); OutlinedTextField(content, { content = it }, label = { Text("Content") }, minLines = 5) } }
    )
}

@Composable
private fun AuthDialog(vm: VaultViewModel, onClose: () -> Unit) {
    var issuer by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = { vm.saveAuthenticator(AuthenticatorAccount(issuer = issuer, label = label, secret = secret)); onClose() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
        title = { Text("Authenticator Account") },
        text = { Column { OutlinedTextField(issuer, { issuer = it }, label = { Text("Issuer") }); OutlinedTextField(label, { label = it }, label = { Text("Label") }); OutlinedTextField(secret, { secret = it.uppercase() }, label = { Text("Base32 secret") }) } }
    )
}

@Composable
private fun SecretListItem(title: String, subtitle: String, meta: String, secret: String, onEdit: () -> Unit, onDelete: () -> Unit, onDuplicate: () -> Unit) {
    var revealed by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    Card(onClick = onEdit) {
        ListItem(
            headlineContent = { Text(title, fontWeight = FontWeight.Bold) },
            supportingContent = { Text("$subtitle\n$meta\n${if (revealed) secret else "••••••••••••"}") },
            trailingContent = {
                Row {
                    IconButton(onClick = { clipboard.setText(AnnotatedString(secret)) }) { Icon(Icons.Outlined.ContentCopy, "Copy") }
                    IconButton(onClick = { revealed = !revealed }) { Icon(if (revealed) Icons.Outlined.Lock else Icons.Outlined.LockOpen, "Reveal") }
                    IconButton(onClick = onDuplicate) { Icon(Icons.Outlined.Add, "Duplicate") }
                    IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Delete") }
                }
            }
        )
    }
}

@Composable
private fun ListCard(title: String, subtitle: String, body: String, onClick: (() -> Unit)? = null, onDelete: (() -> Unit)? = null) {
    Card(onClick = { onClick?.invoke() }) {
        ListItem(
            headlineContent = { Text(title, fontWeight = FontWeight.Bold) },
            supportingContent = { Text("$subtitle\n$body") },
            trailingContent = { if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, "Delete") } }
        )
    }
}

@Composable
private fun Search(value: String, onValueChange: (String) -> Unit) =
    OutlinedTextField(value, onValueChange, label = { Text("Search") }, modifier = Modifier.fillMaxWidth())

@Composable
private fun Header(title: String, subtitle: String) {
    Column {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Screen(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

private fun AppUiState.toSettings(): AppSettings = AppSettings(
    masterPasswordSet = masterPasswordSet,
    pinSet = pinSet,
    biometricsEnabled = biometricsEnabled,
    screenshotProtection = screenshotProtection,
    lockOnBackground = lockOnBackground,
    autoLockMinutes = autoLockMinutes,
    themeMode = themeMode
)
