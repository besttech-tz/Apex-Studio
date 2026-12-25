package com.example.domain

import kotlin.math.roundToInt

enum class FoodGuideGroup(val id: String, val label: String) {
    ALL("all", "All Foods"),
    FISH_SEAFOOD("fish_seafood", "Fish & Seafood"),
    MEAT_POULTRY("meat_poultry", "Meat & Poultry"),
    EGGS_DAIRY("eggs_dairy", "Eggs & Dairy"),
    LEGUMES_PLANT("legumes_plant", "Legumes & Plant"),
    SMART_CARBS("smart_carbs", "Carbs & Veg"),
    FIBER_VEGGIES("fiber_veggies", "Greens"),
    HEALTHY_FATS("healthy_fats", "Healthy Fats"),
    SUPPLEMENTS("supplements", "Supplements"),
    CAUTION_TRAPS("caution_traps", "Avoid / Traps")
}

enum class MealBlueprintStyle(val id: String, val label: String, val shortLabel: String) {
    EAST_AFRICA_LOCAL(
        id = "east_africa_local",
        label = "Everyday Local Plates (East Africa / Budget)",
        shortLabel = "Everyday Local Plates"
    ),
    STANDARD_GYM(
        id = "standard_gym",
        label = "Standard Gym Plates",
        shortLabel = "Standard Gym Plates"
    )
}

data class ScaledFoodMacros(
    val multiplier: Float,
    val multiplierLabel: String,
    val quantityLabel: String,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val caloriesKcal: Int
)

data class AutoScaledMealSlot(
    val plate: DailyMealPlateSpec,
    val recommendedMultiplier: Float,
    val scaledMacros: ScaledFoodMacros,
    val scaledIngredients: List<String>
)

data class PersonalizedDailyMealPlan(
    val style: MealBlueprintStyle,
    val targetProteinGrams: Int,
    val targetCaloriesKcal: Int,
    val totalProteinGrams: Int,
    val totalCaloriesKcal: Int,
    val meals: List<AutoScaledMealSlot>,
    val groceryHighlights: List<String>
)

private val LEADING_QUANTITY_REGEX = Regex(
    """^(\d+(?:\.\d+)?|\d+/\d+)(\s*(?:g|kg|ml|l|cup|cups|tbsp|tsp|scoop|scoops|bowl|bowls|glass|glasses|mug|mugs|fist|fists|whole|medium|small|large|slice|slices|plate|plates|piece|pieces|finger|fingers)\b)?(.*)$""",
    RegexOption.IGNORE_CASE
)

private fun formatCleanNumber(value: Float): String {
    val rounded = (value * 10f).roundToInt() / 10f
    return if (rounded % 1f == 0f) {
        rounded.roundToInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", rounded)
    }
}

private fun formatMultiplierLabel(multiplier: Float): String {
    return "${formatCleanNumber(multiplier)}×"
}

private fun scaleQuantityText(rawText: String, multiplier: Float): String {
    val trimmed = rawText.trim()
    if (kotlin.math.abs(multiplier - 1f) < 0.01f) return trimmed
    val match = LEADING_QUANTITY_REGEX.find(trimmed) ?: return "$trimmed (${formatMultiplierLabel(multiplier)})"
    val rawNumber = match.groupValues[1]
    val baseValue = if ('/' in rawNumber) {
        val parts = rawNumber.split('/')
        val num = parts.getOrNull(0)?.toFloatOrNull() ?: 1f
        val den = parts.getOrNull(1)?.toFloatOrNull()?.takeIf { it > 0f } ?: 1f
        num / den
    } else {
        rawNumber.toFloatOrNull() ?: return "$trimmed (${formatMultiplierLabel(multiplier)})"
    }
    val scaled = baseValue * multiplier
    val unitPart = match.groupValues[2]
    val restPart = match.groupValues[3]
    val scaledText = "${formatCleanNumber(scaled)}$unitPart$restPart"
    // Also scale inline parenthetical weights like (~150g) or (100g)
    return Regex("""\(~?(\d+)(g|ml)\)""").replace(scaledText) { m ->
        val w = m.groupValues[1].toFloatOrNull() ?: return@replace m.value
        val unit = m.groupValues[2]
        val tilde = if (m.value.contains("~")) "~" else ""
        "($tilde${(w * multiplier).roundToInt()}$unit)"
    }
}

