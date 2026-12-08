package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CloudSyncState
import com.example.data.model.GallerySortOrder
import com.example.data.model.MediaItemEntity
import com.example.data.model.SyncLogEntity
import com.example.data.model.TimelineGroupingMode
import com.example.data.prefs.GallerySettings
import com.example.ui.CloudSyncUiState
import com.example.ui.components.MediaThumbnailTile
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CornerStyle
import com.example.ui.util.BiometricAuthHelper
import com.example.ui.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    trashedItems: List<MediaItemEntity>,
    gridColumns: Int,
    onBack: () -> Unit,
    onRestoreItem: (MediaItemEntity) -> Unit,
    onDeletePermanently: (MediaItemEntity) -> Unit,
    onEmptyTrash: () -> Unit
) {
    var selectedItem by remember { mutableStateOf<MediaItemEntity?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Sampah")
                        Text(
                            "${trashedItems.size} item • Dihapus otomatis setelah 30 hari",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (trashedItems.isNotEmpty()) {
                        TextButton(onClick = { confirmEmpty = true }) {
                            Text("Kosongkan", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (trashedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Sampah kosong",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(
                    items = trashedItems,
                    key = { it.id },
                    contentType = { if (it.isVideo) "video_tile" else "photo_tile" }
                ) { item ->
                    MediaThumbnailTile(
                        item = item,
                        isSelectionMode = false,
                        isSelected = false,
                        onClick = { selectedItem = item },
                        onLongClick = { selectedItem = item }
                    )
                }
            }
        }
    }

    selectedItem?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedItem = null },
            title = { Text(item.displayName, maxLines = 1) },
            text = {
                Text("Pulihkan media ini kembali ke Galeri atau hapus permanen dari database aplikasi?")
            },
            confirmButton = {
                Button(onClick = {
                    onRestoreItem(item)
                    selectedItem = null
                }) {
                    Icon(Icons.Filled.RestoreFromTrash, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pulihkan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDeletePermanently(item)
                        selectedItem = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hapus Permanen")
                }
            }
        )
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text("Kosongkan Sampah?") },
            text = { Text("Semua ${trashedItems.size} item di Sampah akan dihapus permanen.") },
            confirmButton = {
                Button(
                    onClick = {
                        onEmptyTrash()
                        confirmEmpty = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    hasPin: Boolean,
    isUnlocked: Boolean,
    biometricEnabled: Boolean,
    lockedItems: List<MediaItemEntity>,
    decryptedUriMap: Map<String, String>,
    gridColumns: Int,
    onBack: () -> Unit,
    onSetPin: (String) -> Unit,
    onVerifyPin: (String, (Boolean) -> Unit) -> Unit,
    onUnlockWithBiometric: () -> Unit,
    onLockVault: () -> Unit,
    onMediaClick: (MediaItemEntity) -> Unit,
    onUnlockItem: (MediaItemEntity) -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var actionItem by remember { mutableStateOf<MediaItemEntity?>(null) }
    val biometricAvailable = remember(context) { BiometricAuthHelper.isBiometricAvailable(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Brankas Terkunci")
                        if (isUnlocked) {
                            Text(
                                "${lockedItems.size} file terenkripsi AES-256-GCM",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        onLockVault()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (isUnlocked) {
                        IconButton(onClick = onLockVault) {
                            Icon(Icons.Filled.Lock, contentDescription = "Kunci Brankas")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (!isUnlocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (hasPin) "Masukkan PIN Brankas" else "Buat PIN Brankas Pribadi",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Media di brankas disembunyikan dari linimasa dan dienkripsi menggunakan Android Keystore AES-256-GCM.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = {
                                if (it.length <= 8 && it.all { ch -> ch.isDigit() }) {
                                    pinInput = it
                                    pinError = null
                                }
                            },
                            label = { Text("PIN (4-8 digit)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = pinError != null,
                            supportingText = pinError?.let { msg -> { Text(msg) } },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_pin_input")
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                if (pinInput.length < 4) {
                                    pinError = "PIN minimal 4 digit"
                                    return@Button
                                }
                                if (!hasPin) {
                                    onSetPin(pinInput)
                                    pinInput = ""
                                } else {
                                    onVerifyPin(pinInput) { matched ->
                                        if (matched) pinInput = "" else pinError = "PIN salah. Coba lagi."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("vault_unlock_btn")
                        ) {
                            Text(if (hasPin) "Buka Brankas" else "Simpan PIN & Buka")
                        }

                        if (hasPin && biometricEnabled && biometricAvailable) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    BiometricAuthHelper.authenticate(
                                        context = context,
                                        onSuccess = onUnlockWithBiometric,
                                        onError = { msg -> pinError = msg }
                                    )
                                },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("vault_biometric_btn")
                            ) {
                                Icon(Icons.Filled.Fingerprint, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Buka dengan Biometrik")
                            }
                        }
                    }
                }
            }
        } else if (lockedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Brankas terbuka, belum ada media terkunci. Pilih media di tab Foto lalu tekan Brankas untuk mengenkripsinya di sini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(
                    items = lockedItems,
                    key = { it.id },
                    contentType = { if (it.isVideo) "video_tile" else "photo_tile" }
                ) { item ->
                    MediaThumbnailTile(
                        item = item,
                        displayUriOverride = decryptedUriMap[item.id],
                        isSelectionMode = false,
                        isSelected = false,
                        onClick = { onMediaClick(item) },
                        onLongClick = { actionItem = item }
                    )
                }
            }
        }
    }

    actionItem?.let { item ->
        AlertDialog(
            onDismissRequest = { actionItem = null },
            title = { Text("Dekripsi & Keluarkan?") },
            text = { Text("${item.displayName} akan didekripsi dan dikembalikan ke linimasa utama galeri.") },
            confirmButton = {
                Button(onClick = {
                    onUnlockItem(item)
                    actionItem = null
                }) {
                    Icon(Icons.Filled.LockOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Keluarkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { actionItem = null }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSyncScreen(
    activeMedia: List<MediaItemEntity>,
    syncLogs: List<SyncLogEntity>,
    settings: GallerySettings,
    syncState: CloudSyncUiState,
    onBack: () -> Unit,
    onToggleCompressWebP: (Boolean) -> Unit,
    onStartEncryptedBackup: (passphrase: String) -> Unit,
    onStartEncryptedRestore: (passphrase: String) -> Unit,
    onDismissSyncMessage: () -> Unit
) {
    var passphraseDialogMode by remember { mutableStateOf<String?>(null) }
    var passphrase by remember { mutableStateOf("") }
    var passphraseError by remember { mutableStateOf<String?>(null) }

    val syncedCount = remember(activeMedia) {
        activeMedia.count { it.syncState == CloudSyncState.SYNCED_ARCHIVE }
    }
    val uniqueHashes = remember(activeMedia) {
        activeMedia.mapNotNull { it.sha256Hash.takeIf { h -> h.isNotBlank() } }.toSet().size
    }
    val duplicateFiles = (activeMedia.size - uniqueHashes).coerceAtLeast(0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Integrasi Cloud Aman") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.img_cloud_vault_1796290632221),
                            contentDescription = "Keamanan Cloud",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        )
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Arsip Cloud Terenkripsi AES-256-GCM",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Cadangkan & pulihkan koleksi galeri langsung ke Google Drive, OneDrive, atau folder cloud melalui Android Storage Access Framework dengan deduplikasi SHA-256 tanpa perlu login akun.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (syncState !is CloudSyncUiState.Idle) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when (syncState) {
                                is CloudSyncUiState.Error -> MaterialTheme.colorScheme.errorContainer
                                is CloudSyncUiState.Success -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.primaryContainer
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            when (syncState) {
                                is CloudSyncUiState.Running -> {
                                    Text(
                                        "Memproses (${syncState.current}/${syncState.total}): ${syncState.label}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val progress = if (syncState.total > 0) {
                                        syncState.current.toFloat() / syncState.total.toFloat()
                                    } else 0f
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                is CloudSyncUiState.Success -> {
                                    Text(syncState.message, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(onClick = onDismissSyncMessage) { Text("Tutup") }
                                }
                                is CloudSyncUiState.Error -> {
                                    Text(syncState.message, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(onClick = onDismissSyncMessage) { Text("Tutup") }
                                }
                                CloudSyncUiState.Idle -> Unit
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Statistik & Efisiensi Sync", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatChip("Total Media", "${activeMedia.size}")
                            StatChip("Tersinkron", "$syncedCount")
                            StatChip("Duplikat Dihindari", "$duplicateFiles")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Kompresi WebP Cerdas", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Konversi JPG/PNG ke WebP saat backup cloud (RAW, GIF, SVG, Video tetap asli)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = settings.cloudCompressWebP,
                                onCheckedChange = onToggleCompressWebP
                            )
                        }

                        settings.lastCloudBackupMs?.let { ts ->
                            Text(
                                text = "Cadangan terakhir: ${Formatters.formatDateTime(ts)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            passphrase = ""
                            passphraseError = null
                            passphraseDialogMode = "BACKUP"
                        },
                        enabled = activeMedia.isNotEmpty() && syncState !is CloudSyncUiState.Running,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("cloud_backup_btn")
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cadangkan")
                    }
                    FilledTonalButton(
                        onClick = {
                            passphrase = ""
                            passphraseError = null
                            passphraseDialogMode = "RESTORE"
                        },
                        enabled = syncState !is CloudSyncUiState.Running,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("cloud_restore_btn")
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pulihkan")
                    }
                }
            }

            item {
                Text("Riwayat Aktivitas Cloud", style = MaterialTheme.typography.titleMedium)
            }
            if (syncLogs.isEmpty()) {
                item {
                    Text(
                        "Belum ada riwayat cadangan atau pemulihan cloud.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(syncLogs, key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${if (log.direction == "BACKUP") "Cadangan" else "Pemulihan"} • ${log.archiveName}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "${log.itemCount} item • ${Formatters.formatFileSize(log.totalBytes)} • ${log.summaryNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    Formatters.formatDateTime(log.timestampMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    passphraseDialogMode?.let { mode ->
        AlertDialog(
            onDismissRequest = { passphraseDialogMode = null },
            title = {
                Text(
                    if (mode == "BACKUP") "Kata Sandi Enkripsi Cloud" else "Kata Sandi Dekripsi Arsip"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (mode == "BACKUP") {
                            "Arsip .ogcloud akan dienkripsi dengan AES-256-GCM. Simpan kata sandi ini dengan aman."
                        } else {
                            "Masukkan kata sandi yang digunakan saat membuat arsip .ogcloud."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = {
                            passphrase = it
                            passphraseError = null
                        },
                        label = { Text("Kata sandi (min. 6 karakter)") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = passphraseError != null,
                        supportingText = passphraseError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_passphrase_input")
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (passphrase.length < 6) {
                        passphraseError = "Minimal 6 karakter"
                        return@Button
                    }
                    val pwd = passphrase
                    passphraseDialogMode = null
                    if (mode == "BACKUP") onStartEncryptedBackup(pwd)
                    else onStartEncryptedRestore(pwd)
                }) {
                    Text(if (mode == "BACKUP") "Pilih Tujuan Cloud" else "Pilih File .ogcloud")
                }
            },
            dismissButton = {
                TextButton(onClick = { passphraseDialogMode = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: GallerySettings,
    onBack: () -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectAccentPreset: (AccentPreset) -> Unit,
    onSelectCornerStyle: (CornerStyle) -> Unit,
    onSelectGridColumns: (Int) -> Unit,
    onSelectGroupingMode: (TimelineGroupingMode) -> Unit,
    onSelectSortOrder: (GallerySortOrder) -> Unit,
    onToggleBiometricVault: (Boolean) -> Unit,
    onToggleStripLocationOnShare: (Boolean) -> Unit,
    onToggleShowHiddenAlbums: (Boolean) -> Unit,
    onToggleAutoPurgeTrash: (Boolean) -> Unit,
    onToggleCloudCompressWebP: (Boolean) -> Unit,
    onToggleAutoPlayMotionPhotos: (Boolean) -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan Galeri") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Tampilan & Personalisasi", style = MaterialTheme.typography.titleMedium)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val modes = listOf(
                                AppThemeMode.DARK to "Gelap",
                                AppThemeMode.LIGHT to "Terang",
                                AppThemeMode.SYSTEM to "Sistem"
                            )
                            modes.forEachIndexed { idx, (mode, label) ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, modes.size)
                                ) {
                                    Text(label)
                                }
                            }
                        }

                        Text("Warna Aksen", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AccentPreset.entries) { preset ->
                                FilterChip(
                                    selected = settings.accentPreset == preset,
                                    onClick = { onSelectAccentPreset(preset) },
                                    label = { Text(preset.label) }
                                )
                            }
                        }

                        Text("Bentuk Sudut", style = MaterialTheme.typography.labelMedium)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            CornerStyle.entries.forEachIndexed { idx, style ->
                                SegmentedButton(
                                    selected = settings.cornerStyle == style,
                                    onClick = { onSelectCornerStyle(style) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, CornerStyle.entries.size)
                                ) {
                                    Text(style.label)
                                }
                            }
                        }

                        SettingsSwitchRow(
                            title = "Warna Dinamis (Material You)",
                            subtitle = "Sesuaikan warna aksen dengan wallpaper sistem (Android 12+)",
                            checked = settings.dynamicColor,
                            onCheckedChange = onToggleDynamicColor
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Linimasa, Pengelompokan & Urutan", style = MaterialTheme.typography.titleMedium)
                        Text("Kepadatan Grid (${settings.gridColumns} Kolom)", style = MaterialTheme.typography.labelMedium)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val options = listOf(2, 3, 4, 5, 6)
                            options.forEachIndexed { idx, cols ->
                                SegmentedButton(
                                    selected = settings.gridColumns == cols,
                                    onClick = { onSelectGridColumns(cols) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, options.size)
                                ) {
                                    Text("$cols")
                                }
                            }
                        }

                        Text("Pengelompokan Tanggal", style = MaterialTheme.typography.labelMedium)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            TimelineGroupingMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = settings.groupingMode == mode,
                                    onClick = { onSelectGroupingMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, TimelineGroupingMode.entries.size)
                                ) {
                                    Text(mode.label)
                                }
                            }
                        }

                        Text("Urutan Media", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GallerySortOrder.entries) { order ->
                                FilterChip(
                                    selected = settings.sortOrder == order,
                                    onClick = { onSelectSortOrder(order) },
                                    label = { Text(order.label) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Privasi, Keamanan & Cloud", style = MaterialTheme.typography.titleMedium)
                        SettingsSwitchRow(
                            title = "Buka Brankas dengan Biometrik",
                            subtitle = "Gunakan sidik jari atau wajah selain PIN untuk membuka file terenkripsi AES-256-GCM",
                            checked = settings.biometricVaultEnabled,
                            onCheckedChange = onToggleBiometricVault
                        )
                        SettingsSwitchRow(
                            title = "Hapus Data Lokasi GPS Saat Berbagi",
                            subtitle = "Bersihkan koordinat EXIF lokasi otomatis setiap kali membagikan foto",
                            checked = settings.stripLocationOnShare,
                            onCheckedChange = onToggleStripLocationOnShare
                        )
                        SettingsSwitchRow(
                            title = "Putar Otomatis Motion Photo",
                            subtitle = "Putar klip gerak otomatis saat membuka Motion Photo di penampil",
                            checked = settings.autoPlayMotionPhotos,
                            onCheckedChange = onToggleAutoPlayMotionPhotos
                        )
                        SettingsSwitchRow(
                            title = "Tampilkan Album Tersembunyi",
                            subtitle = "Tampilkan album yang disembunyikan di daftar Album & linimasa",
                            checked = settings.showHiddenAlbums,
                            onCheckedChange = onToggleShowHiddenAlbums
                        )
                        SettingsSwitchRow(
                            title = "Hapus Sampah Otomatis (30 Hari)",
                            subtitle = "Bersihkan item sampah yang lebih lama dari 30 hari",
                            checked = settings.autoPurgeTrash,
                            onCheckedChange = onToggleAutoPurgeTrash
                        )
                        SettingsSwitchRow(
                            title = "Optimasi WebP saat Cadangan Cloud",
                            subtitle = "Hemat kuota & ruang penyimpanan hingga 40% tanpa kehilangan kualitas visual",
                            checked = settings.cloudCompressWebP,
                            onCheckedChange = onToggleCloudCompressWebP
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Format & Fitur yang Didukung", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "• Gambar: JPEG, PNG, WebP (Statis & Animasi), GIF Animasi, HEIC/HEIF, SVG Vektor, Motion Photo, RAW/DNG\n• Video: MP4, MKV, MOV, WebM, 3GP (ExoPlayer & Media3 Transformer)\n• Kecerdasan: ML Kit Deteksi Wajah, Objek, OCR Teks, Duplikat SHA-256 & Skor Ketajaman\n• Keamanan: Brankas AES-256-GCM Keystore + Biometrik + Penghapusan GPS EXIF",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
