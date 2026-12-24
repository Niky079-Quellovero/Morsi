package it.morsi.app.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import it.morsi.app.data.repository.DiaryRepository
import it.morsi.app.data.repository.FoodRepository
import it.morsi.app.data.repository.IngredientInput
import it.morsi.app.data.repository.MealTemplateRepository
import it.morsi.app.data.repository.RecipeRepository
import it.morsi.app.data.repository.SettingsRepository
import android.graphics.Bitmap
import it.morsi.app.data.remote.AccountRepository
import it.morsi.app.data.remote.FoodVisionRepository
import it.morsi.app.data.remote.FoodVisionResult
import it.morsi.app.data.remote.ServerConnectionRepository
import it.morsi.app.data.remote.ServerFoodCatalogRepository
import it.morsi.app.di.AppContainer
import it.morsi.app.domain.model.Food
import it.morsi.app.domain.model.FoodPortion
import it.morsi.app.domain.model.AccentPalette
import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.FrequentFood
import it.morsi.app.domain.model.MealEntry
import it.morsi.app.domain.model.MealTemplate
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.ThemeMode
import it.morsi.app.domain.model.Recipe
import it.morsi.app.domain.model.SyncStatus
import it.morsi.app.ui.catalog.CatalogUiState
import it.morsi.app.ui.dashboard.DiaryUiState
import it.morsi.app.ui.settings.SettingsUiState
import it.morsi.app.ui.statistics.StatisticsPeriod
import it.morsi.app.ui.statistics.FoodStatistic
import it.morsi.app.ui.statistics.StatisticsUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModel(
    private val diaryRepository: DiaryRepository,
    private val foodRepository: FoodRepository,
    private val templateRepository: MealTemplateRepository,
    private val recipeRepository: RecipeRepository,
    settingsRepository: SettingsRepository,
    private val remoteFoodCatalogRepository: ServerFoodCatalogRepository,
    private val serverConnectionRepository: ServerConnectionRepository,
    private val accountRepository: AccountRepository,
    private val foodVisionRepository: FoodVisionRepository
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())
    private var remoteSearchJob: Job? = null

    suspend fun analyzeFoodPhoto(bitmap: Bitmap, localFoods: List<Food>): FoodVisionResult = foodVisionRepository.analyze(
        baseUrl = serverConnectionRepository.state.value.baseUrl,
        bitmap = bitmap,
        localFoods = localFoods
    )

    fun searchCatalogFoods(query: String) {
        remoteSearchJob?.cancel()
        if (query.trim().length < 2) return
        remoteSearchJob = viewModelScope.launch {
            delay(650)
            val remoteFoods = remoteFoodCatalogRepository.search(
                baseUrl = serverConnectionRepository.state.value.baseUrl,
                query = query
            )
            remoteFoods.forEach { food ->
                if (foodRepository.getFoodById(food.id) == null) foodRepository.saveFood(food)
            }
        }
    }

    private val entriesForSelectedDate = selectedDate.flatMapLatest { date ->
        diaryRepository.observeEntriesForDate(date)
    }

    val uiState: StateFlow<DiaryUiState> = combine(
        selectedDate,
        entriesForSelectedDate,
        foodRepository.observeFoods(),
        diaryRepository.observeFrequentFoods(limit = 6),
        templateRepository.observeTemplates(),
        settingsRepository.settings,
        diaryRepository.observeAllEntries(),
        recipeRepository.observeRecipes()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val foods = values[2] as List<Food>
        val history = values[6] as List<MealEntry>
        val foodsById = foods.associateBy { it.id }
        val frequentByMeal = MealType.entries.associateWith { meal ->
            history.asSequence()
                .filter { it.mealType == meal && it.foodId != null }
                .groupBy { it.foodId!! }
                .mapNotNull { (foodId, entries) ->
                    val food = foodsById[foodId] ?: return@mapNotNull null
                    val latest = entries.maxByOrNull { it.createdAt } ?: return@mapNotNull null
                    FrequentFood(food, entries.size, latest.quantity, latest.measurementUnit, latest.createdAt)
                }
                .sortedWith(compareByDescending<FrequentFood> { it.usageCount }.thenByDescending { it.lastUsedAt })
                .take(3)
                .toList()
        }
        val recentFoods = history.asSequence()
            .filter { it.foodId != null }
            .sortedByDescending { it.createdAt }
            .distinctBy { it.foodId }
            .mapNotNull { entry -> entry.foodId?.let(foodsById::get) }
            .take(8)
            .toList()
        DiaryUiState(
            selectedDate = values[0] as LocalDate,
            entries = values[1] as List<MealEntry>,
            catalogFoods = foods,
            frequentFoods = values[3] as List<FrequentFood>,
            recentFoods = recentFoods,
            frequentFoodsByMeal = frequentByMeal,
            templates = values[4] as List<MealTemplate>,
            defaultSolidUnit = (values[5] as it.morsi.app.domain.model.AppSettings).defaultSolidUnit,
            defaultLiquidUnit = (values[5] as it.morsi.app.domain.model.AppSettings).defaultLiquidUnit,
            measurementSystem = (values[5] as it.morsi.app.domain.model.AppSettings).measurementSystem,
            recipes = values[7] as List<Recipe>
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiaryUiState()
    )

    fun previousDay() {
        selectedDate.value = selectedDate.value.minusDays(1)
    }

    fun nextDay() {
        selectedDate.value = selectedDate.value.plusDays(1)
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun returnToday() {
        selectedDate.value = LocalDate.now()
    }

    fun addFoodToMeal(
        food: Food,
        mealType: MealType,
        quantity: Double,
        unit: MeasurementUnit,
        saveAsFavorite: Boolean,
        gramsPerPieceOverride: Double? = null
    ) {
        viewModelScope.launch {
            // Persist catalog metadata independently from a one-off custom portion selected for this entry.
            val savedFood = foodRepository.getFoodById(food.id)
            if (savedFood == null || savedFood.gramsPerPiece != food.gramsPerPiece) {
                foodRepository.saveFood(food)
            }
            diaryRepository.addFoodToMeal(
                food = if (gramsPerPieceOverride != null) food.copy(gramsPerPiece = gramsPerPieceOverride) else food,
                mealType = mealType,
                date = selectedDate.value,
                quantity = quantity,
                unit = unit
            )
            if (saveAsFavorite) {
                foodRepository.setFavorite(food.id, true)
            }
        }
    }

    fun saveAiDishAsRecipe(name: String, ingredients: List<IngredientInput>, mealType: MealType) {
        viewModelScope.launch {
            if (ingredients.isEmpty()) return@launch
            val recipe = recipeRepository.saveRecipe(
                existingId = null,
                name = name,
                description = "Ricetta creata dal riconoscimento AI",
                ingredients = ingredients
            )
            val portion = recipe.totalWeightGrams ?: 100.0
            diaryRepository.addRecipeToMeal(recipe, mealType, selectedDate.value, portion)
        }
    }

    fun addRecipeToMeal(
        recipe: Recipe,
        mealType: MealType,
        portionGrams: Double
    ) {
        viewModelScope.launch {
            diaryRepository.addRecipeToMeal(
                recipe = recipe,
                mealType = mealType,
                date = selectedDate.value,
                portionGrams = portionGrams
            )
        }
    }

    fun saveManualEntry(
        existingEntry: MealEntry?,
        name: String,
        mealType: MealType,
        quantity: Double,
        unit: MeasurementUnit,
        caloriesPer100: Double,
        proteinPer100: Double,
        carbsPer100: Double,
        fatPer100: Double,
        baseUnit: MeasurementUnit,
        saveAsFavorite: Boolean
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            var linkedFoodId = existingEntry?.foodId

            if (existingEntry == null) {
                val createdFood = foodRepository.saveFood(
                    Food(
                        id = UUID.randomUUID().toString(),
                        name = name,
                        category = "Altro",
                        caloriesPer100 = caloriesPer100,
                        proteinPer100 = proteinPer100,
                        carbohydratesPer100 = carbsPer100,
                        fatPer100 = fatPer100,
                        measurementUnit = baseUnit,
                        dataSource = FoodDataSource.USER,
                        isUserCreated = true,
                        isFavorite = saveAsFavorite,
                        createdAt = now,
                        updatedAt = now,
                        syncStatus = SyncStatus.LOCAL_ONLY
                    )
                )
                linkedFoodId = createdFood.id
                // Every manual food is saved to the local catalog. The optional star marks it as a favorite.

            }

            val entry = MealEntry(
                id = existingEntry?.id ?: UUID.randomUUID().toString(),
                foodId = linkedFoodId,
                recipeId = existingEntry?.recipeId,
                displayName = name,
                mealType = mealType,
                quantity = quantity,
                measurementUnit = unit,
                date = existingEntry?.date ?: selectedDate.value,
                caloriesPer100 = caloriesPer100,
                proteinPer100 = proteinPer100,
                carbohydratesPer100 = carbsPer100,
                fatPer100 = fatPer100,
                baseUnit = baseUnit,
                isFromSample = existingEntry?.isFromSample ?: false,
                gramsPerPiece = existingEntry?.gramsPerPiece,
                createdAt = existingEntry?.createdAt ?: now,
                updatedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            )
            diaryRepository.saveEntry(entry)
        }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch {
            diaryRepository.deleteEntry(id)
        }
    }

    fun updateEntryQuantity(entry: MealEntry, quantity: Double) {
        if (!quantity.isFinite() || quantity <= 0.0) return
        viewModelScope.launch {
            diaryRepository.saveEntry(entry.copy(quantity = quantity))
        }
    }

    fun quickAddFrequentFood(item: FrequentFood, mealType: MealType) {
        viewModelScope.launch {
            diaryRepository.addFoodToMeal(
                food = item.food,
                mealType = mealType,
                date = selectedDate.value,
                quantity = item.lastQuantity,
                unit = item.lastUnit
            )
        }
    }

    fun applyTemplate(template: MealTemplate, mealType: MealType) {
        viewModelScope.launch {
            templateRepository.applyTemplateToMeal(
                template = template,
                mealType = mealType,
                date = selectedDate.value
            )
        }
    }

    fun removeTemplate(template: MealTemplate) {
        viewModelScope.launch {
            templateRepository.deleteTemplate(template.id)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModel(
    private val foodRepository: FoodRepository,
    private val diaryRepository: DiaryRepository,
    private val recipeRepository: RecipeRepository,
    private val templateRepository: MealTemplateRepository,
    settingsRepository: SettingsRepository,
    private val remoteFoodCatalogRepository: ServerFoodCatalogRepository,
    private val serverConnectionRepository: ServerConnectionRepository
) : ViewModel() {

    private var remoteSearchJob: Job? = null
    private val searchQuery = MutableStateFlow("")
    private val onlyFavorites = MutableStateFlow(false)

    private val filteredFoods = combine(searchQuery, onlyFavorites) { query, fav ->
        query to fav
    }.flatMapLatest { (query, fav) ->
        foodRepository.observeFoods(query = query, onlyFavorites = fav)
    }

    val uiState: StateFlow<CatalogUiState> = combine(
        searchQuery,
        onlyFavorites,
        filteredFoods,
        foodRepository.observeFoods(),
        diaryRepository.observeAllEntries(),
        recipeRepository.observeRecipes(),
        foodRepository.observeSampleFoodCount(),
        settingsRepository.settings,
        foodRepository.observeFoodPortions()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        CatalogUiState(
            searchQuery = values[0] as String,
            onlyFavorites = values[1] as Boolean,
            foods = values[2] as List<Food>,
            allFoodsForRecipes = values[3] as List<Food>,
            favoriteFoods = (values[3] as List<Food>).filter { it.isFavorite }.take(8),
            recipes = values[5] as List<Recipe>,
            sampleFoodCount = values[6] as Int,
            defaultSolidUnit = (values[7] as it.morsi.app.domain.model.AppSettings).defaultSolidUnit,
            defaultLiquidUnit = (values[7] as it.morsi.app.domain.model.AppSettings).defaultLiquidUnit,
            measurementSystem = (values[7] as it.morsi.app.domain.model.AppSettings).measurementSystem,
            foodPortions = values[8] as List<FoodPortion>
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CatalogUiState()
    )

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
        remoteSearchJob?.cancel()
        if (query.trim().length < 2) return
        remoteSearchJob = viewModelScope.launch {
            delay(650)
            val remoteFoods = remoteFoodCatalogRepository.search(
                baseUrl = serverConnectionRepository.state.value.baseUrl,
                query = query
            )
            remoteFoods.forEach { food ->
                if (foodRepository.getFoodById(food.id) == null) {
                    foodRepository.saveFood(food)
                }
            }
        }
    }

    fun setOnlyFavorites(favoritesOnly: Boolean) {
        onlyFavorites.value = favoritesOnly
    }

    fun saveFood(food: Food) {
        viewModelScope.launch { foodRepository.saveFood(food) }
    }

    fun saveFoodPortion(portion: FoodPortion) {
        viewModelScope.launch { foodRepository.saveFoodPortion(portion) }
    }

    fun deleteFoodPortion(portion: FoodPortion) {
        viewModelScope.launch { foodRepository.deleteFoodPortion(portion.id) }
    }

    fun toggleFavorite(food: Food) {
        viewModelScope.launch { foodRepository.setFavorite(food.id, !food.isFavorite) }
    }

    fun deleteFood(food: Food) {
        viewModelScope.launch { foodRepository.deleteFood(food.id) }
    }

    fun loadSampleCatalog() {
        viewModelScope.launch { foodRepository.loadSampleCatalog() }
    }

    fun removeSampleCatalog() {
        viewModelScope.launch { foodRepository.removeSampleCatalog() }
    }

    fun saveRecipe(
        existingId: String?,
        name: String,
        description: String?,
        ingredients: List<IngredientInput>
    ) {
        viewModelScope.launch {
            recipeRepository.saveRecipe(existingId, name, description, ingredients)
        }
    }

    fun deleteRecipe(recipe: Recipe) {
        viewModelScope.launch { recipeRepository.deleteRecipe(recipe.id) }
    }

    fun saveFoodShortcut(food: Food, quantity: Double, unit: MeasurementUnit) {
        viewModelScope.launch { templateRepository.saveFoodShortcut(food, quantity, unit) }
    }

    fun saveRecipeShortcut(recipe: Recipe) {
        viewModelScope.launch { templateRepository.saveRecipeShortcut(recipe) }
    }
}

class SettingsStatsViewModel(
    private val settingsRepository: SettingsRepository,
    private val foodRepository: FoodRepository,
    diaryRepository: DiaryRepository,
    recipeRepository: RecipeRepository,
    private val serverConnectionRepository: ServerConnectionRepository,
    private val accountRepository: AccountRepository
) : ViewModel() {

    private val statisticsPeriod = MutableStateFlow(StatisticsPeriod.DAY)

    val statsState: StateFlow<StatisticsUiState> = combine(
        diaryRepository.observeRecordedDaysCount(),
        foodRepository.observeFoodCount(),
        recipeRepository.observeRecipeCount(),
        diaryRepository.observeAllEntries(),
        statisticsPeriod
    ) { days, foods, recipes, entries, period ->
        buildStatisticsState(days, foods, recipes, entries, period)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatisticsUiState()
    )

    fun selectStatisticsPeriod(period: StatisticsPeriod) {
        statisticsPeriod.value = period
    }

    private fun buildStatisticsState(
        days: Int,
        foods: Int,
        recipes: Int,
        entries: List<MealEntry>,
        period: StatisticsPeriod
    ): StatisticsUiState {
        val today = LocalDate.now()
        val keys: List<String>
        val labels: List<String>
        val rangeLabel: String
        when (period) {
            StatisticsPeriod.DAY -> {
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weekdays = (0L..6L).map { monday.plusDays(it) }
                keys = weekdays.map { it.toString() }
                labels = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom")
                val dateFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)
                rangeLabel = "Settimana dal " + monday.format(dateFormat) + " al " +
                    weekdays.last().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN))
            }
            StatisticsPeriod.MONTH -> {
                keys = (5 downTo 0).map { YearMonth.from(today).minusMonths(it.toLong()).toString() }
                labels = (5 downTo 0).map {
                    YearMonth.from(today).minusMonths(it.toLong())
                        .format(DateTimeFormatter.ofPattern("MMM yy", Locale.ITALIAN))
                        .trimEnd('.')
                }
                rangeLabel = "Ultimi 6 mesi"
            }
            StatisticsPeriod.YEAR -> {
                keys = (4 downTo 0).map { (today.year - it).toString() }
                labels = keys
                rangeLabel = "Ultimi 5 anni"
            }
        }
        fun makeBucket(
            key: String,
            label: String,
            matching: List<MealEntry>,
            children: List<it.morsi.app.ui.statistics.StatisticsBucket> = emptyList()
        ): it.morsi.app.ui.statistics.StatisticsBucket {
            val nutrition = matching.fold(it.morsi.app.domain.model.NutritionValues.ZERO) { acc, entry ->
                acc + entry.nutrition
            }
            val foods = matching.groupBy { entry -> entry.displayName.trim().ifBlank { "Alimento senza nome" } }
                .map { (name, foodEntries) -> FoodStatistic(name, foodEntries.sumOf { it.nutrition.calories }) }
                .filter { it.calories > 0.0 }
                .sortedByDescending { it.calories }
                .take(5)
            return it.morsi.app.ui.statistics.StatisticsBucket(
                label = label,
                calories = nutrition.calories,
                proteinGrams = nutrition.proteinGrams,
                carbsGrams = nutrition.carbsGrams,
                fatGrams = nutrition.fatGrams,
                recordedDays = matching.map { entry -> entry.date }.distinct().size,
                key = key,
                children = children,
                topFoods = foods
            )
        }

        val buckets = keys.mapIndexed { index, key ->
            when (period) {
                StatisticsPeriod.DAY -> {
                    val date = LocalDate.parse(key)
                    makeBucket(key, labels[index], entries.filter { it.date == date })
                }
                StatisticsPeriod.MONTH -> {
                    val month = YearMonth.parse(key)
                    val monthEntries = entries.filter { YearMonth.from(it.date) == month }
                    val days = (1..month.lengthOfMonth()).map { day ->
                        val date = month.atDay(day)
                        makeBucket(date.toString(), day.toString(), monthEntries.filter { it.date == date })
                    }
                    makeBucket(key, labels[index], monthEntries, days)
                }
                StatisticsPeriod.YEAR -> {
                    val year = key.toInt()
                    val months = (1..12).map { monthNumber ->
                        val month = YearMonth.of(year, monthNumber)
                        val monthEntries = entries.filter { YearMonth.from(it.date) == month }
                        val days = (1..month.lengthOfMonth()).map { day ->
                            val date = month.atDay(day)
                            makeBucket(date.toString(), day.toString(), monthEntries.filter { it.date == date })
                        }
                        val monthLabel = month.format(DateTimeFormatter.ofPattern("MMM", Locale.ITALIAN)).trimEnd('.')
                        makeBucket(month.toString(), monthLabel, monthEntries, days)
                    }
                    makeBucket(key, labels[index], entries.filter { it.date.year == year }, months)
                }
            }
        }
        val selectedEntries = entries.filter { entry ->
            when (period) {
                StatisticsPeriod.DAY -> entry.date.toString() in keys
                StatisticsPeriod.MONTH -> YearMonth.from(entry.date).toString() in keys
                StatisticsPeriod.YEAR -> entry.date.year.toString() in keys
            }
        }
        val topFoods = selectedEntries
            .groupBy { it.displayName.trim().ifBlank { "Alimento senza nome" } }
            .map { (name, foodEntries) ->
                FoodStatistic(name, foodEntries.sumOf { it.nutrition.calories })
            }
            .filter { it.calories > 0.0 }
            .sortedByDescending { it.calories }
            .take(5)

        return StatisticsUiState(
            recordedDaysCount = days,
            savedFoodsCount = foods,
            savedRecipesCount = recipes,
            selectedPeriod = period,
            periodRangeLabel = rangeLabel,
            buckets = buckets,
            topFoods = topFoods
        )
    }

    val settingsState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        foodRepository.observeSampleFoodCount(),
        serverConnectionRepository.state,
        accountRepository.state
    ) { settings, sampleCount, server, account ->
        SettingsUiState(
            settings = settings,
            sampleFoodCount = sampleCount,
            serverUrl = server.baseUrl,
            serverStatus = server.statusMessage,
            serverChecking = server.isChecking,
            serverConnected = server.isConnected,
            serverVersion = server.apiVersion,
            accountEmail = account.email,
            accountPassword = account.password,
            accountStatus = account.statusMessage,
            accountBusy = account.isBusy,
            accountLoggedIn = account.isLoggedIn
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun updateServerUrl(url: String) {
        serverConnectionRepository.saveBaseUrl(url)
    }

    fun testServerConnection() {
        viewModelScope.launch { serverConnectionRepository.checkConnection() }
    }

    fun updateAccountEmail(value: String) = accountRepository.updateEmail(value)

    fun updateAccountPassword(value: String) = accountRepository.updatePassword(value)

    fun registerAccount() {
        viewModelScope.launch {
            accountRepository.register(serverConnectionRepository.state.value.baseUrl)
        }
    }

    fun loginAccount() {
        viewModelScope.launch {
            accountRepository.login(serverConnectionRepository.state.value.baseUrl)
        }
    }

    fun logoutAccount() = accountRepository.logout()

    fun setDefaultSolidUnit(unit: MeasurementUnit) {
        viewModelScope.launch { settingsRepository.setDefaultSolidUnit(unit) }
    }

    fun setDefaultLiquidUnit(unit: MeasurementUnit) {
        viewModelScope.launch { settingsRepository.setDefaultLiquidUnit(unit) }
    }

    fun setMeasurementSystem(system: it.morsi.app.domain.model.MeasurementSystem) {
        viewModelScope.launch { settingsRepository.setMeasurementSystem(system) }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { settingsRepository.setAccentPalette(palette) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun loadSampleCatalog() {
        viewModelScope.launch { foodRepository.loadSampleCatalog() }
    }

    fun removeSampleCatalog() {
        viewModelScope.launch { foodRepository.removeSampleCatalog() }
    }
}

class MorsiViewModelFactory(
    private val container: AppContainer
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(DiaryViewModel::class.java) -> DiaryViewModel(
            diaryRepository = container.diaryRepository,
            foodRepository = container.foodRepository,
            templateRepository = container.mealTemplateRepository,
            recipeRepository = container.recipeRepository,
            settingsRepository = container.settingsRepository,
            remoteFoodCatalogRepository = container.serverFoodCatalogRepository,
            serverConnectionRepository = container.serverConnectionRepository,
            accountRepository = container.accountRepository,
            foodVisionRepository = container.foodVisionRepository
        ) as T

        modelClass.isAssignableFrom(CatalogViewModel::class.java) -> CatalogViewModel(
            foodRepository = container.foodRepository,
            diaryRepository = container.diaryRepository,
            recipeRepository = container.recipeRepository,
            templateRepository = container.mealTemplateRepository,
            settingsRepository = container.settingsRepository,
            remoteFoodCatalogRepository = container.serverFoodCatalogRepository,
            serverConnectionRepository = container.serverConnectionRepository
        ) as T

        modelClass.isAssignableFrom(SettingsStatsViewModel::class.java) -> SettingsStatsViewModel(
            settingsRepository = container.settingsRepository,
            foodRepository = container.foodRepository,
            diaryRepository = container.diaryRepository,
            recipeRepository = container.recipeRepository,
            serverConnectionRepository = container.serverConnectionRepository,
            accountRepository = container.accountRepository
        ) as T

        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
