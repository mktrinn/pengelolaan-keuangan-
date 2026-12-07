package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CardEntity
import com.example.model.CardType
import com.example.model.CardWithBalance
import com.example.model.CurrencyCode
import com.example.ui.theme.CardGradientPresets
import com.example.ui.theme.MoneyTextLarge
import com.example.ui.theme.MoneyTextSmall
import com.example.util.CurrencyFormatter
import java.io.File

@Composable
fun BankCardVisual(
    name: String,
    bankName: String,
    lastFourDigits: String,
    cardType: CardType,
    currency: CurrencyCode,
    balance: Double,
    gradientPresetId: Int,
    customImageModel: Any?,
    modifier: Modifier = Modifier,
    isHidden: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val preset = CardGradientPresets[gradientPresetId.coerceIn(0, CardGradientPresets.lastIndex)]
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .aspectRatio(1.586f)
            .alpha(if (isHidden) 0.72f else 1f)
            .clip(shape)
            .background(
                Brush.linearGradient(colors = listOf(preset.first, preset.second))
            )
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        if (customImageModel != null) {
            AsyncImage(
                model = customImageModel,
                contentDescription = "Foto aset $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Protective dark scrim so text over any custom bank card photo stays readable
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.55f),
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.width * 0.42f,
                    center = Offset(size.width * 0.9f, size.height * 0.15f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.width * 0.28f,
                    center = Offset(size.width * 0.12f, size.height * 0.92f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bankName.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isHidden) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Tersembunyi",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${cardType.emoji} ${cardType.labelId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Stylized metallic EMV chip
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFDE68A), Color(0xFFD97706))
                            )
                        )
                )
                Icon(
                    imageVector = Icons.Rounded.Contactless,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
                if (lastFourDigits.isNotBlank()) {
                    Text(
                        text = "•••• $lastFourDigits",
                        style = MoneyTextSmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            Column {
                Text(
                    text = "Saldo Tersedia",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Text(
                    text = CurrencyFormatter.format(balance, currency),
                    style = MoneyTextLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardEditorBottomSheet(
    existing: CardEntity?,
    initialCardType: CardType = CardType.DEBIT,
    defaultCurrency: CurrencyCode,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        bankName: String,
        lastFourDigits: String,
        cardType: CardType,
        currency: CurrencyCode,
        initialBalance: Double,
        gradientPresetId: Int,
        pickedPhotoUri: Uri?,
        removeExistingPhoto: Boolean,
        isHidden: Boolean
    ) -> Unit,
    onDelete: (() -> Unit)?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var bankName by remember(existing) { mutableStateOf(existing?.bankName ?: "") }
    var lastFour by remember(existing) { mutableStateOf(existing?.lastFourDigits ?: "") }
    var cardType by remember(existing, initialCardType) {
        mutableStateOf(existing?.let { CardType.fromName(it.cardType) } ?: initialCardType)
    }
    var currency by remember(existing) {
        mutableStateOf(existing?.let { CurrencyCode.fromCode(it.currency) } ?: defaultCurrency)
    }
    var initialBalanceText by remember(existing) {
        mutableStateOf(
            if (existing != null) existing.initialBalance.toLong().toString() else "0"
        )
    }
    var gradientPresetId by remember(existing) {
        mutableIntStateOf(existing?.gradientPresetId ?: 0)
    }
    var pickedPhotoUri by remember(existing) { mutableStateOf<Uri?>(null) }
    var removeExistingPhoto by remember(existing) { mutableStateOf(false) }
    var isHidden by remember(existing) { mutableStateOf(existing?.isHidden ?: false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
            removeExistingPhoto = false
        }
    }

    val previewModel: Any? = when {
        pickedPhotoUri != null -> pickedPhotoUri
        !removeExistingPhoto && !existing?.customImagePath.isNullOrBlank() ->
            File(existing!!.customImagePath!!)
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existing == null) "Tambah Aset / Kartu" else "Ubah Aset / Kartu",
                style = MaterialTheme.typography.headlineSmall
            )

            BankCardVisual(
                name = name.ifBlank { "Nama Aset Anda" },
                bankName = bankName.ifBlank { cardType.labelId.uppercase() },
                lastFourDigits = lastFour,
                cardType = cardType,
                currency = currency,
                balance = initialBalanceText.toDoubleOrNull() ?: 0.0,
                gradientPresetId = gradientPresetId,
                customImageModel = previewModel,
                isHidden = isHidden,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_card_photo_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (previewModel == null) "Pilih Foto Aset" else "Ganti Foto")
                }

                if (previewModel != null) {
                    OutlinedButton(
                        onClick = {
                            pickedPhotoUri = null
                            removeExistingPhoto = true
                        }
                    ) {
                        Icon(Icons.Rounded.HideImage, contentDescription = "Hapus foto aset")
                    }
                }
            }

            if (previewModel == null) {
                Text("Pilih Warna Kartu", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(CardGradientPresets) { index, pair ->
                        val selected = gradientPresetId == index
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                                .then(
                                    if (selected) Modifier.border(
                                        2.5.dp,
                                        MaterialTheme.colorScheme.onSurface,
                                        CircleShape
                                    ) else Modifier
                                )
                                .clickable { gradientPresetId = index },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Warna dipilih",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Text("Jenis Aset", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(CardType.entries) { _, item ->
                    FilterChip(
                        selected = cardType == item,
                        onClick = { cardType = item },
                        label = { Text("${item.emoji} ${item.labelId}") },
                        modifier = Modifier.testTag("card_type_chip_${item.name}")
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text("Nama Aset (mis. ${cardType.labelId} Utama)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it.take(50) },
                    label = { Text("Penerbit / Platform") },
                    placeholder = { Text(cardType.issuerHint) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("card_bank_input")
                )
                OutlinedTextField(
                    value = lastFour,
                    onValueChange = { lastFour = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("4 Digit Akhir") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Mata Uang", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(CurrencyCode.entries) { _, cur ->
                    FilterChip(
                        selected = currency == cur,
                        onClick = { currency = cur },
                        label = { Text("${cur.code} (${cur.symbol})") }
                    )
                }
            }

            OutlinedTextField(
                value = initialBalanceText,
                onValueChange = { input ->
                    initialBalanceText = input.filter { it.isDigit() || it == '.' || it == '-' }
                },
                label = { Text("Saldo Awal (${currency.symbol})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sembunyikan Aset Ini",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Aset disembunyikan dari beranda & pemilih catat transaksi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isHidden,
                    onCheckedChange = { isHidden = it },
                    modifier = Modifier.testTag("card_hidden_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_card_button")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus", color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        onSave(
                            name,
                            bankName,
                            lastFour,
                            cardType,
                            currency,
                            initialBalanceText.toDoubleOrNull() ?: 0.0,
                            gradientPresetId,
                            pickedPhotoUri,
                            removeExistingPhoto,
                            isHidden
                        )
                    },
                    modifier = Modifier.testTag("save_card_button")
                ) {
                    Text("Simpan Aset")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetVisibilityBottomSheet(
    cards: List<CardWithBalance>,
    hiddenCardTypes: Set<CardType>,
    onToggleTypeHidden: (CardType, Boolean) -> Unit,
    onToggleCardHidden: (String, Boolean) -> Unit,
    onQuickAddOfType: (CardType) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Atur Tampilan Kategori & Aset",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Pilih jenis aset (Bank, E-Wallet, Saham, Crypto, Merchant, Tunai, Koin) atau aset tertentu yang ingin ditampilkan atau disembunyikan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Tampilkan per Jenis Aset",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            CardType.entries.forEach { type ->
                val count = cards.count { CardType.fromName(it.card.cardType) == type }
                val isVisible = type !in hiddenCardTypes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${type.emoji} ${type.labelId}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "$count aset • ${type.issuerHint}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (count == 0) {
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onQuickAddOfType(type)
                                },
                                modifier = Modifier.testTag("quick_add_type_${type.name}")
                            ) {
                                Text("+ Buat")
                            }
                        }
                        Switch(
                            checked = isVisible,
                            onCheckedChange = { checked -> onToggleTypeHidden(type, !checked) },
                            modifier = Modifier.testTag("toggle_type_visibility_${type.name}")
                        )
                    }
                }
            }

            if (cards.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Text(
                    text = "Tampilkan per Aset Individual",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                cards.forEach { cw ->
                    val type = CardType.fromName(cw.card.cardType)
                    val cur = CurrencyCode.fromCode(cw.card.currency)
                    val typeHidden = type in hiddenCardTypes
                    val isVisible = !cw.card.isHidden
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${type.emoji} ${cw.card.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${cw.card.bankName} • ${CurrencyFormatter.formatCompact(cw.currentBalance, cur)}" +
                                    if (typeHidden) " (jenis ${type.labelId} nonaktif)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = isVisible,
                            onCheckedChange = { checked -> onToggleCardHidden(cw.card.id, !checked) },
                            modifier = Modifier.testTag("toggle_card_visibility_${cw.card.id}")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(onClick = onDismiss) {
                    Text("Selesai")
                }
            }
        }
    }
}

