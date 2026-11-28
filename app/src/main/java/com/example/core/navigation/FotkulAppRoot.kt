package com.example.core.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.di.AppContainer
import com.example.features.auth.presentation.AuthScreen
import com.example.features.auth.presentation.AuthViewModel
import com.example.features.home.presentation.HomeScreen
import com.example.features.home.presentation.HomeViewModel
import com.example.features.meal_plan.presentation.MealPlanScreen
import com.example.features.meal_plan.presentation.MealPlanViewModel
import com.example.features.onboarding.presentation.OnboardingScreen
import com.example.features.onboarding.presentation.SplashDestination
import com.example.features.onboarding.presentation.SplashScreen
import com.example.features.pantry.presentation.PantryScreen
import com.example.features.pantry.presentation.PantryViewModel
import com.example.features.profile.presentation.ProfileScreen
import com.example.features.profile.presentation.ProfileViewModel
import com.example.features.recipes.presentation.RecipeDetailScreen
import com.example.features.recipes.presentation.RecipeDetailViewModel
import com.example.features.recipes.presentation.RecipesScreen
import com.example.features.recipes.presentation.RecipesViewModel
import com.example.features.scan.presentation.ScanScreen
import com.example.features.scan.presentation.ScanViewModel
import com.example.features.shopping.presentation.ShoppingScreen
import com.example.features.shopping.presentation.ShoppingViewModel
import kotlinx.coroutines.launch

