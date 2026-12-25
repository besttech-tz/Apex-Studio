package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R
import com.example.domain.DailyMealPlateSpec
import com.example.domain.FoodCombinationBlueprint
import com.example.domain.FoodEncyclopediaEntry
import com.example.domain.FoodGuideGroup
import com.example.domain.HighFatScenarioSpec

/**
 * Resolves every food entry, daily meal plate, food combination, and fat-balance scenario
 * to a curated, high-resolution bundled studio food photograph.
 */
object FoodPhotoResolver {

    @DrawableRes
    fun photoForFood(entry: FoodEncyclopediaEntry): Int {
        val low = "${entry.id} ${entry.name}".lowercase()
        return when {
            entry.group == FoodGuideGroup.FISH_SEAFOOD ||
                "samaki" in low || "tilapia" in low || "dagaa" in low ||
                "omena" in low || "tuna" in low || "salmon" in low || "fish" in low ->
                R.drawable.img_food_grilled_fish_plate_1798030092511

            "kuku" in low || "chicken" in low ->
                R.drawable.img_food_grilled_chicken_plate_1798030092524

            entry.group == FoodGuideGroup.EGGS_DAIRY ||
                "mayai" in low || "egg" in low || "mtindi" in low ||
                "milk" in low || "yogurt" in low || "whey" in low || "creatine" in low ->
                R.drawable.img_food_eggs_yogurt_breakfast_1798030094998

            "nyama" in low || "beef" in low || "maini" in low || "liver" in low ||
                entry.group == FoodGuideGroup.LEGUMES_PLANT ||
                "maharage" in low || "dengu" in low || "mbaazi" in low ||
                "makande" in low || "ugali" in low || "mchicha" in low ||
                "spinach" in low || "cabbage" in low || "ndizi" in low ->
                R.drawable.img_food_beans_beef_local_plate_1798030095649

            entry.group == FoodGuideGroup.HEALTHY_FATS ||
                "oats" in low || "uji" in low || "banana" in low ||
                "avocado" in low || "parachichi" in low || "peanut" in low ||
                "karanga" in low || "almond" in low || "oil" in low || "fruit" in low ->
                R.drawable.img_food_oats_nuts_avocado_1798030092912

            "wali" in low || "rice" in low || "broccoli" in low ->
                R.drawable.img_food_grilled_chicken_plate_1798030092524

            "viazi" in low || "potato" in low ->
                R.drawable.img_food_grilled_fish_plate_1798030092511

            else -> R.drawable.img_food_beans_beef_local_plate_1798030095649
        }
    }

    @DrawableRes
    fun photoForMealPlate(plate: DailyMealPlateSpec): Int {
        val low = "${plate.id} ${plate.title} ${plate.itemsSummary}".lowercase()
        return when {
            "breakfast" in low || "eggs" in low || "mayai" in low || "yogurt" in low || "mtindi" in low ->
                R.drawable.img_food_eggs_yogurt_breakfast_1798030094998
            "samaki" in low || "fish" in low || "tilapia" in low ->
                R.drawable.img_food_grilled_fish_plate_1798030092511
            "chicken" in low || "kuku" in low ->
                R.drawable.img_food_grilled_chicken_plate_1798030092524
            "nyama" in low || "beef" in low || "maharage" in low || "ugali" in low ->
                R.drawable.img_food_beans_beef_local_plate_1798030095649
            else -> R.drawable.img_food_oats_nuts_avocado_1798030092912
        }
    }

    @DrawableRes
    fun photoForCombination(combo: FoodCombinationBlueprint): Int {
        val low = "${combo.id} ${combo.title} ${combo.formula}".lowercase()
        return when {
            "chicken" in low || "kuku" in low -> R.drawable.img_food_grilled_chicken_plate_1798030092524
            "samaki" in low || "fish" in low -> R.drawable.img_food_grilled_fish_plate_1798030092511
            "oats" in low || "peanut" in low || "mass" in low -> R.drawable.img_food_oats_nuts_avocado_1798030092912
            "mayai" in low || "morning" in low || "egg" in low -> R.drawable.img_food_eggs_yogurt_breakfast_1798030094998
            else -> R.drawable.img_food_beans_beef_local_plate_1798030095649
        }
    }

    @DrawableRes
    fun photoForFatScenario(scenario: HighFatScenarioSpec): Int {
        val low = "${scenario.id} ${scenario.title}".lowercase()
        return when {
            "steak" in low || "meat" in low || "nyama" in low -> R.drawable.img_food_beans_beef_local_plate_1798030095649
            "oil" in low || "avocado" in low || "nuts" in low || "karanga" in low -> R.drawable.img_food_oats_nuts_avocado_1798030092912
            else -> R.drawable.img_food_grilled_chicken_plate_1798030092524
        }
    }
}