private fun buildUrlEncodedQuery(raw: String): String {
    val cleaned = raw
        .replace(Regex("""\([^)]*\)"""), " ")
        .replace("TRAP:", "", ignoreCase = true)
        .replace("/", " ")
        .replace(Regex("""[^a-zA-Z0-9\s]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
        .take(56)
    return java.net.URLEncoder.encode(cleaned.ifBlank { "high protein meal" }, "UTF-8")
}

data class DailyMealPlateSpec(
    val id: String,
    val style: MealBlueprintStyle,
    val mealSlotBadge: String,
    val title: String,
    val itemsSummary: String,
    val coachNote: String,
    val proteinGrams: Int,
    val caloriesKcal: Int,
    val photoGridIndex: Int = 2,
    val photoQuadrant: Int = 0
) {
    val recipeGuideUrl: String
        get() = "https://www.bbcgoodfood.com/search?q=${buildUrlEncodedQuery(title)}"

    val nutritionReferenceUrl: String
        get() = "https://fdc.nal.usda.gov/food-search?query=${buildUrlEncodedQuery(title)}"

    fun scalePortion(multiplier: Float): ScaledFoodMacros {
        val safeMult = multiplier.coerceIn(0.5f, 2.5f)
        val scaledProtein = (proteinGrams * safeMult).roundToInt()
        val scaledKcal = (caloriesKcal * safeMult).roundToInt()
        val estimatedCarbs = ((scaledKcal - scaledProtein * 4) * 0.62f / 4f).roundToInt().coerceAtLeast(0)
        val estimatedFat = ((scaledKcal - scaledProtein * 4 - estimatedCarbs * 4) / 9f).roundToInt().coerceAtLeast(0)
        val portionWord = when {
            safeMult <= 0.6f -> "Light portion"
            safeMult < 0.95f -> "Lean cut plate"
            safeMult <= 1.05f -> "Standard plate"
            safeMult <= 1.55f -> "Training plate"
            else -> "Double builder plate"
        }
        return ScaledFoodMacros(
            multiplier = safeMult,
            multiplierLabel = formatMultiplierLabel(safeMult),
            quantityLabel = "$portionWord (${formatMultiplierLabel(safeMult)})",
            proteinGrams = scaledProtein,
            carbsGrams = estimatedCarbs,
            fatGrams = estimatedFat,
            caloriesKcal = scaledKcal
        )
    }

    fun scaledIngredientLines(multiplier: Float): List<String> {
        val safeMult = multiplier.coerceIn(0.5f, 2.5f)
        return itemsSummary
            .split("+")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { part -> scaleQuantityText(part, safeMult) }
    }
}

/**
 * Photo Grid Mapping:
 * - photoGridIndex 0 = Proteins Grid (0=Chicken, 1=Eggs, 2=Salmon & Steak, 3=Greek Yogurt & Whey)
 * - photoGridIndex 1 = Fats, Carbs & Greens Grid (0=Avocado/Olive Oil/Nuts, 1=Rice & Potatoes, 2=Oats & Banana, 3=Broccoli & Greens)
 * - photoGridIndex 2 = Meal Combos Grid (0=Chicken+Rice+Broccoli, 1=White Fish+Potatoes+Greens, 2=Smoothie+Oats+PB, 3=Burger+Fries+Candy Trap)
 */
data class FoodEncyclopediaEntry(
    val id: String,
    val name: String,
    val servingLabel: String,
    val group: FoodGuideGroup,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val caloriesKcal: Int,
    val roleTag: String,
    val biologicalBenefit: String,
    val howToEatAndPrepare: String,
    val bestFoodCombination: String,
    val photoGridIndex: Int = 0,
    val photoQuadrant: Int = 0
) {
    val nutritionReferenceUrl: String
        get() = "https://fdc.nal.usda.gov/food-search?query=${buildUrlEncodedQuery(name)}"

    val recipeGuideUrl: String
        get() = "https://www.bbcgoodfood.com/search?q=${buildUrlEncodedQuery("healthy $name recipe")}"

    fun scalePortion(multiplier: Float): ScaledFoodMacros {
        val safeMult = multiplier.coerceIn(0.5f, 2.5f)
        return ScaledFoodMacros(
            multiplier = safeMult,
            multiplierLabel = formatMultiplierLabel(safeMult),
            quantityLabel = scaleQuantityText(servingLabel, safeMult),
            proteinGrams = (proteinGrams * safeMult).roundToInt(),
            carbsGrams = (carbsGrams * safeMult).roundToInt(),
            fatGrams = (fatGrams * safeMult).roundToInt(),
            caloriesKcal = (caloriesKcal * safeMult).roundToInt()
        )
    }
}

data class HighFatScenarioSpec(
    val id: String,
    val title: String,
    val exampleFoods: String,
    val extraFatGrams: Int,
    val extraCaloriesKcal: Int,
    val immediateActionStep: String,
    val nextMealPrescription: String,
    val photoGridIndex: Int = 0,
    val photoQuadrant: Int = 2
) {
    val carbGramsToTrim: Int
        get() = ((extraFatGrams * 9f) / 4f).roundToInt()
}

data class FoodCombinationBlueprint(
    val id: String,
    val timingBadge: String,
    val title: String,
    val formula: String,
    val examplePlate: String,
    val whyItWorksBiologically: String,
    val isWarningCombo: Boolean = false,
    val photoGridIndex: Int = 2,
    val photoQuadrant: Int = 0
) {
    val recipeGuideUrl: String
        get() = "https://www.bbcgoodfood.com/search?q=${buildUrlEncodedQuery(formula)}"
}

data class IntakeManagementRule(
    val id: String,
    val badge: String,
    val title: String,
    val coreRule: String,
    val practicalHowTo: String
)

object FoodIntelligenceCatalog {

    val PORTION_MULTIPLIERS: List<Float> = listOf(0.5f, 1.0f, 1.5f, 2.0f)

    fun buildPersonalizedDailyPlan(
        targetProteinGrams: Int,
        targetCaloriesKcal: Int,
        style: MealBlueprintStyle
    ): PersonalizedDailyMealPlan {
        val basePlates = blueprintsForStyle(style)
        val baseKcal = basePlates.sumOf { it.caloriesKcal }.coerceAtLeast(1)
        val baseProtein = basePlates.sumOf { it.proteinGrams }.coerceAtLeast(1)
        val kcalRatio = targetCaloriesKcal.toFloat() / baseKcal.toFloat()
        val proteinRatio = targetProteinGrams.toFloat() / baseProtein.toFloat()
        val blendedMultiplier = ((kcalRatio * 0.55f) + (proteinRatio * 0.45f)).coerceIn(0.75f, 1.65f)
        val snappedMultiplier = ((blendedMultiplier * 4f).roundToInt() / 4f).coerceIn(0.75f, 1.75f)

        val slots = basePlates.map { plate ->
            val scaled = plate.scalePortion(snappedMultiplier)
            AutoScaledMealSlot(
                plate = plate,
                recommendedMultiplier = snappedMultiplier,
                scaledMacros = scaled,
                scaledIngredients = plate.scaledIngredientLines(snappedMultiplier)
            )
        }
        val groceries = if (style == MealBlueprintStyle.EAST_AFRICA_LOCAL) {
            listOf(
                "${(21 * snappedMultiplier).roundToInt()} whole eggs (Mayai) for 7 breakfasts",
                "${(1.05f * snappedMultiplier).let { formatCleanNumber(it) }} kg fresh Tilapia / Kingfish (Samaki) + Dagaa",
                "${(1.05f * snappedMultiplier).let { formatCleanNumber(it) }} kg lean beef or Kuku + 1 kg red beans (Maharage)",
                "7 medium sweet potatoes (Viazi Vitamu) + fresh Mchicha, tomatoes & limes"
            )
        } else {
            listOf(
                "${(21 * snappedMultiplier).roundToInt()} whole eggs + ${(420 * snappedMultiplier).roundToInt()}g rolled oats",
                "${(1.4f * snappedMultiplier).let { formatCleanNumber(it) }} kg lean chicken breast + white fish fillets",
                "${(1.75f * snappedMultiplier).let { formatCleanNumber(it) }} kg plain Greek yogurt + raw almonds",
                "${(1.2f * snappedMultiplier).let { formatCleanNumber(it) }} kg jasmine rice, baby potatoes & fresh broccoli"
            )
        }
        return PersonalizedDailyMealPlan(
            style = style,
            targetProteinGrams = targetProteinGrams,
            targetCaloriesKcal = targetCaloriesKcal,
            totalProteinGrams = slots.sumOf { it.scaledMacros.proteinGrams },
            totalCaloriesKcal = slots.sumOf { it.scaledMacros.caloriesKcal },
            meals = slots,
            groceryHighlights = groceries
        )
    }

    val FOOD_ENCYCLOPEDIA: List<FoodEncyclopediaEntry> = listOf(
        // =====================================================================
        // 1. FISH & SEAFOOD (LOCAL + EVERYDAY)
        // =====================================================================
        FoodEncyclopediaEntry(
            id = "enc_dagaa_sardines",
            name = "Dagaa / Dried Sardines",
            servingLabel = "50g cooked (~1 cup)",
            group = FoodGuideGroup.FISH_SEAFOOD,
            proteinGrams = 28,
            carbsGrams = 0,
            fatGrams = 6,
            caloriesKcal = 170,
            roleTag = "BUDGET PROTEIN + CALCIUM",
            biologicalBenefit = "One of the highest-protein, most affordable whole foods in East Africa—rich in Omega-3s, calcium, and muscle-building amino acids.",
            howToEatAndPrepare = "Wash thoroughly to remove sand, simmer with tomato, onion, garlic, lemon, and minimal oil (1 tsp) instead of deep-frying.",
            bestFoodCombination = "Dagaa + Mchicha (Spinach) + Small Ugali or Boiled Sweet Potato.",
            photoGridIndex = 2,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_samaki_tilapia",
            name = "Grilled/Boiled Tilapia or Kingfish (Samaki)",
            servingLabel = "150g cooked fish",
            group = FoodGuideGroup.FISH_SEAFOOD,
            proteinGrams = 34,
            carbsGrams = 0,
            fatGrams = 4,
            caloriesKcal = 185,
            roleTag = "ULTRA-LEAN LOCAL FISH",
            biologicalBenefit = "Packs 34g of clean, fast-digesting protein for under 190 calories—keeps your waist lean while protecting muscle mass.",
            howToEatAndPrepare = "Choose Samaki wa Kupaka/Kuchoma (grilled) or Samaki wa Mchuzi (boiled in tomato-lime broth) instead of deep-fried fish.",
            bestFoodCombination = "Grilled Samaki + Mchicha + Steamed Wali or Small Ugali.",
            photoGridIndex = 2,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_canned_tuna_100",
            name = "Canned Tuna (In Water / Brine)",
            servingLabel = "100g drained meat",
            group = FoodGuideGroup.FISH_SEAFOOD,
            proteinGrams = 24,
            carbsGrams = 0,
            fatGrams = 2,
            caloriesKcal = 115,
            roleTag = "ZERO-COOK LEAN PROTEIN",
            biologicalBenefit = "Pure shelf-stable protein with almost zero fat or carbs—ideal quick lunch or evening rescue protein.",
            howToEatAndPrepare = "Drain well and mix with lemon juice, black pepper, diced tomato, and onion instead of heavy mayonnaise.",
            bestFoodCombination = "Canned Tuna + Boiled Potatoes or Wali + Cucumber Salad.",
            photoGridIndex = 2,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_salmon_sardines",
            name = "Salmon Fillet",
            servingLabel = "180g fillet",
            group = FoodGuideGroup.FISH_SEAFOOD,
            proteinGrams = 38,
            carbsGrams = 0,
            fatGrams = 18,
            caloriesKcal = 320,
            roleTag = "PROTEIN + OMEGA-3",
            biologicalBenefit = "High in Omega-3 fats that protect joints, calm soreness, and help insulin push nutrients into muscle.",
            howToEatAndPrepare = "Bake with lemon and herbs for 12 mins. Since salmon already has 18g healthy fat, cook it with zero extra oil.",
            bestFoodCombination = "Salmon + Boiled Baby Potatoes + Greens.",
            photoGridIndex = 0,
            photoQuadrant = 2
        ),

        // =====================================================================
        // 2. MEAT & POULTRY (KUKU, NYAMA, MAINI)
        // =====================================================================
        FoodEncyclopediaEntry(
            id = "enc_kuku_chicken",
            name = "Boiled/Grilled Chicken (Kuku)",
            servingLabel = "150g cooked thigh or breast",
            group = FoodGuideGroup.MEAT_POULTRY,
            proteinGrams = 38,
            carbsGrams = 0,
            fatGrams = 8,
            caloriesKcal = 230,
            roleTag = "EVERYDAY MUSCLE STAPLE",
            biologicalBenefit = "Delivers 38g complete leucine-rich protein to repair muscle fibers after gym or home bodyweight training.",
            howToEatAndPrepare = "Order Kuku Choma (charcoal-grilled) or Kuku Chemsha (boiled in ginger-garlic broth); remove crispy deep-fried skin when cutting fat.",
            bestFoodCombination = "Kuku Choma + Kachumbari + Steamed Wali or Boiled Potatoes.",
            photoGridIndex = 0,
            photoQuadrant = 0
        ),
        FoodEncyclopediaEntry(
            id = "enc_nyama_lean_beef",
            name = "Lean Beef (Nyama ya Ng'ombe)",
            servingLabel = "150g cooked lean cut",
            group = FoodGuideGroup.MEAT_POULTRY,
            proteinGrams = 36,
            carbsGrams = 0,
            fatGrams = 11,
            caloriesKcal = 250,
            roleTag = "IRON, ZINC & CREATINE",
            biologicalBenefit = "Naturally loaded with heme iron, zinc, B12, and creatine for lifting strength and steady all-day stamina.",
            howToEatAndPrepare = "Ask for lean cuts (stewed Nyama Chemsha or lean Mishkaki skewers) and trim thick visible white fat.",
            bestFoodCombination = "Lean Beef + Mchicha / Cabbage + Small Ugali or Sweet Potato.",
            photoGridIndex = 0,
            photoQuadrant = 2
        ),
        FoodEncyclopediaEntry(
            id = "enc_maini_beef_liver",
            name = "Beef Liver (Maini)",
            servingLabel = "120g cooked",
            group = FoodGuideGroup.MEAT_POULTRY,
            proteinGrams = 28,
            carbsGrams = 4,
            fatGrams = 6,
            caloriesKcal = 190,
            roleTag = "MICRONUTRIENT POWERHOUSE",
            biologicalBenefit = "Nature's strongest multivitamin—packed with iron, Vitamin A, folate, and B12 to eliminate fatigue and support recovery.",
            howToEatAndPrepare = "Pan-sear quickly with onions, green bell pepper, garlic, and 1 tsp oil for 5–6 minutes so it stays tender.",
            bestFoodCombination = "Maini Rost + Mchicha + Small Ugali or Boiled Viazi.",
            photoGridIndex = 0,
            photoQuadrant = 2
        ),
        FoodEncyclopediaEntry(
            id = "enc_chicken_breast",
            name = "Grilled Chicken Breast (Large)",
            servingLabel = "200g raw (150g lean breast)",
            group = FoodGuideGroup.MEAT_POULTRY,
            proteinGrams = 46,
            carbsGrams = 0,
            fatGrams = 4,
            caloriesKcal = 230,
            roleTag = "MAX PROTEIN PER CALORIE",
            biologicalBenefit = "Delivers 46g of pure muscle-building protein for just 230 calories, keeping fat low so you stay full and lean.",
            howToEatAndPrepare = "Slice thin, season well with salt, garlic, paprika & lemon, and pan-sear with 1 tsp olive oil.",
            bestFoodCombination = "Chicken Breast + Steamed Rice + Steamed Greens.",
            photoGridIndex = 0,
            photoQuadrant = 0
        ),

        // =====================================================================
        // 3. EGGS & DAIRY (MAYAI, MTINDI, MAZIWA, YOGURT)
        // =====================================================================
        FoodEncyclopediaEntry(
            id = "enc_mayai_2_boiled",
            name = "2 Boiled Eggs (Mayai ya Kuchemsha)",
            servingLabel = "2 whole boiled eggs",
            group = FoodGuideGroup.EGGS_DAIRY,
            proteinGrams = 12,
            carbsGrams = 1,
            fatGrams = 10,
            caloriesKcal = 145,
            roleTag = "FAST AFFORDABLE PROTEIN",
            biologicalBenefit = "100% bioavailable protein plus yolk choline and Vitamin D—easy to grab anywhere without cooking oil.",
            howToEatAndPrepare = "Hard-boil with a pinch of salt and kachumbari/pepper instead of frying in heavy oil (saves 120+ kcal).",
            bestFoodCombination = "2 Boiled Eggs + Boiled Sweet Potato (Viazi Vitamu) or Fruit.",
            photoGridIndex = 0,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_whole_eggs",
            name = "3 Boiled Eggs (Mayai 3)",
            servingLabel = "3 whole boiled eggs",
            group = FoodGuideGroup.EGGS_DAIRY,
            proteinGrams = 18,
            carbsGrams = 1,
            fatGrams = 15,
            caloriesKcal = 215,
            roleTag = "MORNING ANCHOR PROTEIN",
            biologicalBenefit = "Complete amino acids plus healthy yolk fats that support hormone health and keep morning hunger locked down.",
            howToEatAndPrepare = "Boil or dry-scramble on a non-stick pan. Pair with greens or sweet potato instead of fried mandazi/chapati.",
            bestFoodCombination = "3 Boiled Eggs + Viazi Vitamu + Tomato & Onion Salad.",
            photoGridIndex = 0,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_mtindi_fermented_milk",
            name = "Plain Mtindi / Fermented Milk",
            servingLabel = "250ml glass (unsweetened)",
            group = FoodGuideGroup.EGGS_DAIRY,
            proteinGrams = 9,
            carbsGrams = 11,
            fatGrams = 8,
            caloriesKcal = 150,
            roleTag = "PROBIOTIC GUT + RECOVERY",
            biologicalBenefit = "Natural live cultures improve digestion and protein absorption while delivering steady casein protein and calcium.",
            howToEatAndPrepare = "Choose plain unsweetened Mtindi (avoid sugary vanilla/strawberry flavored cups).",
            bestFoodCombination = "250ml Plain Mtindi + 30g Roasted Karanga (Peanuts) as a filling snack.",
            photoGridIndex = 0,
            photoQuadrant = 3
        ),
        FoodEncyclopediaEntry(
            id = "enc_fresh_milk_maziwa",
            name = "Fresh Milk (Maziwa Fresh)",
            servingLabel = "250ml glass",
            group = FoodGuideGroup.EGGS_DAIRY,
            proteinGrams = 8,
            carbsGrams = 12,
            fatGrams = 8,
            caloriesKcal = 150,
            roleTag = "CLEAN LIQUID PROTEIN",
            biologicalBenefit = "Provides a natural 80/20 blend of slow casein and fast whey protein plus electrolytes for hydration.",
            howToEatAndPrepare = "Drink boiled/pasteurized plain without heaping spoons of table sugar in tea.",
            bestFoodCombination = "250ml Fresh Milk + Oats or alongside 2 Boiled Eggs.",
            photoGridIndex = 0,
            photoQuadrant = 3
        ),
        FoodEncyclopediaEntry(
            id = "enc_greek_yogurt_cottage",
            name = "Plain Greek Yogurt / Cottage Cheese",
            servingLabel = "250g bowl",
            group = FoodGuideGroup.EGGS_DAIRY,
            proteinGrams = 26,
            carbsGrams = 9,
            fatGrams = 3,
            caloriesKcal = 165,
            roleTag = "HIGH-PROTEIN DAIRY BOWL",
            biologicalBenefit = "Strained slow-digesting dairy repairs muscles overnight while keeping calories ultra-controlled.",
            howToEatAndPrepare = "Buy plain unsweetened yogurt and top with sliced fruit or cinnamon.",
            bestFoodCombination = "Greek Yogurt + Berries or Banana.",
            photoGridIndex = 0,
            photoQuadrant = 3
        ),

        // =====================================================================
        // 4. LEGUMES & BUDGET PLANT PROTEINS
        // =====================================================================
        FoodEncyclopediaEntry(
            id = "enc_maharage_red_beans",
            name = "Cooked Red Beans (Maharage)",
            servingLabel = "1 cup cooked (~175g)",
            group = FoodGuideGroup.LEGUMES_PLANT,
            proteinGrams = 15,
            carbsGrams = 40,
            fatGrams = 1,
            caloriesKcal = 225,
            roleTag = "FIBER + BUDGET PROTEIN",
            biologicalBenefit = "High-fiber plant protein + slow-release complex carbs that keep blood sugar stable for 4+ hours.",
            howToEatAndPrepare = "Boil with garlic, ginger, onion, and tomato. Watch heavy tui la nazi (thick coconut cream), which can add +250 hidden kcal!",
            bestFoodCombination = "1 cup Maharage + Steamed Wali (completes all essential amino acids) + Mchicha.",
            photoGridIndex = 1,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_dengu_lentils",
            name = "Cooked Lentils (Dengu)",
            servingLabel = "1 cup cooked (~195g)",
            group = FoodGuideGroup.LEGUMES_PLANT,
            proteinGrams = 18,
            carbsGrams = 40,
            fatGrams = 1,
            caloriesKcal = 230,
            roleTag = "HIGHEST-PROTEIN LEGUME",
            biologicalBenefit = "Delivers 18g plant protein, iron, and 15g gut-friendly fiber per cup—cooks fast and keeps hunger away.",
            howToEatAndPrepare = "Simmer with turmeric, garlic, tomato, coriander, and 1 tsp oil instead of heavy coconut oil.",
            bestFoodCombination = "1 cup Dengu + 2 Boiled Eggs or Grilled Fish + Greens.",
            photoGridIndex = 1,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_mbaazi_pigeon_peas",
            name = "Pigeon Peas (Mbaazi)",
            servingLabel = "1 cup boiled",
            group = FoodGuideGroup.LEGUMES_PLANT,
            proteinGrams = 14,
            carbsGrams = 38,
            fatGrams = 1,
            caloriesKcal = 210,
            roleTag = "STEADY COASTAL STAPLE",
            biologicalBenefit = "Rich in plant protein, potassium, and slow carbs that prevent mid-morning energy slumps.",
            howToEatAndPrepare = "Season lightly with onion, tomato, and a splash of light coconut milk—skip pairing with 3–4 deep-fried mahamri.",
            bestFoodCombination = "1 cup Mbaazi + 2 Boiled Eggs + Tea without sugar.",
            photoGridIndex = 1,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_chickpeas_njugu",
            name = "Cooked Chickpeas (Njugu Mawe / Garbanzo)",
            servingLabel = "1 cup cooked",
            group = FoodGuideGroup.LEGUMES_PLANT,
            proteinGrams = 15,
            carbsGrams = 45,
            fatGrams = 4,
            caloriesKcal = 265,
            roleTag = "WORKOUT CARB + PROTEIN",
            biologicalBenefit = "Combines 15g protein with sustained training glycogen and minerals for strong afternoon sessions.",
            howToEatAndPrepare = "Simmer in spiced tomato-onion curry or toss boiled chickpeas with lemon, cucumber, and salt.",
            bestFoodCombination = "Chickpea Curry + Spinach + Lean Chicken or Eggs.",
            photoGridIndex = 1,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_soy_chunks",
            name = "Soy Chunks / Soya Mince",
            servingLabel = "50g dry weight (boiled)",
            group = FoodGuideGroup.LEGUMES_PLANT,
            proteinGrams = 26,
            carbsGrams = 15,
            fatGrams = 1,
            caloriesKcal = 170,
            roleTag = "ULTRA-CHEAP 26G PROTEIN",
            biologicalBenefit = "Complete plant amino acid profile delivering meat-level protein (26g) for pennies and only 170 calories.",
            howToEatAndPrepare = "Boil 5 minutes in salted water, squeeze dry, then pan-simmer with tomato, garlic, curry powder, and bell peppers.",
            bestFoodCombination = "Soy Chunks Stew + Steamed Wali or Small Ugali + Cabbage.",
            photoGridIndex = 0,
            photoQuadrant = 0
        ),
        FoodEncyclopediaEntry(
            id = "enc_karanga_peanuts",
            name = "Roasted Peanuts (Karanga)",
            servingLabel = "30g small handful",
            group = FoodGuideGroup.LEGUMES_PLANT,
            proteinGrams = 7,
            carbsGrams = 5,
            fatGrams = 14,
            caloriesKcal = 170,
            roleTag = "PORTABLE PROTEIN + HEALTHY FAT",
            biologicalBenefit = "Convenient pocket snack with healthy monounsaturated fats, niacin, and 7g protein.",
            howToEatAndPrepare = "Measure 1 small handful (30g = 170 kcal)—eating a large paper cone blindly can quietly hit 600+ kcal.",
            bestFoodCombination = "30g Karanga + 250ml Plain Mtindi.",
            photoGridIndex = 1,
            photoQuadrant = 0
        ),

        // =====================================================================
        // 5. SMART CARB & VEG ANCHORS (BALANCED LOCAL + GYM PLATES)
        // =====================================================================
        FoodEncyclopediaEntry(
            id = "enc_small_ugali",
            name = "Small Ugali Portion (Cornmeal)",
            servingLabel = "1 fist-sized portion (~150g cooked)",
            group = FoodGuideGroup.SMART_CARBS,
            proteinGrams = 4,
            carbsGrams = 40,
            fatGrams = 1,
            caloriesKcal = 180,
            roleTag = "CONTROLLED ENERGY CARB",
            biologicalBenefit = "Zero oil, clean starch energy for heavy training—ugali only stalls fat loss when stacked into mountain portions.",
            howToEatAndPrepare = "Portion 1 closed fist of Ugali (dona/whole maize is even higher fiber) and make Fish/Meat + Greens 70% of the plate.",
            bestFoodCombination = "1 Fist Ugali + Grilled Samaki or Dagaa + Big Bowl of Mchicha.",
            photoGridIndex = 1,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_steamed_wali_rice",
            name = "Steamed Rice / Wali",
            servingLabel = "1 cup cooked (~180g)",
            group = FoodGuideGroup.SMART_CARBS,
            proteinGrams = 4,
            carbsGrams = 45,
            fatGrams = 0,
            caloriesKcal = 205,
            roleTag = "FAST MUSCLE FUEL",
            biologicalBenefit = "Easy on digestion with zero bloat—rapidly refills muscle glycogen right after lifting.",
            howToEatAndPrepare = "Choose plain steamed Wali over oily Pilau or Wali wa Nazi (coconut-oil rice adds +150–220 extra kcal per plate).",
            bestFoodCombination = "1 cup Steamed Wali + Kuku Choma or Maharage + Greens.",
            photoGridIndex = 1,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_viazi_vitamu_sweet_potato",
            name = "Boiled Sweet Potato (Viazi Vitamu)",
            servingLabel = "1 medium boiled (~150g)",
            group = FoodGuideGroup.SMART_CARBS,
            proteinGrams = 2,
            carbsGrams = 30,
            fatGrams = 0,
            caloriesKcal = 130,
            roleTag = "HIGH-FULLNESS MORNING CARB",
            biologicalBenefit = "Slow-digesting fiber + potassium and beta-carotene—keeps you full 3x longer than white bread or mandazi.",
            howToEatAndPrepare = "Boil or roast whole with skin; swap morning chapati/mandazi for boiled Viazi Vitamu to save 250+ oily calories.",
            bestFoodCombination = "1 Boiled Viazi Vitamu + 3 Boiled Eggs (Mayai).",
            photoGridIndex = 1,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_boiled_potatoes",
            name = "Boiled or Air-Fried Irish Potatoes",
            servingLabel = "250g raw weight",
            group = FoodGuideGroup.SMART_CARBS,
            proteinGrams = 5,
            carbsGrams = 44,
            fatGrams = 0,
            caloriesKcal = 195,
            roleTag = "#1 FULLNESS CARB",
            biologicalBenefit = "Ranked the #1 most filling food per calorie. Boiled potatoes support fat loss—deep-frying them into chipsi does the opposite.",
            howToEatAndPrepare = "Boil, bake, or air-fry with garlic, salt, and paprika instead of deep-fried chipsi mayai.",
            bestFoodCombination = "Boiled Potatoes + Lean Beef or Chicken + Steamed Greens.",
            photoGridIndex = 1,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_rolled_oats",
            name = "Rolled Oats & Banana",
            servingLabel = "60g dry oats",
            group = FoodGuideGroup.SMART_CARBS,
            proteinGrams = 8,
            carbsGrams = 40,
            fatGrams = 4,
            caloriesKcal = 228,
            roleTag = "STEADY WORKOUT ENERGY",
            biologicalBenefit = "Slow-release fiber fuels 60-minute workouts without mid-session energy crashes.",
            howToEatAndPrepare = "Cook in water or milk and pair alongside boiled eggs or 1 scoop Whey.",
            bestFoodCombination = "60g Oats + Milk/Whey + Sliced Banana.",
            photoGridIndex = 1,
            photoQuadrant = 2
        ),
        FoodEncyclopediaEntry(
            id = "enc_berries_banana",
            name = "Fresh Fruit (Banana, Papaya, Watermelon)",
            servingLabel = "1 medium banana / 200g diced fruit",
            group = FoodGuideGroup.SMART_CARBS,
            proteinGrams = 1,
            carbsGrams = 22,
            fatGrams = 0,
            caloriesKcal = 90,
            roleTag = "HYDRATION & SWEET FIX",
            biologicalBenefit = "Natural potassium, enzymes, and fiber for under 90 calories—crushes sweet cravings cleanly.",
            howToEatAndPrepare = "Eat whole fruit instead of sweetened blended juice with added sugar.",
            bestFoodCombination = "Fresh Fruit + Plain Mtindi or Greek Yogurt.",
            photoGridIndex = 0,
            photoQuadrant = 3
        ),

        // =====================================================================
        // 6. GREENS & PLATE VOLUME (MCHICHA, SPINACH, CABBAGE)
        // =====================================================================
        FoodEncyclopediaEntry(
            id = "enc_mchicha_spinach",
            name = "Mchicha / Steamed Spinach & Sukuma Wiki",
            servingLabel = "1 generous bowl (~180g cooked)",
            group = FoodGuideGroup.FIBER_VEGGIES,
            proteinGrams = 4,
            carbsGrams = 7,
            fatGrams = 0,
            caloriesKcal = 45,
            roleTag = "45 KCAL STOMACH VOLUME",
            biologicalBenefit = "Physically fills half your plate for just 45 calories while supplying iron, folate, magnesium, and gut fiber.",
            howToEatAndPrepare = "Steam or quick-sauté with onion, tomato, lemon, and 1 tsp oil—avoid drowning greens in heavy cooking oil.",
            bestFoodCombination = "Fill 40–50% of your lunch and dinner plate beside Samaki, Kuku, or Maharage.",
            photoGridIndex = 1,
            photoQuadrant = 3
        ),
        FoodEncyclopediaEntry(
            id = "enc_cruciferous_greens",
            name = "Cabbage, Broccoli & Kachumbari",
            servingLabel = "250g big plateful",
            group = FoodGuideGroup.FIBER_VEGGIES,
            proteinGrams = 6,
            carbsGrams = 12,
            fatGrams = 1,
            caloriesKcal = 75,
            roleTag = "ZERO-HUNGER CRUNCH",
            biologicalBenefit = "High-volume crunch and Vitamin C that slows carbohydrate digestion and boosts iron absorption from meat & beans.",
            howToEatAndPrepare = "Toss fresh tomato-onion-cucumber Kachumbari with lime & salt, or lightly steam cabbage & carrots.",
            bestFoodCombination = "Pile beside Nyama Choma / Kuku Choma to stay full on half the carbs.",
            photoGridIndex = 1,
            photoQuadrant = 3
        ),

        // =====================================================================
        // 7. HEALTHY DIETARY FATS
        // =====================================================================
        FoodEncyclopediaEntry(
            id = "enc_avocado",
            name = "Fresh Avocado (Parachichi)",
            servingLabel = "1/2 medium avocado (100g)",
            group = FoodGuideGroup.HEALTHY_FATS,
            proteinGrams = 2,
            carbsGrams = 8,
            fatGrams = 15,
            caloriesKcal = 160,
            roleTag = "FIBER + CLEAN FAT",
            biologicalBenefit = "Pairs heart-healthy fat with 7g of fiber and potassium, keeping hunger switched off for hours.",
            howToEatAndPrepare = "Slice 1/2 avocado onto your meal (remember whole large East African avocados can be 320+ kcal, so 1/2 is ideal when cutting).",
            bestFoodCombination = "1/2 Parachichi + Boiled Eggs or Maharage + Greens.",
            photoGridIndex = 1,
            photoQuadrant = 0
        ),
        FoodEncyclopediaEntry(
            id = "enc_olive_oil",
            name = "Measured Cooking / Olive Oil",
            servingLabel = "1 measured tbsp (14g)",
            group = FoodGuideGroup.HEALTHY_FATS,
            proteinGrams = 0,
            carbsGrams = 0,
            fatGrams = 14,
            caloriesKcal = 120,
            roleTag = "PORTION-MEASURED OIL",
            biologicalBenefit = "Helps absorb fat-soluble vitamins A, D, E, and K—measuring prevents accidental 400 kcal oil surpluses.",
            howToEatAndPrepare = "Always measure with a spoon (1 tsp = 40 kcal, 1 tbsp = 120 kcal). Never free-pour from the bottle.",
            bestFoodCombination = "1 tsp Oil for searing Chicken, Fish, or Greens.",
            photoGridIndex = 1,
            photoQuadrant = 0
        ),
        FoodEncyclopediaEntry(
            id = "enc_almonds_walnuts",
            name = "Raw Almonds, Cashews (Korosho) & Walnuts",
            servingLabel = "1 small handful (28g)",
            group = FoodGuideGroup.HEALTHY_FATS,
            proteinGrams = 6,
            carbsGrams = 5,
            fatGrams = 15,
            caloriesKcal = 170,
            roleTag = "MINERALS & HEALTHY FAT",
            biologicalBenefit = "Rich in magnesium, zinc, and healthy fats for hormone support and steady afternoon focus.",
            howToEatAndPrepare = "Portion 1 small handful (28g) into a cup and close the pack so calories stay predictable.",
            bestFoodCombination = "28g Korosho/Almonds + Mtindi or Protein Shake.",
            photoGridIndex = 1,
            photoQuadrant = 0
        ),
        FoodEncyclopediaEntry(
            id = "enc_peanut_butter",
            name = "100% Natural Peanut Butter (Siagi ya Karanga)",
            servingLabel = "1 level tbsp (16g)",
            group = FoodGuideGroup.HEALTHY_FATS,
            proteinGrams = 4,
            carbsGrams = 3,
            fatGrams = 8,
            caloriesKcal = 95,
            roleTag = "DENSE CLEAN ENERGY",
            biologicalBenefit = "Great calorie booster for thin lifters building mass—treat as a measured fat source when losing belly fat.",
            howToEatAndPrepare = "Pick pure ground peanuts without added sugar or hydrogenated oil, and level the spoon.",
            bestFoodCombination = "1 tbsp Peanut Butter stirred into Oats or on Banana.",
            photoGridIndex = 2,
            photoQuadrant = 2
        ),

        // =====================================================================
        // 8. SUPPLEMENTS
        // =====================================================================
        FoodEncyclopediaEntry(
            id = "enc_whey_isolate",
            name = "Whey Protein Shake",
            servingLabel = "1 scoop (32g)",
            group = FoodGuideGroup.SUPPLEMENTS,
            proteinGrams = 25,
            carbsGrams = 2,
            fatGrams = 1,
            caloriesKcal = 120,
            roleTag = "FAST 25G PROTEIN TOOL",
            biologicalBenefit = "Optional convenience tool—150g Kuku or Dagaa gives even more protein if you prefer 100% local whole food.",
            howToEatAndPrepare = "Shake with cold water when losing fat, or blend with Maziwa + Oats + Banana when gaining mass.",
            bestFoodCombination = "1 Scoop Whey + 5g Creatine in water post-workout.",
            photoGridIndex = 0,
            photoQuadrant = 3
        ),
        FoodEncyclopediaEntry(
            id = "enc_creatine_mono",
            name = "Creatine Monohydrate",
            servingLabel = "5g daily (1 tsp)",
            group = FoodGuideGroup.SUPPLEMENTS,
            proteinGrams = 0,
            carbsGrams = 0,
            fatGrams = 0,
            caloriesKcal = 0,
            roleTag = "+1–2 REPS STRENGTH",
            biologicalBenefit = "Boosts lifting strength and pulls water inside muscle cells so muscles recover faster and look fuller.",
            howToEatAndPrepare = "Take 5g every single day with a full glass of water.",
            bestFoodCombination = "Take with your post-workout meal or water.",
            photoGridIndex = 0,
            photoQuadrant = 3
        ),

        // =====================================================================
        // 9. AVOID / CALORIE TRAPS
        // =====================================================================
        FoodEncyclopediaEntry(
            id = "enc_blind_cooking_oil",
            name = "TRAP: Unmeasured Oil, Chapati & Mandazi",
            servingLabel = "2 oily chapatis or 3 tbsp cooking oil",
            group = FoodGuideGroup.CAUTION_TRAPS,
            proteinGrams = 6,
            carbsGrams = 54,
            fatGrams = 32,
            caloriesKcal = 530,
            roleTag = "HIDDEN 530 KCAL",
            biologicalBenefit = "Refined flour + soaked cooking oil packs 530+ calories with almost zero muscle protein, silently stalling belly-fat loss.",
            howToEatAndPrepare = "Swap morning chapati/mandazi for Boiled Eggs + Viazi Vitamu, and measure cooking oil with a teaspoon.",
            bestFoodCombination = "Swap 2 Chapatis (530 kcal) -> 3 Boiled Eggs + Viazi Vitamu (345 kcal, 3x protein).",
            photoGridIndex = 2,
            photoQuadrant = 3
        ),
        FoodEncyclopediaEntry(
            id = "enc_ndizi_mzuzu",
            name = "Boiled Plantains (Ndizi Mzuzu / Matoke)",
            servingLabel = "2 medium boiled fingers (~180g)",
            group = FoodGuideGroup.SMART_CARBS,
            proteinGrams = 3,
            carbsGrams = 48,
            fatGrams = 0,
            caloriesKcal = 205,
            roleTag = "CLEAN WORKOUT FUEL",
            biologicalBenefit = "Rich in potassium, magnesium, and clean training carbs that prevent muscle cramps without heavy oil.",
            howToEatAndPrepare = "Boil or steam with lean nyama/kuku and tomato-onion broth instead of deep-frying in oil.",
            bestFoodCombination = "Ndizi Mzuzu + Lean Nyama Chemsha + Mchicha.",
            photoGridIndex = 1,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_makande_maize_beans",
            name = "Makande (Boiled Maize & Beans)",
            servingLabel = "1 generous bowl (~240g)",
            group = FoodGuideGroup.LEGUMES_PLANT,
            proteinGrams = 14,
            carbsGrams = 52,
            fatGrams = 2,
            caloriesKcal = 280,
            roleTag = "COMPLETE BUDGET COMBO",
            biologicalBenefit = "Traditional grain + legume pairing delivers all essential amino acids and 12g fiber for pennies.",
            howToEatAndPrepare = "Boil with garlic, salt, and minimal oil; pair with 2 boiled eggs or dagaa to hit a full 30g+ muscle-building meal.",
            bestFoodCombination = "1 Bowl Makande + 2 Boiled Mayai + Kachumbari.",
            photoGridIndex = 1,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_kuku_kienyeji",
            name = "Free-Range Chicken Stew (Kuku wa Kienyeji)",
            servingLabel = "150g lean meat in clear soup",
            group = FoodGuideGroup.MEAT_POULTRY,
            proteinGrams = 40,
            carbsGrams = 0,
            fatGrams = 5,
            caloriesKcal = 210,
            roleTag = "ULTRA-LEAN 40G PROTEIN",
            biologicalBenefit = "Naturally leaner and higher in collagen & minerals than commercial broilers—packs 40g protein for only 210 calories.",
            howToEatAndPrepare = "Simmer slowly with ginger, garlic, turmeric, and lime into clear Kuku Chemsha soup with zero deep-frying.",
            bestFoodCombination = "Kuku wa Kienyeji Chemsha + Boiled Viazi + Greens.",
            photoGridIndex = 0,
            photoQuadrant = 0
        ),
        FoodEncyclopediaEntry(
            id = "enc_uji_ulezi_dona",
            name = "Millet / Whole Maize Porridge (Uji wa Ulezi / Dona)",
            servingLabel = "1 mug (~300ml, lightly sweetened)",
            group = FoodGuideGroup.SMART_CARBS,
            proteinGrams = 6,
            carbsGrams = 34,
            fatGrams = 2,
            caloriesKcal = 175,
            roleTag = "PRE-WORKOUT LOCAL FUEL",
            biologicalBenefit = "Finger millet (Ulezi) is loaded with calcium, iron, and steady slow carbs for early-morning training sessions.",
            howToEatAndPrepare = "Cook with water or fresh milk and cinnamon/lemon—skip loading 3–4 tablespoons of refined white sugar.",
            bestFoodCombination = "1 Mug Uji wa Ulezi + 3 Boiled Eggs (Mayai).",
            photoGridIndex = 1,
            photoQuadrant = 2
        ),
        FoodEncyclopediaEntry(
            id = "enc_omena_dagaa_stew",
            name = "Tomato-Lime Omena / Dagaa Stew",
            servingLabel = "60g dry cooked (~1 bowl)",
            group = FoodGuideGroup.FISH_SEAFOOD,
            proteinGrams = 34,
            carbsGrams = 3,
            fatGrams = 7,
            caloriesKcal = 210,
            roleTag = "34G BUDGET POWERHOUSE",
            biologicalBenefit = "Delivers 34g complete fish protein, Omega-3s, and bone-strengthening calcium at a fraction of steak cost.",
            howToEatAndPrepare = "Rinse in warm water, dry-toast briefly, then simmer in fresh tomato, onion, coriander, and lime with 1 tsp oil.",
            bestFoodCombination = "Omena Stew + Sukuma Wiki / Mchicha + 1 Fist Ugali.",
            photoGridIndex = 2,
            photoQuadrant = 1
        ),
        FoodEncyclopediaEntry(
            id = "enc_sugar_fat_combo",
            name = "TRAP: Chipsi Mayai / Burger + Soda",
            servingLabel = "1 fried plate + 500ml sweet soda",
            group = FoodGuideGroup.CAUTION_TRAPS,
            proteinGrams = 16,
            carbsGrams = 105,
            fatGrams = 46,
            caloriesKcal = 910,
            roleTag = "HIGH-CALORIE LOW-SATIETY TRAP",
            biologicalBenefit = "Delivers 910+ low-satiety calories from fried oil and liquid sugar in one sitting—easily pushing you into a calorie surplus that stalls fat loss.",
            howToEatAndPrepare = "Craving street grill? Order Kuku Choma or Mishkaki + Kachumbari + Sparkling Water/Zero and save 550+ calories.",
            bestFoodCombination = "Swap Chipsi + Soda -> Kuku Choma + Kachumbari + Boiled Potatoes.",
            photoGridIndex = 2,
            photoQuadrant = 3
        )
    )

    val EAST_AFRICAN_BUDGET_QUICK_PACK: List<FoodEncyclopediaEntry> by lazy {
        val ids = listOf(
            "enc_whole_eggs",
            "enc_dagaa_sardines",
            "enc_kuku_chicken",
            "enc_samaki_tilapia",
            "enc_maharage_red_beans",
            "enc_mtindi_fermented_milk",
            "enc_soy_chunks",
            "enc_small_ugali"
        )
        ids.mapNotNull { id -> FOOD_ENCYCLOPEDIA.firstOrNull { it.id == id } }
    }

    val FOUR_MEAL_BLUEPRINTS: List<DailyMealPlateSpec> = listOf(
        // =====================================================================
        // EVERYDAY LOCAL PLATES (EAST AFRICA / BUDGET)
        // =====================================================================
        DailyMealPlateSpec(
            id = "bp_local_breakfast",
            style = MealBlueprintStyle.EAST_AFRICA_LOCAL,
            mealSlotBadge = "MEAL 1 • BREAKFAST",
            title = "3 Boiled Eggs (Mayai) + Viazi Vitamu",
            itemsSummary = "3 Boiled Eggs + 1 Medium Boiled Sweet Potato + Tomato & Onion Kachumbari",
            coachNote = "Replaces oily mandazi/chapati with 20g complete protein and slow-digesting fiber so morning hunger stays zero until lunch.",
            proteinGrams = 20,
            caloriesKcal = 345,
            photoGridIndex = 0,
            photoQuadrant = 1
        ),
        DailyMealPlateSpec(
            id = "bp_local_lunch",
            style = MealBlueprintStyle.EAST_AFRICA_LOCAL,
            mealSlotBadge = "MEAL 2 • LUNCH",
            title = "Grilled Samaki + Mchicha + Small Ugali / Wali",
            itemsSummary = "150g Grilled/Boiled Tilapia or Kingfish + 1 Bowl Mchicha + 1 Fist Ugali (or 1 Cup Steamed Wali)",
            coachNote = "High-protein coastal & everyday plate: fish + greens fill 70% of the plate while 1 fist of Ugali fuels training cleanly.",
            proteinGrams = 42,
            caloriesKcal = 410,
            photoGridIndex = 2,
            photoQuadrant = 1
        ),
        DailyMealPlateSpec(
            id = "bp_local_snack",
            style = MealBlueprintStyle.EAST_AFRICA_LOCAL,
            mealSlotBadge = "MEAL 3 • AFTERNOON BRIDGE",
            title = "Plain Mtindi + Handful of Karanga",
            itemsSummary = "250ml Unsweetened Mtindi + 30g Roasted Peanuts (or 2 Boiled Eggs)",
            coachNote = "Zero-cook budget bridge that kills 4 PM biscuit/soda cravings and delivers gut probiotics + steady amino acids.",
            proteinGrams = 16,
            caloriesKcal = 320,
            photoGridIndex = 0,
            photoQuadrant = 3
        ),
        DailyMealPlateSpec(
            id = "bp_local_dinner",
            style = MealBlueprintStyle.EAST_AFRICA_LOCAL,
            mealSlotBadge = "MEAL 4 • EVENING RECOVERY",
            title = "Lean Nyama / Dagaa + Maharage + Greens",
            itemsSummary = "150g Lean Beef (or 50g Dagaa) + 1/2 Cup Boiled Maharage + Steamed Cabbage/Spinach",
            coachNote = "Locks your daily protein floor with iron, zinc, and fiber while keeping evening carbs light for overnight fat loss.",
            proteinGrams = 44,
            caloriesKcal = 415,
            photoGridIndex = 0,
            photoQuadrant = 2
        ),

        // =====================================================================
        // STANDARD GYM PLATES
        // =====================================================================
        DailyMealPlateSpec(
            id = "bp_gym_breakfast",
            style = MealBlueprintStyle.STANDARD_GYM,
            mealSlotBadge = "MEAL 1 • BREAKFAST",
            title = "3 Whole Eggs + Rolled Oats & Fruit",
            itemsSummary = "3 Boiled/Scrambled Eggs + 60g Rolled Oats + Fresh Berries or Half Banana",
            coachNote = "Balanced morning protein, yolk micronutrients, and slow-release oats for strong gym performance.",
            proteinGrams = 27,
            caloriesKcal = 445,
            photoGridIndex = 0,
            photoQuadrant = 1
        ),
        DailyMealPlateSpec(
            id = "bp_gym_lunch",
            style = MealBlueprintStyle.STANDARD_GYM,
            mealSlotBadge = "MEAL 2 • POST-LIFT LUNCH",
            title = "Grilled Chicken Breast + Rice + Broccoli",
            itemsSummary = "200g Raw Chicken Breast + 1 Cup Steamed Jasmine Rice + Steamed Broccoli",
            coachNote = "Classic high-leucine recovery plate—refills muscle glycogen fast with minimal dietary fat.",
            proteinGrams = 52,
            caloriesKcal = 475,
            photoGridIndex = 2,
            photoQuadrant = 0
        ),
        DailyMealPlateSpec(
            id = "bp_gym_snack",
            style = MealBlueprintStyle.STANDARD_GYM,
            mealSlotBadge = "MEAL 3 • AFTERNOON BRIDGE",
            title = "Greek Yogurt Bowl or Whey + Almonds",
            itemsSummary = "250g Plain Greek Yogurt (or 1 Scoop Whey) + 28g Raw Almonds",
            coachNote = "Fast 30g+ protein hit that protects muscle tissue and shuts down late-afternoon hunger.",
            proteinGrams = 31,
            caloriesKcal = 315,
            photoGridIndex = 0,
            photoQuadrant = 3
        ),
        DailyMealPlateSpec(
            id = "bp_gym_dinner",
            style = MealBlueprintStyle.STANDARD_GYM,
            mealSlotBadge = "MEAL 4 • FAT-LOSS DINNER",
            title = "White Fish / Lean Steak + Boiled Potatoes + Greens",
            itemsSummary = "200g White Fish (or 150g Lean Steak) + 250g Boiled Potatoes + Crisp Greens",
            coachNote = "Maximum stomach volume for controlled calories—eliminates 9 PM kitchen snacking.",
            proteinGrams = 46,
            caloriesKcal = 455,
            photoGridIndex = 2,
            photoQuadrant = 1
        )
    )

    fun blueprintsForStyle(style: MealBlueprintStyle): List<DailyMealPlateSpec> =
        FOUR_MEAL_BLUEPRINTS.filter { it.style == style }

    val HIGH_FAT_MANAGEMENT_SCENARIOS: List<HighFatScenarioSpec> = listOf(
        HighFatScenarioSpec(
            id = "fat_steak_thighs",
            title = "Ate Fatty Meat (Nyama Choma, Ribeye, Thighs)",
            exampleFoods = "~250g fatty meat or skin-on chicken (+28g fat)",
            extraFatGrams = 28,
            extraCaloriesKcal = 252,
            immediateActionStep = "No stress—meat fat + protein keeps you full. Simply trim ~63g carbs (~1 cup Wali or Ugali) today so total calories stay on target.",
            nextMealPrescription = "Next meal: Grilled Samaki, Chicken Breast, or Plain Mtindi + Mchicha cooked without extra oil.",
            photoGridIndex = 0,
            photoQuadrant = 2
        ),
        HighFatScenarioSpec(
            id = "fat_oil_avocado",
            title = "Meal Had Extra Oil, Coconut Cream, or Whole Avocado",
            exampleFoods = "Heavy tui la nazi, oily stew, or whole parachichi (+22g fat)",
            extraFatGrams = 22,
            extraCaloriesKcal = 198,
            immediateActionStep = "Trim ~50g carbs (skip dinner rice/chapati and stick to greens + protein). Keep your full daily protein target.",
            nextMealPrescription = "Next meal: Boiled/grilled fish or chicken + steamed greens with lemon & spices.",
            photoGridIndex = 1,
            photoQuadrant = 0
        ),
        HighFatScenarioSpec(
            id = "fat_nuts_pb_cheese",
            title = "Ate Extra Karanga, Cashews, or Peanut Butter",
            exampleFoods = "Large cone of karanga or 3 spoons PB (+26g fat)",
            extraFatGrams = 26,
            extraCaloriesKcal = 234,
            immediateActionStep = "Trim ~58g carbs from dinner and take a brisk 15-minute evening walk.",
            nextMealPrescription = "Make dinner lean fish, boiled eggs, or dagaa + greens.",
            photoGridIndex = 2,
            photoQuadrant = 2
        ),
        HighFatScenarioSpec(
            id = "fat_heavy_cheat",
            title = "Ate Chipsi Mayai, Fried Fast Food, or Mandazi",
            exampleFoods = "Chipsi mayai or burger + fries (+55g fat)",
            extraFatGrams = 55,
            extraCaloriesKcal = 495,
            immediateActionStep = "Never starve yourself tomorrow. Walk 20 minutes right after eating so leg muscles burn incoming glucose & fat.",
            nextMealPrescription = "Drink 750ml water and make your next 2 meals lean Samaki/Kuku + Mchicha.",
            photoGridIndex = 2,
            photoQuadrant = 3
        )
    )

    val FOOD_COMBINATIONS: List<FoodCombinationBlueprint> = listOf(
        FoodCombinationBlueprint(
            id = "combo_post_workout",
            timingBadge = "POST-WORKOUT PLATE",
            title = "Muscle Recovery & Refill Combo",
            formula = "Lean Kuku/Fish + Steamed Wali + Mchicha",
            examplePlate = "150g Grilled Kuku + 1 Cup Steamed Wali + Mchicha (480 kcal • 46g Protein)",
            whyItWorksBiologically = "After lifting, your muscles act like a sponge—steamed rice refills glycogen fast while lean poultry repairs muscle fibers.",
            photoGridIndex = 2,
            photoQuadrant = 0
        ),
        FoodCombinationBlueprint(
            id = "combo_fat_loss_dinner",
            timingBadge = "FAT-LOSS DINNER",
            title = "High-Volume Zero-Hunger Plate",
            formula = "Grilled Samaki/Dagaa + Viazi/Potatoes + Greens",
            examplePlate = "150g Grilled Tilapia + Boiled Potatoes/Viazi + Greens (420 kcal • 40g Protein)",
            whyItWorksBiologically = "Over 550g of real food for ~420 calories—physically fills your stomach so late-night snack cravings disappear.",
            photoGridIndex = 2,
            photoQuadrant = 1
        ),
        FoodCombinationBlueprint(
            id = "combo_clean_mass",
            timingBadge = "SKINNY-TO-FIT BUILDER",
            title = "High-Calorie Clean Mass Combo",
            formula = "Maziwa/Whey + Oats + Banana + Karanga/PB",
            examplePlate = "250ml Milk + Oats + 1 Banana + 1 tbsp Peanut Butter + 2 Boiled Eggs (690 kcal • 34g Protein)",
            whyItWorksBiologically = "Lets thin lifters with small appetites add clean muscle-building calories using everyday ingredients.",
            photoGridIndex = 2,
            photoQuadrant = 2
        ),
        FoodCombinationBlueprint(
            id = "combo_hormone_morning",
            timingBadge = "MORNING BREAKFAST",
            title = "All-Morning Focus & Satiety Plate",
            formula = "Boiled Mayai + Viazi Vitamu / Avocado + Kachumbari",
            examplePlate = "3 Boiled Eggs + 1 Boiled Sweet Potato + Tomato-Onion Salad (365 kcal • 20g Protein)",
            whyItWorksBiologically = "Complete egg protein + high-fiber sweet potato keep blood sugar rock-steady until lunch with zero mid-morning crash.",
            photoGridIndex = 0,
            photoQuadrant = 1
        ),
        FoodCombinationBlueprint(
            id = "combo_avoid_bomb",
            timingBadge = "WORST COMBINATION TO AVOID",
            title = "Deep-Fried Oil + Liquid Sugar Together",
            formula = "Chipsi / Fried Dough + Sweet Soda / Juice",
            examplePlate = "Chipsi Mayai or Burger + Fries + Sweet Soda (910+ kcal • High Calorie Surplus)",
            whyItWorksBiologically = "Combines 45g+ of deep-fried oil with liquid sugar in one meal—packing massive calories with low fullness so staying in a deficit becomes nearly impossible.",
            isWarningCombo = true,
            photoGridIndex = 2,
            photoQuadrant = 3
        )
    )

    val INTAKE_MANAGEMENT_RULES: List<IntakeManagementRule> = listOf(
        IntakeManagementRule(
            id = "rule_fat_floor",
            badge = "RULE 1",
            title = "Never Cut Healthy Fat to Zero",
            coreRule = "Aim for ~0.8g of healthy fat per kg of bodyweight every day.",
            practicalHowTo = "Zero-fat diets crash hormones, mood, and joints. Get measured healthy fats from boiled whole eggs, parachichi, samaki, and karanga."
        ),
        IntakeManagementRule(
            id = "rule_carb_fat_seesaw",
            badge = "RULE 2",
            title = "The Seesaw Rule: Fat Up = Carbs Down",
            coreRule = "Keep Protein fixed every day; let Fat and Carbs trade places.",
            practicalHowTo = "Had fatty nyama choma or coconut-milk beans? Keep ugali/wali smaller. Had lean grilled samaki or kuku? Enjoy a full fist of ugali or wali."
        ),
        IntakeManagementRule(
            id = "rule_eating_order",
            badge = "RULE 3",
            title = "Eat Mchicha & Protein First, Starch Last",
            coreRule = "Starting with fiber and protein slows digestion, blunts post-meal glucose spikes, and improves fullness.",
            practicalHowTo = "Start your plate with greens (mchicha/kachumbari) and fish/meat/eggs before eating ugali, wali, or fruit."
        ),
        IntakeManagementRule(
            id = "rule_hand_portions",
            badge = "RULE 4",
            title = "No Food Scale? Use Your Hand Anywhere",
            coreRule = "Portion any mama ntilie, home, or restaurant meal in 5 seconds:",
            practicalHowTo = "• 1 Palm of Kuku/Samaki/Nyama = ~35g Protein\n• 1–2 Fists of Mchicha/Greens = ~45 kcal Volume\n• 1 Fist of Ugali or Wali = ~40g Carbs\n• 1 Thumb of Oil/Karanga = ~12g Fat"
        )
    )
}
