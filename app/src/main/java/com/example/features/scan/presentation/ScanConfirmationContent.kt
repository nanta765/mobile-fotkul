package com.example.features.scan.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.theme.FotkulTheme
import com.example.features.pantry.domain.BulkLevel
import com.example.features.pantry.domain.IngredientCategory
import com.example.features.scan.domain.EditableScanIngredient

@Composable
fun ScanConfirmationContent(
    items: List<EditableScanIngredient>,
    isSaving: Boolean,
    errorMessage: String?,
    onUpdateItem: (EditableScanIngredient) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddMissed: () -> Unit,
    onSaveToPantry: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Konfirmasi Bahan Terdeteksi",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Periksa dan sesuaikan bahan sebelum disimpan. Geser kartu ke kiri untuk menghapus.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(items, key = { it.localId }) { ingredient ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) {
                            onRemoveItem(ingredient.localId)
                            true
                        } else {
                            false
                        }
                    }
                )
                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = false,
                    backgroundContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.error)
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Hapus bahan",
                                tint = MaterialTheme.colorScheme.onError
                            )
                        }
                    }
                ) {
                    EditableIngredientCard(
                        item = ingredient,
                        onChange = onUpdateItem,
                        onDelete = { onRemoveItem(ingredient.localId) }
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = onAddMissed,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scan_add_missed_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tambah bahan yang terlewat")
                }
            }
        }

        Surface(
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Button(
                    onClick = onSaveToPantry,
                    enabled = !isSaving && items.isNotEmpty(),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("scan_save_pantry_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Simpan ke Kulkas (${items.size})")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditableIngredientCard(
    item: EditableScanIngredient,
    onChange: (EditableScanIngredient) -> Unit,
    onDelete: () -> Unit
) {
    val warningColor = FotkulTheme.semantic.warning
    val cardModifier = if (item.isLowConfidence) {
        Modifier
            .fillMaxWidth()
            .border(1.5.dp, warningColor, RoundedCornerShape(20.dp))
    } else {
        Modifier.fillMaxWidth()
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = cardModifier.testTag("scan_item_card_${item.localId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (item.isLowConfidence) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("low_confidence_warning")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = "Peringatan keyakinan rendah",
                        tint = warningColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Mohon periksa",
                        style = MaterialTheme.typography.labelMedium,
                        color = warningColor
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = item.name,
                    onValueChange = { onChange(item.copy(name = it)) },
                    label = { Text("Nama bahan") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Hapus ${item.name}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                IngredientCategory.entries.forEachIndexed { index, cat ->
                    SegmentedButton(
                        selected = item.category == cat,
                        onClick = { onChange(item.copy(category = cat)) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = IngredientCategory.entries.size
                        )
                    ) {
                        Text(
                            text = when (cat) {
                                IngredientCategory.MAIN -> "Bahan Utama"
                                IngredientCategory.STAPLE -> "Bumbu"
                                IngredientCategory.BULK -> "Bahan Besar"
                            },
                            maxLines = 1
                        )
                    }
                }
            }

            when (item.category) {
                IngredientCategory.MAIN -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = item.amountText,
                            onValueChange = { onChange(item.copy(amountText = it)) },
                            label = { Text("Jumlah") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = item.unit,
                            onValueChange = { onChange(item.copy(unit = it)) },
                            label = { Text("Satuan") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                IngredientCategory.STAPLE -> {
                    Text(
                        text = "Akan disimpan sebagai Bumbu Dapur (Tersedia).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IngredientCategory.BULK -> {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        BulkLevel.entries.forEachIndexed { index, level ->
                            SegmentedButton(
                                selected = item.bulkLevel == level,
                                onClick = { onChange(item.copy(bulkLevel = level)) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = BulkLevel.entries.size
                                )
                            ) {
                                Text(level.label, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
