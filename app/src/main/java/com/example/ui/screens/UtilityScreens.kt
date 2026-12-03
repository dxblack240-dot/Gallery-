package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firebase.CloudMediaItem
import com.example.data.model.CloudSyncState
import com.example.data.model.MediaItemEntity
import com.example.data.model.SyncLogEntity
import com.example.data.prefs.GallerySettings
import com.example.ui.CloudItemsUiState
import com.example.ui.CloudSyncUiState
import com.example.ui.components.MediaThumbnailTile
import com.example.ui.theme.AppThemeMode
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
                items(trashedItems, key = { it.id }) { item ->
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
    lockedItems: List<MediaItemEntity>,
    gridColumns: Int,
    onBack: () -> Unit,
    onSetPin: (String) -> Unit,
    onVerifyPin: (String, (Boolean) -> Unit) -> Unit,
    onLockVault: () -> Unit,
    onMediaClick: (MediaItemEntity) -> Unit,
    onUnlockItem: (MediaItemEntity) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var actionItem by remember { mutableStateOf<MediaItemEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Brankas Terkunci") },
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
                            text = "Media di brankas disembunyikan dari linimasa dan diamankan dengan hash SHA-256 bersalt.",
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
                    "Brankas terbuka, belum ada media terkunci. Pilih media di tab Foto lalu tekan Brankas untuk menyembunyikannya di sini.",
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
                items(lockedItems, key = { it.id }) { item ->
                    MediaThumbnailTile(
                        item = item,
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
            title = { Text("Keluarkan dari Brankas?") },
            text = { Text("${item.displayName} akan dikembalikan ke linimasa utama galeri.") },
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
    userEmail: String?,
    userDisplayName: String?,
    cloudMediaState: CloudItemsUiState,
    onBack: () -> Unit,
    onSyncToFirebaseCloud: () -> Unit,
    onDeleteCloudItem: (String) -> Unit,
    onSignOut: () -> Unit,
    onToggleCompressWebP: (Boolean) -> Unit,
    onStartEncryptedBackup: (passphrase: String) -> Unit,
    onStartEncryptedRestore: (passphrase: String) -> Unit,
    onDismissSyncMessage: () -> Unit
) {
    var passphraseDialogMode by remember { mutableStateOf<String?>(null) } // "BACKUP" or "RESTORE"
    var passphrase by remember { mutableStateOf("") }
    var passphraseError by remember { mutableStateOf<String?>(null) }
    var cloudItemToDelete by remember { mutableStateOf<CloudMediaItem?>(null) }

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
            // Hero Banner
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
                                    "Firebase Cloud & Arsip Terenkripsi",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Sinkronkan galeri secara real-time dengan Firebase Firestore atau buat arsip AES-256-GCM (.ogcloud) ke Drive dengan deduplikasi SHA-256.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Google Account & Firebase Cloud Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Akun Google",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = userEmail?.takeIf { it.isNotBlank() } ?: "Terhubung ke Firebase Cloud",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("sign_out_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Keluar Akun Google",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Keluar")
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Firebase Firestore aktif • Isolasi data per pengguna (SHA-256 & pratinjau WebP)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }

                        Button(
                            onClick = onSyncToFirebaseCloud,
                            enabled = syncState !is CloudSyncUiState.Running,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("firebase_sync_btn")
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sinkronkan ke Firebase Cloud")
                        }
                    }
                }
            }

            // Real-time Firebase Cloud Gallery Preview
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (cloudMediaState) {
                            is CloudItemsUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "Memuat galeri Firebase Cloud...",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            is CloudItemsUiState.Error -> {
                                Text("Galeri Firebase Cloud", style = MaterialTheme.typography.titleMedium)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = cloudMediaState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            is CloudItemsUiState.Success -> {
                                val cloudItems = cloudMediaState.items
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Galeri Firebase Cloud",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${cloudItems.size} item",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                if (cloudItems.isEmpty()) {
                                    Text(
                                        text = "Belum ada media tersinkron di Firebase Cloud. Tekan tombol Sinkronkan di atas untuk mencadangkan metadata & pratinjau WebP.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.testTag("cloud_gallery_row")
                                    ) {
                                        items(cloudItems, key = { it.id }) { cloudItem ->
                                            CloudMediaPreviewTile(
                                                item = cloudItem,
                                                onDeleteClick = { cloudItemToDelete = cloudItem }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Progress / Status Card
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

            // Metrics & Efficiency Card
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

            // Primary Cloud Actions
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

            // Sync History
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

    cloudItemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { cloudItemToDelete = null },
            title = { Text("Hapus dari Firebase Cloud?") },
            text = {
                Text("\"${target.displayName}\" akan dihapus dari koleksi Firebase Cloud Anda. Salinan lokal di perangkat tetap aman.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCloudItem(target.id)
                        cloudItemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Hapus Cloud")
                }
            },
            dismissButton = {
                TextButton(onClick = { cloudItemToDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun CloudMediaPreviewTile(
    item: CloudMediaItem,
    onDeleteClick: () -> Unit
) {
    val previewBitmap = remember(item.id, item.previewBase64) {
        val raw = item.previewBase64
        if (raw.isNullOrBlank()) null
        else runCatching {
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.width(136.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (item.video) Icons.Filled.Videocam else Icons.Filled.Image,
                        contentDescription = item.displayName,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(34.dp)
                            .align(Alignment.Center)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = item.formatName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(36.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Hapus dari cloud",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(16.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Formatters.formatFileSize(item.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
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
    onSelectGridColumns: (Int) -> Unit,
    onToggleAutoPurgeTrash: (Boolean) -> Unit,
    onToggleCloudCompressWebP: (Boolean) -> Unit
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
                        Text("Tampilan Samsung One UI", style = MaterialTheme.typography.titleMedium)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val modes = listOf(
                                AppThemeMode.SYSTEM to "Sistem",
                                AppThemeMode.LIGHT to "Terang",
                                AppThemeMode.DARK to "AMOLED"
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
                        Text("Kepadatan Grid Linimasa", style = MaterialTheme.typography.titleMedium)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val options = listOf(3, 4, 5)
                            options.forEachIndexed { idx, cols ->
                                SegmentedButton(
                                    selected = settings.gridColumns == cols,
                                    onClick = { onSelectGridColumns(cols) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, options.size)
                                ) {
                                    Text("$cols Kolom")
                                }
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
                        Text("Penyimpanan & Cloud", style = MaterialTheme.typography.titleMedium)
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
                        Text("Format Media yang Didukung", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "• Gambar: JPEG, PNG, WebP (Statis & Animasi), GIF Animasi, HEIC/HEIF, SVG Vektor, BMP, RAW/DNG\n• Video: MP4, MKV, MOV, WebM, 3GP (Media3 ExoPlayer)\n• Keamanan: Brankas PIN SHA-256 & Arsip Cloud AES-256-GCM",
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
