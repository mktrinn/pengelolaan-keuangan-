package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.model.TransactionType
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.MmExpenseCoral
import com.example.ui.theme.MmIncomeBlue
import com.example.util.DefaultCategories

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerScreen(
    initialType: TransactionType,
    categories: List<CategoryEntity>,
    subCategoryEnabled: Boolean,
    onToggleSubCategory: (Boolean) -> Unit,
    onSaveCategory: (
        existingId: String?,
        name: String,
        type: TransactionType,
        emoji: String,
        parentId: String?
    ) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var activeType by remember(initialType) {
        mutableStateOf(
            if (initialType == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        )
    }

    var editingParent by remember { mutableStateOf<CategoryEntity?>(null) }
    var showCreateParentDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<CategoryEntity?>(null) }

    BackHandler {
        onDismiss()
    }

    val parentCategories = remember(categories, activeType) {
        categories.filter { it.type == activeType.name && it.parentId == null }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("category_manager_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
                Text(
                    text = if (activeType == TransactionType.INCOME) {
                        "Kategori Pendapatan"
                    } else {
                        "Kategori Pengeluaran"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { showCreateParentDialog = true },
                    modifier = Modifier.testTag("add_main_category_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah kategori utama")
                }
            }

            // Type Toggle Tabs (Pengeluaran / Pendapatan)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { tab ->
                    val selected = activeType == tab
                    val color = if (tab == TransactionType.INCOME) MmIncomeBlue else MmExpenseCoral
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeType = tab }
                            .testTag("cat_mgr_tab_${tab.name}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.mmLabelId,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Fungsi Sub Kategori Switch Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fungsi sub kategori",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Tampilkan detail sub-kategori saat mencatat transaksi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = subCategoryEnabled,
                    onCheckedChange = onToggleSubCategory,
                    modifier = Modifier.testTag("subcategory_toggle_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

            if (parentCategories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada kategori. Tekan + di kanan atas untuk menambah kategori.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(parentCategories, key = { it.id }) { parent ->
                        val children = remember(categories, parent.id) {
                            categories.filter { it.parentId == parent.id }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingParent = parent }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { deleteCandidate = parent },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("delete_cat_${parent.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(ExpenseRose),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Hapus kategori ${parent.name}",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                val titleEmoji = parent.emoji.takeIf { it.isNotBlank() }?.plus(" ") ?: ""
                                val countSuffix = if (children.isNotEmpty()) " (${children.size})" else ""
                                Text(
                                    text = "$titleEmoji${parent.name}$countSuffix",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (subCategoryEnabled && children.isNotEmpty()) {
                                    val preview = children.joinToString(", ") { child ->
                                        "${child.emoji} ${child.name}".trim()
                                    }
                                    Text(
                                        text = preview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(
                                onClick = { editingParent = parent },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("edit_cat_${parent.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Ubah ${parent.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    }
                }
            }
        }
    }

    if (showCreateParentDialog) {
        CreateParentCategoryDialog(
            type = activeType,
            onDismiss = { showCreateParentDialog = false },
            onCreate = { name, emoji ->
                onSaveCategory(null, name, activeType, emoji, null)
                showCreateParentDialog = false
            }
        )
    }

    val activeEditing = editingParent?.let { current ->
        categories.firstOrNull { it.id == current.id } ?: current
    }
    if (activeEditing != null) {
        val childSubs = categories.filter { it.parentId == activeEditing.id }
        CategoryDetailEditSheet(
            parent = activeEditing,
            subCategories = childSubs,
            subCategoryEnabled = subCategoryEnabled,
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
            onDismiss = { editingParent = null }
        )
    }

    if (deleteCandidate != null) {
        val target = deleteCandidate!!
        val childCount = categories.count { it.parentId == target.id }
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Hapus Kategori '${target.name}'?") },
            text = {
                Text(
                    if (childCount > 0) {
                        "Kategori ini beserta $childCount sub-kategori di dalamnya akan dihapus dari daftar pilihan."
                    } else {
                        "Kategori ini akan dihapus dari daftar pilihan. Riwayat transaksi lama tetap aman."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDeleteCategory(target.id)
                    deleteCandidate = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun CreateParentCategoryDialog(
    type: TransactionType,
    onDismiss: () -> Unit,
    onCreate: (name: String, emoji: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var emoji by remember {
        mutableStateOf(if (type == TransactionType.INCOME) "💰" else "🍜")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kategori ${type.mmLabelId}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pilih Ikon Emoji", style = MaterialTheme.typography.labelMedium)
                EmojiSelectorRow(selectedEmoji = emoji, onSelect = { emoji = it })
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Nama Kategori") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_category_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) onCreate(name.trim(), emoji)
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_category_button")
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDetailEditSheet(
    parent: CategoryEntity,
    subCategories: List<CategoryEntity>,
    subCategoryEnabled: Boolean,
    onSaveCategory: (
        existingId: String?,
        name: String,
        type: TransactionType,
        emoji: String,
        parentId: String?
    ) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val parentType = TransactionType.fromName(parent.type)

    var parentName by remember(parent.id) { mutableStateOf(parent.name) }
    var parentEmoji by remember(parent.id) { mutableStateOf(parent.emoji.ifBlank { "📁" }) }

    var newSubName by remember { mutableStateOf("") }
    var newSubEmoji by remember { mutableStateOf("✨") }
    var editingSub by remember { mutableStateOf<CategoryEntity?>(null) }
    var editingSubName by remember { mutableStateOf("") }
    var editingSubEmoji by remember { mutableStateOf("") }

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
                text = "Ubah Kategori & Sub-Kategori",
                style = MaterialTheme.typography.titleLarge
            )

            Text("Emoji Kategori Utama", style = MaterialTheme.typography.labelMedium)
            EmojiSelectorRow(selectedEmoji = parentEmoji, onSelect = { parentEmoji = it })

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = parentName,
                    onValueChange = { parentName = it.take(40) },
                    label = { Text("Nama Kategori Utama") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (parentName.isNotBlank()) {
                            onSaveCategory(parent.id, parentName.trim(), parentType, parentEmoji, null)
                        }
                    },
                    enabled = parentName.isNotBlank(),
                    modifier = Modifier.height(52.dp)
                ) {
                    Text("Simpan")
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sub-Kategori (${subCategories.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                if (!subCategoryEnabled) {
                    Text(
                        text = "Sedang nonaktif",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (subCategories.isEmpty()) {
                Text(
                    text = "Belum ada sub-kategori untuk '${parent.name}'.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subCategories.forEach { sub ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${sub.emoji} ${sub.name}".trim(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        editingSub = sub
                                        editingSubName = sub.name
                                        editingSubEmoji = sub.emoji.ifBlank { "✨" }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Ubah ${sub.name}",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCategory(sub.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus ${sub.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Add New Sub-Category Form
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Tambah Sub-Kategori Baru", style = MaterialTheme.typography.labelMedium)
                    EmojiSelectorRow(selectedEmoji = newSubEmoji, onSelect = { newSubEmoji = it })
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newSubName,
                            onValueChange = { newSubName = it.take(40) },
                            placeholder = { Text("Contoh: Kopi / Parkir") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("new_sub_name_input")
                        )
                        OutlinedButton(
                            onClick = {
                                if (newSubName.isNotBlank()) {
                                    onSaveCategory(
                                        null,
                                        newSubName.trim(),
                                        parentType,
                                        newSubEmoji,
                                        parent.id
                                    )
                                    newSubName = ""
                                }
                            },
                            enabled = newSubName.isNotBlank(),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("add_sub_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tambah")
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }

    if (editingSub != null) {
        val targetSub = editingSub!!
        AlertDialog(
            onDismissRequest = { editingSub = null },
            title = { Text("Ubah Sub-Kategori") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmojiSelectorRow(
                        selectedEmoji = editingSubEmoji,
                        onSelect = { editingSubEmoji = it }
                    )
                    OutlinedTextField(
                        value = editingSubName,
                        onValueChange = { editingSubName = it.take(40) },
                        label = { Text("Nama Sub-Kategori") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editingSubName.isNotBlank()) {
                            onSaveCategory(
                                targetSub.id,
                                editingSubName.trim(),
                                parentType,
                                editingSubEmoji,
                                parent.id
                            )
                            editingSub = null
                        }
                    },
                    enabled = editingSubName.isNotBlank()
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { editingSub = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun EmojiSelectorRow(
    selectedEmoji: String,
    onSelect: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(DefaultCategories.emojiChoices) { emoji ->
            val selected = emoji == selectedEmoji
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(emoji) },
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 20.sp)
            }
        }
    }
}
