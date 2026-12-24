package it.morsi.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.morsi.app.R
import it.morsi.app.domain.model.FrequentFood
import it.morsi.app.domain.model.MacroEnergyShare
import it.morsi.app.domain.model.MealEntry
import it.morsi.app.domain.model.MealTemplate
import it.morsi.app.domain.model.MealType
import it.morsi.app.domain.model.MeasurementUnit
import it.morsi.app.domain.model.NutritionCalculator
import it.morsi.app.domain.model.NutritionValues
import it.morsi.app.ui.theme.MacroCarbsColor
import it.morsi.app.ui.theme.MacroFatColor
import it.morsi.app.ui.theme.MacroProteinColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DashboardHeader(
    date: LocalDate,
    isToday: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onPickDate: () -> Unit,
    onReturnToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedDate = remember(date) {
        val formatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ITALIAN)
        date.format(formatter).replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.ITALIAN) else ch.toString()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }

            if (!isToday) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onReturnToday)
                ) {
                    Text(
                        text = stringResource(R.string.action_today),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onPreviousDay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MorsiIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.diary_prev_day_desc),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onPickDate)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = MorsiIcons.Calendar,
                        contentDescription = stringResource(R.string.diary_pick_date_desc),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onNextDay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MorsiIcons.ChevronRight,
                        contentDescription = stringResource(R.string.diary_next_day_desc),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Displays ONLY factual recorded intake and the resulting macronutrient
 * energy share (4/4/9 kcal/g). No personal targets, limits, or judgments.
 */
@Composable
fun DailySummaryCard(
    totals: NutritionValues,
    entryCount: Int,
    modifier: Modifier = Modifier
) {
    val share = remember(totals) { NutritionCalculator.macroEnergyShare(totals) }
    val kcalLabel = stringResource(R.string.unit_kcal)
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.diary_daily_calories),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    )

                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.8).sp
                                )
                            ) {
                                append(NutritionCalculator.formatCalories(totals.calories))
                            }
                            append(" ")
                            withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            ) {
                                append(kcalLabel)
                            }
                        },
                        style = MaterialTheme.typography.displaySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val subtitle = when (entryCount) {
                        0 -> stringResource(R.string.diary_no_entries_today)
                        1 -> stringResource(R.string.diary_entry_count_one)
                        else -> stringResource(R.string.diary_entry_count_many, entryCount)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                MacroShareRing(
                    share = share,
                    hasData = entryCount > 0 && totals.calories > 0.0,
                    size = 86.dp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Spacer(modifier = Modifier.height(18.dp))

            MacroSummaryRow(
                totals = totals,
                share = share
            )
        }
    }
}

