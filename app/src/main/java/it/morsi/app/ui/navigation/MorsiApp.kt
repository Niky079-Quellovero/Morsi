package it.morsi.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import it.morsi.app.R
import it.morsi.app.di.AppContainer
import it.morsi.app.ui.catalog.AlimentiScreen
import it.morsi.app.ui.components.MorsiIcons
import it.morsi.app.ui.components.uiStyle
import it.morsi.app.ui.dashboard.DiarioScreen
import it.morsi.app.ui.settings.ImpostazioniScreen
import it.morsi.app.ui.state.CatalogViewModel
import it.morsi.app.ui.state.DiaryViewModel
import it.morsi.app.ui.state.MorsiViewModelFactory
import it.morsi.app.ui.state.SettingsStatsViewModel
import it.morsi.app.ui.statistics.StatisticheScreen
import it.morsi.app.ui.statistics.StatisticsPeriod
import it.morsi.app.domain.model.MeasurementSystem
import it.morsi.app.domain.model.AccentPalette
import it.morsi.app.domain.model.MealType
import it.morsi.app.ui.theme.MorsiSage
import it.morsi.app.ui.theme.MorsiSageContainer
import kotlinx.coroutines.launch

enum class AppDestination(
    @param:StringRes val labelRes: Int,
    val icon: ImageVector
) {
    DIARIO(R.string.nav_diary, MorsiIcons.NavDiary),
    ALIMENTI(R.string.nav_foods, MorsiIcons.NavFoods),
    STATISTICHE(R.string.nav_statistics, MorsiIcons.NavStats),
    IMPOSTAZIONI(R.string.nav_settings, MorsiIcons.NavSettings)
}

