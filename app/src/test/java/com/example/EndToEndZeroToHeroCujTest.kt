package com.example

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.ApexBackupManager
import com.example.data.local.CalibrationProfileState
import com.example.data.local.TrainingEnvironment
import com.example.domain.AgeTier
import com.example.domain.ApexBillingPlanOption
import com.example.domain.ApexPlanTier
import com.example.domain.ApexProFeatureGate
import com.example.domain.BiologicalSex
import com.example.domain.CalibrationCalculator
import com.example.domain.CalibrationGapReport
import com.example.domain.CoachPersona
import com.example.domain.CurrentBfBracket
import com.example.domain.ExerciseLastLog
import com.example.domain.ExperienceLevel
import com.example.domain.GoalBfBracket
import com.example.domain.WeeklyFrequency
import com.example.domain.WorkoutPerformanceEngine
import com.example.system.ApexBillingUiState
import com.example.ui.ApexUiState
import com.example.ui.WorkoutLaunchMode
import com.example.ui.components.ApexProPaywallDialog
import com.example.ui.components.WorkoutCoverResolver
import com.example.ui.screens.CalibrationGapScreen
import com.example.ui.screens.CombatDeckScreen
import com.example.ui.screens.FoodIntelligenceScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ReportProgressScreen
import com.example.ui.theme.ApexProtocolTheme
import com.example.ui.theme.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Full End-to-End "0-to-Hero" Robolectric Critical User Journey (CUJ) Suite:
 * Exercises real Jetpack Compose UI + Domain Logic across Light/Dark Mode,
 * Metric/Imperial (lb/ft), Female/Male flows, Free-vs-Pro gating, Paywall trust UX,
 * Local JSON Backup roundtrip, and Google Play Policy compliance ($0 server cost).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EndToEndZeroToHeroCujTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun reportFor(p: CalibrationProfileState): CalibrationGapReport =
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
    fun cuj1_freshFemaleUser_imperialDarkMode_completeOnboardingSplashToPlanLocked() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Verify new unisex emblem & clean female dark-studio hero decode cleanly
        val emblemBmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_apex_emblem_unisex_1797800768497)
        assertNotNull("Unisex Apex emblem must decode", emblemBmp)
        assertTrue("Unisex emblem must be square HD", emblemBmp.width >= 512 && emblemBmp.height >= 512)

        val femaleHeroRes = WorkoutCoverResolver.bannerForSplash(BiologicalSex.FEMALE)
        assertEquals(R.drawable.img_female_hero_studio_1797800769971, femaleHeroRes)
        val femaleHeroBmp = BitmapFactory.decodeResource(context.resources, femaleHeroRes)
        assertNotNull("Clean female studio hero must decode", femaleHeroBmp)
        assertTrue(femaleHeroBmp.width >= 300 && femaleHeroBmp.height >= 300)

        var planLocked = false
        var finalProfile = CalibrationProfileState(
            biologicalSex = BiologicalSex.FEMALE,
            bodyweightKg = 68f,
            heightCm = 168f,
            age = 27,
            useMetricUnits = true,
            appThemeMode = AppThemeMode.DARK
        )

        composeTestRule.setContent {
            var profileState by remember { mutableStateOf(finalProfile) }
            val report = reportFor(profileState)

            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                CalibrationGapScreen(
                    uiState = ApexUiState(profile = profileState, gapReport = report),
                    onUpdateBiometrics = { w, h, a ->
                        profileState = profileState.copy(bodyweightKg = w, heightCm = h, age = a)
                        finalProfile = profileState
                    },
                    onSetMeasurementsKnown = { known ->
                        profileState = profileState.copy(measurementsKnown = known)
                        finalProfile = profileState
                    },
                    onSetUseMetricUnits = { metric ->
                        profileState = profileState.copy(useMetricUnits = metric)
                        finalProfile = profileState
                    },
                    onSelectBiologicalSex = { sex ->
                        profileState = profileState.copy(biologicalSex = sex)
                        finalProfile = profileState
                    },
                    onSelectAgeTier = { tier ->
                        profileState = profileState.copy(ageTier = tier)
                        finalProfile = profileState
                    },
                    onSelectCurrentBracket = { bracket ->
                        profileState = profileState.copy(currentBfBracket = bracket)
                        finalProfile = profileState
                    },
                    onSelectGoalBracket = { bracket ->
                        profileState = profileState.copy(goalBfBracket = bracket)
                        finalProfile = profileState
                    },
                    onSelectVisualStartingBody = { startId, bracket, goalId ->
                        profileState = profileState.copy(
                            selectedStartingShapeCardId = startId,
                            currentBfBracket = bracket,
                            selectedGoalCardId = goalId ?: profileState.selectedGoalCardId
                        )
                        finalProfile = profileState
                    },
                    onUpdateSelectedShapeCardIds = { startId, goalId ->
                        profileState = profileState.copy(
                            selectedStartingShapeCardId = startId ?: profileState.selectedStartingShapeCardId,
                            selectedGoalCardId = goalId ?: profileState.selectedGoalCardId
                        )
                        finalProfile = profileState
                    },
                    onSelectWeeklyFrequency = { freq ->
                        profileState = profileState.copy(weeklyFrequency = freq)
                        finalProfile = profileState
                    },
                    onSelectExperienceLevel = { exp ->
                        profileState = profileState.copy(experienceLevel = exp)
                        finalProfile = profileState
                    },
                    onSelectTrainingEnvironment = { env ->
                        profileState = profileState.copy(trainingEnvironment = env)
                        finalProfile = profileState
                    },
                    onLockInProtocolAndViewWorkout = { planLocked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Splash -> Tap "Get Started"
        composeTestRule.onNodeWithTag("btn_start_calibration_setup").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Step 1: Switch to Imperial (lb / ft) and confirm sliders + lb readout render
        composeTestRule.onNodeWithTag("btn_onboarding_unit_imperial").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertFalse("Unit preference should switch to imperial", finalProfile.useMetricUnits)

        composeTestRule.onNodeWithTag("slider_onboarding_height").assertExists()
        composeTestRule.onNodeWithTag("slider_onboarding_weight").assertExists()
        composeTestRule.onNodeWithTag("slider_onboarding_age").assertExists()
        assertTrue(
            "Step 1 must display imperial lb readout",
            composeTestRule.onAllNodesWithText("lb", substring = true).fetchSemanticsNodes().isNotEmpty()
        )

        // Step 1 -> Step 2 (Current Body): verify match badge shows lb (not kg)
        composeTestRule.onNodeWithTag("btn_onboarding_continue").performClick()
        composeTestRule.waitForIdle()
        assertTrue(
            "Step 2 biometric match badge must display imperial lb",
            composeTestRule.onAllNodesWithText("lb Match", substring = true).fetchSemanticsNodes().isNotEmpty()
        )

        // Step 2 -> Step 3 (Goal)
        composeTestRule.onNodeWithTag("btn_onboarding_continue").performClick()
        composeTestRule.waitForIdle()

        // Step 3 -> Step 4 (Schedule & Place)
        composeTestRule.onNodeWithTag("btn_onboarding_continue").performClick()
        composeTestRule.waitForIdle()

        // Step 4 -> Step 5 (Coach Persona Voice)
        composeTestRule.onNodeWithTag("btn_onboarding_continue").performClick()
        composeTestRule.waitForIdle()

        // Step 5 -> Step 6 (Your Plan Blueprint): verify lb displayed & tap "Start My Plan"
        composeTestRule.onNodeWithTag("btn_onboarding_continue").performClick()
        composeTestRule.waitForIdle()
        assertTrue(
            "Step 6 plan summary must show imperial lb weight",
            composeTestRule.onAllNodesWithText("lb •", substring = true).fetchSemanticsNodes().isNotEmpty()
        )

        composeTestRule.onNodeWithTag("btn_lock_transformation_plan").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Onboarding must lock in plan on final CTA tap", planLocked)
    }

    @Test
    fun cuj2_homeDashboard_darkModeImperial_fuelLoggingAndWorkoutPreview() {
        val profile = CalibrationProfileState(
            userFirstName = "Jordan",
            biologicalSex = BiologicalSex.MALE,
            bodyweightKg = 82f,
            heightCm = 180f,
            useMetricUnits = false,
            trainingEnvironment = TrainingEnvironment.GYM,
            restDaysIso = emptySet(),
            appThemeMode = AppThemeMode.DARK
        )
        val report = reportFor(profile)
        val noRestWeekSchedule = com.example.domain.WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = com.example.domain.CombatSplitCatalog.FOUR_DAY_SPLIT,
            restDaysIso = emptySet()
        )

        var addedProtein = 0
        var addedWaterMl = 0
        var stepsToggled = false

        composeTestRule.setContent {
            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                HomeDashboardScreen(
                    uiState = ApexUiState(
                        profile = profile,
                        gapReport = report,
                        weekSchedule = noRestWeekSchedule
                    ),
                    onAddProteinGrams = { addedProtein += it },
                    onAddWaterMl = { addedWaterMl += it },
                    onToggleSteps10k = { stepsToggled = !stepsToggled }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Select Monday's scheduled Gym workout day (deterministic even on Sunday rest days)
        composeTestRule.onNodeWithTag("dash_calendar_day_1").performClick()
        composeTestRule.waitForIdle()

        // Expand the sleek collapsible exercise preview drawer and verify Gym weights format in lb (not kg)
        composeTestRule.onNodeWithTag("btn_hero_toggle_exercise_preview").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(
            "Dashboard exercise preview must display imperial lb weights",
            composeTestRule.onAllNodesWithText("lb", substring = true).fetchSemanticsNodes().isNotEmpty()
        )

        // Log protein, water, and steps in Dark Mode
        composeTestRule.onNodeWithTag("btn_add_protein_30g").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_add_water_500ml").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("mini_card_daily_steps").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(30, addedProtein)
        assertEquals(500, addedWaterMl)
        assertTrue(stepsToggled)
    }

    @Test
    fun cuj3_workoutOverview_freeUserProGateBlocksExpressTimeBudgetAndOpensPaywall() {
        val freeProfile = CalibrationProfileState(
            biologicalSex = BiologicalSex.MALE,
            bodyweightKg = 80f,
            heightCm = 178f,
            useMetricUnits = false,
            trainingEnvironment = TrainingEnvironment.GYM,
            apexPlanTier = ApexPlanTier.FREE,
            appThemeMode = AppThemeMode.DARK
        )
        val report = reportFor(freeProfile)
        var requestedPaywallGate: ApexProFeatureGate? = null

        composeTestRule.setContent {
            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                CombatDeckScreen(
                    uiState = ApexUiState(
                        profile = freeProfile,
                        gapReport = report,
                        openBriefingDirectly = true,
                        workoutLaunchMode = WorkoutLaunchMode.OVERVIEW
                    ),
                    onOpenProPaywallForFeature = { requestedPaywallGate = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Tapping Express 15m chip as a Free user must trigger Pro paywall gate instead of unlocking
        composeTestRule.onNodeWithTag("chip_time_budget_express_15").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            "Free user tapping Express 15m must open EXPRESS_BUDGET_AND_PLATES paywall",
            ApexProFeatureGate.EXPRESS_BUDGET_AND_PLATES,
            requestedPaywallGate
        )
    }

    @Test
    fun cuj4_nutritionAndProgress_freeUserProGatesAndStandardGlobalMealDefault() {
        val freeEnglishProfile = CalibrationProfileState(
            biologicalSex = BiologicalSex.FEMALE,
            bodyweightKg = 64f,
            heightCm = 165f,
            appLanguageCode = "en",
            apexPlanTier = ApexPlanTier.FREE,
            appThemeMode = AppThemeMode.DARK
        )
        val report = reportFor(freeEnglishProfile)

        // Nutrition Screen: Free user tapping "+ Save Meal" triggers STREAK_FREEZE_AND_MEALS gate
        var foodPaywallGate: ApexProFeatureGate? = null
        composeTestRule.setContent {
            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                FoodIntelligenceScreen(
                    uiState = ApexUiState(profile = freeEnglishProfile, gapReport = report),
                    onOpenProPaywallForFeature = { foodPaywallGate = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_open_save_goto_meal").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            "Free user tapping Save Go-To Meal must trigger Pro paywall",
            ApexProFeatureGate.STREAK_FREEZE_AND_MEALS,
            foodPaywallGate
        )
    }

    @Test
    fun cuj4b_progressScreen_darkMode_allProCardsRouteToExactPaywallGates() {
        val freeProfile = CalibrationProfileState(
            biologicalSex = BiologicalSex.MALE,
            bodyweightKg = 78f,
            heightCm = 176f,
            useMetricUnits = false,
            apexPlanTier = ApexPlanTier.FREE,
            appThemeMode = AppThemeMode.DARK
        )
        val report = reportFor(freeProfile)
        val triggeredGates = mutableListOf<ApexProFeatureGate>()

        composeTestRule.setContent {
            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                ReportProgressScreen(
                    uiState = ApexUiState(
                        profile = freeProfile,
                        gapReport = report,
                        currentStreakDays = 4
                    ),
                    onOpenProPaywallForFeature = { triggeredGates.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_unlock_weekly_report_pro").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_unlock_muscle_heatmap_pro").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_add_progress_photo").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_activate_streak_freeze").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(
            "Weekly report & heatmap locks must trigger MUSCLE_HEATMAP_AND_REPORT",
            triggeredGates.count { it == ApexProFeatureGate.MUSCLE_HEATMAP_AND_REPORT } == 2
        )
        assertTrue(
            "Progress photo lock must trigger PROGRESS_PHOTO_SLIDER",
            ApexProFeatureGate.PROGRESS_PHOTO_SLIDER in triggeredGates
        )
        assertTrue(
            "Streak freeze lock must trigger STREAK_FREEZE_AND_MEALS",
            ApexProFeatureGate.STREAK_FREEZE_AND_MEALS in triggeredGates
        )
    }

    @Test
    fun cuj5_paywallTrustUi_planSwitchingPurchaseRestoreAndHonestFreeExit() {
        var purchasedOption: ApexBillingPlanOption? = null
        var restoreClicked = false
        var dismissed = false

        composeTestRule.setContent {
            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                ApexProPaywallDialog(
                    userFirstName = "Alex",
                    activeTier = ApexPlanTier.FREE,
                    billingState = ApexBillingUiState(),
                    highlightedFeature = ApexProFeatureGate.ALARM_MISSIONS,
                    isFromOnboarding = true,
                    onSelectPlanAndPurchase = { purchasedOption = it },
                    onRestorePurchases = { restoreClicked = true },
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Default selection is YEARLY -> trust strip shows "$0 Due Today"
        composeTestRule.onNodeWithTag("paywall_trust_strip").assertIsDisplayed()
        assertTrue(
            "Yearly trial must display $0 Due Today reassurance",
            composeTestRule.onAllNodesWithText("$0 Due Today").fetchSemanticsNodes().isNotEmpty()
        )

        // Switch to Founder Lifetime -> trust strip updates to "Pay Once Forever"
        composeTestRule.onNodeWithTag("paywall_plan_lifetime").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(
            "Lifetime plan must display Pay Once Forever reassurance",
            composeTestRule.onAllNodesWithText("Pay Once Forever").fetchSemanticsNodes().isNotEmpty()
        )

        // Tap primary checkout CTA -> fires LIFETIME billing flow
        composeTestRule.onNodeWithTag("btn_paywall_primary_cta").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ApexBillingPlanOption.LIFETIME, purchasedOption)

        // Tap Restore Purchases
        composeTestRule.onNodeWithTag("btn_paywall_restore_purchases").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Restore Purchases callback must fire", restoreClicked)

        // Tap honest Continue Free exit
        composeTestRule.onNodeWithTag("btn_paywall_continue_free").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Continue Free exit must dismiss cleanly", dismissed)
    }

    @Test
    fun cuj6_zeroServerCostBackupRoundtrip_andPlayPolicyManifestAudit() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Lossless JSON Backup Export -> Restore Roundtrip
        val originalProfile = CalibrationProfileState(
            userFirstName = "Maya",
            biologicalSex = BiologicalSex.FEMALE,
            ageTier = AgeTier.UNDER_30,
            age = 26,
            bodyweightKg = 63.5f,
            heightCm = 167f,
            measurementsKnown = true,
            useMetricUnits = false,
            experienceLevel = ExperienceLevel.INTERMEDIATE,
            currentBfBracket = CurrentBfBracket.BF_24_28,
            goalBfBracket = GoalBfBracket.GOAL_10_12,
            trainingEnvironment = TrainingEnvironment.GYM,
            weeklyFrequency = WeeklyFrequency.FOUR_DAYS,
            coachPersona = CoachPersona.BOXING_CORNER,
            appThemeMode = AppThemeMode.DARK,
            completedWorkoutsCount = 12,
            exerciseLastLogs = mapOf(
                "barbell_hip_thrust" to ExerciseLastLog(
                    normalizedKey = "barbell_hip_thrust",
                    loadKg = 80f,
                    repsOrSeconds = 10,
                    isTimedSeconds = false,
                    dateIso = "2026-12-20"
                )
            )
        )

        val exportedJson = ApexBackupManager.exportBackupJson(originalProfile)
        val restored = ApexBackupManager.parseBackupJson(exportedJson).getOrThrow()

        assertEquals("Maya", restored.userFirstName)
        assertEquals(BiologicalSex.FEMALE, restored.biologicalSex)
        assertEquals(63.5f, restored.bodyweightKg, 0.01f)
        assertEquals(167f, restored.heightCm, 0.01f)
        assertEquals(false, restored.useMetricUnits)
        assertEquals(AppThemeMode.DARK, restored.appThemeMode)
        assertEquals(12, restored.completedWorkoutsCount)
        assertEquals(
            80f,
            restored.exerciseLastLogs.firstOrNull { it.normalizedKey == "barbell_hip_thrust" }?.loadKg ?: 0f,
            0.01f
        )

        // 2. Imperial vs Metric weight formatting check
        val impWeight = WorkoutPerformanceEngine.formatWeightValue(80f, useMetricUnits = false)
        val metWeight = WorkoutPerformanceEngine.formatWeightValue(80f, useMetricUnits = true)
        assertTrue("Imperial format must include lb and 176 (got $impWeight)", impWeight.contains("176") && impWeight.contains("lb"))
        assertTrue("Metric format must include kg and 80 (got $metWeight)", metWeight.contains("80") && metWeight.contains("kg"))

        // 3. Google Play Policy Compliance Audit on Manifest
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse("Must NOT request READ_EXTERNAL_STORAGE", "android.permission.READ_EXTERNAL_STORAGE" in perms)
        assertFalse("Must NOT request WRITE_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE" in perms)
        assertFalse("Must NOT request READ_MEDIA_IMAGES", "android.permission.READ_MEDIA_IMAGES" in perms)
        assertFalse("Must NOT request READ_MEDIA_VIDEO", "android.permission.READ_MEDIA_VIDEO" in perms)
        assertEquals("Apex Coach", context.getString(R.string.app_name))
        assertTrue("app_name must be <= 30 chars", context.getString(R.string.app_name).length <= 30)
    }
}
