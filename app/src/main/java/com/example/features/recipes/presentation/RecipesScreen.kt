package com.example.features.recipes.presentation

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.theme.FotkulTheme
import com.example.core.utils.Formatters
import com.example.core.widgets.FotkulEmptyState
import com.example.core.widgets.FotkulErrorState
import com.example.core.widgets.QuotaChip
import com.example.core.widgets.ShimmerRecipeCardSkeleton
import com.example.features.recipes.domain.Recipe

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesScreen(
    viewModel: RecipesViewModel,
    onOpenRecipeDetail: (String) -> Unit,
    onOpenMealPlan: () -> Unit,
    onOpenShopping: () -> Unit,
    onOpenUpgrade: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadInitial()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Resep Hemat",
                    style = MaterialTheme.typography.headlineMedium
                )
                QuotaChip(
                    used = state.usage.used,
                    limit = state.usage.limit,
                    isPremium = state.usage.isPremium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.searchRecipes(isRefresh = false) },
                    enabled = !state.isLoading,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("recipes_search_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Cari Resep")
                }
            }

            // Quick links to Weekly Menu & Shopping List per Section 4
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = onOpenMealPlan,
                    label = { Text("Menu Mingguan") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                AssistChip(
                    onClick = onOpenShopping,
                    label = { Text("Daftar Belanja") },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
        }

        val tabs = listOf(RecipeTab.SUGGESTED to "Rekomendasi", RecipeTab.FAVORITES to "Favorit")
        TabRow(selectedTabIndex = tabs.indexOfFirst { it.first == state.selectedTab }) {
            tabs.forEach { (tab, label) ->
                Tab(
                    selected = state.selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    text = { Text(label) },
                    modifier = Modifier.testTag("recipes_tab_${tab.name.lowercase()}")
                )
            }
        }

        val displayed = if (state.selectedTab == RecipeTab.SUGGESTED) state.recipes else state.savedRecipes

        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = {
                if (state.selectedTab == RecipeTab.SUGGESTED) {
                    viewModel.searchRecipes(isRefresh = true)
                } else {
                    viewModel.refreshSaved()
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                state.isLoading -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(3) { ShimmerRecipeCardSkeleton() }
                    }
                }
                state.error != null && displayed.isEmpty() -> {
                    FotkulErrorState(
                        message = state.error ?: "Gagal memuat resep.",
                        onRetry = { viewModel.searchRecipes() }
                    )
                }
                displayed.isEmpty() -> {
                    FotkulEmptyState(
                        icon = Icons.Rounded.RestaurantMenu,
                        title = if (state.selectedTab == RecipeTab.FAVORITES) {
                            "Belum ada resep favorit"
                        } else {
                            "Belum ada saran resep"
                        },
                        subtitle = if (state.selectedTab == RecipeTab.FAVORITES) {
                            "Ketuk ikon hati di detail resep untuk menyimpannya di sini."
                        } else {
                            "Tekan tombol Cari Resep di atas untuk mencocokkan isi kulkasmu."
                        },
                        actionLabel = if (state.selectedTab == RecipeTab.SUGGESTED) "Cari Resep" else null,
                        onAction = if (state.selectedTab == RecipeTab.SUGGESTED) {
                            { viewModel.searchRecipes() }
                        } else null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(displayed, key = { it.id }) { recipe ->
                            RecipeCard(
                                recipe = recipe,
                                isSaved = recipe.id in state.savedIds,
                                onClick = { onOpenRecipeDetail(recipe.id) },
                                onToggleFavorite = { viewModel.toggleFavorite(recipe) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showQuotaPaywall) {
        QuotaPaywallBottomSheet(
            onDismiss = viewModel::dismissPaywall,
            onUpgrade = {
                viewModel.dismissPaywall()
                onOpenUpgrade()
            }
        )
    }
}

@Composable
fun RecipeCard(
    recipe: Recipe,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val costText = when {
        recipe.estimatedExtraCost == null -> "Harga belum diketahui"
        recipe.estimatedExtraCost == 0 -> "Rp 0 (Lengkap)"
        else -> Formatters.formatRupiah(recipe.estimatedExtraCost)
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recipe_card_${recipe.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = if (recipe.isComplete) {
                        FotkulTheme.semantic.available.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    modifier = Modifier.testTag("recipe_badge_${recipe.id}")
                ) {
                    Text(
                        text = recipe.badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (recipe.isComplete) {
                            FotkulTheme.semantic.available
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isSaved) "Hapus dari favorit" else "Simpan favorit",
                        tint = if (isSaved) FotkulTheme.semantic.missing else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = recipe.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${recipe.cookTimeMinutes} menit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${recipe.servings} porsi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Estimasi biaya tambahan: $costText",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotaPaywallBottomSheet(
    onDismiss: () -> Unit,
    onUpgrade: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Kuota Harian Sudah Habis",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Text(
                text = "Akun gratis mendapat 3 pencarian resep per hari. Upgrade ke Fotkul Premium untuk mendapatkan:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("• Pencarian resep AI tanpa batas setiap hari", style = MaterialTheme.typography.bodyMedium)
                Text("• Menu Mingguan 7 hari sesuai budget anak kos", style = MaterialTheme.typography.bodyMedium)
                Text("• Daftar Belanja otomatis dengan estimasi harga", style = MaterialTheme.typography.bodyMedium)
                Text("• Bebas iklan di seluruh aplikasi", style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onUpgrade,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("paywall_upgrade_button")
            ) {
                Text("Lihat Paket Premium")
            }
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Nanti saja")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
