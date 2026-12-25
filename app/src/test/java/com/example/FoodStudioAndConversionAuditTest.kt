package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.local.CalibrationProfileState
import com.example.data.local.TrainingEnvironment
import com.example.domain.ApexPlanTier
import com.example.domain.ApexProFeatureGate
import com.example.domain.CalibrationCalculator
import com.example.domain.FoodIntelligenceCatalog
import com.example.domain.MealBlueprintStyle
import com.example.system.ApexBillingUiState
import com.example.ui.ApexUiState
import com.example.ui.components.ApexProPaywallDialog
import com.example.ui.components.FoodPhotoResolver
import com.example.ui.screens.CalibrationGapScreen
import com.example.ui.screens.FoodIntelligenceScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.PlanCalibrationHubScreen
import com.example.ui.screens.ReportProgressScreen
import com.example.ui.screens.WorkoutJourneyHubView
import com.example.ui.theme.ApexProtocolTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FoodStudioAndConversionAuditTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun reportFor(p: CalibrationProfileState) =
        CalibrationCalculator.computeGapReport(
            weightKg = p.bodyweightKg,
            heightCm = p.heightCm,
            age = p.age,
            currentBracket = p.currentBfBracket,
            goalBracket = p.goalBfBracket,
            selectedWeakpointIds = p.selectedWeakpointIds,
            biologicalSex = p.biologicalSex,
            ageTier = p.ageTier,
            experienceLevel = p.experienceLevel
        )

    @Test
    fun allFoodsAndMealPlates_havePhotosAndExactProportionalScaling() {
        FoodIntelligenceCatalog.FOOD_ENCYCLOPEDIA.forEach { entry ->
            assertTrue(
                "Food ${entry.id} must resolve to a valid bundled photo resource",
                FoodPhotoResolver.photoForFood(entry) != 0
            )
            val half = entry.scalePortion(0.5f)
            val double = entry.scalePortion(2.0f)
            assertEquals(entry.proteinGrams * 2, double.proteinGrams)
            assertEquals(entry.caloriesKcal * 2, double.caloriesKcal)
            assertTrue(half.caloriesKcal <= entry.caloriesKcal)
        }

        FoodIntelligenceCatalog.FOUR_MEAL_BLUEPRINTS.forEach { plate ->
            assertTrue(
                "Meal plate ${plate.id} must resolve to a valid bundled photo resource",
                FoodPhotoResolver.photoForMealPlate(plate) != 0
            )
            val scaled15 = plate.scalePortion(1.5f)
            assertTrue(scaled15.proteinGrams > plate.proteinGrams)
            assertTrue(scaled15.caloriesKcal > plate.caloriesKcal)
            assertTrue(plate.scaledIngredientLines(1.5f).isNotEmpty())
        }

        val localPlan = FoodIntelligenceCatalog.buildPersonalizedDailyPlan(
            targetProteinGrams = 165,
            targetCaloriesKcal = 2250,
            style = MealBlueprintStyle.EAST_AFRICA_LOCAL
        )
        assertEquals(4, localPlan.meals.size)
        assertTrue(localPlan.groceryHighlights.size >= 4)
        assertTrue(localPlan.totalProteinGrams > 120)
    }

    @Test
    fun homeHeader_showsProPillForFreeUsers_andKeepsCalmThreeZoneLayout() {
        var paywallOpened = false
        val freeProfile = CalibrationProfileState(
            userFirstName = "Alex",
            apexPlanTier = ApexPlanTier.FREE
        )
        val report = reportFor(freeProfile)

        composeTestRule.setContent {
            ApexProtocolTheme {
                HomeDashboardScreen(
                    uiState = ApexUiState(profile = freeProfile, gapReport = report),
                    onOpenProPaywall = { paywallOpened = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_home_pro_pill").assertIsDisplayed().performClick()
        assertTrue("Tapping Home PRO pill should open Pro paywall", paywallOpened)
    }

    @Test
    fun foodStudio_supportsProportionalScaling_nativeInAppPrepSheet_andAutoScaledProMealPlan() {
        val loggedEvents = mutableListOf<Triple<String, Int, Int>>()
        var triggeredGate: ApexProFeatureGate? = null
        val freeProfile = CalibrationProfileState(
            userFirstName = "Alex",
            apexPlanTier = ApexPlanTier.FREE
        )
        val report = reportFor(freeProfile)

        composeTestRule.setContent {
            ApexProtocolTheme {
                FoodIntelligenceScreen(
                    uiState = ApexUiState(profile = freeProfile, gapReport = report),
                    onLogFoodEntry = { id, _, protein, kcal ->
                        loggedEvents.add(Triple(id, protein, kcal))
                    },
                    onOpenProPaywallForFeature = { gate -> triggeredGate = gate }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Expand Dagaa row, scale to 2x, open native in-app Prep & Portion Sheet (no external links), and log scaled portion
        composeTestRule.onNodeWithTag("card_food_enc_dagaa_sardines").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_scale_food_enc_dagaa_sardines_2×").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_food_prep_sheet_enc_dagaa_sardines").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sheet_food_prep_detail").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_prep_sheet_log_portion").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue("Expected scaled Dagaa log event from in-app Prep Sheet", loggedEvents.isNotEmpty())
        assertEquals(56, loggedEvents.last().second) // 28g * 2
        assertEquals(340, loggedEvents.last().third) // 170 kcal * 2

        // Switch to Meal Plates tab and verify Auto-Scaled Meal Plan Pro CTA
        composeTestRule.onNodeWithTag("tab_food_combinations").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_food_unlock_auto_meal_plan").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ApexProFeatureGate.STREAK_FREEZE_AND_MEALS, triggeredGate)
    }

    @Test
    fun onboardingConsultationArc_showsAuthorityPillars_obstacleMirror_andDay0BlueprintTrial() {
        var trialTriggered = false
        val profile = CalibrationProfileState(
            userFirstName = "Jordan",
            apexPlanTier = ApexPlanTier.FREE
        )
        val report = reportFor(profile)

        composeTestRule.setContent {
            ApexProtocolTheme {
                CalibrationGapScreen(
                    uiState = ApexUiState(profile = profile, gapReport = report),
                    onSelectCurrentBracket = {},
                    onSelectGoalBracket = {},
                    onUpdateBiometrics = { _, _, _ -> },
                    onStartProTrialFromOnboarding = { trialTriggered = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Screen 0 authority strip
        composeTestRule.onNodeWithTag("splash_authority_pillars").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_start_calibration_setup").performClick()
        composeTestRule.waitForIdle()

        // Step 1 -> 2 -> 3 (Obstacle Mirror + Trajectory Graph)
        composeTestRule.onNodeWithTag("btn_onboarding_continue").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_onboarding_continue").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("card_onboarding_trajectory_mirror").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("chip_onboarding_stall_busy").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Step 3 -> 4 (Live Coach Strategy Note) -> 5 -> 6 (Blueprint Reveal + Curve + Day-0 Trial)
        composeTestRule.onNodeWithTag("btn_onboarding_continue").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_onboarding_step4_coach_note").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_onboarding_continue").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_onboarding_continue").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("blueprint_trajectory_curve").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_onboarding_blueprint_pro_offer").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_onboarding_blueprint_try_pro").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue("Blueprint Day-0 trial CTA must invoke onStartProTrialFromOnboarding", trialTriggered)
    }

    @Test
    fun paywallAndProgressHub_renderTrialTimeline_andProgressiveDisclosureWithoutPromoBanner() {
        val freeProfile = CalibrationProfileState(
            userFirstName = "Alex",
            apexPlanTier = ApexPlanTier.FREE
        )
        val report = reportFor(freeProfile)

        composeTestRule.setContent {
            ApexProtocolTheme {
                ReportProgressScreen(
                    uiState = ApexUiState(profile = freeProfile, gapReport = report, currentStreakDays = 5)
                )
            }
        }
        composeTestRule.waitForIdle()

        // Zero noisy yellow promo banner; clean 2x2 Intelligence Hub + Deep Tracking Menu present
        assertTrue(
            "Cheap yellow Progress promo banner must be removed",
            composeTestRule.onAllNodesWithTag("card_progress_pro_banner").fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("section_progress_coach_intelligence").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_progress_deep_tracking_hub").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_open_strength_curves").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sheet_progress_detail_strength_curves").assertIsDisplayed()
    }

    @Test
    fun paywallDialog_displaysVisualSevenDayTrialTimelineForAnnualPlan() {
        composeTestRule.setContent {
            ApexProtocolTheme {
                ApexProPaywallDialog(
                    userFirstName = "Jordan",
                    activeTier = ApexPlanTier.FREE,
                    billingState = ApexBillingUiState(),
                    isFromOnboarding = true,
                    onSelectPlanAndPurchase = {},
                    onRestorePurchases = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_paywall_trial_timeline").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun workoutHub_usesCalmExploreToolsStrip_andOpensNativeMuscleExplorerSheet() {
        val profile = CalibrationProfileState(userFirstName = "Jordan")

        composeTestRule.setContent {
            ApexProtocolTheme {
                WorkoutJourneyHubView(
                    weekSchedule = emptyList(),
                    restDaysIso = profile.restDaysIso,
                    environment = TrainingEnvironment.HOME,
                    profile = profile,
                    onSelectEnvironment = {},
                    onToggleRestDay = {},
                    onOpenScheduledDayBriefing = {},
                    onOpenSpecialtyWorkout = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("workout_hub_explore_tools_strip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_hub_open_muscles_sheet").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sheet_workout_explore_muscles").assertIsDisplayed()
    }

    @Test
    fun settingsHub_collapsesHeavyUtilityGroups_andExpandsOnTapWhileKeepingPersonaVisible() {
        val profile = CalibrationProfileState(userFirstName = "Jordan")
        val report = reportFor(profile)

        composeTestRule.setContent {
            ApexProtocolTheme {
                PlanCalibrationHubScreen(
                    uiState = ApexUiState(profile = profile, gapReport = report),
                    onUpdateBiometrics = { _, _, _ -> },
                    onSelectBiologicalSex = {},
                    onSelectCurrentBracket = {},
                    onSelectGoalBracket = {},
                    onUpdateSelectedShapeCardIds = { _, _ -> },
                    onSelectWeeklyFrequency = {},
                    onSelectTrainingEnvironment = {},
                    onSelectExperienceLevel = {},
                    onToggleBackgroundAlarms = {},
                    onTestCheckpointAlarm = {},
                    onRerunFullOnboardingWizard = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Heavy utility section starts collapsed behind its 1-tap summary toggle
        composeTestRule.onNodeWithTag("toggle_card_daily_reminders_custom").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_card_daily_reminders_custom").performClick()
        composeTestRule.waitForIdle()

        // Coach Persona selector remains immediately accessible without extra clicks
        composeTestRule.onNodeWithTag("persona_card_boxing_corner").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun myPlanSubScreen_collapsesSecondaryTuningCards_andExpandsSessionVolumeOnTap() {
        val profile = CalibrationProfileState(userFirstName = "Jordan")
        val report = reportFor(profile)

        composeTestRule.setContent {
            ApexProtocolTheme {
                PlanCalibrationHubScreen(
                    uiState = ApexUiState(profile = profile, gapReport = report),
                    initialTab = 1,
                    onUpdateBiometrics = { _, _, _ -> },
                    onSelectBiologicalSex = {},
                    onSelectCurrentBracket = {},
                    onSelectGoalBracket = {},
                    onUpdateSelectedShapeCardIds = { _, _ -> },
                    onSelectWeeklyFrequency = {},
                    onSelectTrainingEnvironment = {},
                    onSelectExperienceLevel = {},
                    onToggleBackgroundAlarms = {},
                    onTestCheckpointAlarm = {},
                    onRerunFullOnboardingWizard = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("toggle_card_my_plan_session_volume").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_card_my_plan_session_volume").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rest_sec_90").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun homeCleanBentoAndProEntry_hasNoEnergyClutter_andOpensProPaywall() {
        var openedPaywall = false
        val freeProfile = CalibrationProfileState(
            userFirstName = "Jordan",
            apexPlanTier = ApexPlanTier.FREE
        )
        val report = reportFor(freeProfile)

        composeTestRule.setContent {
            ApexProtocolTheme {
                HomeDashboardScreen(
                    uiState = ApexUiState(profile = freeProfile, gapReport = report),
                    onOpenProPaywall = { openedPaywall = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // No gimmicky energy counter in header; clean PRO pill opens paywall
        composeTestRule.onNodeWithTag("btn_home_energy_meter").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mini_card_protein_floor").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_card_calorie_limit").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_card_water_hydration").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_card_daily_steps").assertIsDisplayed()

        composeTestRule.onNodeWithTag("btn_home_pro_pill").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue("Clean PRO header pill must open Pro Paywall", openedPaywall)
    }

    @Test
    fun workoutHub_hasNoPromoBannerClutter_andGatesCustomBuilderBehindPro() {
        var triggeredGate: ApexProFeatureGate? = null
        val freeProfile = CalibrationProfileState(
            userFirstName = "Jordan",
            apexPlanTier = ApexPlanTier.FREE
        )
        val report = reportFor(freeProfile)

        composeTestRule.setContent {
            ApexProtocolTheme {
                com.example.ui.screens.CombatDeckScreen(
                    uiState = ApexUiState(
                        profile = freeProfile,
                        gapReport = report,
                        workoutLaunchMode = com.example.ui.WorkoutLaunchMode.HUB
                    ),
                    onOpenProPaywallForFeature = { triggeredGate = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Zero stacked free-plan banner; Custom Plan Builder cleanly gates behind Pro
        composeTestRule.onNodeWithTag("btn_hub_unlock_pro_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("btn_hub_open_custom_builder").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ApexProFeatureGate.FULL_WORKOUT_LIBRARY, triggeredGate)
    }

    @Test
    fun preWorkoutBriefing_allowsOneFreeSwap_thenGatesSecondSwapBehindPro() {
        var triggeredGate: ApexProFeatureGate? = null
        val freeProfile = CalibrationProfileState(
            userFirstName = "Jordan",
            apexPlanTier = ApexPlanTier.FREE
        )
        val report = reportFor(freeProfile)

        composeTestRule.setContent {
            ApexProtocolTheme {
                com.example.ui.screens.CombatDeckScreen(
                    uiState = ApexUiState(
                        profile = freeProfile,
                        gapReport = report,
                        openBriefingDirectly = true,
                        workoutLaunchMode = com.example.ui.WorkoutLaunchMode.OVERVIEW
                    ),
                    onOpenProPaywallForFeature = { triggeredGate = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // No gimmicky energy strip on Pre-Workout Briefing
        composeTestRule.onNodeWithTag("btn_overview_energy_upgrade").assertDoesNotExist()

        // 1st swap works seamlessly on Free
        composeTestRule.onNodeWithTag("btn_overview_swap_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dialog_swap_exercise").assertIsDisplayed()
        composeTestRule.onNodeWithTag("swap_option_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(null, triggeredGate)

        // 2nd swap in the same session cleanly invites Pro
        composeTestRule.onNodeWithTag("btn_overview_swap_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ApexProFeatureGate.UNLIMITED_ENERGY_AND_PROGRESSION, triggeredGate)
    }
}