@Composable
fun MorsiApp(container: AppContainer) {
    val factory = remember(container) { MorsiViewModelFactory(container) }
    val diaryViewModel: DiaryViewModel = viewModel(factory = factory)
    val catalogViewModel: CatalogViewModel = viewModel(factory = factory)
    val settingsStatsViewModel: SettingsStatsViewModel = viewModel(factory = factory)

    val diaryState by diaryViewModel.uiState.collectAsStateWithLifecycle()
    val catalogState by catalogViewModel.uiState.collectAsStateWithLifecycle()
    val statsState by settingsStatsViewModel.statsState.collectAsStateWithLifecycle()
    val settingsState by settingsStatsViewModel.settingsState.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DIARIO) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun showMessage(text: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = text,
                duration = SnackbarDuration.Short
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        bottomBar = {
            Box {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outline
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    AppDestination.entries.forEach { destination ->
                        val selected = destination == currentDestination
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentDestination = destination },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = stringResource(destination.labelRes),
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(destination.labelRes),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = androidx.compose.ui.unit.TextUnit(0.2f, androidx.compose.ui.unit.TextUnitType.Sp)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentDestination,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220))) togetherWith
                        fadeOut(tween(140))
                },
                label = "MorsiNavigation"
            ) { destination ->
                when (destination) {
                AppDestination.DIARIO -> DiarioScreen(
                    state = diaryState,
                    onAnalyzePhoto = diaryViewModel::analyzeFoodPhoto,
                    onSearchCatalog = diaryViewModel::searchCatalogFoods,
                    onSaveAiRecipe = { name, ingredients, meal ->
                        diaryViewModel.saveAiDishAsRecipe(name, ingredients, meal)
                        showMessage("Ricetta salvata nel diario")
                    },
                    onPreviousDay = diaryViewModel::previousDay,
                    onNextDay = diaryViewModel::nextDay,
                    onSelectDate = diaryViewModel::selectDate,
                    onReturnToday = diaryViewModel::returnToday,
                    onAddCatalogEntry = { food, meal, qty, unit, saveAsFavorite ->
                        diaryViewModel.addFoodToMeal(food, meal, qty, unit, saveAsFavorite)
                        showMessage(context.getString(R.string.diary_entry_saved))
                    },
                    onSaveManualEntry = { existing, name, meal, qty, unit, kcal, p, c, g, base, saveAsFavorite ->
                        diaryViewModel.saveManualEntry(
                            existing, name, meal, qty, unit, kcal, p, c, g, base, saveAsFavorite
                        )
                        showMessage(context.getString(R.string.diary_entry_saved))
                    },
                    onDeleteEntry = { id ->
                        diaryViewModel.deleteEntry(id)
                        showMessage(context.getString(R.string.diary_entry_deleted))
                    },
                    onUpdateEntryQuantity = { entry, quantity ->
                        diaryViewModel.updateEntryQuantity(entry, quantity)
                    },
                    onQuickAddFrequent = { item, meal ->
                        diaryViewModel.quickAddFrequentFood(item, meal)
                        val mealName = context.getString(meal.uiStyle().labelRes)
                        showMessage(context.getString(R.string.quick_add_added_to_meal, mealName))
                    },
                    onApplyTemplate = { template, meal ->
                        diaryViewModel.applyTemplate(template, meal)
                        val mealName = context.getString(meal.uiStyle().labelRes)
                        showMessage(context.getString(R.string.quick_add_added_to_meal, mealName))
                    },
                    onRemoveTemplate = { template ->
                        diaryViewModel.removeTemplate(template)
                        showMessage(context.getString(R.string.diary_shortcut_removed))
                    }
                )

                AppDestination.ALIMENTI -> AlimentiScreen(
                    state = catalogState,
                    onSearchChange = catalogViewModel::updateSearchQuery,
                    onToggleFavoritesFilter = catalogViewModel::setOnlyFavorites,
                    onSaveFood = { food ->
                        catalogViewModel.saveFood(food)
                        showMessage(context.getString(R.string.diary_entry_saved))
                    },
                    onToggleFavorite = catalogViewModel::toggleFavorite,
                    onSaveFoodPortion = catalogViewModel::saveFoodPortion,
                    onDeleteFoodPortion = catalogViewModel::deleteFoodPortion,
                    onDeleteFood = catalogViewModel::deleteFood,
                    onAddFoodToDiary = { food, meal, qty, unit, gramsPerPiece ->
                        diaryViewModel.addFoodToMeal(food, meal, qty, unit, saveAsFavorite = false, gramsPerPieceOverride = gramsPerPiece)
                        val mealName = context.getString(meal.uiStyle().labelRes)
                        showMessage(context.getString(R.string.quick_add_added_to_meal, mealName))
                    },
                    onSaveFoodShortcut = { food, qty, unit ->
                        catalogViewModel.saveFoodShortcut(food, qty, unit)
                        showMessage(context.getString(R.string.diary_shortcut_saved))
                    },
                    onLoadSampleCatalog = {
                        catalogViewModel.loadSampleCatalog()
                        showMessage(context.getString(R.string.foods_sample_loaded))
                    },
                    onRemoveSampleCatalog = {
                        catalogViewModel.removeSampleCatalog()
                        showMessage(context.getString(R.string.foods_sample_removed))
                    },
                    onSaveRecipe = { id, name, desc, ingredients ->
                        catalogViewModel.saveRecipe(id, name, desc, ingredients)
                        showMessage(context.getString(R.string.diary_entry_saved))
                    },
                    onDeleteRecipe = catalogViewModel::deleteRecipe,
                    onAddRecipeToDiary = { recipe, meal, portionGrams ->
                        diaryViewModel.addRecipeToMeal(recipe, meal, portionGrams)
                        val mealName = context.getString(meal.uiStyle().labelRes)
                        showMessage(context.getString(R.string.quick_add_added_to_meal, mealName))
                    },
                    onSaveRecipeShortcut = { recipe ->
                        catalogViewModel.saveRecipeShortcut(recipe)
                        showMessage(context.getString(R.string.diary_shortcut_saved))
                    }
                )

                AppDestination.STATISTICHE -> StatisticheScreen(
                    state = statsState,
                    onSelectPeriod = settingsStatsViewModel::selectStatisticsPeriod
                )

                AppDestination.IMPOSTAZIONI -> ImpostazioniScreen(
                    state = settingsState,
                    onSelectSolidUnit = settingsStatsViewModel::setDefaultSolidUnit,
                    onSelectLiquidUnit = settingsStatsViewModel::setDefaultLiquidUnit,
                    onSelectMeasurementSystem = settingsStatsViewModel::setMeasurementSystem,
                    onSelectAccentPalette = settingsStatsViewModel::setAccentPalette,
                    onSelectThemeMode = settingsStatsViewModel::setThemeMode,
                    onLoadSampleCatalog = {
                        settingsStatsViewModel.loadSampleCatalog()
                        showMessage(context.getString(R.string.foods_sample_loaded))
                    },
                    onRemoveSampleCatalog = {
                        settingsStatsViewModel.removeSampleCatalog()
                        showMessage(context.getString(R.string.foods_sample_removed))
                    },
                    onServerUrlChange = settingsStatsViewModel::updateServerUrl,
                    onTestServerConnection = settingsStatsViewModel::testServerConnection,
                    onAccountEmailChange = settingsStatsViewModel::updateAccountEmail,
                    onAccountPasswordChange = settingsStatsViewModel::updateAccountPassword,
                    onRegisterAccount = settingsStatsViewModel::registerAccount,
                    onLoginAccount = settingsStatsViewModel::loginAccount,
                    onLogoutAccount = settingsStatsViewModel::logoutAccount
                )
                }
            }
        }
    }
}