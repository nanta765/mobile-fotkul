package com.example.features.pantry.presentation

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.utils.Formatters
import com.example.core.widgets.FotkulEmptyState
import com.example.core.widgets.FotkulErrorState
import com.example.features.pantry.domain.BulkLevel
import com.example.features.pantry.domain.IngredientCategory
import com.example.features.pantry.domain.PantryItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantryScreen(
    viewModel: PantryViewModel,
    onOpenScan: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddSheet by remember { mutableStateOf(false) }
    var showUpsertDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<PantryItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadPantry()
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        val actionLabel = if (state.lastDeletedItem != null) "Urungkan" else null
        val result = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoDelete()
        }
        viewModel.consumeSnackbar()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("pantry_fab_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tambah bahan kulkas")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Text(
                text = "Kulkas Saya",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
            )

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                placeholder = { Text("Cari bahan di kulkas...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("pantry_search_input")
            )

            Spacer(Modifier.height(8.dp))

            val tabs = IngredientCategory.entries
            TabRow(selectedTabIndex = tabs.indexOf(state.selectedTab)) {
                tabs.forEach { category ->
                    Tab(
                        selected = state.selectedTab == category,
                        onClick = { viewModel.selectTab(category) },
                        text = { Text(category.label) },
                        modifier = Modifier.testTag("pantry_tab_${category.apiValue.lowercase()}")
                    )
                }
            }

            when {
                state.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.error != null && state.items.isEmpty() -> {
                    FotkulErrorState(
                        message = state.error ?: "Gagal memuat Kulkas",
                        onRetry = viewModel::loadPantry
                    )
                }
                state.filteredItems.isEmpty() -> {
                    FotkulEmptyState(
                        icon = Icons.Rounded.Kitchen,
                        title = "Kulkasmu masih kosong. Yuk foto isinya!",
                        subtitle = if (state.searchQuery.isNotBlank()) {
                            "Tidak ada bahan yang cocok dengan \"${state.searchQuery}\"."
                        } else {
                            "Ambil foto isi kulkas atau tambah bahan secara manual."
                        },
                        actionLabel = "Foto Kulkas",
                        onAction = onOpenScan,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.filteredItems, key = { it.id }) { item ->
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart) {
                                        viewModel.deleteItem(item)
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
                                PantryItemCard(
                                    item = item,
                                    onTap = {
                                        editingItem = item
                                        showUpsertDialog = true
                                    },
                                    onToggleStaple = { checked -> viewModel.toggleStapleAvailable(item, checked) },
                                    onBulkChange = { level -> viewModel.updateBulkLevel(item, level) }
                                )
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        PantryAddActionSheet(
            onDismiss = { showAddSheet = false },
            onManualClick = {
                showAddSheet = false
                editingItem = null
                viewModel.clearAutocomplete()
                showUpsertDialog = true
            },
            onScanClick = {
                showAddSheet = false
                onOpenScan()
            }
        )
    }

    if (showUpsertDialog) {
        PantryUpsertDialog(
            initialItem = editingItem,
            defaultCategory = state.selectedTab,
            suggestions = state.autocompleteSuggestions,
            isSearchingCatalog = state.isSearchingCatalog,
            onQueryChanged = viewModel::onAutocompleteQueryChanged,
            onDismiss = {
                showUpsertDialog = false
                editingItem = null
                viewModel.clearAutocomplete()
            },
            onSave = { name, category, amount, unit, bulk ->
                viewModel.saveManualItem(
                    editingId = editingItem?.id,
                    name = name,
                    category = category,
                    amount = amount,
                    unit = unit,
                    bulkLevel = bulk
                )
                showUpsertDialog = false
                editingItem = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PantryItemCard(
    item: PantryItem,
    onTap: () -> Unit,
    onToggleStaple: (Boolean) -> Unit,
    onBulkChange: (BulkLevel) -> Unit
) {
    Card(
        onClick = onTap,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        when (item.categoryEnum) {
            IngredientCategory.MAIN -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                        item.updatedAt?.let {
                            Text(
                                text = "Ketuk untuk ubah takaran",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = Formatters.formatQuantity(item.amount, item.unit),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IngredientCategory.STAPLE -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (item.available) "Tersedia di dapur" else "Stok habis",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (item.available) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                    Switch(
                        checked = item.available,
                        onCheckedChange = onToggleStaple
                    )
                }
            }
            IngredientCategory.BULK -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        BulkLevel.entries.forEachIndexed { index, level ->
                            SegmentedButton(
                                selected = item.bulkLevelEnum == level,
                                onClick = { onBulkChange(level) },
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
