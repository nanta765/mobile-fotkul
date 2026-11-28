package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.core.storage.SessionPreferences
import com.example.core.theme.FotkulTheme
import com.example.features.auth.data.AuthRepository
import com.example.features.auth.domain.AuthResponse
import com.example.features.auth.domain.QuotaUsage
import com.example.features.auth.domain.UpdateProfileRequest
import com.example.features.auth.domain.UserProfile
import com.example.features.auth.presentation.AuthScreen
import com.example.features.auth.presentation.AuthViewModel
import com.example.features.meal_plan.presentation.LockedMealPlanView
import com.example.features.pantry.domain.IngredientCategory
import com.example.features.recipes.domain.Recipe
import com.example.features.recipes.presentation.RecipeCard
import com.example.features.scan.domain.EditableScanIngredient
import com.example.features.scan.presentation.ScanConfirmationContent
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FotkulComposeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `scan confirmation screen shows low confidence warning`() {
        val detected = listOf(
            EditableScanIngredient(
                localId = "1",
                name = "Telur Ayam",
                category = IngredientCategory.MAIN,
                amountText = "4",
                unit = "butir",
                confidence = "high"
            ),
            EditableScanIngredient(
                localId = "2",
                name = "Daun Bawang",
                category = IngredientCategory.MAIN,
                amountText = "2",
                unit = "batang",
                confidence = "low"
            )
        )

        composeRule.setContent {
            FotkulTheme {
                ScanConfirmationContent(
                    items = detected,
                    isSaving = false,
                    errorMessage = null,
                    onUpdateItem = {},
                    onRemoveItem = {},
                    onAddMissed = {},
                    onSaveToPantry = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Konfirmasi Bahan Terdeteksi").assertIsDisplayed()
        composeRule.onNodeWithTag("scan_item_card_2").performScrollTo()
        composeRule.onNodeWithText("Daun Bawang").assertIsDisplayed()
        composeRule.onNodeWithTag("low_confidence_warning").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `recipe card displays Lengkap and Kurang 2 bahan badges`() {
        val completeRecipe = Recipe(
            id = "r1",
            title = "Orak-Arik Telur",
            cookTimeMinutes = 15,
            servings = 2,
            ingredients = emptyList(),
            steps = emptyList(),
            missingCount = 0,
            estimatedExtraCost = 0,
            badge = "Lengkap"
        )
        val missingRecipe = Recipe(
            id = "r2",
            title = "Tumis Ayam Kecap",
            cookTimeMinutes = 20,
            servings = 2,
            ingredients = emptyList(),
            steps = emptyList(),
            missingCount = 2,
            estimatedExtraCost = 8500,
            badge = "Kurang 2 bahan"
        )

        composeRule.setContent {
            FotkulTheme {
                androidx.compose.foundation.layout.Column {
                    RecipeCard(recipe = completeRecipe, isSaved = false, onClick = {}, onToggleFavorite = {})
                    RecipeCard(recipe = missingRecipe, isSaved = true, onClick = {}, onToggleFavorite = {})
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Lengkap").assertIsDisplayed()
        composeRule.onNodeWithText("Kurang 2 bahan").assertIsDisplayed()
        composeRule.onNodeWithText("Estimasi biaya tambahan: Rp 8.500").assertIsDisplayed()
    }

    @Test
    fun `locked meal plan view displays premium unlock prompt`() {
        composeRule.setContent {
            FotkulTheme {
                LockedMealPlanView(onUnlockClick = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("meal_plan_locked_view").assertIsDisplayed()
        composeRule.onNodeWithText("Menu Mingguan Khusus Premium").assertIsDisplayed()
        composeRule.onNodeWithTag("meal_plan_unlock_button").assertIsDisplayed()
    }

    @Test
    fun `auth form shows realtime email and password validation errors`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = SessionPreferences(context)
        val fakeRepo = object : AuthRepository {
            private val dummyUser = UserProfile("1", "Raka", "raka@kos.id")
            override suspend fun login(email: String, password: String) = AuthResponse("t", dummyUser)
            override suspend fun register(name: String, email: String, password: String) = AuthResponse("t", dummyUser)
            override suspend fun loginDemo() = AuthResponse("t", dummyUser)
            override suspend fun getMe() = dummyUser
            override suspend fun updateMe(request: UpdateProfileRequest) = dummyUser
            override suspend fun getUsageToday() = QuotaUsage(0, 3, false)
            override suspend fun upgradePremiumDemo() = dummyUser.copy(isPremium = true)
            override suspend fun logout() {}
        }
        val vm = AuthViewModel(fakeRepo, prefs)

        composeRule.setContent {
            FotkulTheme {
                AuthScreen(viewModel = vm, onAuthenticated = {})
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("email_input").performTextInput("bukan-email")
        composeRule.onNodeWithTag("password_input").performTextInput("1234")
        composeRule.onNodeWithTag("auth_submit_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Format email belum valid").assertIsDisplayed()
        composeRule.onNodeWithText("Kata sandi minimal 8 karakter").assertIsDisplayed()
    }
}
