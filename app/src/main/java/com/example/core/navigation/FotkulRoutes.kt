package com.example.core.navigation

object FotkulRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val AUTH = "auth"
    const val MAIN = "main"
    const val SCAN = "scan"
    const val MEAL_PLAN = "meal_plan"
    const val SHOPPING = "shopping"
    const val RECIPE_DETAIL_PATTERN = "recipe_detail/{recipeId}"

    fun recipeDetail(recipeId: String): String = "recipe_detail/$recipeId"
}

enum class MainTab(val route: String, val label: String) {
    HOME("tab_home", "Beranda"),
    PANTRY("tab_pantry", "Kulkas"),
    RECIPES("tab_recipes", "Resep"),
    PROFILE("tab_profile", "Profil")
}