@Composable
fun MacroShareRing(
    share: MacroEnergyShare,
    hasData: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 86.dp,
    strokeWidth: Dp = 8.dp
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val label = stringResource(R.string.diary_macro_share_label)
    val contentDesc = if (hasData) {
        "Ripartizione energetica: proteine ${(share.proteinFraction * 100).roundToInt()}%, carboidrati ${(share.carbsFraction * 100).roundToInt()}%, grassi ${(share.fatFraction * 100).roundToInt()}%"
    } else {
        "Nessun dato registrato"
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (hasData) {
                var startAngle = -90f
                val segments = listOf(
                    share.proteinFraction to MacroProteinColor,
                    share.carbsFraction to MacroCarbsColor,
                    share.fatFraction to MacroFatColor
                ).filter { it.first > 0.005f }

                segments.forEach { (fraction, color) ->
                    val sweep = (fraction * 360f).coerceAtLeast(1f)
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MacroDot(color = if (hasData) MacroProteinColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                MacroDot(color = if (hasData) MacroCarbsColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
                MacroDot(color = if (hasData) MacroFatColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    letterSpacing = 0.2.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MacroDot(color: Color) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun MacroSummaryRow(
    totals: NutritionValues,
    share: MacroEnergyShare,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MacroProgressColumn(
            label = stringResource(R.string.macro_protein),
            grams = totals.proteinGrams,
            shareFraction = share.proteinFraction,
            accentColor = MacroProteinColor,
            modifier = Modifier.weight(1f)
        )
        MacroProgressColumn(
            label = stringResource(R.string.macro_carbs),
            grams = totals.carbsGrams,
            shareFraction = share.carbsFraction,
            accentColor = MacroCarbsColor,
            modifier = Modifier.weight(1f)
        )
        MacroProgressColumn(
            label = stringResource(R.string.macro_fat),
            grams = totals.fatGrams,
            shareFraction = share.fatFraction,
            accentColor = MacroFatColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MacroProgressColumn(
    label: String,
    grams: Double,
    shareFraction: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val clamped = shareFraction.coerceIn(0f, 1f)
    val percent = (clamped * 100f).roundToInt()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = "${NutritionCalculator.formatGrams(grams)} g",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
        ) {
            if (clamped > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor)
                )
            }
        }

        Text(
            text = if (grams > 0.0) "$percent% kcal" else "—",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MealsSectionHeader(
    loggedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.diary_meals_header),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.diary_logged_count, loggedCount, totalCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        )
    }
}

@Composable
fun MealSectionCard(
    mealType: MealType,
    entries: List<MealEntry>,
    onAddClick: (MealType) -> Unit,
    onEntryClick: (MealEntry) -> Unit,
    onDeleteEntry: (String) -> Unit = {},
    onUpdateEntryQuantity: (MealEntry, Double) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val style = mealType.uiStyle()
    val mealTitle = stringResource(style.labelRes)
    val hasEntries = entries.isNotEmpty()
    var expanded by remember(mealType) { mutableStateOf(false) }
    val totalCalories = entries.sumOf { it.nutrition.calories }
    val kcalLabel = stringResource(R.string.unit_kcal)
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (hasEntries) style.container else style.container.copy(alpha = 0.55f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = style.icon,
                        contentDescription = null,
                        tint = if (hasEntries) style.accent else style.accent.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(interactionSource = null, indication = null, role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            expanded = !expanded
                        }
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = mealTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (entries.size) {
                            0 -> stringResource(R.string.diary_empty_meal)
                            1 -> stringResource(R.string.diary_entry_count_one)
                            else -> stringResource(R.string.diary_entry_count_many, entries.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = if (hasEntries) {
                        "${NutritionCalculator.formatCalories(totalCalories)} $kcalLabel"
                    } else {
                        "—"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (hasEntries) FontWeight.SemiBold else FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (hasEntries) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.diary_add_to_meal_desc, mealTitle),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddClick(mealType)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MorsiIcons.Plus,
                            contentDescription = stringResource(R.string.diary_add_to_meal_desc, mealTitle),
                            tint = style.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(180)) + expandVertically(animationSpec = tween(240)),
                exit = fadeOut(tween(120)) + shrinkVertically(animationSpec = tween(180))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    if (hasEntries) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            entries.forEachIndexed { index, entry ->
                                MealEntryRow(
                                    entry = entry,
                                    onClick = { onEntryClick(entry) },
                                    onDelete = { onDeleteEntry(entry.id) },
                                    onQuantityChange = { updated -> onUpdateEntryQuantity(entry, updated) }
                                )
                                if (index < entries.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            "Nessun alimento registrato in questo pasto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MealEntryRow(
    entry: MealEntry,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onQuantityChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragOffset by remember(entry.id) { mutableStateOf(0f) }
    var showDeleteConfirm by remember(entry.id) { mutableStateOf(false) }
    val values = entry.nutrition
    val pShort = stringResource(R.string.macro_protein_short)
    val cShort = stringResource(R.string.macro_carbs_short)
    val gShort = stringResource(R.string.macro_fat_short)
    val qtyText = NutritionCalculator.formatQuantity(entry.quantity, entry.measurementUnit)
    val revealWidthPx = with(LocalDensity.current) { 112.dp.toPx() }

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            TextButton(
                onClick = {
                    dragOffset = 0f
                    onDelete()
                },
                modifier = Modifier.width(112.dp)
            ) {
                Text("Elimina", color = MaterialTheme.colorScheme.error)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(entry.id) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            dragOffset = (dragOffset + amount).coerceIn(-revealWidthPx, 0f)
                        },
                        onDragEnd = {
                            dragOffset = if (dragOffset <= -(revealWidthPx * 0.5f)) -revealWidthPx else 0f
                        }
                    )
                }
                .offset { IntOffset(dragOffset.roundToInt(), 0) }
                .clickable(interactionSource = null, indication = null, role = Role.Button) {
                    if (dragOffset < 0f) dragOffset = 0f else onClick()
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (entry.isFromSample) {
                    SampleTag()
                }
            }
            Text(
                text = "$qtyText · $pShort ${NutritionCalculator.formatGrams(values.proteinGrams)}g · $cShort ${NutritionCalculator.formatGrams(values.carbsGrams)}g · $gShort ${NutritionCalculator.formatGrams(values.fatGrams)}g",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = NutritionCalculator.formatCalories(values.calories),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val step = when (entry.measurementUnit) {
                    MeasurementUnit.PIECE -> 0.25
                    MeasurementUnit.G, MeasurementUnit.ML -> 10.0
                    else -> 0.1
                }
                val minimum = if (entry.measurementUnit == MeasurementUnit.PIECE) 0.25 else 0.01
                Box(
                    modifier = Modifier.size(26.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            if (entry.quantity <= minimum + 0.000001) {
                                showDeleteConfirm = true
                            } else {
                                onQuantityChange((entry.quantity - step).coerceAtLeast(minimum))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) { Text("−", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall) }
                Text(
                    text = qtyText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier.size(26.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { onQuantityChange(entry.quantity + step) },
                    contentAlignment = Alignment.Center
                ) { Text("+", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall) }
            }
        }
        }
        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("Eliminare questa voce?") },
                text = { Text("La registrazione verrà rimossa dal diario.") },
                confirmButton = {
                    TextButton(onClick = { showDeleteConfirm = false; dragOffset = 0f; onDelete() }) {
                        Text("Elimina", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) { Text("Annulla") }
                }
            )
        }
    }
}

@Composable
fun SampleTag(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    ) {
        Text(
            text = stringResource(R.string.badge_sample),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.5.sp),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun QuickAddSection(
    frequentFoodsByMeal: Map<MealType, List<FrequentFood>> = emptyMap(),
    templates: List<MealTemplate>,
    onFrequentClick: (FrequentFood, MealType) -> Unit,
    onTemplateClick: (MealTemplate) -> Unit,
    onRemoveTemplate: (MealTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedMeal by remember { mutableStateOf<MealType?>(null) }
    val meals = listOf(MealType.COLAZIONE, MealType.PRANZO, MealType.CENA)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MorsiIcons.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = stringResource(R.string.quick_add_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "I tuoi alimenti più usati, divisi per pasto",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                meals.forEach { meal ->
                    val selected = expandedMeal == meal
                    val accent = meal.uiStyle().accent
                    val tileColor by animateColorAsState(
                        targetValue = accent.copy(alpha = if (selected) 0.24f else 0.09f),
                        label = "quick-add-tile-color"
                    )
                    val tileBorder by animateColorAsState(
                        targetValue = accent.copy(alpha = if (selected) 0.95f else 0.32f),
                        label = "quick-add-tile-border"
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .animateContentSize()
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                role = Role.Button
                            ) {
                                expandedMeal = if (selected) null else meal
                            },
                        shape = RoundedCornerShape(18.dp),
                        color = tileColor,
                        border = BorderStroke(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = tileBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = when (meal) {
                                    MealType.COLAZIONE -> MorsiIcons.Breakfast
                                    MealType.PRANZO -> MorsiIcons.Lunch
                                    MealType.CENA -> MorsiIcons.Dinner
                                    else -> MorsiIcons.NavDiary
                                },
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = when (meal) {
                                    MealType.COLAZIONE -> "Colazione"
                                    MealType.PRANZO -> "Pranzo"
                                    MealType.CENA -> "Cena"
                                    else -> meal.name
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                maxLines = 1
                            )
                            Text(
                                text = frequentFoodsByMeal[meal].orEmpty().size.let { "$it" } +
                                    if (frequentFoodsByMeal[meal].orEmpty().size == 1) " alimento" else " alimenti",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (expandedMeal != null) {
                val meal = expandedMeal
                val foods = meal?.let { frequentFoodsByMeal[it].orEmpty() }.orEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        text = when (meal) {
                            MealType.COLAZIONE -> "I più frequenti a colazione"
                            MealType.PRANZO -> "I più frequenti a pranzo"
                            MealType.CENA -> "I più frequenti a cena"
                            else -> "I tuoi alimenti"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = meal?.uiStyle()?.accent ?: MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (foods.isEmpty()) {
                        Text(
                            text = "Non ci sono ancora alimenti frequenti per questo pasto. Quando li registrerai, li troverai qui.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        foods.forEach { item ->
                            QuickFrequentRow(
                                item = item,
                                onAdd = { meal?.let { onFrequentClick(item, it) } }
                            )
                        }
                    }
                }
            }

            if (templates.isNotEmpty()) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Text(
                    text = "Pasti salvati",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    templates.forEach { template ->
                        QuickTemplateRow(
                            template = template,
                            onAdd = { onTemplateClick(template) },
                            onRemove = { onRemoveTemplate(template) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTemplateRow(
    template: MealTemplate,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    val total = template.totalNutrition
    val itemCountLabel = if (template.ingredients.size == 1) {
        stringResource(R.string.quick_add_item_count_one)
    } else {
        stringResource(R.string.quick_add_item_count_many, template.ingredients.size)
    }

    Row(
        modifier = Modifier
             .fillMaxWidth()
            .animateContentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onAdd)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = template.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$itemCountLabel · ${NutritionCalculator.formatCalories(total.calories)} ${stringResource(R.string.unit_kcal)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = MorsiIcons.Trash,
                contentDescription = stringResource(R.string.action_remove),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun QuickFrequentRow(
    item: FrequentFood,
    onAdd: () -> Unit
) {
    val values = NutritionCalculator.calculateForFood(
        food = item.food,
        quantity = item.lastQuantity,
        unit = item.lastUnit
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onAdd)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.food.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${NutritionCalculator.formatQuantity(item.lastQuantity, item.lastUnit)} · ${stringResource(R.string.quick_add_used_count, item.usageCount)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
            )
        }
        Text(
            text = "${NutritionCalculator.formatCalories(values.calories)} ${stringResource(R.string.unit_kcal)}",
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.primary
        )
    }
}
