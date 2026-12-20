package it.morsi.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import it.morsi.app.R
import it.morsi.app.domain.model.FoodDataSource
import it.morsi.app.domain.model.MealType
import it.morsi.app.ui.theme.MealAfternoonSnackAccent
import it.morsi.app.ui.theme.MealAfternoonSnackContainer
import it.morsi.app.ui.theme.MealBreakfastAccent
import it.morsi.app.ui.theme.MealBreakfastContainer
import it.morsi.app.ui.theme.MealDinnerAccent
import it.morsi.app.ui.theme.MealDinnerContainer
import it.morsi.app.ui.theme.MealEveningSnackAccent
import it.morsi.app.ui.theme.MealEveningSnackContainer
import it.morsi.app.ui.theme.MealLunchAccent
import it.morsi.app.ui.theme.MealLunchContainer
import it.morsi.app.ui.theme.MealMorningSnackAccent
import it.morsi.app.ui.theme.MealMorningSnackContainer

data class MealUiStyle(
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val accent: Color,
    val container: Color
)

fun MealType.uiStyle(): MealUiStyle = when (this) {
    MealType.COLAZIONE -> MealUiStyle(
        labelRes = R.string.meal_breakfast,
        icon = MorsiIcons.Breakfast,
        accent = MealBreakfastAccent,
        container = MealBreakfastContainer
    )
    MealType.PRANZO -> MealUiStyle(
        labelRes = R.string.meal_lunch,
        icon = MorsiIcons.Lunch,
        accent = MealLunchAccent,
        container = MealLunchContainer
    )
    MealType.CENA -> MealUiStyle(
        labelRes = R.string.meal_dinner,
        icon = MorsiIcons.Dinner,
        accent = MealDinnerAccent,
        container = MealDinnerContainer
    )
    MealType.SPUNTINO_MATTUTINO -> MealUiStyle(
        labelRes = R.string.meal_morning_snack,
        icon = MorsiIcons.MorningSnack,
        accent = MealMorningSnackAccent,
        container = MealMorningSnackContainer
    )
    MealType.SPUNTINO_POMERIDIANO -> MealUiStyle(
        labelRes = R.string.meal_afternoon_snack,
        icon = MorsiIcons.AfternoonSnack,
        accent = MealAfternoonSnackAccent,
        container = MealAfternoonSnackContainer
    )
    MealType.SPUNTINO_DOPOCENA -> MealUiStyle(
        labelRes = R.string.meal_evening_snack,
        icon = MorsiIcons.EveningSnack,
        accent = MealEveningSnackAccent,
        container = MealEveningSnackContainer
    )
}

@StringRes
fun FoodDataSource.labelRes(): Int = when (this) {
    FoodDataSource.USER -> R.string.source_user
    FoodDataSource.SAMPLE -> R.string.source_sample
    FoodDataSource.OPEN_FOOD_FACTS -> R.string.source_open_food_facts
    FoodDataSource.CREA -> R.string.source_crea
    FoodDataSource.USDA -> R.string.source_usda
    FoodDataSource.SERVER -> R.string.source_server
}
