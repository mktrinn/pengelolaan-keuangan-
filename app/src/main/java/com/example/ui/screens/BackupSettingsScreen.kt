package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AppIconStyle
import com.example.model.AppThemePreset
import com.example.model.BackupFormat
import com.example.model.CurrencyCode
import com.example.model.RestorePreview
import com.example.model.ThemeMode
import com.example.ui.MainUiState
import com.example.ui.RemoteSyncUiState
import com.example.util.CurrencyFormatter
import java.io.File
import kotlin.math.roundToInt

@Composable
fun BackupSettingsScreen(
    uiState: MainUiState,
    remoteSyncState: RemoteSyncUiState,
    userEmail: String,
    restorePreviewState: Pair<Uri, RestorePreview>?,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onExport: (BackupFormat, Uri) -> Unit,
    onPickRestoreFile: (Uri) -> Unit,
    onConfirmRestore: (replaceExisting: Boolean) -> Unit,
    onDismissRestore: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDefaultCurrency: (CurrencyCode) -> Unit,
    onSetThemePreset: (AppThemePreset) -> Unit = {},
    onSetAppIconStyle: (AppIconStyle) -> Unit = {},
    onSetBackgroundPhoto: (Uri) -> Unit = {},
    onClearBackgroundPhoto: () -> Unit = {},
    onUpdateBackgroundToggles: (
        onOverviewHeader: Boolean?,
        onOverviewPage: Boolean?,
        onCardsPage: Boolean?,
        onAnalyticsPage: Boolean?,
        overlayAlpha: Float?
    ) -> Unit = { _, _, _, _, _ -> },
    onOpenCategoryManager: () -> Unit = {},
    onSignInGoogle: () -> Unit = {},
    onPinWidget: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pendingFormat by remember { mutableStateOf(BackupFormat.PDF) }

    val createPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> if (uri != null) onExport(BackupFormat.PDF, uri) }

    val createCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) onExport(BackupFormat.CSV, uri) }

    val createMmbakLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri -> if (uri != null) onExport(BackupFormat.MMBAK, uri) }

    val createSqliteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri -> if (uri != null) onExport(BackupFormat.SQLITE, uri) }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onPickRestoreFile(uri) }

    val bgPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onSetBackgroundPhoto(uri)
    }

    val bgCustom = uiState.backgroundCustomization
    val existingBgFile = remember(bgCustom.photoPath) {
        bgCustom.photoPath?.let { File(it) }?.takeIf { it.exists() }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("backup_settings_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Pengaturan, Tema & Cadangan",
                style = MaterialTheme.typography.headlineSmall
            )
        }

        // Theme Presets & Selective Custom Photo Background Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Tampilan, Tema & Latar Kustom", style = MaterialTheme.typography.titleMedium)
                    }

                    Text("Mode Pencahayaan", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeMode.entries) { mode ->
                            FilterChip(
                                selected = uiState.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.labelId) }
                            )
                        }
                    }

                    Text("Palet Warna Tema", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AppThemePreset.entries) { preset ->
                            val selected = uiState.themePreset == preset
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color(preset.accentHex) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .width(126.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSetThemePreset(preset) }
                                    .testTag("theme_preset_${preset.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(preset.accentHex), Color(preset.secondaryHex))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "Tema aktif",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = preset.labelId,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Ikon Aplikasi (Launcher)", style = MaterialTheme.typography.labelMedium)
                    }
                    Text("Ganti ikon SakuKu di layar utama sesuai gaya Anda.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(
                        modifier = Modifier.testTag("app_icon_row"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(AppIconStyle.entries) { style ->
                            val selected = uiState.appIconStyle == style
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color(style.bgStartHex) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .width(120.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSetAppIconStyle(style) }
                                    .testTag("app_icon_${style.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(style.bgStartHex), Color(style.bgEndHex))
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = style.badgeEmoji,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Text(
                                        text = style.labelId,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Text("Foto Latar Kustom (Per Bagian)", style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "Pasang foto Anda di bagian tertentu saja. Layar Catat Transaksi tetap bersih tanpa latar foto agar fokus saat mencatat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (existingBgFile != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    RoundedCornerShape(14.dp)
                                )
                        ) {
                            AsyncImage(
                                model = existingBgFile,
                                contentDescription = "Pratinjau foto latar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        MaterialTheme.colorScheme.background.copy(alpha = bgCustom.overlayAlpha)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Pratinjau Keterbacaan Latar",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                bgPhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_bg_photo_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (existingBgFile == null) "Pilih Foto Latar" else "Ganti Foto")
                        }
                        if (existingBgFile != null) {
                            OutlinedButton(
                                onClick = onClearBackgroundPhoto,
                                modifier = Modifier.testTag("clear_bg_photo_button")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus foto latar",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (existingBgFile != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Lapisan Pelindung Teks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${(bgCustom.overlayAlpha * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = bgCustom.overlayAlpha.coerceIn(0.45f, 0.94f),
                                onValueChange = { alpha ->
                                    onUpdateBackgroundToggles(null, null, null, null, alpha)
                                },
                                valueRange = 0.45f..0.94f
                            )
                        }

                        BackgroundToggleRow(
                            title = "Header Saldo Ringkasan",
                            subtitle = "Tampilkan foto di kartu total saldo beranda",
                            checked = bgCustom.applyOnOverviewHeader,
                            onCheckedChange = {
                                onUpdateBackgroundToggles(it, null, null, null, null)
                            }
                        )
                        BackgroundToggleRow(
                            title = "Latar Halaman Ringkasan",
                            subtitle = "Pasang foto di seluruh halaman Ringkasan",
                            checked = bgCustom.applyOnOverviewPage,
                            onCheckedChange = {
                                onUpdateBackgroundToggles(null, it, null, null, null)
                            }
                        )
                        BackgroundToggleRow(
                            title = "Latar Halaman Kartu Bank",
                            subtitle = "Pasang foto di halaman daftar kartu & dompet",
                            checked = bgCustom.applyOnCardsPage,
                            onCheckedChange = {
                                onUpdateBackgroundToggles(null, null, it, null, null)
                            }
                        )
                        BackgroundToggleRow(
                            title = "Latar Halaman Analisis",
                            subtitle = "Pasang foto di halaman grafik pengeluaran",
                            checked = bgCustom.applyOnAnalyticsPage,
                            onCheckedChange = {
                                onUpdateBackgroundToggles(null, null, null, it, null)
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Text("Mata Uang Default", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CurrencyCode.entries) { cur ->
                            FilterChip(
                                selected = uiState.defaultCurrency == cur,
                                onClick = { onSetDefaultCurrency(cur) },
                                label = { Text("${cur.code} (${cur.symbol})") }
                            )
                        }
                    }
                }
            }
        }

        // Category & Sub-Category Manager Shortcut Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Kategori & Sub-Kategori", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Atur kategori utama, sub-kategori, ikon emoji, atau aktif/nonaktifkan fungsi sub-kategori.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenCategoryManager,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_categories_from_settings_button")
                    ) {
                        Icon(Icons.Rounded.Category, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Kelola Kategori & Sub-Kategori")
                    }
                }
            }
        }

        // Home Screen Widget Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Widget Layar Utama", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Pantau Total Saldo aktif & catat cepat Pemasukan / Pengeluaran langsung dari layar utama HP Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onPinWidget,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_widget_button")
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Pasang Widget ke Layar Utama")
                    }
                }
            }
        }

        // Cloud Sync Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sinkronisasi Cloud Firestore", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (uiState.isGuestMode) {
                                    "Mode Lokal (Belum Masuk Google)"
                                } else {
                                    userEmail.ifBlank { "Akun Google Aktif" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (uiState.isGuestMode) {
                        Text(
                            text = "Data Anda tersimpan aman di database SQLite perangkat. Masuk dengan Google kapan saja untuk menyinkronkan dan membackup otomatis data lokal Anda ke cloud.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSignInGoogle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_sign_in_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Masuk dengan Google & Sinkronkan")
                        }
                    } else {
                        val syncStatusText = when (remoteSyncState) {
                            RemoteSyncUiState.Syncing -> "Sedang menyinkronkan data ke cloud..."
                            RemoteSyncUiState.LocalOnly -> "Mode Lokal aktif"
                            is RemoteSyncUiState.Active ->
                                "Tersinkron (${remoteSyncState.remoteTransactionCount} transaksi di cloud)"
                            is RemoteSyncUiState.Error -> "Status: ${remoteSyncState.message}"
                            RemoteSyncUiState.Idle -> "Siap menyinkronkan"
                        }
                        Text(
                            text = syncStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.lastSyncAt != null) {
                            Text(
                                text = "Terakhir sinkron: ${CurrencyFormatter.formatDateTime(uiState.lastSyncAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSyncNow,
                                enabled = remoteSyncState != RemoteSyncUiState.Syncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_now_button")
                            ) {
                                if (remoteSyncState == RemoteSyncUiState.Syncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.CloudSync, contentDescription = null)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("Sinkronkan")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Keluar")
                            }
                        }
                    }
                }
            }
        }

        // Export Report & Backup Section
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Ekspor Laporan & Cadangan", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Simpan laporan keuangan atau cadangan penuh database SQLite Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val stamp = "${uiState.selectedYear}${uiState.selectedMonth.toString().padStart(2, '0')}"

                    ExportOptionButton(
                        icon = Icons.Rounded.PictureAsPdf,
                        title = "Ekspor Laporan PDF (.pdf)",
                        subtitle = "Ringkasan saldo kartu & tabel transaksi siap cetak",
                        tag = "export_pdf_button",
                        enabled = !uiState.isBusy,
                        onClick = {
                            pendingFormat = BackupFormat.PDF
                            createPdfLauncher.launch("Laporan_SakuKu_$stamp.pdf")
                        }
                    )
                    ExportOptionButton(
                        icon = Icons.Rounded.TableChart,
                        title = "Ekspor Spreadsheet CSV (.csv)",
                        subtitle = "Kompatibel dengan Microsoft Excel & Google Sheets",
                        tag = "export_csv_button",
                        enabled = !uiState.isBusy,
                        onClick = {
                            pendingFormat = BackupFormat.CSV
                            createCsvLauncher.launch("Transaksi_SakuKu_$stamp.csv")
                        }
                    )
                    ExportOptionButton(
                        icon = Icons.Rounded.Description,
                        title = "Ekspor Backup .mmbak (.mmbak)",
                        subtitle = "Format SQLite kompatibel cadangan Money Manager & SakuKu",
                        tag = "export_mmbak_button",
                        enabled = !uiState.isBusy,
                        onClick = {
                            pendingFormat = BackupFormat.MMBAK
                            createMmbakLauncher.launch("Cadangan_SakuKu_$stamp.mmbak")
                        }
                    )
                    ExportOptionButton(
                        icon = Icons.Rounded.Storage,
                        title = "Ekspor Database SQLite (.sqlite)",
                        subtitle = "Salinan penuh database Room SQLite lokal",
                        tag = "export_sqlite_button",
                        enabled = !uiState.isBusy,
                        onClick = {
                            pendingFormat = BackupFormat.SQLITE
                            createSqliteLauncher.launch("SakuKu_DB_$stamp.sqlite")
                        }
                    )
                }
            }
        }

        // Restore Section
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Impor / Restore Data (.mmbak / .sqlite)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Pulihkan data kartu dan transaksi dari file .mmbak atau .sqlite langsung ke Room database.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_backup_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Pilih File .mmbak / .sqlite")
                    }
                }
            }
        }
    }

    if (restorePreviewState != null) {
        val preview = restorePreviewState.second
        AlertDialog(
            onDismissRequest = onDismissRestore,
            title = { Text("Konfirmasi Restore Data") },
            text = {
                Text(
                    "Format terdeteksi: ${preview.sourceFormat}\n" +
                        "• ${preview.cardCount} kartu / dompet\n" +
                        "• ${preview.transactionCount} transaksi\n\n" +
                        "Pilih 'Gabungkan' untuk menambah data tanpa menghapus yang ada, atau 'Ganti Semua' untuk mengganti data lokal."
                )
            },
            confirmButton = {
                Button(onClick = { onConfirmRestore(false) }) {
                    Text("Gabungkan")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = onDismissRestore) { Text("Batal") }
                    TextButton(onClick = { onConfirmRestore(true) }) {
                        Text("Ganti Semua", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        )
    }
}

@Composable
private fun BackgroundToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ExportOptionButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
