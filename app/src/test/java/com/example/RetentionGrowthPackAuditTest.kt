package com.example

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.local.CalibrationProfileState
import com.example.domain.AlarmDismissMission
import com.example.domain.ApexRetentionEngines
import com.example.domain.BodyMeasurementEntry
import com.example.domain.DisciplineRank
import com.example.domain.ExercisePrRecord
import com.example.domain.FoodIntelligenceCatalog
import com.example.domain.GuidedMobilityRoutineType
import com.example.domain.Sprint3IntelligenceEngine
import com.example.domain.StrengthCurvePoint
import com.example.ui.components.BodyTapeMeasurementsCard
import com.example.ui.components.DisciplineRankAndBadgesCard
import com.example.ui.components.EastAfricanBudgetQuickPackCard
import com.example.ui.components.GuidedMobilityPlayerDialog
import com.example.ui.components.GuidedMobilityQuickBar
import com.example.ui.components.ProteinGapHelperCard
import com.example.ui.components.StrengthCurveTrackerCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.theme.ApexProtocolTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RetentionGrowthPackAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun eastAfricanBudgetFoodsPack_quickLogAndLocalProteinGapSuggestionsWork() {
        val quickPack = FoodIntelligenceCatalog.EAST_AFRICAN_BUDGET_QUICK_PACK
        assertTrue("Expected at least 6 East African budget quick-log items", quickPack.size >= 6)
        assertTrue(FoodIntelligenceCatalog.FOOD_ENCYCLOPEDIA.any { it.id == "enc_ndizi_mzuzu" })
        assertTrue(FoodIntelligenceCatalog.FOOD_ENCYCLOPEDIA.any { it.id == "enc_makande_maize_beans" })
        assertTrue(FoodIntelligenceCatalog.FOOD_ENCYCLOPEDIA.any { it.id == "enc_kuku_kienyeji" })

        val localGap = Sprint3IntelligenceEngine.buildProteinGapSuggestions(
            remainingProteinG = 32,
            remainingKcal = 400,
            preferLocalBudget = true
        )
        assertEquals(3, localGap.size)
        assertTrue(localGap.all { it.id.startsWith("gap_local_") })

        var loggedFoodName = ""
        var toggledLocal = true
        composeRule.setContent {
            ApexProtocolTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    ProteinGapHelperCard(
                        remainingProteinG = 32,
                        suggestions = localGap,
                        preferLocalBudget = toggledLocal,
                        onToggleLocalBudget = { toggledLocal = it },
                        onLogSuggestion = {}
                    )
                    EastAfricanBudgetQuickPackCard(
                        foods = quickPack,
                        onQuickLogFood = { loggedFoodName = it.name }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("card_protein_gap_helper").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_gap_mode_local_budget").assertIsDisplayed()
        composeRule.onNodeWithTag("card_east_african_budget_pack").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_quick_local_${quickPack.first().id}").performScrollTo().performClick()
        assertEquals(quickPack.first().name, loggedFoodName)
    }

    @Test
    fun strengthCurveAndBodyMeasurements_roundTripMathAndUiRender() {
        val tape = BodyMeasurementEntry(
            id = "tape_1",
            dateIso = "2026-12-20",
            waistCm = 82.5f,
            chestCm = 101.0f,
            armsCm = 36.2f,
            thighsCm = 57.5f
        )
        val decodedTape = BodyMeasurementEntry.decode(tape.encode())
        assertNotNull(decodedTape)
        assertEquals(82.5f, decodedTape!!.waistCm, 0.05f)
        assertEquals(36.2f, decodedTape.armsCm, 0.05f)

        val whtr = ApexRetentionEngines.computeWaistToHeightRatio(82.5f, 178f)
        assertNotNull(whtr)
        assertEquals("Athletic Lean", ApexRetentionEngines.waistToHeightCategory(whtr!!))

        val pt1 = StrengthCurvePoint("2026-12-01", "bench_press", 60f, 8, ApexRetentionEngines.estimate1RmKg(60f, 8))
        val pt2 = StrengthCurvePoint("2026-12-15", "bench_press", 70f, 8, ApexRetentionEngines.estimate1RmKg(70f, 8))
        val decodedPt = StrengthCurvePoint.decode(pt2.encode())
        assertNotNull(decodedPt)
        assertEquals("bench_press", decodedPt!!.exerciseKey)
        assertTrue(pt2.estimated1RmKg > pt1.estimated1RmKg)

        composeRule.setContent {
            ApexProtocolTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    StrengthCurveTrackerCard(
                        strengthSeriesByExercise = mapOf("bench_press" to listOf(pt1, pt2)),
                        useMetricUnits = true,
                        onLogManualStrengthPoint = { _, _, _ -> }
                    )
                    BodyTapeMeasurementsCard(
                        entries = listOf(tape),
                        heightCm = 178f,
                        useMetricUnits = true,
                        onAddMeasurement = { _, _, _, _ -> },
                        onDeleteMeasurement = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("card_strength_curve_tracker").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_strength_curve_chart").assertIsDisplayed()
        composeRule.onNodeWithTag("card_body_tape_measurements").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun disciplineRanksAndBadges_unlockAccuratelyFromRealMetrics() {
        val profile = CalibrationProfileState(
            completedWorkoutsCount = 12,
            alarmDismissMission = AlarmDismissMission.SHAKE_15,
            consumedProteinGrams = 155,
            bodyMeasurementLogs = listOf(BodyMeasurementEntry("t1", "2026-12-20", 84f)),
            exercisePrRecords = mapOf(
                "bench_press" to ExercisePrRecord("bench_press", 80f, 5, 93.3f, false, "2026-12-20")
            )
        )
        val summary = ApexRetentionEngines.computeDisciplineProfile(
            profile = profile,
            currentStreakDays = 7,
            dailyProteinFloorG = 150
        )
        assertEquals(DisciplineRank.VANGUARD, summary.currentRank)
        assertEquals(DisciplineRank.APEX_STRIKER, summary.nextRank)
        assertEquals(6, summary.unlockedCount)

        composeRule.setContent {
            ApexProtocolTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    DisciplineRankAndBadgesCard(summary = summary)
                }
            }
        }

        composeRule.onNodeWithTag("card_discipline_ranks_badges").assertIsDisplayed()
        composeRule.onNodeWithTag("txt_current_discipline_rank").assertIsDisplayed()
        composeRule.onNodeWithTag("badge_item_badge_first_blood").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("badge_item_badge_no_excuses_alarm").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun guidedMobilityRoutines_render4MinWarmupAndCooldownInSwahiliAndEnglish() {
        val warmupSteps = ApexRetentionEngines.stepsForMobilityRoutine(GuidedMobilityRoutineType.WARMUP_4M)
        val cooldownSteps = ApexRetentionEngines.stepsForMobilityRoutine(GuidedMobilityRoutineType.COOLDOWN_4M)
        assertEquals(8, warmupSteps.size)
        assertEquals(240, warmupSteps.sumOf { it.durationSeconds })
        assertEquals(8, cooldownSteps.size)
        assertEquals(240, cooldownSteps.sumOf { it.durationSeconds })

        var launched: GuidedMobilityRoutineType? = null
        composeRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides stringsForLanguage(AppLanguage.SWAHILI)) {
                ApexProtocolTheme {
                    GuidedMobilityQuickBar(
                        appLanguageCode = "sw",
                        onLaunchRoutine = { launched = it }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("card_guided_mobility_bar").assertIsDisplayed()
        composeRule.onNodeWithText("Pasha Mwili").assertIsDisplayed()
        composeRule.onNodeWithText("Nyosha Misuli").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_launch_guided_warmup").performClick()
        assertEquals(GuidedMobilityRoutineType.WARMUP_4M, launched)
    }

    @Test
    fun guidedMobilityPlayerDialog_advancesThroughStepsCleanly() {
        composeRule.setContent {
            ApexProtocolTheme {
                GuidedMobilityPlayerDialog(
                    routineType = GuidedMobilityRoutineType.WARMUP_4M,
                    voiceCoachEnabled = false,
                    appLanguageCode = "en",
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("dialog_guided_mobility_player").assertIsDisplayed()
        composeRule.onNodeWithTag("txt_mobility_step_name").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_mobility_next").performClick()
        composeRule.onNodeWithText("Dynamic Arm Circles").assertIsDisplayed()
    }
}
