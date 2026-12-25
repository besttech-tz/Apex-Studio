package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.domain.ProteinGapSuggestion
import com.example.domain.SavedGoToMeal
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.InnerFrameBorder
import com.example.ui.theme.InnerFrameSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeutralToggleTrack
import com.example.ui.theme.OnInvertedInk
import com.example.ui.theme.PrimaryActionBlue
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.SubtleDivider
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.TimerAmber
import com.example.ui.theme.TimerAmberLight

/**
 * Smart Protein Gap Helper:
 * Appears whenever remaining daily protein > 15g and offers 3 real-food options
 * sized to close the gap with a single tap.
 */
@Composable
fun ProteinGapHelperCard(
    remainingProteinG: Int,
    suggestions: List<ProteinGapSuggestion>,
    onLogSuggestion: (ProteinGapSuggestion) -> Unit,
    preferLocalBudget: Boolean = false,
    onToggleLocalBudget: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (remainingProteinG <= 15 || suggestions.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_protein_gap_helper")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.FlashOn,
                        contentDescription = "Protein Gap Helper",
                        tint = PrimaryActionBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "CLOSE YOUR PROTEIN GAP",
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = TextSecondarySlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${remainingProteinG}g left",
                    fontSize = 12.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    color = PrimaryActionBlue
                )
            }

            // Local East African Budget vs Standard Gym segmented selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { onToggleLocalBudget(true) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (preferLocalBudget) TextPrimarySlate else NeutralToggleTrack,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_gap_mode_local_budget")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = "Local / Budget",
                            fontSize = 12.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (preferLocalBudget) OnInvertedInk else TextPrimarySlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = { onToggleLocalBudget(false) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (!preferLocalBudget) TextPrimarySlate else NeutralToggleTrack,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_gap_mode_standard_gym")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = "Standard Gym",
                            fontSize = 12.sp,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (!preferLocalBudget) OnInvertedInk else TextPrimarySlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            suggestions.forEach { suggestion ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InnerFrameSurface,
                    border = BorderStroke(1.dp, InnerFrameBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = suggestion.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${suggestion.portionNote} • +${suggestion.proteinGrams}g P • ${suggestion.caloriesKcal} kcal",
                                fontSize = 11.sp,
                                fontFamily = JetBrainsMonoFamily,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                color = TextSecondarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = { onLogSuggestion(suggestion) },
                            shape = RoundedCornerShape(10.dp),
                            color = PrimaryActionBlue,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                                .testTag("btn_log_gap_${suggestion.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "+ Log",
                                    fontSize = 12.sp,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 1-Tap East African & Everyday Budget Foods Quick-Log Strip:
 * Lets users log realistic local high-protein staples (Mayai, Dagaa, Kuku, Samaki, Maharage, Mtindi, Soya)
 * in a single tap without scrolling through the encyclopedia.
 */
@Composable
fun EastAfricanBudgetQuickPackCard(
    foods: List<com.example.domain.FoodEncyclopediaEntry>,
    onQuickLogFood: (com.example.domain.FoodEncyclopediaEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    if (foods.isEmpty()) return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_east_african_budget_pack")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EVERYDAY LOCAL & BUDGET PACK",
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = TimerAmber
                )
                Text(
                    text = "1-TAP LOG",
                    fontSize = 10.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondarySlate
                )
            }
            Text(
                text = "Tap any affordable local staple (Mayai, Dagaa, Samaki, Kuku, Maharage, Mtindi) to add protein & calories instantly.",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = TextSecondarySlate
            )
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(foods.size) { index ->
                    val food = foods[index]
                    Surface(
                        onClick = { onQuickLogFood(food) },
                        shape = RoundedCornerShape(10.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, InnerFrameBorder),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 126.dp, minHeight = 76.dp)
                            .testTag("btn_quick_local_${food.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = food.name.substringBefore(" (").take(20),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "+${food.proteinGrams}g P • ${food.caloriesKcal} kcal",
                                fontSize = 11.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                color = EmeraldSuccess
                            )
                            Text(
                                text = food.servingLabel.take(22),
                                fontSize = 10.sp,
                                color = TextSecondarySlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 1-Tap Saved Go-To Meals Card + Custom Meal Creator Dialog.
 * Eliminates repetitive logging for users who rotate 3–6 staple meals.
 */
@Composable
fun SavedGoToMealsCard(
    savedMeals: List<SavedGoToMeal>,
    onLogSavedMeal: (SavedGoToMeal) -> Unit,
    onSaveCustomMeal: (name: String, proteinGrams: Int, caloriesKcal: Int, mealSlot: String) -> Unit,
    onDeleteMeal: (String) -> Unit,
    isProUnlocked: Boolean = true,
    onUnlockPro: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog && isProUnlocked) {
        AddCustomGoToMealDialog(
            onSave = { name, protein, kcal, slot ->
                onSaveCustomMeal(name, protein, kcal, slot)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_saved_goto_meals")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = "Saved Go-To Meals",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "MY SAVED GO-TO MEALS",
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = TextSecondarySlate
                    )
                    if (!isProUnlocked) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = SoftSurfaceTint,
                            border = BorderStroke(1.dp, CardBorderLight)
                        ) {
                            Text(
                                text = "PRO",
                                fontSize = 9.sp,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimarySlate,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (isProUnlocked) {
                            showCreateDialog = true
                        } else {
                            onUnlockPro()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_open_save_goto_meal")
                ) {
                    Icon(
                        imageVector = if (isProUnlocked) Icons.Default.Add else Icons.Default.WorkspacePremium,
                        contentDescription = if (isProUnlocked) "Save new go-to meal" else "Try Pro Saved Meals",
                        tint = if (isProUnlocked) PrimaryActionBlue else TextPrimarySlate,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isProUnlocked) "Save Meal" else "Try Pro",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimarySlate
                    )
                }
            }

            if (savedMeals.isEmpty()) {
                Text(
                    text = if (isProUnlocked) {
                        "Save your regular breakfasts, shakes, or lunches here for 1-tap daily logging."
                    } else {
                        "Save unlimited staple meals for 1-tap daily protein & calorie logging with Apex Pro."
                    },
                    fontSize = 12.sp,
                    color = TextSecondarySlate,
                    lineHeight = 17.sp
                )
            } else {
                savedMeals.forEach { meal ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InnerFrameSurface,
                        border = BorderStroke(1.dp, InnerFrameBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = meal.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimarySlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${meal.mealSlot} • ${meal.proteinGrams}g P • ${meal.caloriesKcal} kcal",
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    color = TextSecondarySlate
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    onClick = { onLogSavedMeal(meal) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = TextPrimarySlate,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 58.dp, minHeight = 48.dp)
                                        .testTag("btn_log_saved_meal_${meal.id}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = "+ Log",
                                            fontSize = 12.sp,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = OnInvertedInk
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteMeal(meal.id) },
                                    modifier = Modifier.testTag("btn_delete_saved_meal_${meal.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete ${meal.name}",
                                        tint = TextSecondarySlate,
                                        modifier = Modifier.size(18.dp)
                                    )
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
private fun AddCustomGoToMealDialog(
    onSave: (name: String, proteinGrams: Int, caloriesKcal: Int, mealSlot: String) -> Unit,
    onDismiss: () -> Unit
) {
    var mealName by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("35") }
    var caloriesText by remember { mutableStateOf("420") }
    val slots = listOf("Breakfast", "Lunch", "Dinner", "Shake")
    var selectedSlot by remember { mutableStateOf("Lunch") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhiteCard,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .testTag("dialog_save_goto_meal")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Save Go-To Meal",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimarySlate
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close dialog",
                            tint = TextSecondarySlate,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(color = SubtleDivider)

                OutlinedTextField(
                    value = mealName,
                    onValueChange = { mealName = it.take(38) },
                    label = { Text("Meal Name (e.g. Chicken & Rice Bowl)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_goto_meal_name")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Protein (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_goto_meal_protein")
                    )
                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Calories") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_goto_meal_calories")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slots.forEach { slot ->
                        val picked = selectedSlot == slot
                        Surface(
                            onClick = { selectedSlot = slot },
                            shape = RoundedCornerShape(8.dp),
                            color = if (picked) TextPrimarySlate else NeutralToggleTrack,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = slot,
                                    fontSize = 11.sp,
                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (picked) OnInvertedInk else TextPrimarySlate,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                val isValid = mealName.trim().isNotEmpty()
                Button(
                    onClick = {
                        val p = proteinText.toIntOrNull() ?: 0
                        val c = caloriesText.toIntOrNull() ?: 0
                        onSave(mealName.trim(), p, c, selectedSlot)
                    },
                    enabled = isValid,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryActionBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_confirm_save_goto_meal")
                ) {
                    Text(
                        text = "SAVE FOR 1-TAP LOGGING",
                        fontSize = 13.sp,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