@Composable
fun FotkulAppRoot(container: AppContainer) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    // Global 401 unauthorized listener -> redirect to login
    LaunchedEffect(Unit) {
        container.apiClient.unauthorizedEvents.collect {
            navController.navigate(FotkulRoutes.AUTH) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = FotkulRoutes.SPLASH
    ) {
        composable(FotkulRoutes.SPLASH) {
            SplashScreen(
                preferences = container.preferences,
                onNavigate = { destination ->
                    val target = when (destination) {
                        SplashDestination.ONBOARDING -> FotkulRoutes.ONBOARDING
                        SplashDestination.AUTH -> FotkulRoutes.AUTH
                        SplashDestination.HOME -> FotkulRoutes.MAIN
                    }
                    navController.navigate(target) {
                        popUpTo(FotkulRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(FotkulRoutes.ONBOARDING) {
            OnboardingScreen(
                onFinish = {
                    scope.launch {
                        container.preferences.setOnboardingDone(true)
                        navController.navigate(FotkulRoutes.AUTH) {
                            popUpTo(FotkulRoutes.ONBOARDING) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(FotkulRoutes.AUTH) {
            val vm: AuthViewModel = viewModel(
                factory = AuthViewModel.Factory(container.authRepository, container.preferences)
            )
            AuthScreen(
                viewModel = vm,
                onAuthenticated = {
                    navController.navigate(FotkulRoutes.MAIN) {
                        popUpTo(FotkulRoutes.AUTH) { inclusive = true }
                    }
                }
            )
        }

        composable(FotkulRoutes.MAIN) { backStackEntry ->
            val requestedTabName by backStackEntry.savedStateHandle
                .getStateFlow<String?>("target_tab", null)
                .collectAsStateWithLifecycle()

            MainShellScreen(
                container = container,
                requestedTabName = requestedTabName,
                onRequestedTabConsumed = {
                    backStackEntry.savedStateHandle.remove<String>("target_tab")
                },
                onOpenScan = { navController.navigate(FotkulRoutes.SCAN) },
                onOpenRecipeDetail = { id -> navController.navigate(FotkulRoutes.recipeDetail(id)) },
                onOpenMealPlan = { navController.navigate(FotkulRoutes.MEAL_PLAN) },
                onOpenShopping = { navController.navigate(FotkulRoutes.SHOPPING) },
                onLoggedOut = {
                    navController.navigate(FotkulRoutes.AUTH) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(FotkulRoutes.SCAN) {
            val vm: ScanViewModel = viewModel(
                factory = ScanViewModel.Factory(container.scanRepository, container.pantryRepository)
            )
            ScanScreen(
                viewModel = vm,
                onClose = { navController.popBackStack() },
                onSearchRecipesNow = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("target_tab", MainTab.RECIPES.name)
                    navController.popBackStack()
                },
                onGoToPantryManual = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("target_tab", MainTab.PANTRY.name)
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = FotkulRoutes.RECIPE_DETAIL_PATTERN,
            arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getString("recipeId").orEmpty()
            val vm: RecipeDetailViewModel = viewModel(
                factory = RecipeDetailViewModel.Factory(
                    recipeId = recipeId,
                    recipeRepository = container.recipeRepository,
                    shoppingRepository = container.shoppingRepository
                )
            )
            RecipeDetailScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(FotkulRoutes.MEAL_PLAN) {
            val vm: MealPlanViewModel = viewModel(
                factory = MealPlanViewModel.Factory(
                    container.mealPlanRepository,
                    container.authRepository
                )
            )
            MealPlanScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onOpenUpgrade = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("target_tab", MainTab.PROFILE.name)
                    navController.popBackStack()
                }
            )
        }

        composable(FotkulRoutes.SHOPPING) {
            val vm: ShoppingViewModel = viewModel(
                factory = ShoppingViewModel.Factory(
                    container.shoppingRepository,
                    container.authRepository
                )
            )
            ShoppingScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onOpenUpgrade = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("target_tab", MainTab.PROFILE.name)
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
private fun MainShellScreen(
    container: AppContainer,
    requestedTabName: String?,
    onRequestedTabConsumed: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenRecipeDetail: (String) -> Unit,
    onOpenMealPlan: () -> Unit,
    onOpenShopping: () -> Unit,
    onLoggedOut: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }

    LaunchedEffect(requestedTabName) {
        val target = requestedTabName?.let { name ->
            MainTab.entries.firstOrNull { it.name == name }
        }
        if (target != null) {
            selectedTab = target
            onRequestedTabConsumed()
        }
    }

    val homeVm: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            container.authRepository,
            container.pantryRepository,
            container.recipeRepository
        )
    )
    val pantryVm: PantryViewModel = viewModel(
        factory = PantryViewModel.Factory(container.pantryRepository)
    )
    val recipesVm: RecipesViewModel = viewModel(
        factory = RecipesViewModel.Factory(container.recipeRepository, container.authRepository)
    )
    val profileVm: ProfileViewModel = viewModel(
        factory = ProfileViewModel.Factory(container.authRepository, container.preferences)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 720.dp

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
            ) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    header = {
                        FloatingActionButton(
                            onClick = onOpenScan,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .testTag("nav_center_scan_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = "Foto Kulkas")
                        }
                    }
                ) {
                    MainTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    TabContent(
                        selectedTab = selectedTab,
                        homeVm = homeVm,
                        pantryVm = pantryVm,
                        recipesVm = recipesVm,
                        profileVm = profileVm,
                        onSelectTab = { selectedTab = it },
                        onOpenScan = onOpenScan,
                        onOpenRecipeDetail = onOpenRecipeDetail,
                        onOpenMealPlan = onOpenMealPlan,
                        onOpenShopping = onOpenShopping,
                        onLoggedOut = onLoggedOut
                    )
                }
            }
        } else {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    FotkulBottomBar(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onScanClick = onOpenScan
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding()
                        .padding(innerPadding)
                ) {
                    TabContent(
                        selectedTab = selectedTab,
                        homeVm = homeVm,
                        pantryVm = pantryVm,
                        recipesVm = recipesVm,
                        profileVm = profileVm,
                        onSelectTab = { selectedTab = it },
                        onOpenScan = onOpenScan,
                        onOpenRecipeDetail = onOpenRecipeDetail,
                        onOpenMealPlan = onOpenMealPlan,
                        onOpenShopping = onOpenShopping,
                        onLoggedOut = onLoggedOut
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    selectedTab: MainTab,
    homeVm: HomeViewModel,
    pantryVm: PantryViewModel,
    recipesVm: RecipesViewModel,
    profileVm: ProfileViewModel,
    onSelectTab: (MainTab) -> Unit,
    onOpenScan: () -> Unit,
    onOpenRecipeDetail: (String) -> Unit,
    onOpenMealPlan: () -> Unit,
    onOpenShopping: () -> Unit,
    onLoggedOut: () -> Unit
) {
    when (selectedTab) {
        MainTab.HOME -> HomeScreen(
            viewModel = homeVm,
            onOpenScan = onOpenScan,
            onOpenPantry = { onSelectTab(MainTab.PANTRY) },
            onOpenRecipeDetail = onOpenRecipeDetail,
            onOpenRecipesTab = { onSelectTab(MainTab.RECIPES) },
            onOpenMealPlan = onOpenMealPlan,
            onOpenShopping = onOpenShopping,
            onOpenProfile = { onSelectTab(MainTab.PROFILE) }
        )
        MainTab.PANTRY -> PantryScreen(
            viewModel = pantryVm,
            onOpenScan = onOpenScan
        )
        MainTab.RECIPES -> RecipesScreen(
            viewModel = recipesVm,
            onOpenRecipeDetail = onOpenRecipeDetail,
            onOpenMealPlan = onOpenMealPlan,
            onOpenShopping = onOpenShopping,
            onOpenUpgrade = { onSelectTab(MainTab.PROFILE) }
        )
        MainTab.PROFILE -> ProfileScreen(
            viewModel = profileVm,
            onLoggedOut = onLoggedOut
        )
    }
}

@Composable
private fun FotkulBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onScanClick: () -> Unit
) {
    Surface(
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavTabItem(
                tab = MainTab.HOME,
                selected = selectedTab == MainTab.HOME,
                onClick = { onSelectTab(MainTab.HOME) },
                modifier = Modifier.weight(1f)
            )
            BottomNavTabItem(
                tab = MainTab.PANTRY,
                selected = selectedTab == MainTab.PANTRY,
                onClick = { onSelectTab(MainTab.PANTRY) },
                modifier = Modifier.weight(1f)
            )

            // Prominent center camera button: FOTO
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1.1f)
                    .offset(y = (-6).dp)
                    .clickable(onClick = onScanClick)
                    .semantics { contentDescription = "Foto Kulkas" }
                    .testTag("nav_center_scan_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "FOTO",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            BottomNavTabItem(
                tab = MainTab.RECIPES,
                selected = selectedTab == MainTab.RECIPES,
                onClick = { onSelectTab(MainTab.RECIPES) },
                modifier = Modifier.weight(1f)
            )
            BottomNavTabItem(
                tab = MainTab.PROFILE,
                selected = selectedTab == MainTab.PROFILE,
                onClick = { onSelectTab(MainTab.PROFILE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavTabItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("nav_tab_${tab.name.lowercase()}")
    ) {
        Icon(
            imageVector = tabIcon(tab),
            contentDescription = tab.label,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

private fun tabIcon(tab: MainTab): ImageVector = when (tab) {
    MainTab.HOME -> Icons.Rounded.Home
    MainTab.PANTRY -> Icons.Rounded.Kitchen
    MainTab.RECIPES -> Icons.Rounded.RestaurantMenu
    MainTab.PROFILE -> Icons.Rounded.Person
}
