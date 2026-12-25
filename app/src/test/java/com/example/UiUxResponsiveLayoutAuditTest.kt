package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CalibrationProfileState
import com.example.data.local.TrainingEnvironment
import com.example.domain.ApexPlanTier
import com.example.domain.ApexProFeatureGate
import com.example.domain.BiologicalSex
import com.example.domain.CalibrationCalculator
import com.example.domain.CalibrationGapReport
import com.example.domain.ExperienceLevel
import com.example.domain.QuickFilterTag
import com.example.system.ApexBillingUiState
import com.example.ui.ApexUiState
import com.example.ui.ApexViewModel
import com.example.ui.WorkoutLaunchMode
import com.example.ui.components.ApexProPaywallDialog
import com.example.ui.components.ExactReminderTimePickerDialog
import com.example.ui.components.MonthlyWorkoutHistorySheet
import com.example.ui.components.QuickFilterWorkoutsSheet
import com.example.ui.screens.CalibrationGapScreen
import com.example.ui.screens.CombatDeckScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ReportProgressScreen
import com.example.ui.theme.ApexProtocolTheme
import com.example.ui.theme.AppThemeMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Multi-Screen-Size UI/UX & Accessibility Geometry Audit:
 * Verifies real Jetpack Compose layout coordinates across:
 * 1. Compact Small Phone (320dp x 568dp) + 1.3x Accessibility Font Scale + Dark Mode
 * 2. Expanded Tablet / Unfolded Foldable (840dp x 900dp)
 *
 * Guarantees zero horizontal overflow, zero clipped primary CTAs, >= 48dp touch targets,
 * vertical stacking on compact viewports, centered max-width panes on tablets, and
 * adaptive NavigationRail switching on >= 600dp screens.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UiUxResponsiveLayoutAuditTest {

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

    private fun assertWithinViewportWidthAndMinTouchTarget(
        tag: String,
        maxViewportWidthDp: Float,
        minTouchHeightDp: Float = 47.5f,
        maxViewportHeightDp: Float? = null
    ) {
        val node = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)
        node.assertIsDisplayed()
        val bounds = node.getUnclippedBoundsInRoot()
        val widthDp = (bounds.right - bounds.left).value
        val heightDp = (bounds.bottom - bounds.top).value

        assertTrue(
            "[$tag] clipped on left edge: left=${bounds.left}",
            bounds.left.value >= -1f
        )
        assertTrue(
            "[$tag] overflows right edge of ${maxViewportWidthDp}dp screen: right=${bounds.right}",
            bounds.right.value <= maxViewportWidthDp + 2f
        )
        assertTrue(
            "[$tag] has zero/collapsed width: width=${widthDp}dp",
            widthDp >= 32f
        )
        assertTrue(
            "[$tag] touch target height below 48dp accessibility minimum: height=${heightDp}dp",
            heightDp >= minTouchHeightDp
        )
        if (maxViewportHeightDp != null) {
            assertTrue(
                "[$tag] clipped below ${maxViewportHeightDp}dp viewport height: bottom=${bounds.bottom}",
                bounds.bottom.value <= maxViewportHeightDp + 2f
            )
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun smallPhone320x568_largeFont130_darkMode_splashAndOnboardingStep1ZeroOverflow() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
            ) {
                var profile by remember {
                    mutableStateOf(
                        CalibrationProfileState(
                            biologicalSex = BiologicalSex.FEMALE,
                            useMetricUnits = false,
                            bodyweightKg = 68f,
                            heightCm = 166f,
                            appThemeMode = AppThemeMode.DARK
                        )
                    )
                }
                ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                    CalibrationGapScreen(
                        uiState = ApexUiState(profile = profile, gapReport = reportFor(profile)),
                        onSelectBiologicalSex = { profile = profile.copy(biologicalSex = it) },
                        onSetUseMetricUnits = { profile = profile.copy(useMetricUnits = it) },
                        onUpdateBiometrics = { w, h, a ->
                            profile = profile.copy(bodyweightKg = w, heightCm = h, age = a)
                        },
                        onSelectCurrentBracket = { profile = profile.copy(currentBfBracket = it) },
                        onSelectGoalBracket = { profile = profile.copy(goalBfBracket = it) }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Splash screen: Sex toggles & Start CTA must fit inside 320x568 with >=48dp touch targets
        assertWithinViewportWidthAndMinTouchTarget("splash_sex_toggle_male", 320f, 47.5f, 568f)
        assertWithinViewportWidthAndMinTouchTarget("splash_sex_toggle_female", 320f, 47.5f, 568f)
        assertWithinViewportWidthAndMinTouchTarget("btn_start_calibration_setup", 320f, 48f, 568f)

        // Advance to Step 1 (Biometric Studio in Imperial lb/ft)
        composeTestRule.onNodeWithTag("btn_start_calibration_setup").performClick()
        composeTestRule.waitForIdle()

        // Pinned Continue CTA must fit inside 320x568 without clipping
        assertWithinViewportWidthAndMinTouchTarget("btn_onboarding_continue", 320f, 48f, 568f)

        // Live silhouette studio must stack cleanly on 320dp width (silhouette spans wide, no overflow)
        val previewNode = composeTestRule.onNodeWithTag("live_silhouette_preview_box")
        previewNode.performScrollTo()
        previewNode.assertIsDisplayed()
        val previewBounds = previewNode.getUnclippedBoundsInRoot()
        assertTrue(
            "On 320dp width, silhouette stage should stack full-width (> 220dp) instead of crushing side-by-side: actual=${previewBounds.right - previewBounds.left}",
            (previewBounds.right - previewBounds.left).value >= 220f
        )
        assertTrue(
            "Silhouette preview overflows 320dp right edge: right=${previewBounds.right}",
            previewBounds.right.value <= 322f
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun smallPhone320x568_largeFont130_darkMode_homeDashboardQuickActionsNeverClip() {
        val profile = CalibrationProfileState(
            biologicalSex = BiologicalSex.MALE,
            useMetricUnits = false,
            bodyweightKg = 84f,
            heightCm = 178f,
            consumedProteinGrams = 30,
            waterMilliliters = 500,
            appThemeMode = AppThemeMode.DARK
        )
        val state = ApexUiState(profile = profile, gapReport = reportFor(profile))

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
            ) {
                ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                    HomeDashboardScreen(uiState = state)
                }
            }
        }
        composeTestRule.waitForIdle()

        // Scroll to Protein & Water FlowRows — verify ALL buttons including Reset stay within 320dp width!
        listOf(
            "btn_add_protein_30g",
            "btn_reset_protein",
            "btn_add_water_250ml",
            "btn_add_water_500ml",
            "btn_reset_water"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).performScrollTo()
            composeTestRule.waitForIdle()
            assertWithinViewportWidthAndMinTouchTarget(tag, maxViewportWidthDp = 320f, minTouchHeightDp = 47.5f)
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun smallPhone320x568_largeFont130_darkMode_activeWorkoutPlayerDoneSetAlwaysVisibleAndClickable() {
        val profile = CalibrationProfileState(
            biologicalSex = BiologicalSex.MALE,
            useMetricUnits = false,
            trainingEnvironment = TrainingEnvironment.GYM,
            includeWarmupAndStretch = false,
            bodyweightKg = 84f,
            heightCm = 178f,
            experienceLevel = ExperienceLevel.INTERMEDIATE,
            appThemeMode = AppThemeMode.DARK
        )
        val state = ApexUiState(
            profile = profile,
            gapReport = reportFor(profile),
            openBriefingDirectly = true,
            workoutLaunchMode = WorkoutLaunchMode.OVERVIEW
        )
        var setsCompleted = 0

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
            ) {
                ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                    CombatDeckScreen(
                        uiState = state,
                        onRecordLiveSetCompleted = { _, _, _, _ -> setsCompleted += 1 }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Launch the active gym workout from overview
        composeTestRule.onNodeWithTag("btn_start_workout_from_overview").performClick()
        composeTestRule.waitForIdle()

        // CRITICAL REGRESSION CHECK: On a short 320x568 phone at 1.3x font scale,
        // the pinned ✓ DONE SET button MUST be strictly inside the 568dp screen height and >=48dp tall!
        assertWithinViewportWidthAndMinTouchTarget(
            tag = "btn_complete_set",
            maxViewportWidthDp = 320f,
            minTouchHeightDp = 48f,
            maxViewportHeightDp = 568f
        )
        assertWithinViewportWidthAndMinTouchTarget(
            tag = "btn_prev_exercise",
            maxViewportWidthDp = 320f,
            minTouchHeightDp = 47.5f,
            maxViewportHeightDp = 568f
        )

        // Tap DONE SET to confirm it's genuinely interactive and unblocked
        composeTestRule.onNodeWithTag("btn_complete_set").performClick()
        composeTestRule.waitForIdle()
        assertTrue("Tapping DONE SET on 320x568 screen must register completed set", setsCompleted >= 1)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun smallPhone320x568_largeFont130_paywallNoHorizontalOverflow() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
            ) {
                ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                    ApexProPaywallDialog(
                        userFirstName = "Maya",
                        activeTier = ApexPlanTier.FREE,
                        billingState = ApexBillingUiState(),
                        highlightedFeature = ApexProFeatureGate.ALARM_MISSIONS,
                        isFromOnboarding = true,
                        onSelectPlanAndPurchase = { },
                        onRestorePurchases = { },
                        onDismiss = { }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Verify top exit, trust strip, primary CTA, and restore button stay inside 320dp width
        assertWithinViewportWidthAndMinTouchTarget("btn_paywall_continue_free", 320f, 47.5f)
        composeTestRule.onNodeWithTag("paywall_trust_strip").assertIsDisplayed()
        val stripBounds = composeTestRule.onNodeWithTag("paywall_trust_strip").getUnclippedBoundsInRoot()
        assertTrue("Trust strip overflows 320dp: right=${stripBounds.right}", stripBounds.right.value <= 322f)
        assertWithinViewportWidthAndMinTouchTarget("btn_paywall_primary_cta", 320f, 48f, 568f)
        assertWithinViewportWidthAndMinTouchTarget("btn_paywall_restore_purchases", 320f, 47.5f, 568f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h900dp-xxhdpi")
    fun tablet840x900_onboardingAndPaywallAreCenteredNotFullBleedStretched() {
        var showPaywall by mutableStateOf(false)

        composeTestRule.setContent {
            val profile = CalibrationProfileState(
                biologicalSex = BiologicalSex.MALE,
                bodyweightKg = 80f,
                heightCm = 178f
            )
            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                if (!showPaywall) {
                    CalibrationGapScreen(
                        uiState = ApexUiState(profile = profile, gapReport = reportFor(profile)),
                        onUpdateBiometrics = { _, _, _ -> },
                        onSelectCurrentBracket = { },
                        onSelectGoalBracket = { }
                    )
                } else {
                    ApexProPaywallDialog(
                        userFirstName = "Alex",
                        activeTier = ApexPlanTier.FREE,
                        billingState = ApexBillingUiState(),
                        isFromOnboarding = false,
                        onSelectPlanAndPurchase = { },
                        onRestorePurchases = { },
                        onDismiss = { }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Splash button on 840dp tablet must be centered (width <= 560dp, left margin >= 100dp)
        val splashBtnBounds = composeTestRule.onNodeWithTag("btn_start_calibration_setup").getUnclippedBoundsInRoot()
        val splashBtnWidth = (splashBtnBounds.right - splashBtnBounds.left).value
        assertTrue(
            "Tablet splash CTA should be capped (~512-560dp), not stretched 840dp: actual=${splashBtnWidth}dp",
            splashBtnWidth <= 570f
        )
        assertTrue(
            "Tablet splash CTA should be horizontally centered (left >= 100dp): left=${splashBtnBounds.left}",
            splashBtnBounds.left.value >= 100f
        )

        // Step 1 Continue button on 840dp tablet must be centered (width <= 600dp, left >= 100dp)
        composeTestRule.onNodeWithTag("btn_start_calibration_setup").performClick()
        composeTestRule.waitForIdle()
        val continueBtnBounds = composeTestRule.onNodeWithTag("btn_onboarding_continue").getUnclippedBoundsInRoot()
        val continueBtnWidth = (continueBtnBounds.right - continueBtnBounds.left).value
        assertTrue(
            "Tablet onboarding CTA should be capped (<= 600dp): actual=${continueBtnWidth}dp",
            continueBtnWidth <= 610f
        )
        assertTrue(
            "Tablet onboarding CTA should be horizontally centered (left >= 100dp): left=${continueBtnBounds.left}",
            continueBtnBounds.left.value >= 100f
        )

        // Paywall primary CTA on 840dp tablet must also be centered (<= 600dp wide)
        showPaywall = true
        composeTestRule.waitForIdle()
        val paywallBtnBounds = composeTestRule.onNodeWithTag("btn_paywall_primary_cta").getUnclippedBoundsInRoot()
        val paywallBtnWidth = (paywallBtnBounds.right - paywallBtnBounds.left).value
        assertTrue(
            "Tablet paywall CTA should be capped (<= 600dp): actual=${paywallBtnWidth}dp",
            paywallBtnWidth <= 610f
        )
        assertTrue(
            "Tablet paywall CTA should be horizontally centered (left >= 100dp): left=${paywallBtnBounds.left}",
            paywallBtnBounds.left.value >= 100f
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h900dp-xxhdpi")
    fun tablet840x900_mainAppUsesAdaptiveNavigationRail() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("apex_onboarding_studio_v12", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("profile_accepted", true)
            .putBoolean("fresh_slate_seeded_v12", true)
            .commit()

        val viewModel = ApexViewModel.Factory(context).create(ApexViewModel::class.java)

        composeTestRule.setContent {
            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                ApexProtocolApp(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // On >= 600dp tablet width, NavigationRail must render on the left edge
        val railNode = composeTestRule.onNodeWithTag("apex_tablet_navigation_rail")
        railNode.assertIsDisplayed()
        val railBounds = railNode.getUnclippedBoundsInRoot()
        assertTrue("NavigationRail should anchor on left side: left=${railBounds.left}", railBounds.left.value <= 4f)
        assertTrue(
            "NavigationRail should span vertically (> 400dp): height=${railBounds.bottom - railBounds.top}",
            (railBounds.bottom - railBounds.top).value >= 400f
        )

        // All 5 top-level destinations must be reachable on the NavigationRail
        listOf(
            "nav_dock_dashboard",
            "nav_dock_workout",
            "nav_dock_food_guide",
            "nav_dock_progress",
            "nav_dock_settings"
        ).forEach { navTag ->
            composeTestRule.onNodeWithTag(navTag).assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun smallPhone320x568_darkModeModals_historyQuickFilterAndTimePickerMeet48dpTargets() {
        var stage by mutableStateOf(0)

        composeTestRule.setContent {
            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                when (stage) {
                    0 -> MonthlyWorkoutHistorySheet(
                        completedDateIsos = setOf("2026-12-20"),
                        totalWorkoutsDone = 5,
                        totalKcalBurned = 1450,
                        totalMinutesTrained = 160,
                        onDismiss = { }
                    )
                    1 -> QuickFilterWorkoutsSheet(
                        tag = QuickFilterTag.entries.first(),
                        environment = TrainingEnvironment.HOME,
                        sex = BiologicalSex.FEMALE,
                        onDismiss = { },
                        onSelectWorkout = { }
                    )
                    else -> ExactReminderTimePickerDialog(
                        title = "Workout Time",
                        initialHour = 7,
                        initialMinute = 30,
                        use24HourFormat = false,
                        onTimeConfirmed = { _, _ -> },
                        onDismiss = { }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Workout History Calendar Sheet
        assertWithinViewportWidthAndMinTouchTarget("btn_close_history_calendar", 320f, 47.5f)

        // 2. Quick Filter Workouts Sheet
        stage = 1
        composeTestRule.waitForIdle()
        assertWithinViewportWidthAndMinTouchTarget("btn_close_quick_filter", 320f, 47.5f)

        // 3. Time Picker Dialog: keyboard toggle & 12H/24H chips must all be >= 48dp touch targets
        stage = 2
        composeTestRule.waitForIdle()
        assertWithinViewportWidthAndMinTouchTarget("btn_toggle_time_input_mode", 320f, 47.5f)
        assertWithinViewportWidthAndMinTouchTarget("btn_picker_clock_12h", 320f, 47.5f)
        assertWithinViewportWidthAndMinTouchTarget("btn_picker_clock_24h", 320f, 47.5f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun imperialMode_weeklyCheckInOptionalWaistDisplaysInchesNotCm() {
        val profile = CalibrationProfileState(
            biologicalSex = BiologicalSex.FEMALE,
            useMetricUnits = false,
            bodyweightKg = 68f,
            heightCm = 166f,
            appThemeMode = AppThemeMode.DARK
        )

        composeTestRule.setContent {
            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                ReportProgressScreen(
                    uiState = ApexUiState(profile = profile, gapReport = reportFor(profile))
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_add_optional_waist").performScrollTo().assertIsDisplayed()
        assertTrue(
            "Imperial Weekly Check-In must show '+ Add optional waist (in)'",
            composeTestRule.onAllNodesWithText("(in)", substring = true).fetchSemanticsNodes().isNotEmpty()
        )
        composeTestRule.onNodeWithTag("btn_add_optional_waist").performClick()
        composeTestRule.waitForIdle()
        assertTrue(
            "Imperial waist stepper must display inches (' in')",
            composeTestRule.onAllNodesWithText(" in", substring = true).fetchSemanticsNodes().isNotEmpty()
        )
    }
}
