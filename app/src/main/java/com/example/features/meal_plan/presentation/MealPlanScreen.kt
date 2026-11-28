package com.example.features.meal_plan.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.utils.Formatters
import com.example.core.widgets.FotkulErrorState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealPlanScreen(
    viewModel: MealPlanViewModel,
    onBack: () -> Unit,
    onOpenUpgrade: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.load()
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        topBar = {
            TopAppBar(
                title = { Text("Menu Mingguan") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                state.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                !state.isPremium -> {
                    LockedMealPlanView(onUnlockClick = onOpenUpgrade)
                }
                state.isGenerating -> {
                    MealPlanGeneratingOverlay()
                }
                state.error != null && state.plan == null -> {
                    FotkulErrorState(
                        message = state.error ?: "Gagal memuat Menu Mingguan.",
                        onRetry = viewModel::load
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            MealPlanGeneratorCard(
                                state = state,
                                onBudgetChanged = viewModel::onBudgetChanged,
                                onServingsDelta = viewModel::onServingsDelta,
                                onVegetarianChanged = viewModel::onVegetarianChanged,
                                onHalalChanged = viewModel::onHalalChanged,
                                onAllergyDraftChanged = viewModel::onAllergyDraftChanged,
                                onAddAllergy = viewModel::addAllergyChip,
                                onRemoveAllergy = viewModel::removeAllergyChip,
                                onGenerate = viewModel::generatePlan
                            )
                        }

                        val plan = state.plan
                        if (plan != null && plan.days.isNotEmpty()) {
                            item {
                                val over = plan.isOverBudget
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (over) {
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Total Estimasi 7 Hari",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Text(
                                                text = Formatters.formatRupiah(plan.estimatedTotalCost),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = if (over) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                }
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Target Budget", style = MaterialTheme.typography.labelMedium)
                                            Text(
                                                text = Formatters.formatRupiah(plan.weeklyBudget),
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                ScrollableTabRow(
                                    selectedTabIndex = state.selectedDayIndex.coerceIn(0, plan.days.lastIndex),
                                    edgePadding = 0.dp
                                ) {
                                    plan.days.forEachIndexed { index, day ->
                                        Tab(
                                            selected = state.selectedDayIndex == index,
                                            onClick = { viewModel.selectDay(index) },
                                            text = { Text(day.dayName) }
                                        )
                                    }
                                }
                            }

                            val currentDay = plan.days.getOrNull(state.selectedDayIndex) ?: plan.days.first()
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    currentDay.slots.forEach { slot ->
                                        val isRegenerating = state.isRegeneratingSlotId == slot.slotId
                                        Card(
                                            shape = RoundedCornerShape(20.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surface
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = slot.period,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = Formatters.formatRupiah(slot.estimatedCost),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    text = slot.recipeTitle,
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Rounded.Schedule,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = "${slot.cookTimeMinutes} menit",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(Modifier.height(10.dp))
                                                OutlinedButton(
                                                    onClick = { viewModel.regenerateSlot(slot.slotId) },
                                                    enabled = !isRegenerating,
                                                    shape = RoundedCornerShape(28.dp),
                                                    modifier = Modifier.height(42.dp)
                                                ) {
                                                    if (isRegenerating) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(16.dp),
                                                            strokeWidth = 2.dp
                                                        )
                                                    } else {
                                                        Icon(
                                                            Icons.Rounded.Refresh,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Ganti menu ini")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LockedMealPlanView(
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("meal_plan_locked_view"),
        contentAlignment = Alignment.Center
    ) {
        // Blurred preview background
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .blur(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(3) { idx ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Hari ke-${idx + 1} • Siang & Malam", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Orak-Arik Telur Sawi • Tumis Ayam Kecap", style = MaterialTheme.typography.bodyMedium)
                        Text("Estimasi Rp 18.000", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Foreground unlock card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Terkunci Premium",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "Menu Mingguan Khusus Premium",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Susun rencana makan siang & malam selama 7 hari sesuai budget anak kos secara otomatis.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onUnlockClick,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("meal_plan_unlock_button")
                ) {
                    Text("Buka dengan Premium")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealPlanGeneratorCard(
    state: MealPlanUiState,
    onBudgetChanged: (String) -> Unit,
    onServingsDelta: (Int) -> Unit,
    onVegetarianChanged: (Boolean) -> Unit,
    onHalalChanged: (Boolean) -> Unit,
    onAllergyDraftChanged: (String) -> Unit,
    onAddAllergy: () -> Unit,
    onRemoveAllergy: (String) -> Unit,
    onGenerate: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Atur Preferensi Menu", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = state.budgetInput,
                onValueChange = onBudgetChanged,
                label = { Text("Budget Mingguan (Rp)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Jumlah Porsi", style = MaterialTheme.typography.bodyLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { onServingsDelta(-1) },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.size(48.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text("-") }
                    Text(
                        text = "${state.servings}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    OutlinedButton(
                        onClick = { onServingsDelta(1) },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.size(48.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text("+") }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tanpa daging", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = state.vegetarian, onCheckedChange = onVegetarianChanged)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Halal", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = state.halal, onCheckedChange = onHalalChanged)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.allergyDraft,
                    onValueChange = onAllergyDraftChanged,
                    label = { Text("Tambah alergi (mis. Udang)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onAddAllergy,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah alergi")
                }
            }

            if (state.allergies.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.allergies.forEach { allergy ->
                        InputChip(
                            selected = true,
                            onClick = { onRemoveAllergy(allergy) },
                            label = { Text(allergy) },
                            trailingIcon = {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Hapus $allergy",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            Button(
                onClick = onGenerate,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("meal_plan_generate_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Buat Menu")
            }
        }
    }
}

@Composable
private fun MealPlanGeneratingOverlay() {
    val messages = listOf(
        "Menyusun menu 7 hari...",
        "Menghitung estimasi biaya...",
        "Menyesuaikan budget anak kos..."
    )
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            index = (index + 1) % messages.size
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(20.dp))
        Text(
            text = messages[index],
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Mohon tunggu sebentar, AI sedang meracik menu hemat terbaik untukmu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
