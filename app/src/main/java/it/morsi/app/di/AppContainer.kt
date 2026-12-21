package it.morsi.app.di

import android.content.Context
import it.morsi.app.data.local.MorsiDatabase
import it.morsi.app.data.remote.AccountRepository
import it.morsi.app.data.remote.FoodVisionRepository
import it.morsi.app.data.remote.ServerConnectionRepository
import it.morsi.app.data.remote.ServerFoodCatalogRepository
import it.morsi.app.data.repository.DiaryRepository
import it.morsi.app.data.repository.FoodRepository
import it.morsi.app.data.repository.MealTemplateRepository
import it.morsi.app.data.repository.RecipeRepository
import it.morsi.app.data.repository.RoomDiaryRepository
import it.morsi.app.data.repository.RoomFoodRepository
import it.morsi.app.data.repository.RoomMealTemplateRepository
import it.morsi.app.data.repository.RoomRecipeRepository
import it.morsi.app.data.repository.SettingsRepository
import it.morsi.app.data.repository.SharedPrefsSettingsRepository

/**
 * Lightweight dependency container keeping Room and repository wiring out of
 * Activities and Composables. Ready to swap in remote data sources in Morsi 0.3.
 */
class AppContainer(context: Context) {

    private val database: MorsiDatabase by lazy {
        MorsiDatabase.create(context)
    }

    val foodRepository: FoodRepository by lazy {
        RoomFoodRepository(database.foodDao(), database.foodPortionDao())
    }

    val diaryRepository: DiaryRepository by lazy {
        RoomDiaryRepository(database.mealEntryDao(), database.foodDao())
    }

    val recipeRepository: RecipeRepository by lazy {
        RoomRecipeRepository(database.recipeDao(), database.foodDao())
    }

    val mealTemplateRepository: MealTemplateRepository by lazy {
        RoomMealTemplateRepository(
            database.mealTemplateDao(),
            database.mealEntryDao(),
            database.foodDao()
        )
    }

    val accountRepository: AccountRepository by lazy { AccountRepository(context) }

    val foodVisionRepository: FoodVisionRepository by lazy { FoodVisionRepository() }

    val serverFoodCatalogRepository: ServerFoodCatalogRepository by lazy { ServerFoodCatalogRepository() }

    val serverConnectionRepository: ServerConnectionRepository by lazy {
        ServerConnectionRepository(context)
    }

    val settingsRepository: SettingsRepository by lazy {
        SharedPrefsSettingsRepository(context)
    }
}
