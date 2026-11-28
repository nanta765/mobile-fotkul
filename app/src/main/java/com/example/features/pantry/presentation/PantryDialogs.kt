package com.example.features.pantry.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.features.pantry.domain.BulkLevel
import com.example.features.pantry.domain.IngredientCatalogItem
import com.example.features.pantry.domain.IngredientCategory
import com.example.features.pantry.domain.PantryItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantryAddActionSheet(
    onDismiss: () -> Unit,
    onManualClick: () -> Unit,
    onScanClick: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Tambah Bahan ke Kulkas",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Pilih cara paling praktis buat mencatat stok bahanmu.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            ListItem(
                headlineContent = { Text("Foto isi kulkas") },
                supportingContent = { Text("AI langsung deteksi banyak bahan sekaligus") },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                modifier = Modifier
                    .clickable(onClick = onScanClick)
                    .testTag("pantry_add_photo_option")
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("Ketik manual") },
                supportingContent = { Text("Cari bahan dari katalog otomatis") },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                },
                modifier = Modifier
                    .clickable(onClick = onManualClick)
                    .testTag("pantry_add_manual_option")
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun PantryUpsertDialog(
    initialItem: PantryItem?,
    defaultCategory: IngredientCategory,
    suggestions: List<IngredientCatalogItem>,
    isSearchingCatalog: Boolean,
    onQueryChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, category: IngredientCategory, amount: Double?, unit: String?, bulkLevel: BulkLevel) -> Unit
) {
    var name by remember(initialItem) { mutableStateOf(initialItem?.name.orEmpty()) }
    var category by remember(initialItem, defaultCategory) {
        mutableStateOf(initialItem?.categoryEnum ?: defaultCategory)
    }
    var amountText by remember(initialItem) {
        mutableStateOf(initialItem?.amount?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "1")
    }
    var unit by remember(initialItem) { mutableStateOf(initialItem?.unit ?: "buah") }
    var bulkLevel by remember(initialItem) { mutableStateOf(initialItem?.bulkLevelEnum ?: BulkLevel.SEDANG) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialItem == null) "Tambah Bahan" else "Edit Bahan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        onQueryChanged(it)
                    },
                    label = { Text("Nama bahan") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pantry_dialog_name_input")
                )

                if (isSearchingCatalog) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                if (suggestions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            suggestions.take(4).forEach { suggestion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            name = suggestion.name
                                            category = IngredientCategory.fromApi(suggestion.category)
                                            unit = suggestion.baseUnit
                                            onQueryChanged("")
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(suggestion.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        suggestion.baseUnit,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    IngredientCategory.entries.forEachIndexed { index, cat ->
                        SegmentedButton(
                            selected = category == cat,
                            onClick = { category = cat },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = IngredientCategory.entries.size
                            )
                        ) {
                            Text(
                                text = when (cat) {
                                    IngredientCategory.MAIN -> "Utama"
                                    IngredientCategory.STAPLE -> "Bumbu"
                                    IngredientCategory.BULK -> "Besar"
                                },
                                maxLines = 1
                            )
                        }
                    }
                }

                when (category) {
                    IngredientCategory.MAIN -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it },
                                label = { Text("Jumlah") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = unit,
                                onValueChange = { unit = it },
                                label = { Text("Satuan") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    IngredientCategory.STAPLE -> {
                        Text(
                            text = "Bumbu dapur dicatat dengan status Ada / Habis tanpa takaran angka.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IngredientCategory.BULK -> {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            BulkLevel.entries.forEachIndexed { index, level ->
                                SegmentedButton(
                                    selected = bulkLevel == level,
                                    onClick = { bulkLevel = level },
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
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedAmount = amountText.replace(',', '.').toDoubleOrNull() ?: 1.0
                    onSave(name, category, parsedAmount, unit, bulkLevel)
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.testTag("pantry_dialog_save_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
