package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.system.ApexNotificationScheduler
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `verify app name and APEX_OPERATIONS notification channel`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Apex Coach", appName)

        ApexNotificationScheduler.ensureNotificationChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = manager.getNotificationChannel(ApexNotificationScheduler.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals("APEX_OPERATIONS", channel.id)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
    }

    @Test
    fun `verify all 17 exercise illustrations decode start and peak human poses`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.domain.ExerciseAnimationType.entries.forEach { type ->
            val poses = com.example.ui.components.ExerciseIllustrationAtlas.getPoseBitmaps(context, type)
            assertNotNull("Expected non-null 2D poses for $type", poses)
            val (startBmp, peakBmp) = poses!!
            assert(startBmp.width > 20 && startBmp.height > 20) { "Start pose too small for $type" }
            assertEquals("Start and Peak width must match for $type", startBmp.width, peakBmp.width)
            assertEquals("Start and Peak height must match for $type", startBmp.height, peakBmp.height)
        }
    }

    @Test
    fun `verify all home workout and program cover images decode cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.domain.HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.forEach { qs ->
            val resId = com.example.ui.components.WorkoutCoverResolver.coverForQuickWorkout(qs)
            val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, resId)
            assertNotNull("Expected cover bitmap for ${qs.id}", bmp)
            assert(bmp.width > 100 && bmp.height > 100) { "Cover bitmap too small for ${qs.id}" }
        }

        val studioBanners = listOf(
            R.drawable.img_workout_hub_banner_1794761668870,
            R.drawable.img_fitness_music_studio_1794761666737,
            R.drawable.img_nutrition_fuel_banner_1794761668466,
            R.drawable.img_cover_back_shoulders_1794761630996,
            R.drawable.img_cover_leg_day_power_1794761630544,
            R.drawable.img_onboarding_fitness_banner_1794766376674,
            R.drawable.img_settings_studio_banner_1794766376203
        )
        studioBanners.forEach { resId ->
            val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, resId)
            assertNotNull("Expected non-null studio banner bitmap for $resId", bmp)
            assert(bmp.width > 100 && bmp.height > 100)
        }

        com.example.system.WorkoutMusicEngine.selectTrack(
            com.example.system.WorkoutMusicTrack.FOCUS_GROOVE,
            autoPlay = false
        )
        assertEquals(
            com.example.system.WorkoutMusicTrack.FOCUS_GROOVE,
            com.example.system.WorkoutMusicEngine.state.value.selectedTrack
        )
        com.example.system.WorkoutMusicEngine.stop()
    }

    @Test
    fun `verify ExerciseAnimationMediaResolver ranks clean human GIFs and builds GIF ImageLoader`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val loader = com.example.system.ExerciseAnimationMediaResolver.imageLoader(context)
        assertNotNull(loader)

        val sampleSquatResponse = """
            {
              "success": true,
              "data": [
                {
                  "exerciseId": "bar1",
                  "name": "barbell full squat",
                  "gifUrl": "https://static.exercisedb.dev/media/bar1.gif",
                  "equipments": ["barbell"]
                },
                {
                  "exerciseId": "bw1",
                  "name": "air squat",
                  "gifUrl": "https://static.exercisedb.dev/media/bw1.gif",
                  "equipments": ["body weight"]
                }
              ]
            }
        """.trimIndent()

        val chosenSquatGif = com.example.system.ExerciseAnimationMediaResolver.pickBestExerciseDbGifForTest(
            sampleSquatResponse,
            com.example.domain.ExerciseAnimationType.BODYWEIGHT_SQUATS
        )
        assertEquals("https://static.exercisedb.dev/media/bw1.gif", chosenSquatGif)

        val samplePushupResponse = """
            {
              "success": true,
              "data": [
                {
                  "exerciseId": "inc1",
                  "name": "incline push-up",
                  "gifUrl": "https://static.exercisedb.dev/media/inc1.gif",
                  "equipments": ["body weight"]
                },
                {
                  "exerciseId": "std1",
                  "name": "push-up",
                  "gifUrl": "https://static.exercisedb.dev/media/std1.gif",
                  "equipments": ["body weight"]
                }
              ]
            }
        """.trimIndent()

        val chosenPushupGif = com.example.system.ExerciseAnimationMediaResolver.pickBestExerciseDbGifForTest(
            samplePushupResponse,
            com.example.domain.ExerciseAnimationType.STANDARD_PUSH_UPS
        )
        assertEquals("https://static.exercisedb.dev/media/std1.gif", chosenPushupGif)

        // Unrelated ExerciseDB results (score < 40) must be rejected so wrong GIFs never poison the cache
        val unrelatedDipResponse = """
            {
              "success": true,
              "data": [
                {
                  "exerciseId": "dip99",
                  "name": "parallel bar chest dip",
                  "gifUrl": "https://static.exercisedb.dev/media/dip99.gif",
                  "equipments": ["body weight"]
                }
              ]
            }
        """.trimIndent()
        val rejectedGif = com.example.system.ExerciseAnimationMediaResolver.pickBestExerciseDbGifForTest(
            unrelatedDipResponse,
            com.example.domain.ExerciseAnimationType.JUMPING_JACKS
        )
        org.junit.Assert.assertNull("Unrelated ExerciseDB item must be rejected", rejectedGif)

        // Every quick/specialty/challenge workout must resolve every exercise to a distinct HybridHdMedia
        com.example.domain.HomeWorkoutCatalog.ALL_HUB_CATEGORY_WORKOUTS.forEach { workout ->
            val urls = workout.exercises.map { move ->
                val media = com.example.system.ExerciseAnimationMediaResolver.getCachedMediaInstant(
                    context = context,
                    type = move.animationType,
                    exerciseName = move.name
                )
                org.junit.Assert.assertTrue(
                    "Expected HybridHdMedia for ${move.name}",
                    media is com.example.system.ResolvedExerciseMedia.HybridHdMedia
                )
                val hdMedia = media as com.example.system.ResolvedExerciseMedia.HybridHdMedia
                if (hdMedia.gifId.startsWith("unavailable/")) {
                    org.junit.Assert.assertTrue(
                        "Expected empty URL on honest non-visual fallback for ${move.name}",
                        hdMedia.animatedGifUrl.isEmpty()
                    )
                    hdMedia.gifId
                } else {
                    org.junit.Assert.assertTrue(
                        "Expected multi-frame HD Muscle Guy GIF URL for ${move.name}, got ${hdMedia.animatedGifUrl}",
                        hdMedia.animatedGifUrl.startsWith(com.example.system.ExerciseAnimationMediaResolver.HD_ANATOMICAL_GIF_BASE) &&
                            hdMedia.animatedGifUrl.endsWith(".gif")
                    )
                    hdMedia.animatedGifUrl
                }
            }
            assertEquals(
                "Every exercise in ${workout.id} (${workout.exercises.map { it.name }}) must have a distinct HD visual or honest fallback id",
                workout.exercises.size,
                urls.distinct().size
            )
        }
    }

    @get:org.junit.Rule
    val composeTestRule = androidx.compose.ui.test.junit4.createComposeRule()

    @Test
    fun `verify female curvy silhouette sheet slices cleanly into 4 distinct feminine target figures`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val targetCardIds = listOf(
            "goal_1_fat_loss",
            "goal_3_athletic",
            "goal_2_vtaper",
            "goal_4_power_mass"
        )
        targetCardIds.forEach { cardId ->
            val preset = com.example.ui.components.PhysiqueSilhouettePreset.fromCardId(cardId)
            val bmp = com.example.ui.components.PhysiqueSheetSlicer.getFigureBitmap(
                context = context,
                sex = com.example.domain.BiologicalSex.FEMALE,
                preset = preset
            )
            assertNotNull("Expected sliced feminine figure bitmap for $cardId", bmp)
            assert(bmp!!.width > 80 && bmp.height > 120) {
                "Sliced feminine figure bitmap too small (${bmp.width}x${bmp.height}) for $cardId"
            }
        }
    }

    @Test
    fun `verify guided workout player renders clean phase pills and working 3-option Switch Exercise sheet`() {
        val femaleProfile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.FEMALE,
            experienceLevel = com.example.domain.ExperienceLevel.NEW_BEGINNER,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.GYM,
            selectedStartingShapeCardId = "shape_5_underweight",
            selectedGoalCardId = "goal_4_power_mass",
            includeWarmupAndStretch = true,
            audioCoachMode = com.example.domain.WorkoutAudioCoachMode.MUTED
        )
        val femaleSplit = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.FEMALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = com.example.domain.ExperienceLevel.NEW_BEGINNER,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            startingShapeId = "shape_5_underweight",
            goalCardId = "goal_4_power_mass"
        )
        val testUiState = com.example.ui.ApexUiState(
            profile = femaleProfile,
            availableCombatDays = femaleSplit,
            activeCombatDay = femaleSplit.first(),
            openBriefingDirectly = true
        )

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                com.example.ui.screens.CombatDeckScreen(
                    uiState = testUiState
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(150L)

        // Overview displays personalized blueprint summary
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("blueprint_overview_summary"))
            .assertExists()

        // Launch active workout from overview -> starts in clean Warm-Up phase with pure-Gym joint opener (no jumping jacks!)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_start_workout_from_overview"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("banner_workout_phase_identity"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("WARM-UP • 1/2", substring = true))
            .assertExists()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("Dynamic Squat Opener", substring = true, ignoreCase = true)
        ).assertExists()

        // Skip warm-up -> transitions cleanly into Main Workout
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_skip_warmup_active"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("banner_workout_phase_identity"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("MAIN WORKOUT • 1/5", substring = true))
            .assertExists()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("Padded Bench / Machine Hip Thrust", substring = true, ignoreCase = true)
        ).assertExists()

        // Tap Switch Exercise (⇄) -> opens 3-option sheet -> pick Small Gym (Dumbbells Only) -> visibly switches exercise!
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_swap_variant"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("dialog_swap_exercise"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("swap_option_0")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("swap_option_1")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("swap_option_2")).assertExists()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("swap_option_1"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("Dumbbell Glute Bridge", substring = true, ignoreCase = true)
        ).assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp")
    fun `verify workout back button returns to Workout Hub when launched from Workout tab and supports Continue and Start New`() {
        val profile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.FEMALE,
            experienceLevel = com.example.domain.ExperienceLevel.NEW_BEGINNER,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.GYM,
            includeWarmupAndStretch = true,
            audioCoachMode = com.example.domain.WorkoutAudioCoachMode.MUTED
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = profile.biologicalSex,
            ageTier = profile.ageTier,
            experience = profile.experienceLevel,
            frequency = profile.weeklyFrequency
        )
        var navigatedHomeCount = 0

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            var uiState by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(
                    com.example.ui.ApexUiState(
                        profile = profile,
                        availableCombatDays = split,
                        activeCombatDay = split.first(),
                        openBriefingDirectly = true,
                        workoutOriginPage = com.example.ui.WorkoutOriginPage.WORKOUT_HUB,
                        workoutLaunchMode = com.example.ui.WorkoutLaunchMode.OVERVIEW,
                        workoutLaunchNonce = 1L
                    )
                )
            }
            com.example.ui.theme.ApexProtocolTheme {
                com.example.ui.screens.CombatDeckScreen(
                    uiState = uiState,
                    onSaveMidwayWorkout = { snap ->
                        uiState = uiState.copy(midwayWorkout = snap)
                    },
                    onClearMidwayWorkout = {
                        uiState = uiState.copy(midwayWorkout = null)
                    },
                    onReturnToWorkoutHub = {
                        uiState = uiState.copy(
                            openBriefingDirectly = false,
                            workoutOriginPage = com.example.ui.WorkoutOriginPage.WORKOUT_HUB,
                            workoutLaunchMode = com.example.ui.WorkoutLaunchMode.HUB,
                            workoutLaunchNonce = uiState.workoutLaunchNonce + 1L
                        )
                    },
                    onResumeMidwayFromHub = {
                        uiState = uiState.copy(
                            openBriefingDirectly = false,
                            workoutOriginPage = com.example.ui.WorkoutOriginPage.WORKOUT_HUB,
                            workoutLaunchMode = com.example.ui.WorkoutLaunchMode.RESUME_ACTIVE,
                            workoutLaunchNonce = uiState.workoutLaunchNonce + 1L
                        )
                    },
                    onRestartMidwayFromHub = {
                        uiState = uiState.copy(
                            openBriefingDirectly = false,
                            workoutOriginPage = com.example.ui.WorkoutOriginPage.WORKOUT_HUB,
                            workoutLaunchMode = com.example.ui.WorkoutLaunchMode.RESTART_FRESH,
                            workoutLaunchNonce = uiState.workoutLaunchNonce + 1L,
                            midwayWorkout = null
                        )
                    },
                    onNavigateBackHome = {
                        navigatedHomeCount += 1
                    }
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        // Start workout -> Skip Warm-Up -> Advance to Main Workout Move 2
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_start_workout_from_overview"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_skip_warmup_active"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(1800L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_next_exercise"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)

        composeTestRule.onNode(androidx.compose.ui.test.hasText("MAIN WORKOUT • 2/5", substring = true))
            .assertExists()

        // Press Back -> MUST return to Workout Hub (NOT previous exercise, NOT Home Dashboard!)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_back_to_dashboard"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)

        assertEquals("Back from Workout-tab session must stay on Workout Hub", 0, navigatedHomeCount)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("screen_workout_journey_hub"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_midway_workout_session"))
            .assertExists()

        // Tap Continue -> jumps directly back into Move 2 of 5 (skips overview!)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_resume_midway_workout"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)

        composeTestRule.onNode(androidx.compose.ui.test.hasText("MAIN WORKOUT • 2/5", substring = true))
            .assertExists()

        // Press Back again -> tap Start New -> restarts cleanly at Move 1 (WARM-UP • 1/2)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_back_to_dashboard"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_restart_midway_workout"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)

        composeTestRule.onNode(androidx.compose.ui.test.hasText("WARM-UP • 1/2", substring = true))
            .assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp")
    fun `verify workout back button returns to Dashboard when launched from Dashboard and supports Mark Complete before Post-Gym Cool-Down`() {
        val profile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.MALE,
            experienceLevel = com.example.domain.ExperienceLevel.NEW_BEGINNER,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.GYM,
            includeWarmupAndStretch = true,
            audioCoachMode = com.example.domain.WorkoutAudioCoachMode.MUTED
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = profile.biologicalSex,
            ageTier = profile.ageTier,
            experience = profile.experienceLevel,
            frequency = profile.weeklyFrequency
        )
        var onDashboard = false
        var completedMidwayCount = 0

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            var uiState by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(
                    com.example.ui.ApexUiState(
                        profile = profile,
                        availableCombatDays = split,
                        activeCombatDay = split.first(),
                        openBriefingDirectly = true,
                        workoutOriginPage = com.example.ui.WorkoutOriginPage.DASHBOARD,
                        workoutLaunchMode = com.example.ui.WorkoutLaunchMode.OVERVIEW,
                        workoutLaunchNonce = 1L
                    )
                )
            }
            var showDashboard by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(false)
            }
            com.example.ui.theme.ApexProtocolTheme {
                if (showDashboard) {
                    com.example.ui.screens.HomeDashboardScreen(
                        uiState = uiState,
                        onCompleteMidwayWorkout = {
                            completedMidwayCount += 1
                            uiState = uiState.copy(midwayWorkout = null)
                        }
                    )
                } else {
                    com.example.ui.screens.CombatDeckScreen(
                        uiState = uiState,
                        onSaveMidwayWorkout = { snap ->
                            uiState = uiState.copy(midwayWorkout = snap)
                        },
                        onClearMidwayWorkout = {
                            uiState = uiState.copy(midwayWorkout = null)
                        },
                        onNavigateBackHome = {
                            onDashboard = true
                            showDashboard = true
                        }
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        // Start workout from Dashboard -> Skip Warm-Up -> Step through all 5 Main moves to reach Post-Gym Cool-Down Stretch
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_start_workout_from_overview"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_skip_warmup_active"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(1800L)

        repeat(5) {
            composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_next_exercise"))
                .performClick()
            composeTestRule.mainClock.advanceTimeBy(1800L)
        }

        composeTestRule.onNode(androidx.compose.ui.test.hasText("COOL-DOWN • 1/2", substring = true))
            .assertExists()

        // Leave before finishing Post-Gym Cool-Down -> returns to Dashboard!
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_back_to_dashboard"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)

        org.junit.Assert.assertTrue("Expected Back to return to Dashboard", onDashboard)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("home_dashboard_list"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_midway_workout_session"))
            .assertExists()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("MAIN WORKOUT DONE", substring = true, ignoreCase = true)
        ).assertExists()

        // Tap Mark Complete -> logs completion and removes midway card!
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_complete_midway_workout"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(300L)

        assertEquals(1, completedMidwayCount)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_midway_workout_session"))
            .assertDoesNotExist()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp")
    fun `verify extra workout pack separates Warm-Up Main Sets and Stretch and supports 3-option Switch Exercise`() {
        val femaleProfile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.FEMALE,
            experienceLevel = com.example.domain.ExperienceLevel.BEGINNER_JOINT_SAFE,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.GYM,
            selectedStartingShapeCardId = "shape_5_underweight",
            selectedGoalCardId = "goal_4_power_mass",
            includeWarmupAndStretch = true,
            audioCoachMode = com.example.domain.WorkoutAudioCoachMode.MUTED
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = femaleProfile.biologicalSex,
            ageTier = femaleProfile.ageTier,
            experience = femaleProfile.experienceLevel,
            frequency = femaleProfile.weeklyFrequency
        )
        val bootyPack = com.example.domain.HomeWorkoutCatalog.FEMALE_SHAPING_WORKOUTS
            .first { it.id == "track_glute_shelf_sculpt" }

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                com.example.ui.screens.CombatDeckScreen(
                    uiState = com.example.ui.ApexUiState(
                        profile = femaleProfile,
                        availableCombatDays = split,
                        activeCombatDay = split.first(),
                        activeQuickStrike = bootyPack,
                        openBriefingDirectly = true
                    )
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        // Overview separates Warm-Up Prep from Main Workout Sets and exposes Switch Exercise (⇄)
        composeTestRule.onNode(androidx.compose.ui.test.hasText("WARM-UP PREP", substring = true, ignoreCase = true))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_overview_swap_0"))
            .assertExists()

        // Launch pack -> starts in Warm-Up -> Skip Warm-Up -> Main Workout Move 1/4 -> Switch to Small Gym Dumbbells!
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_start_workout_from_overview"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasText("WARM-UP • 1/1", substring = true))
            .assertExists()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_skip_warmup_active"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(250L)

        composeTestRule.onNode(androidx.compose.ui.test.hasText("MAIN WORKOUT • 1/4", substring = true))
            .assertExists()
        composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Padded Hip Thrust", substring = true, ignoreCase = true))[0]
            .assertExists()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_swap_variant"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("dialog_swap_exercise"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("swap_option_1"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Dumbbell Glute Bridge", substring = true, ignoreCase = true))[0]
            .assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp")
    fun `verify multi-day challenge renders interactive Day Roadmap and new gender-matched studio photos decode`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val newGenderStudioAssets = listOf(
            R.drawable.img_male_back_1795026866340,
            R.drawable.img_male_legs_1795026867840,
            R.drawable.img_male_abs_1795026870074,
            R.drawable.img_female_home_1795026870729,
            R.drawable.img_female_stretch_1795026870917
        )
        newGenderStudioAssets.forEach { resId ->
            val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, resId)
            assertNotNull("Expected valid bitmap for new studio asset $resId", bmp)
            assert(bmp.width > 100 && bmp.height > 100)
        }

        val femaleProfile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.FEMALE,
            experienceLevel = com.example.domain.ExperienceLevel.BEGINNER_JOINT_SAFE,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.GYM,
            challengeCompletedDays = mapOf("challenge_7d_booty_lift" to setOf(1, 2)),
            audioCoachMode = com.example.domain.WorkoutAudioCoachMode.MUTED
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = femaleProfile.biologicalSex,
            ageTier = femaleProfile.ageTier,
            experience = femaleProfile.experienceLevel,
            frequency = femaleProfile.weeklyFrequency
        )
        val challenge7d = com.example.domain.HomeWorkoutCatalog.FEMALE_SHAPING_WORKOUTS
            .first { it.id == "challenge_7d_booty_lift" }

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                com.example.ui.screens.CombatDeckScreen(
                    uiState = com.example.ui.ApexUiState(
                        profile = femaleProfile,
                        availableCombatDays = split,
                        activeCombatDay = split.first(),
                        activeQuickStrike = challenge7d,
                        openBriefingDirectly = true
                    )
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        // Day 1 & Day 2 are completed -> roadmap auto-selects Day 3 and shows 2 / 7 Done!
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_challenge_day_roadmap"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("2 / 7 Done", substring = true))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("START DAY 3", substring = true))
            .assertExists()

        // Tap Day 5 pill -> updates active Day CTA to START DAY 5
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("challenge_day_pill_5"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(150L)

        composeTestRule.onNode(androidx.compose.ui.test.hasText("START DAY 5", substring = true))
            .assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp")
    fun `verify 14-day pull-up challenge roadmap and live Can't Do It 0-to-Hero mastery coach dialog`() {
        val maleProfile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.MALE,
            experienceLevel = com.example.domain.ExperienceLevel.BEGINNER_JOINT_SAFE,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.HOME,
            challengeCompletedDays = mapOf("challenge_14d_pullup_vtaper_mastery" to setOf(1)),
            audioCoachMode = com.example.domain.WorkoutAudioCoachMode.MUTED
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = maleProfile.biologicalSex,
            ageTier = maleProfile.ageTier,
            experience = maleProfile.experienceLevel,
            frequency = maleProfile.weeklyFrequency
        )
        val pullUpChallenge = com.example.domain.HomeWorkoutCatalog.workoutsForSex(com.example.domain.BiologicalSex.MALE)
            .first { it.id == "challenge_14d_pullup_vtaper_mastery" }

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                com.example.ui.screens.CombatDeckScreen(
                    uiState = com.example.ui.ApexUiState(
                        profile = maleProfile,
                        availableCombatDays = split,
                        activeCombatDay = split.first(),
                        activeQuickStrike = pullUpChallenge,
                        openBriefingDirectly = true
                    )
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        // 1. 14-Day Challenge Roadmap renders 1 / 14 Done and auto-selects Day 2
        composeTestRule.onNode(androidx.compose.ui.test.hasText("14-Day Challenge Roadmap", substring = true))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("1 / 14 Done", substring = true))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("START DAY 2", substring = true))
            .assertExists()

        // 2. Launch Day 2 -> Skip Warm-Up -> Main Workout Move 1 (Dead Hang & Scapular Pulls)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_start_workout_from_overview"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_skip_warmup_active"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(250L)

        // 3. User struggles / doesn't know how -> taps "Can't do it or failed mid-set? 0→Hero Tips →"
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_cant_do_zero_to_hero"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("dialog_zero_to_hero_coach"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("ladder_step_card_0"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("ladder_step_card_3"))
            .assertExists()

        // 4. Tap "Switch to Easier Variation Now" right from the 0->Hero dialog -> opens Swap sheet!
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_zero_to_hero_open_swap"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("dialog_swap_exercise"))
            .assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp")
    fun `verify switching from Pull-Up challenge to Calisthenics Stage 4 opens Planche briefing and Planche 0-to-Hero ladder`() {
        val maleProfile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.MALE,
            experienceLevel = com.example.domain.ExperienceLevel.NEW_BEGINNER,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.HOME,
            audioCoachMode = com.example.domain.WorkoutAudioCoachMode.MUTED
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = maleProfile.biologicalSex,
            ageTier = maleProfile.ageTier,
            experience = maleProfile.experienceLevel,
            frequency = maleProfile.weeklyFrequency
        )
        val pullUpChallenge = com.example.domain.HomeWorkoutCatalog.workoutsForSex(com.example.domain.BiologicalSex.MALE)
            .first { it.id == "challenge_14d_pullup_vtaper_mastery" }

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            var uiState by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(
                    com.example.ui.ApexUiState(
                        profile = maleProfile,
                        availableCombatDays = split,
                        activeCombatDay = split.first(),
                        activeQuickStrike = pullUpChallenge,
                        openBriefingDirectly = true,
                        workoutOriginPage = com.example.ui.WorkoutOriginPage.WORKOUT_HUB,
                        workoutLaunchMode = com.example.ui.WorkoutLaunchMode.OVERVIEW,
                        workoutLaunchNonce = 1L
                    )
                )
            }
            com.example.ui.theme.ApexProtocolTheme {
                com.example.ui.screens.CombatDeckScreen(
                    uiState = uiState,
                    onReturnToWorkoutHub = {
                        uiState = uiState.copy(
                            activeQuickStrike = null,
                            openBriefingDirectly = false,
                            workoutOriginPage = com.example.ui.WorkoutOriginPage.WORKOUT_HUB,
                            workoutLaunchMode = com.example.ui.WorkoutLaunchMode.HUB,
                            workoutLaunchNonce = uiState.workoutLaunchNonce + 1L
                        )
                    },
                    onStartQuickStrikeFromHub = { track ->
                        uiState = uiState.copy(
                            activeQuickStrike = track,
                            openBriefingDirectly = true,
                            workoutOriginPage = com.example.ui.WorkoutOriginPage.WORKOUT_HUB,
                            workoutLaunchMode = com.example.ui.WorkoutLaunchMode.OVERVIEW,
                            workoutLaunchNonce = uiState.workoutLaunchNonce + 1L
                        )
                    }
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        // 0. Initially viewing Pull-Up Challenge -> tap Back to return to Workout Hub
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_overview_back"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(250L)

        // 1. Select Calisthenics category chip & scroll to Stage 4 Elite pack
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("category_chip_calisthenics"))
            .performScrollTo()
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("hub_track_card_track_calisthenics_stage4_elite"))
            .performScrollTo()
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(250L)

        // 2. Verify it opens Stage 4 28-Day Elite Calisthenics Challenge (with 28-Day Challenge Roadmap & Expected Results!)
        composeTestRule.onNode(androidx.compose.ui.test.hasText("Stage 4: 28-Day Elite Planche", substring = true))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_challenge_day_roadmap"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("Parallettes Planche Hold & Lean", substring = true))
            .assertExists()

        // 3. Start workout -> Skip Warm-Up -> tap 0->Hero Tips on Planche -> verify Planche ladder opens!
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_start_workout_from_overview"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_skip_warmup_active"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(250L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_cant_do_zero_to_hero"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasText("0 → Full Planche & Straight-Arm Strength", substring = true))
            .assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp")
    fun `verify top-of-workouts Target Exercises directory opens Neck Tongue Mewing and Voice Breath with timelines`() {
        val profile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.MALE,
            experienceLevel = com.example.domain.ExperienceLevel.NEW_BEGINNER,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.HOME,
            audioCoachMode = com.example.domain.WorkoutAudioCoachMode.MUTED
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = profile.biologicalSex,
            ageTier = profile.ageTier,
            experience = profile.experienceLevel,
            frequency = profile.weeklyFrequency
        )
        val weekSchedule = com.example.domain.WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = split,
            restDaysIso = profile.restDaysIso
        )

        var startedTargetWorkout: com.example.domain.QuickStrikeWorkout? = null

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                com.example.ui.screens.CombatDeckScreen(
                    uiState = com.example.ui.ApexUiState(
                        profile = profile,
                        availableCombatDays = split,
                        activeCombatDay = split.first(),
                        weekSchedule = weekSchedule,
                        workoutLaunchMode = com.example.ui.WorkoutLaunchMode.HUB
                    ),
                    onStartQuickStrikeFromHub = { startedTargetWorkout = it }
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        // 1. Target Exercises Directory appears right at the top of Workouts
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_target_exercises_directory"))
            .assertExists()

        // 2. Filter to Neck, Voice & Skills zone and open Jawline, Neck & Tongue Posture (Mewing)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("target_zone_pill_head_voice_mobility"))
            .performScrollTo()
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("target_group_chip_target_ex_jaw_neck_tongue"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("dialog_target_group_detail"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("Jawline, Neck & Posture Alignment", substring = true))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("EXPECTED RESULT TIMELINE", substring = true))
            .assertExists()

        // 3. Tap Palatal Tongue Posture Hold -> verify dedicated 0->Hero guide opens!
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("target_detail_move_1"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("dialog_zero_to_hero_coach"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("Neck, Jawline & Tongue Posture", substring = true, ignoreCase = true))
            .assertExists()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_close_zero_to_hero"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        // 4. Start the focused session directly from the Target Group Detail modal
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_start_target_group_session"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        org.junit.Assert.assertNotNull(startedTargetWorkout)
        org.junit.Assert.assertEquals("target_ex_jaw_neck_tongue", startedTargetWorkout?.id)
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    @Test
    fun `verify Pass 2 GifImageLoader disk cache, local catalog JSON cache, Today-Only override reset, and single environment indicator`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. GifImageLoader singleton configures 50 MB LRU DiskCache in cacheDir/exercise_gifs + 15% MemoryCache
        val gifLoader = com.example.system.GifImageLoader.get(context)
        assertNotNull(gifLoader)
        assertNotNull("Expected persistent DiskCache on GifImageLoader", gifLoader.diskCache)
        assertNotNull("Expected MemoryCache on GifImageLoader", gifLoader.memoryCache)
        assertEquals(
            com.example.system.GifImageLoader.DISK_CACHE_MAX_BYTES,
            gifLoader.diskCache?.maxSize
        )

        // 2. ExerciseMediaRepository persists & reloads catalog JSON locally so subsequent launches boot instantly
        val sampleJson = """
            [
              {
                "id": "0025",
                "name": "barbell bench press",
                "target": "pectorals",
                "equipment": "barbell",
                "gifUrl": "/gifs/0025.gif"
              }
            ]
        """.trimIndent()
        val cachedEntries = com.example.data.media.ExerciseMediaRepository.cacheCatalogJsonForTest(context, sampleJson)
        assertEquals(1, cachedEntries.size)
        val cacheFile = java.io.File(context.filesDir, "exercisegymgifsdb_v1_1_0_en.json")
        org.junit.Assert.assertTrue("Expected ExerciseGymGifsDB catalog JSON cached on disk", cacheFile.exists())

        // 3. Today-Only temporary environment override switches active environment for today without mutating permanent profile, and auto-expires tomorrow
        val repo = com.example.data.local.CalibrationPreferencesRepository(context)
        val todayIso = java.time.LocalDate.now().toString()
        val yesterdayIso = java.time.LocalDate.now().minusDays(1).toString()

        kotlinx.coroutines.runBlocking {
            repo.updateTrainingEnvironment(com.example.data.local.TrainingEnvironment.GYM)
            repo.setTemporaryTodayEnvironmentOverride(
                overrideEnvironment = com.example.data.local.TrainingEnvironment.HOME,
                dateIsoOverride = todayIso
            )
            val overriddenState = repo.profileFlow.first()
            assertEquals(com.example.data.local.TrainingEnvironment.GYM, overriddenState.permanentTrainingEnvironment)
            assertEquals(com.example.data.local.TrainingEnvironment.HOME, overriddenState.trainingEnvironment)
            org.junit.Assert.assertTrue(overriddenState.isTodayEnvironmentOverridden)

            // Simulate yesterday's override date -> automatically expires back to permanent GYM profile!
            repo.setTemporaryTodayEnvironmentOverride(
                overrideEnvironment = com.example.data.local.TrainingEnvironment.HOME,
                dateIsoOverride = yesterdayIso
            )
            val nextDayState = repo.profileFlow.first()
            assertEquals(com.example.data.local.TrainingEnvironment.GYM, nextDayState.permanentTrainingEnvironment)
            assertEquals(com.example.data.local.TrainingEnvironment.GYM, nextDayState.trainingEnvironment)
            org.junit.Assert.assertFalse(nextDayState.isTodayEnvironmentOverridden)
        }

        // 4. Dashboard renders ONLY ONE environment status indicator + Today-Only override action, zero duplicate [Gym | Home] pills
        val gymProfile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.MALE,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.GYM,
            permanentTrainingEnvironment = com.example.data.local.TrainingEnvironment.GYM
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = gymProfile.biologicalSex,
            ageTier = gymProfile.ageTier,
            experience = gymProfile.experienceLevel,
            frequency = gymProfile.weeklyFrequency
        )
        val weekSchedule = com.example.domain.WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = split,
            restDaysIso = gymProfile.restDaysIso
        )
        var toggledTodayOnlyCount = 0

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                com.example.ui.screens.HomeDashboardScreen(
                    uiState = com.example.ui.ApexUiState(
                        profile = gymProfile,
                        availableCombatDays = split,
                        activeCombatDay = split.first(),
                        weekSchedule = weekSchedule
                    ),
                    onToggleTemporaryTodayEnvironment = { toggledTodayOnlyCount += 1 }
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("env_status_indicator")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_hero_adjust_today")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_switch_env_today_only")).assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("training_environment_toggle_card")).assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("home_top_env_switcher")).assertDoesNotExist()

        // Open Adjust Today ModalBottomSheet -> tap temporary today environment override
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_hero_adjust_today")).performClick()
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("sheet_adjust_today")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_switch_env_today_only")).performClick()
        composeTestRule.mainClock.advanceTimeBy(250L)
        assertEquals(1, toggledTodayOnlyCount)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp")
    fun `verify Pass 3 Gym Effort Logger disables auto-completing, remembers persisted weight, logs edited reps and weight on Quick Pack, and uses wall-clock Rest`() {
        val bootyPack = com.example.domain.HomeWorkoutCatalog.FEMALE_SHAPING_WORKOUTS
            .first { it.id == "track_glute_shelf_sculpt" }
        val hipThrustKey = com.example.domain.ApexCoachIntelligence.normalizeExerciseKey("Padded Hip Thrust")
        val barbellHipThrustKey = com.example.domain.ApexCoachIntelligence.normalizeExerciseKey("Barbell & Padded Hip Thrust")
        val machineHipThrustKey = com.example.domain.ApexCoachIntelligence.normalizeExerciseKey("Machine / Padded Hip Thrust")

        // 1. Verify ProgressiveLoadEngine prioritizes persisted exerciseLastLogs over static formula
        val rememberedLogs = mapOf(
            hipThrustKey to com.example.domain.ExerciseLastLog(
                normalizedKey = hipThrustKey,
                loadKg = 37.5f,
                repsOrSeconds = 10,
                isTimedSeconds = false,
                dateIso = "2026-11-22"
            ),
            barbellHipThrustKey to com.example.domain.ExerciseLastLog(
                normalizedKey = barbellHipThrustKey,
                loadKg = 37.5f,
                repsOrSeconds = 10,
                isTimedSeconds = false,
                dateIso = "2026-11-22"
            ),
            machineHipThrustKey to com.example.domain.ExerciseLastLog(
                normalizedKey = machineHipThrustKey,
                loadKg = 37.5f,
                repsOrSeconds = 10,
                isTimedSeconds = false,
                dateIso = "2026-11-22"
            )
        )
        val rememberedTarget = com.example.domain.ProgressiveLoadEngine.computeTarget(
            defaultLoadKg = 20f,
            specTotalSets = 3,
            baseRepsOrSeconds = 10,
            isTimedSeconds = false,
            isBodyweight = false,
            bodyweightKg = 60f,
            sex = com.example.domain.BiologicalSex.FEMALE,
            experience = com.example.domain.ExperienceLevel.BEGINNER_JOINT_SAFE,
            completedWorkoutsCount = 2,
            exerciseName = "Padded Hip Thrust",
            lastLogs = rememberedLogs
        )
        assertEquals(37.5f, rememberedTarget.loadKg, 0.01f)

        // 2. Mount weighted Body Focus pack (quickStrike != null) with persisted 37.5 kg x 10 log
        val femaleProfile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.FEMALE,
            experienceLevel = com.example.domain.ExperienceLevel.BEGINNER_JOINT_SAFE,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.GYM,
            includeWarmupAndStretch = false,
            exerciseLastLogs = rememberedLogs,
            audioCoachMode = com.example.domain.WorkoutAudioCoachMode.MUTED
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = femaleProfile.biologicalSex,
            ageTier = femaleProfile.ageTier,
            experience = femaleProfile.experienceLevel,
            frequency = femaleProfile.weeklyFrequency
        )

        var loggedName = ""
        var loggedWeight = -1f
        var loggedReps = -1

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                com.example.ui.screens.CombatDeckScreen(
                    uiState = com.example.ui.ApexUiState(
                        profile = femaleProfile,
                        availableCombatDays = split,
                        activeCombatDay = split.first(),
                        activeQuickStrike = bootyPack,
                        openBriefingDirectly = true
                    ),
                    onRecordExercisePerformance = { name, kg, reps, _ ->
                        loggedName = name
                        loggedWeight = kg
                        loggedReps = reps
                    }
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_start_workout_from_overview"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(200L)

        // Verify Ghost Target / Coach Memory baseline ("BEAT LAST (37.5 kg × 10)") appears immediately
        composeTestRule.onNode(androidx.compose.ui.test.hasText("37.5 kg × 10", substring = true))
            .assertExists()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("txt_effort_weight_kg") and
                androidx.compose.ui.test.hasText("37.5 kg", substring = true)
        ).assertExists()

        // Advance clock by 60 full seconds -> Gym rep set MUST NOT auto-complete!
        composeTestRule.mainClock.advanceTimeBy(60_000L)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("screen_active_set"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("screen_resting"))
            .assertDoesNotExist()

        // Step weight +2.5 kg -> 40.0 kg, and step actual reps -1 twice (e.g. failed 2 reps shy)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_weight_plus_2kg"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)
        composeTestRule.onNode(androidx.compose.ui.test.hasText("40.0 kg", substring = true))
            .assertExists()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_reps_minus_1"))
            .performClick()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_reps_minus_1"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(100L)

        // Tap DONE SET -> logs exact 40.0 kg and edited reps (NOT default targetRepsCount!) and enters Wall-Clock Rest
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_complete_set"))
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(250L)

        assertEquals(40.0f, loggedWeight, 0.01f)
        org.junit.Assert.assertTrue("Expected loggedName to match Padded Hip Thrust, got $loggedName", loggedName.contains("Hip Thrust", ignoreCase = true))
        org.junit.Assert.assertTrue("Expected edited reps logged (< 12), got $loggedReps", loggedReps in 1..11)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("screen_resting"))
            .assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp")
    fun `verify Pass 4 midnight DataStore reset, Food Guide Room compliance sync, real history totals, and honest GIF fallback`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

        // 1. Midnight Auto-Reset + Food Guide Room Compliance Sync
        kotlinx.coroutines.runBlocking {
            var simulatedDate = "2026-11-24"
            val prefsRepo = com.example.data.local.CalibrationPreferencesRepository(
                appContext = context,
                todayDateProvider = { simulatedDate }
            )
            val db = androidx.room.Room.inMemoryDatabaseBuilder(
                context,
                com.example.data.local.ApexDatabase::class.java
            ).allowMainThreadQueries().build()
            try {
                val repo = com.example.data.ApexRepository(db.apexDao(), prefsRepo)

                // Day 1: Log meal slot, Food Guide protein hitting 140g floor, water, craving shield, and creatine
                repo.resetDailyNutrition()
                repo.logMealProtein("breakfast", 40, dailyFloorGrams = 140)
                repo.addWaterMilliliters(1500)
                repo.incrementCravingsDefeated()
                repo.setCreatine5gChecked(true)
                repo.addFoodTableProtein(grams = 105, dailyFloorGrams = 140)

                val day1State = prefsRepo.profileFlow.first()
                assertEquals(145, day1State.consumedProteinGrams)
                assertEquals(40, day1State.breakfastProteinGrams)
                assertEquals(1500, day1State.waterMilliliters)
                assertEquals(1, day1State.cravingsDefeatedToday)
                org.junit.Assert.assertTrue(day1State.creatine5gChecked)

                // Verify addFoodTableProtein locked proteinFloorLocked = true in Room DailyComplianceEntity!
                val todayCompliance = db.apexDao().getComplianceForDate(repo.todayIso())
                org.junit.Assert.assertNotNull(todayCompliance)
                org.junit.Assert.assertTrue(
                    "Expected Food Guide protein reaching daily floor to lock Room compliance",
                    todayCompliance!!.proteinFloorLocked
                )

                // Advance clock across midnight -> Day 2 ("2026-11-25")
                simulatedDate = "2026-11-25"
                val day2Loaded = prefsRepo.profileFlow.first()
                assertEquals(0, day2Loaded.consumedProteinGrams)
                assertEquals(0, day2Loaded.breakfastProteinGrams)
                assertEquals(0, day2Loaded.extraFoodTableProteinGrams)
                assertEquals(0, day2Loaded.waterMilliliters)
                assertEquals(0, day2Loaded.cravingsDefeatedToday)
                org.junit.Assert.assertFalse(day2Loaded.creatine5gChecked)

                // Also verify a direct write on a new day ("2026-11-26") resets stale values BEFORE applying the write
                prefsRepo.addWaterMilliliters(1000)
                assertEquals(1000, prefsRepo.profileFlow.first().waterMilliliters)
                simulatedDate = "2026-11-26"
                prefsRepo.addWaterMilliliters(250)
                assertEquals(250, prefsRepo.profileFlow.first().waterMilliliters)
            } finally {
                db.close()
            }
        }

        // 2. Verify ReportProgressScreen sums real workoutHistory kcal & minutes regardless of SIMPLE vs EXTENSIVE toggle
        val historyEntries = listOf(
            com.example.domain.WorkoutHistoryRecord(
                id = "h1",
                dateIso = "2026-11-22",
                epochMs = 1_700_000_000_000L,
                title = "Chest & Triceps",
                durationMinutes = 34,
                setsCompleted = 15,
                estimatedKcal = 310
            ),
            com.example.domain.WorkoutHistoryRecord(
                id = "h2",
                dateIso = "2026-11-24",
                epochMs = 1_700_172_800_000L,
                title = "Back & Biceps",
                durationMinutes = 26,
                setsCompleted = 12,
                estimatedKcal = 240
            )
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = com.example.domain.ExperienceLevel.NEW_BEGINNER,
            frequency = com.example.domain.WeeklyFrequency.FIVE_DAYS
        )

        val selectedIntensityState = androidx.compose.runtime.mutableStateOf(com.example.domain.WorkoutIntensityMode.SIMPLE)
        val showOnlineGifFallbackState = androidx.compose.runtime.mutableStateOf(true)

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.ExerciseGifStage(
                        exerciseName = "Barbell Squat",
                        primaryMuscle = "Quadriceps",
                        equipmentHint = "Gym Barbell",
                        isOnlineOverride = showOnlineGifFallbackState.value,
                        modifier = androidx.compose.ui.Modifier.size(160.dp)
                    )
                    com.example.ui.screens.ReportProgressScreen(
                        uiState = com.example.ui.ApexUiState(
                            profile = com.example.data.local.CalibrationProfileState(
                                completedWorkoutsCount = 2,
                                workoutIntensity = selectedIntensityState.value,
                                workoutHistory = historyEntries
                            ),
                            availableCombatDays = split,
                            activeCombatDay = split.first()
                        )
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)

        // Online fallback shows "Preview unavailable" (never blames internet when online!)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("gif_stage_preview_unavailable"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("Preview unavailable", substring = true))
            .assertExists()

        // Real history sum = 310 + 240 = 550 kcal under SIMPLE mode
        composeTestRule.onNode(androidx.compose.ui.test.hasText("550", substring = true))
            .assertExists()

        // Switch intensity to EXTENSIVE and flip GIF stage to offline -> 550 kcal stays immutable, offline message appears
        selectedIntensityState.value = com.example.domain.WorkoutIntensityMode.EXTENSIVE
        showOnlineGifFallbackState.value = false
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(androidx.compose.ui.test.hasText("550", substring = true))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("gif_stage_offline_fallback"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("Connect once to cache GIF", substring = true))
            .assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h1200dp")
    fun `verify Pass 5 Food Logging Undo, Over-Intake Warnings, Midnight Calorie Reset, and 4s GIF Readiness Gate`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

        // 1. DataStore + Room persistence for dual Protein + Calorie logging, Undo delta, and Midnight reset
        kotlinx.coroutines.runBlocking {
            var simulatedDate = "2026-11-24"
            val prefsRepo = com.example.data.local.CalibrationPreferencesRepository(
                appContext = context,
                todayDateProvider = { simulatedDate }
            )
            val db = androidx.room.Room.inMemoryDatabaseBuilder(
                context,
                com.example.data.local.ApexDatabase::class.java
            ).allowMainThreadQueries().build()
            try {
                val repo = com.example.data.ApexRepository(db.apexDao(), prefsRepo)
                repo.resetDailyNutrition()

                // Log Samaki (34g P / 185 kcal) twice -> 68g P / 370 kcal / count = 2
                repo.recordFoodIntakeDelta(
                    foodId = "enc_samaki_tilapia",
                    proteinDelta = 34,
                    caloriesDelta = 185,
                    itemCountDelta = 1,
                    dailyFloorGrams = 60
                )
                repo.recordFoodIntakeDelta(
                    foodId = "enc_samaki_tilapia",
                    proteinDelta = 34,
                    caloriesDelta = 185,
                    itemCountDelta = 1,
                    dailyFloorGrams = 60
                )

                val loggedState = prefsRepo.profileFlow.first()
                assertEquals(68, loggedState.consumedProteinGrams)
                assertEquals(370, loggedState.consumedCaloriesKcal)
                assertEquals(2, loggedState.loggedFoodItemCountsToday["enc_samaki_tilapia"])
                org.junit.Assert.assertTrue(
                    "Expected proteinFloorLocked = true when protein >= 60g",
                    db.apexDao().getComplianceForDate(repo.todayIso())!!.proteinFloorLocked
                )

                // Undo one Samaki -> 34g P / 185 kcal / count = 1, proteinFloorLocked flips back to false (< 60g)
                repo.recordFoodIntakeDelta(
                    foodId = "enc_samaki_tilapia",
                    proteinDelta = -34,
                    caloriesDelta = -185,
                    itemCountDelta = -1,
                    dailyFloorGrams = 60
                )
                val afterUndo = prefsRepo.profileFlow.first()
                assertEquals(34, afterUndo.consumedProteinGrams)
                assertEquals(185, afterUndo.consumedCaloriesKcal)
                assertEquals(1, afterUndo.loggedFoodItemCountsToday["enc_samaki_tilapia"])
                org.junit.Assert.assertFalse(
                    db.apexDao().getComplianceForDate(repo.todayIso())!!.proteinFloorLocked
                )

                // Midnight rollover -> resets protein, calories, and per-item counts to 0 / empty
                simulatedDate = "2026-11-25"
                val nextMorning = prefsRepo.profileFlow.first()
                assertEquals(0, nextMorning.consumedProteinGrams)
                assertEquals(0, nextMorning.consumedCaloriesKcal)
                org.junit.Assert.assertTrue(nextMorning.loggedFoodItemCountsToday.isEmpty())
            } finally {
                db.close()
            }
        }

        // 2. FoodIntelligenceScreen UI: + button logs Protein & Calories, shows ×1 today & Undo snackbar, 1-tap UNDO reverts, and thresholds trigger warnings
        val proteinState = androidx.compose.runtime.mutableIntStateOf(0)
        val calorieState = androidx.compose.runtime.mutableIntStateOf(0)
        val itemCountMap = androidx.compose.runtime.mutableStateMapOf<String, Int>()
        val showGatedWorkoutState = androidx.compose.runtime.mutableStateOf(false)

        val testVariant = com.example.ui.screens.ExerciseFallbackVariant(
            name = "Front Plank Hold",
            setsAndRepsLabel = "3 Sets × 30s Hold",
            totalSets = 3,
            repPrescription = "30s",
            targetRepsCount = 30,
            modality = "Bodyweight",
            primaryMuscle = "Core",
            secondaryMuscle = "Abs",
            singleFormTip = "Brace your core and breathe steadily.",
            breathingPattern = "Steady nasal breathing",
            commonMistake = "Dropping lower back",
            startPosition = "Forearms on mat",
            finishPosition = "Hold straight line",
            cues = listOf("Brace abs", "Squeeze glutes"),
            animationType = com.example.domain.ExerciseAnimationType.PLANK_HOLD,
            isTimedSeconds = true,
            isBodyweight = true
        )

        val baseGap = com.example.ui.ApexUiState().gapReport.copy(
            dailyProteinFloorGrams = 100,
            caloricDeficitCeilingKcal = 1800
        )

        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                if (!showGatedWorkoutState.value) {
                    com.example.ui.screens.FoodIntelligenceScreen(
                        uiState = com.example.ui.ApexUiState(
                            profile = com.example.data.local.CalibrationProfileState(
                                consumedProteinGrams = proteinState.intValue,
                                consumedCaloriesKcal = calorieState.intValue,
                                loggedFoodItemCountsToday = itemCountMap.toMap()
                            ),
                            gapReport = baseGap
                        ),
                        onLogFoodEntry = { id, _, p, kcal ->
                            proteinState.intValue += p
                            calorieState.intValue += kcal
                            itemCountMap[id] = (itemCountMap[id] ?: 0) + 1
                        },
                        onUndoFoodEntry = { id, p, kcal ->
                            proteinState.intValue = (proteinState.intValue - p).coerceAtLeast(0)
                            calorieState.intValue = (calorieState.intValue - kcal).coerceAtLeast(0)
                            val updated = (itemCountMap[id] ?: 0) - 1
                            if (updated > 0) itemCountMap[id] = updated else itemCountMap.remove(id)
                        }
                    )
                } else {
                    com.example.ui.screens.ActiveSetScreenView(
                        playlistIndex = 0,
                        totalPlaylistItems = 4,
                        stageBadgeLabel = "MAIN WORKOUT • 1 OF 4",
                        showSkipWarmupButton = false,
                        activeVar = testVariant,
                        currentSetNumber = 1,
                        prescribedWeightKg = 0f,
                        audioCoachMode = com.example.domain.WorkoutAudioCoachMode.MUTED,
                        soundEnabled = false,
                        forceWaitForMediaInTest = true,
                        onToggleSound = {},
                        onNavigateBack = {},
                        onSwapVariant = {},
                        onCompleteSet = { _, _ -> }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Tap + on Dagaa / Dried Sardines (+28g P, +170 kcal)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_log_food_enc_dagaa_sardines"))
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(28, proteinState.intValue)
        assertEquals(170, calorieState.intValue)
        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("chip_food_count_enc_dagaa_sardines"),
            useUnmergedTree = true
        ).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("banner_food_logged_undo"))
            .assertExists()

        // Tap 1-tap UNDO -> immediately subtracts 28g P, 170 kcal, and clears ×1 today chip
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_undo_food_log"))
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, proteinState.intValue)
        assertEquals(0, calorieState.intValue)
        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("chip_food_count_enc_dagaa_sardines"),
            useUnmergedTree = true
        ).assertDoesNotExist()

        // Simulate exceeding calorie ceiling (1950 / 1800 kcal) and exceeding 135% protein target (145g / 100g)
        composeTestRule.runOnIdle {
            proteinState.intValue = 145
            calorieState.intValue = 1950
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("badge_protein_floor_hit"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("note_protein_well_above_target"))
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_calorie_over_limit_warning"))
            .assertExists()

        // 3. Switch to ActiveSetScreenView with simulated uncached GIF -> holds "Preparing movement..." until 4s safety timeout unlocks
        composeTestRule.mainClock.autoAdvance = false
        showGatedWorkoutState.value = true
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeBy(200L)

        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("badge_preparing_movement"),
            useUnmergedTree = true
        ).assertExists()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("gif_stage_loading"),
            useUnmergedTree = true
        ).assertExists()

        // At 2.0s (< 4.0s timeout), still gated on Preparing movement...
        composeTestRule.mainClock.advanceTimeBy(1_800L)
        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("badge_preparing_movement"),
            useUnmergedTree = true
        ).assertExists()

        // Advance past 4.0s safety timeout -> automatically unlocks without hanging!
        composeTestRule.mainClock.advanceTimeBy(2_500L)
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("badge_preparing_movement"),
            useUnmergedTree = true
        ).assertDoesNotExist()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp")
    fun `verify Stage 3 Pass 5 Decisive Dashboard, Tab 2 Gym leak fixes, Onboarding guardrails, and Food Category Badges`() {
        val gymProfile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.MALE,
            experienceLevel = com.example.domain.ExperienceLevel.NEW_BEGINNER,
            weeklyFrequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.GYM,
            permanentTrainingEnvironment = com.example.data.local.TrainingEnvironment.GYM,
            age = 28
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = gymProfile.biologicalSex,
            ageTier = gymProfile.ageTier,
            experience = gymProfile.experienceLevel,
            frequency = gymProfile.weeklyFrequency
        )
        val weekSchedule = com.example.domain.WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = split,
            restDaysIso = gymProfile.restDaysIso
        )

        val activeSurface = androidx.compose.runtime.mutableIntStateOf(0) // 0=Dashboard, 1=WorkoutHub, 2=Onboarding, 3=FoodGuide
        val onboardingProfileState = androidx.compose.runtime.mutableStateOf(
            gymProfile.copy(
                selectedStartingShapeCardId = "shape_5_underweight",
                selectedGoalCardId = "goal_1_fat_loss",
                measurementsKnown = true,
                bodyweightKg = 52f,
                heightCm = 178f
            )
        )

        composeTestRule.setContent {
            val obProfile = onboardingProfileState.value
            val obReport = com.example.domain.CalibrationCalculator.computeGapReport(
                weightKg = obProfile.bodyweightKg,
                heightCm = obProfile.heightCm,
                age = obProfile.age,
                currentBracket = obProfile.currentBfBracket,
                goalBracket = obProfile.goalBfBracket,
                selectedWeakpointIds = obProfile.selectedWeakpointIds
            )
            com.example.ui.theme.ApexProtocolTheme {
                when (activeSurface.intValue) {
                    0 -> com.example.ui.screens.HomeDashboardScreen(
                        uiState = com.example.ui.ApexUiState(
                            profile = gymProfile,
                            availableCombatDays = split,
                            activeCombatDay = split.first(),
                            weekSchedule = weekSchedule
                        )
                    )
                    1 -> com.example.ui.screens.WorkoutJourneyHubView(
                        weekSchedule = weekSchedule,
                        restDaysIso = gymProfile.restDaysIso,
                        environment = com.example.data.local.TrainingEnvironment.GYM,
                        profile = gymProfile,
                        onSelectEnvironment = {},
                        onToggleRestDay = {},
                        onOpenScheduledDayBriefing = {},
                        onOpenSpecialtyWorkout = {}
                    )
                    2 -> com.example.ui.screens.CalibrationGapScreen(
                        uiState = com.example.ui.ApexUiState(
                            profile = obProfile,
                            gapReport = obReport
                        ),
                        onUpdateAge = { nextAge ->
                            onboardingProfileState.value = onboardingProfileState.value.copy(
                                age = nextAge,
                                ageTier = com.example.domain.AgeTier.fromAge(nextAge)
                            )
                        },
                        onSelectWeeklyFrequency = { nextFreq ->
                            onboardingProfileState.value = onboardingProfileState.value.copy(
                                weeklyFrequency = nextFreq
                            )
                        },
                        onUpdateSelectedShapeCardIds = { startId, goalId ->
                            onboardingProfileState.value = onboardingProfileState.value.copy(
                                selectedStartingShapeCardId = startId ?: onboardingProfileState.value.selectedStartingShapeCardId,
                                selectedGoalCardId = goalId ?: onboardingProfileState.value.selectedGoalCardId
                            )
                        },
                        onSelectCurrentBracket = {},
                        onSelectGoalBracket = {},
                        onUpdateBiometrics = { _, _, _ -> }
                    )
                    else -> com.example.ui.screens.FoodIntelligenceScreen(
                        uiState = com.example.ui.ApexUiState(profile = gymProfile)
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. TAB 1 DECISIVE DASHBOARD: Clean 5-mission layout, persistent TODAY indicator, zero browsing bloat
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("env_status_indicator")).assertExists()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("calendar_today_indicator"),
            useUnmergedTree = true
        ).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_todays_workout_hero")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_hero_start_workout")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_hero_adjust_today")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_daily_fuel_discipline_summary"))
            .performScrollTo()
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("section_body_focus_tiers")).assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("input_home_workout_search")).assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("dash_coach_tuning_card")).assertDoesNotExist()

        // Tap a different day on the 7-day strip -> persistent TODAY indicator still remains anchored!
        val otherDayIso = weekSchedule.first { !it.isToday }.dayOfWeekIso
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("dash_calendar_day_$otherDayIso"))
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("calendar_today_indicator"),
            useUnmergedTree = true
        ).assertExists()

        // 2. TAB 2 WORKOUT LIBRARY (GYM MODE): Browsing sections live here, Calisthenics hidden, Gym 5-Min Finisher shown
        composeTestRule.runOnIdle { activeSurface.intValue = 1 }
        composeTestRule.waitForIdle()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("input_home_workout_search")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_target_exercises_directory")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("section_body_focus_tiers"))
            .performScrollTo()
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("body_focus_tab_calisthenics")).assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("category_chip_calisthenics")).assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("hub_card_low_energy_rescue"))
            .performScrollTo()
            .assertExists()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("5-Min Gym Cable & Core Finisher", substring = true)
        ).assertExists()

        // 3. ONBOARDING GUARDRAILS: Step 1 Age stepper (default 28 -> 29), Step 3 Underweight+FatLoss pushback, Step 4 Beginner+6Days pushback
        composeTestRule.runOnIdle { activeSurface.intValue = 2 }
        composeTestRule.waitForIdle()

        // Step 0 Splash -> Get Started -> Step 1
        composeTestRule.onNode(
            androidx.compose.ui.test.hasText("Get Started", substring = true, ignoreCase = true)
        ).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("txt_onboarding_age_value"),
            useUnmergedTree = true
        ).performScrollTo().assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasText("28 yrs")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_age_plus")).performClick()
        composeTestRule.waitForIdle()
        assertEquals(29, onboardingProfileState.value.age)
        composeTestRule.onNode(androidx.compose.ui.test.hasText("29 yrs")).assertExists()

        // Advance Step 1 -> Step 2 -> Step 3 (Underweight + Slim Down & Flat Stomach conflict)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_onboarding_continue")).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_onboarding_continue")).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("banner_pushback_goal_conflict")).assertExists()
        composeTestRule.onNode(
            androidx.compose.ui.test.hasTestTag("banner_pushback_underweight_fat_loss"),
            useUnmergedTree = true
        ).assertExists()

        // Tap 1-tap Switch to Recommended Goal -> clears conflict!
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_use_recommended_goal")).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("banner_pushback_goal_conflict")).assertDoesNotExist()

        // Advance Step 3 -> Step 4 (Beginner + 6 Days/Week pushback + 1-tap Use Recommended 4 Days)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_onboarding_continue")).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("frequency_card_6"))
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("banner_pushback_beginner_6days"))
            .performScrollTo()
            .assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_use_recommended_4_days"))
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.domain.WeeklyFrequency.FOUR_DAYS, onboardingProfileState.value.weeklyFrequency)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("banner_pushback_beginner_6days"))
            .assertDoesNotExist()

        // 4. CLEAN FOOD CATEGORY BADGES: Lightweight 44.dp rounded-square badges, zero bitmap slicing
        composeTestRule.runOnIdle { activeSurface.intValue = 3 }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(
            androidx.compose.ui.test.hasTestTag("food_category_badge_fish_seafood"),
            useUnmergedTree = true
        )[0].assertExists()
    }

    @Test
    fun `verify human crafted polish pass audio default copy and native settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Synth music auto-play is OFF by default so user music/Spotify is never interrupted
        val defaultProfile = com.example.data.local.CalibrationProfileState()
        assertEquals(false, defaultProfile.autoPlayWorkoutMusic)
        assertEquals(com.example.domain.WorkoutAudioCoachMode.VOICE_ONLY, defaultProfile.audioCoachMode)

        // 2. Notification channel & strings use natural human coaching copy
        assertEquals("Workout & Daily Reminders", context.getString(R.string.channel_apex_operations_name))
        assertEquals("Workout", context.getString(R.string.nav_combat_deck))
        assertEquals("Progress", context.getString(R.string.nav_telemetry))
        assertEquals("Starting Point", context.getString(R.string.slot_1_current_specimen))
        assertEquals("Target Goal", context.getString(R.string.slot_2_target_benchmark))

        // 3. Body brackets contain zero clinical/insulting jargon
        com.example.domain.CurrentBfBracket.entries.forEach { bracket ->
            val combined = "${bracket.label} ${bracket.shortTitle} ${bracket.descriptor} ${bracket.visceralFatLoad} ${bracket.directBiologyCue}".lowercase()
            assert(!combined.contains("adipose")) { "Found clinical 'adipose' in ${bracket.id}" }
            assert(!combined.contains("myofibrillar")) { "Found clinical 'myofibrillar' in ${bracket.id}" }
            assert(!combined.contains("clavicular")) { "Found clinical 'clavicular' in ${bracket.id}" }
        }

        // 4. Native Settings header (no stock-photo banner, unfinished language switcher hidden) & clean Tab 2
        val gapReport = com.example.domain.CalibrationCalculator.computeGapReport(
            weightKg = defaultProfile.bodyweightKg,
            heightCm = defaultProfile.heightCm,
            age = defaultProfile.age,
            currentBracket = defaultProfile.currentBfBracket,
            goalBracket = defaultProfile.goalBfBracket,
            selectedWeakpointIds = defaultProfile.selectedWeakpointIds
        )
        val split = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = defaultProfile.biologicalSex,
            ageTier = defaultProfile.ageTier,
            experience = defaultProfile.experienceLevel,
            frequency = defaultProfile.weeklyFrequency
        )
        val weekSchedule = com.example.domain.WeeklySchedulePlanner.buildWeekSchedule(
            splitDays = split,
            restDaysIso = defaultProfile.restDaysIso
        )
        val uiState = com.example.ui.ApexUiState(
            profile = defaultProfile,
            gapReport = gapReport,
            availableCombatDays = split,
            activeCombatDay = split.first(),
            weekSchedule = weekSchedule
        )
        val showSettings = androidx.compose.runtime.mutableStateOf(true)
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                if (showSettings.value) {
                    com.example.ui.screens.PlanCalibrationHubScreen(
                        uiState = uiState,
                        initialTab = 0,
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
                } else {
                    com.example.ui.screens.WorkoutJourneyHubView(
                        weekSchedule = weekSchedule,
                        restDaysIso = defaultProfile.restDaysIso,
                        environment = com.example.data.local.TrainingEnvironment.GYM,
                        profile = defaultProfile,
                        onSelectEnvironment = {},
                        onToggleRestDay = {},
                        onOpenScheduledDayBriefing = {},
                        onOpenSpecialtyWorkout = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("header_native_settings")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_settings_language")).assertDoesNotExist()

        composeTestRule.runOnIdle { showSettings.value = false }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("card_recommended_weekly_journey")).assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("section_targeted_workout_packs")).assertExists()
    }

    @Test
    fun `verify three day male full body a b c split and preservation of other splits`() {
        val male3DayWeekA = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = com.example.domain.ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.THREE_DAYS,
            rotationWeek = 0
        )
        assertEquals(3, male3DayWeekA.size)
        assertEquals(listOf("DAY_A", "DAY_B", "DAY_C"), male3DayWeekA.map { it.id })
        assertEquals(
            listOf(
                "Full Body A (Push & Quad Focus)",
                "Full Body B (Pull & Hinge Focus)",
                "Full Body C (Strength & Conditioning)"
            ),
            male3DayWeekA.map { it.title }
        )
        assertEquals("Chest • Quads • Back • Shoulders • Core", male3DayWeekA[0].subtitle)
        assertEquals("Back • Hamstrings • Chest • Arms • Core", male3DayWeekA[1].subtitle)
        assertEquals("Legs • Chest • Back • Arms • Core", male3DayWeekA[2].subtitle)
        male3DayWeekA.forEach { day ->
            assertEquals("Expected 5 balanced movement slots in ${day.id}", 5, day.exercises.size)
        }

        // Week B rotation preserves DAY_A/DAY_B/DAY_C Full Body titles and rotates angles cleanly
        val male3DayWeekB = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = com.example.domain.ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.THREE_DAYS,
            rotationWeek = 1
        )
        assertEquals(3, male3DayWeekB.size)
        assertEquals(male3DayWeekA.map { it.id }, male3DayWeekB.map { it.id })
        assertEquals(male3DayWeekA.map { it.title }, male3DayWeekB.map { it.title })
        male3DayWeekB.forEachIndexed { dayIdx, dayB ->
            assertEquals(5, dayB.exercises.size)
            assert(dayB.exercises.map { it.name } != male3DayWeekA[dayIdx].exercises.map { it.name }) {
                "Expected Week B exercise angle rotation for ${dayB.id}"
            }
        }

        // Both Gym & Home pools resolve valid variants + GIF media without touching Player logic
        (male3DayWeekA + male3DayWeekB).forEachIndexed { dIdx, day ->
            day.exercises.forEachIndexed { exIdx, spec ->
                val gymVariants = com.example.ui.screens.buildFallbackVariantsFor(
                    spec = spec,
                    index = exIdx,
                    dayIndex = dIdx,
                    experienceLevel = com.example.domain.ExperienceLevel.INTERMEDIATE,
                    environment = com.example.data.local.TrainingEnvironment.GYM
                )
                val homeVariants = com.example.ui.screens.buildFallbackVariantsFor(
                    spec = spec,
                    index = exIdx,
                    dayIndex = dIdx,
                    experienceLevel = com.example.domain.ExperienceLevel.INTERMEDIATE,
                    environment = com.example.data.local.TrainingEnvironment.HOME
                )
                assert(gymVariants.isNotEmpty()) { "Missing Gym variants for ${spec.name}" }
                assert(homeVariants.isNotEmpty() && homeVariants.first().isBodyweight) {
                    "Expected bodyweight Home variant for ${spec.name}"
                }
                val gymMedia = com.example.data.media.ExerciseMediaRepository.resolveExerciseMedia(
                    exerciseName = gymVariants.first().name,
                    environment = com.example.data.local.TrainingEnvironment.GYM
                )
                val homeMedia = com.example.data.media.ExerciseMediaRepository.resolveExerciseMedia(
                    exerciseName = homeVariants.first().name,
                    environment = com.example.data.local.TrainingEnvironment.HOME
                )
                assert(gymMedia.gifUrl.isNotBlank()) { "Blank Gym GIF URL for ${gymVariants.first().name}" }
                assert(homeMedia.gifUrl.isNotBlank()) { "Blank Home GIF URL for ${homeVariants.first().name}" }
            }
        }

        // Guardrail check: 4-day, 5-day, 6-day Male splits and Female splits remain untouched
        val male4Day = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = com.example.domain.ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FOUR_DAYS
        )
        val male5Day = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = com.example.domain.ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.FIVE_DAYS
        )
        val male6Day = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.MALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = com.example.domain.ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.SIX_DAYS
        )
        val female3Day = com.example.domain.CombatSplitCatalog.getSplitForProfile(
            sex = com.example.domain.BiologicalSex.FEMALE,
            ageTier = com.example.domain.AgeTier.UNDER_30,
            experience = com.example.domain.ExperienceLevel.INTERMEDIATE,
            frequency = com.example.domain.WeeklyFrequency.THREE_DAYS
        )
        assertEquals(4, male4Day.size)
        assertEquals("Chest & Triceps", male4Day[0].title)
        assertEquals(5, male5Day.size)
        assertEquals(6, male6Day.size)
        assertEquals(3, female3Day.size)
        assertEquals("Glutes, Hamstrings & Flat Waist", female3Day[0].title)
    }

    @Test
    fun `verify gif mirror fallback morning alarm off default and wake up alarm screen`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. GIF primary -> GitHub Raw mirror failover URL resolves cleanly
        val primaryUrl = "${com.example.data.media.ExerciseMediaRepository.BASE_URL}/chest/push-up.gif"
        val mirrorUrl = com.example.data.media.ExerciseMediaRepository.resolveFallbackMirrorUrl(primaryUrl)
        assertEquals(
            "${com.example.data.media.ExerciseMediaRepository.FALLBACK_RAW_BASE_URL}/chest/push-up.gif",
            mirrorUrl
        )

        // 2. Only Main Workout Alarm is enabled by default; Morning & Evening check-ins default to OFF
        val defaultProfile = com.example.data.local.CalibrationProfileState()
        assertEquals(false, defaultProfile.morningReminderEnabled)
        assertEquals(false, defaultProfile.eveningReminderEnabled)
        assertEquals(true, defaultProfile.workoutReminderEnabled)
        assertEquals(true, defaultProfile.loudAlarmModeEnabled)
        assertEquals(true, defaultProfile.persistentAlarmNagEnabled)
        assertEquals(false, defaultProfile.use24HourClock)
        assertEquals(10, defaultProfile.alarmSnoozeMinutes)

        // 12-hour vs 24-hour clock formatting + countdown math
        assertEquals("09:05 PM", ApexNotificationScheduler.formatTime(21, 5, use24Hour = false))
        assertEquals("21:05", ApexNotificationScheduler.formatTime(21, 5, use24Hour = true))
        assertEquals("00:15", ApexNotificationScheduler.formatTime(0, 15, use24Hour = true))
        assertEquals("12:15 AM", ApexNotificationScheduler.formatTime(0, 15, use24Hour = false))
        val nowFixed = 1_700_000_000_000L
        assertEquals("in 15 sec", ApexNotificationScheduler.formatCountdownUntil(nowFixed + 15_000L, nowFixed))
        assertEquals("in 2 min", ApexNotificationScheduler.formatCountdownUntil(nowFixed + 120_000L, nowFixed))
        assertEquals("in 2h 15m", ApexNotificationScheduler.formatCountdownUntil(nowFixed + (135L * 60_000L), nowFixed))

        context.getSharedPreferences("apex_custom_reminders_v1", Context.MODE_PRIVATE).edit().clear().commit()
        ApexNotificationScheduler.saveCustomCheckpointConfig(
            context = context,
            checkpointId = ApexNotificationScheduler.ID_WORKOUT_TIME,
            hourOfDay = 21,
            minute = 0,
            enabled = true
        )
        val checkpoints12h = ApexNotificationScheduler.getConfiguredCheckpoints(context)
        val morning = checkpoints12h.first { it.id == ApexNotificationScheduler.ID_MORNING_PROTEIN }
        val workout12h = checkpoints12h.first { it.id == ApexNotificationScheduler.ID_WORKOUT_TIME }
        val evening = checkpoints12h.first { it.id == ApexNotificationScheduler.ID_EVENING_RESET }
        assertEquals(false, morning.enabled)
        assertEquals(true, workout12h.enabled)
        assertEquals("09:00 PM", workout12h.timeLabel)
        assertEquals(false, evening.enabled)

        ApexNotificationScheduler.setUse24HourClockInPrefs(context, true)
        val workout24h = ApexNotificationScheduler.getConfiguredCheckpoints(context)
            .first { it.id == ApexNotificationScheduler.ID_WORKOUT_TIME }
        assertEquals("21:00", workout24h.timeLabel)

        // Both Workout Alarm channel & OEM-proof insistent backup channel are registered,
        // and the primary alarm channel is actively alerting (IMPORTANCE_HIGH + vibrate) so Android
        // ALWAYS displays the notification bar icon & heads-up banner immediately.
        ApexNotificationScheduler.ensureNotificationChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val primaryAlarmChannel = manager.getNotificationChannel(ApexNotificationScheduler.ALARM_CHANNEL_ID)
        assertNotNull(primaryAlarmChannel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, primaryAlarmChannel!!.importance)
        org.junit.Assert.assertTrue(
            "Primary alarm channel must enable vibration so Android shows heads-up banners",
            primaryAlarmChannel.shouldVibrate()
        )
        assertNotNull(manager.getNotificationChannel(ApexNotificationScheduler.ALARM_FALLBACK_CHANNEL_ID))

        // 15-second background test alarm schedules a real future trigger timestamp
        val testTriggerMs = ApexNotificationScheduler.scheduleQuickTestAlarmInSeconds(context, 15)
        org.junit.Assert.assertTrue(testTriggerMs > System.currentTimeMillis() + 5_000L)

        // 3. Full-screen Wake-Up Alarm Screen renders with 2-tap accountability dismiss guard
        var startClicks = 0
        var snoozeClicks = 0
        var dismissClicks = 0
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                WorkoutAlarmScreen(
                    timeLabel = "21:00",
                    title = "2nd Call — Don't Ghost Today",
                    body = "Time for Full Body A",
                    snoozeMinutes = 10,
                    attemptNumber = 2,
                    use24HourClock = true,
                    requireConfirmDismiss = true,
                    onStartWorkout = { startClicks += 1 },
                    onSnooze = { snoozeClicks += 1 },
                    onDismiss = { dismissClicks += 1 }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("screen_workout_alarm_ringing")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_alarm_start_workout")).performScrollTo().performClick()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_alarm_snooze")).performScrollTo().performClick()
        // First tap on Dismiss shows accountability pushback and does NOT silence yet
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_alarm_dismiss")).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, dismissClicks)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("text_alarm_dismiss_nudge")).assertExists()
        // Second tap confirms dismiss
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_alarm_dismiss")).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, startClicks)
        assertEquals(1, snoozeClicks)
        assertEquals(1, dismissClicks)
    }

    @Test
    fun `verify unified coach personas voice gender alarm sound sources and persona alarm ui`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. All 5 Coach Personas, 4 Voice Genders, and 3 Alarm Sound Sources resolve cleanly
        assertEquals(5, com.example.domain.CoachPersona.entries.size)
        assertEquals(4, com.example.domain.CoachVoiceGender.entries.size)
        assertEquals(3, com.example.domain.AlarmSoundSource.entries.size)

        com.example.domain.CoachPersona.entries.forEach { persona ->
            assertEquals(persona, com.example.domain.CoachPersona.fromId(persona.id))
            org.junit.Assert.assertTrue(
                "Preview line missing for ${persona.id}",
                com.example.domain.CoachPersonaCatalog.previewSampleLine(persona, "Alex").contains("Alex")
            )
            org.junit.Assert.assertTrue(
                "Hype lines empty for ${persona.id}",
                com.example.domain.CoachPersonaCatalog.alarmScreenHypeLines(persona).size >= 4
            )
            org.junit.Assert.assertTrue(
                "Dismiss nudge blank for ${persona.id}",
                com.example.domain.CoachPersonaCatalog.dismissGuardNudge(persona).isNotBlank()
            )
            for (attempt in 1..3) {
                val (headline, body) = com.example.domain.CoachPersonaCatalog.alarmNotificationHeadline(
                    persona = persona,
                    attemptNumber = attempt,
                    todayFocus = "Full Body A",
                    streakDays = 5
                )
                org.junit.Assert.assertTrue(headline.isNotBlank() && body.isNotBlank())
                val voiceCallouts = com.example.domain.CoachPersonaCatalog.alarmVoiceCallouts(
                    persona = persona,
                    attemptNumber = attempt,
                    todayFocus = "Full Body A",
                    userName = "Alex"
                )
                assertEquals(3, voiceCallouts.size)
            }
            // Mid-workout Set 1, Set 2 push, Final Set, Halfway, Rest, Complete all produce distinct persona copy
            org.junit.Assert.assertTrue(
                com.example.domain.CoachPersonaCatalog.workoutLeadInLine(persona, 2, "Push-Ups", "12 reps", false)
                    .contains("Push-Ups")
            )
            org.junit.Assert.assertTrue(
                com.example.domain.CoachPersonaCatalog.kickoffGoLine(persona, "Plank", true, 30).contains("30")
            )
            org.junit.Assert.assertTrue(
                com.example.domain.CoachPersonaCatalog.setCompletedLine(persona, 2, "Next: Plank", 60).contains("60")
            )
            org.junit.Assert.assertTrue(
                com.example.domain.CoachPersonaCatalog.restCompleteLine(persona, "Squats").contains("Squats")
            )
        }

        // 2. SharedPreferences persistence for Persona, Voice Gender, and Alarm Sound Source
        ApexNotificationScheduler.setCoachPersonaInPrefs(context, com.example.domain.CoachPersona.BOXING_CORNER)
        ApexNotificationScheduler.setCoachVoiceGenderInPrefs(context, com.example.domain.CoachVoiceGender.FEMALE)
        ApexNotificationScheduler.setAlarmSoundSourceInPrefs(context, com.example.domain.AlarmSoundSource.DEVICE_AUDIO_FILE)
        assertEquals(
            com.example.domain.CoachPersona.BOXING_CORNER,
            ApexNotificationScheduler.getCoachPersonaInPrefs(context)
        )
        assertEquals(
            com.example.domain.CoachVoiceGender.FEMALE,
            ApexNotificationScheduler.getCoachVoiceGenderInPrefs(context)
        )
        assertEquals(
            com.example.domain.AlarmSoundSource.DEVICE_AUDIO_FILE,
            ApexNotificationScheduler.getAlarmSoundSourceInPrefs(context)
        )

        // 3. Default CalibrationProfileState starts on Direct Coach + Phone Ringtone + Auto voice
        val defaults = com.example.data.local.CalibrationProfileState()
        assertEquals(com.example.domain.CoachPersona.MILITARY_DRILL, defaults.coachPersona)
        assertEquals(com.example.domain.CoachVoiceGender.AUTO, defaults.coachVoiceGender)
        assertEquals(com.example.domain.AlarmSoundSource.PHONE_RINGTONE, defaults.alarmSoundSource)

        // 4. WorkoutAlarmScreen displays the active persona badge, Open Reminders option, and persona dismiss nudge
        var openRemindersClicks = 0
        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme {
                WorkoutAlarmScreen(
                    timeLabel = "09:00 PM",
                    title = "FIGHT TIME — Full Body A",
                    body = "Ding ding ding! Wrap your hands and step into Set 1!",
                    snoozeMinutes = 10,
                    attemptNumber = 1,
                    use24HourClock = false,
                    requireConfirmDismiss = true,
                    personaId = com.example.domain.CoachPersona.BOXING_CORNER.id,
                    onStartWorkout = {},
                    onSnooze = {},
                    onOpenReminders = { openRemindersClicks += 1 },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("badge_alarm_persona")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("text_alarm_hype_ticker")).assertExists()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_alarm_open_reminders")).performScrollTo().performClick()
        assertEquals(1, openRemindersClicks)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_alarm_dismiss")).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("text_alarm_dismiss_nudge")).assertExists()
    }

    @Test
    fun `verify sprint 1 theme contrast cache manager and json backup roundtrip`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Flagship Obsidian Dark & Clean Light palette invariants (AAA inverted pill contrast)
        org.junit.Assert.assertFalse(com.example.ui.theme.LightApexPalette.isDark)
        org.junit.Assert.assertTrue(com.example.ui.theme.DarkApexPalette.isDark)
        org.junit.Assert.assertNotEquals(
            com.example.ui.theme.DarkApexPalette.textPrimarySlate,
            com.example.ui.theme.DarkApexPalette.onInvertedInk
        )
        org.junit.Assert.assertNotEquals(
            com.example.ui.theme.LightApexPalette.textPrimarySlate,
            com.example.ui.theme.LightApexPalette.onInvertedInk
        )
        assertEquals(
            androidx.compose.ui.graphics.Color(0xFF0B0E13),
            com.example.ui.theme.DarkApexPalette.homeBackground
        )

        // Switching theme mode updates live reactive color getters
        com.example.ui.theme.ApexThemeState.activePalette = com.example.ui.theme.DarkApexPalette
        org.junit.Assert.assertTrue(com.example.ui.theme.IsApexDarkTheme)
        assertEquals(com.example.ui.theme.DarkApexPalette.pureWhiteCard, com.example.ui.theme.PureWhiteCard)
        com.example.ui.theme.ApexThemeState.activePalette = com.example.ui.theme.LightApexPalette
        org.junit.Assert.assertFalse(com.example.ui.theme.IsApexDarkTheme)

        // 2. Bounded Exercise Cache size formatter & clearExerciseCache
        assertEquals("0 KB", com.example.system.GifImageLoader.formatCacheSize(0L))
        assertEquals("512 KB", com.example.system.GifImageLoader.formatCacheSize(512L * 1024L))
        assertEquals("12.5 MB", com.example.system.GifImageLoader.formatCacheSize((12.5 * 1024 * 1024).toLong()))

        val cacheDir = java.io.File(context.cacheDir, com.example.system.GifImageLoader.DISK_CACHE_FOLDER).apply { mkdirs() }
        val dummyFile = java.io.File(cacheDir, "sample_preview.gif")
        dummyFile.writeBytes(ByteArray(4096) { 1 })
        org.junit.Assert.assertTrue(com.example.system.GifImageLoader.getDiskCacheSizeBytes(context) >= 4096L)
        val freed = com.example.system.GifImageLoader.clearExerciseCache(context)
        org.junit.Assert.assertTrue(freed >= 4096L)
        assertEquals(0L, com.example.system.GifImageLoader.getDiskCacheSizeBytes(context))

        // 3. Offline JSON Backup & Restore round-trip fidelity
        val sampleProfile = com.example.data.local.CalibrationProfileState(
            userFirstName = "Alex",
            biologicalSex = com.example.domain.BiologicalSex.MALE,
            age = 29,
            bodyweightKg = 81.5f,
            heightCm = 180.0f,
            experienceLevel = com.example.domain.ExperienceLevel.INTERMEDIATE,
            trainingEnvironment = com.example.data.local.TrainingEnvironment.HOME,
            permanentTrainingEnvironment = com.example.data.local.TrainingEnvironment.HOME,
            weeklyFrequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            coachPersona = com.example.domain.CoachPersona.BOXING_CORNER,
            coachVoiceGender = com.example.domain.CoachVoiceGender.MALE,
            alarmSoundSource = com.example.domain.AlarmSoundSource.PERSONA_SOUNDSCAPE,
            use24HourClock = true,
            appThemeMode = com.example.ui.theme.AppThemeMode.DARK,
            completedWorkoutsCount = 14,
            workoutHistory = listOf(
                com.example.domain.WorkoutHistoryRecord(
                    id = "hist_1",
                    dateIso = "2026-12-18",
                    epochMs = 1797600000000L,
                    title = "Day 1: Upper Push & Core",
                    durationMinutes = 32,
                    setsCompleted = 15,
                    estimatedKcal = 245
                )
            ),
            exerciseLastLogs = mapOf(
                "bench press" to com.example.domain.ExerciseLastLog(
                    normalizedKey = "bench press",
                    loadKg = 72.5f,
                    repsOrSeconds = 10,
                    isTimedSeconds = false,
                    dateIso = "2026-12-18"
                )
            ),
            challengeCompletedDays = mapOf("challenge_30d_abs" to setOf(1, 2, 3)),
            permanentExerciseSwaps = mapOf("burpees" to "Incline Mountain Climbers"),
            muscleDifficultyOverrides = mapOf("chest" to com.example.domain.ExperienceLevel.BEGINNER_JOINT_SAFE),
            muscleMasteryStreaks = mapOf("chest" to 4)
        )

        val exportedJson = com.example.data.ApexBackupManager.exportBackupJson(sampleProfile, 1797600000000L)
        val parsedResult = com.example.data.ApexBackupManager.parseBackupJson(exportedJson)
        org.junit.Assert.assertTrue("Backup JSON should parse cleanly", parsedResult.isSuccess)
        val restored = parsedResult.getOrThrow()
        assertEquals("Alex", restored.userFirstName)
        assertEquals(com.example.ui.theme.AppThemeMode.DARK, restored.appThemeMode)
        assertEquals(com.example.domain.CoachPersona.BOXING_CORNER, restored.coachPersona)
        assertEquals(com.example.data.local.TrainingEnvironment.HOME, restored.trainingEnvironment)
        assertEquals(true, restored.use24HourClock)
        assertEquals(14, restored.completedWorkoutsCount)
        assertEquals(1, restored.workoutHistory.size)
        assertEquals("Day 1: Upper Push & Core", restored.workoutHistory.first().title)
        assertEquals(1, restored.exerciseLastLogs.size)
        assertEquals(72.5f, restored.exerciseLastLogs.first().loadKg, 0.01f)
        assertEquals(setOf(1, 2, 3), restored.challengeCompletedDays["challenge_30d_abs"])
        assertEquals("Incline Mountain Climbers", restored.permanentExerciseSwaps["burpees"])
        assertEquals(com.example.domain.ExperienceLevel.BEGINNER_JOINT_SAFE, restored.muscleDifficultyOverrides["chest"])
        assertEquals(4, restored.muscleMasteryStreaks["chest"])

        // Invalid backup JSON is safely rejected
        org.junit.Assert.assertTrue(
            com.example.data.ApexBackupManager.parseBackupJson("""{"app":"OtherApp","schemaVersion":1}""").isFailure
        )
    }

    @Test
    fun `verify sprint 2 1rm ghost targets pr detection time reshaper plate calc and victory card`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        // 1. Epley Estimated 1RM math (80 kg x 10 = 80 * (1 + 10/30) = 106.67 -> rounded to 0.5 = 106.5 kg)
        assertEquals(
            106.5f,
            com.example.domain.WorkoutPerformanceEngine.computeEstimated1RmKg(80f, 10, false),
            0.01f
        )
        assertEquals(
            100f,
            com.example.domain.WorkoutPerformanceEngine.computeEstimated1RmKg(100f, 1, false),
            0.01f
        )
        assertEquals(
            0f,
            com.example.domain.WorkoutPerformanceEngine.computeEstimated1RmKg(0f, 15, false),
            0.01f
        )

        // 2. Beat-Last-Week Ghost Target advice (baseline vs progression)
        val firstBaseline = com.example.domain.WorkoutPerformanceEngine.buildGhostTargetAdvice(
            exerciseName = "Barbell Bench Press",
            lastLog = null,
            prRecord = null,
            useMetricUnits = true
        )
        org.junit.Assert.assertFalse(firstBaseline.hasHistory)

        val lastBenchLog = com.example.domain.ExerciseLastLog(
            normalizedKey = "barbell bench press",
            loadKg = 80f,
            repsOrSeconds = 8,
            isTimedSeconds = false,
            dateIso = "2026-12-10"
        )
        val ghostNext = com.example.domain.WorkoutPerformanceEngine.buildGhostTargetAdvice(
            exerciseName = "Barbell Bench Press",
            lastLog = lastBenchLog,
            prRecord = null,
            useMetricUnits = true
        )
        org.junit.Assert.assertTrue(ghostNext.hasHistory)
        org.junit.Assert.assertTrue(ghostNext.targetSummaryLabel.contains("9"))
        org.junit.Assert.assertNotNull(ghostNext.estimated1RmLabel)

        // 3. Real-time PR evaluation (first set = silent baseline, second heavier set = PR breakthrough)
        val (baselinePr, baselineEvent) = com.example.domain.WorkoutPerformanceEngine.evaluateSetForPr(
            exerciseName = "Barbell Bench Press",
            normalizedKey = "barbell bench press",
            weightKg = 80f,
            repsOrSeconds = 8,
            isTimedSeconds = false,
            dateIso = "2026-12-10",
            existingPr = null,
            useMetricUnits = true
        )
        org.junit.Assert.assertNotNull(baselinePr)
        org.junit.Assert.assertNull("First logged set establishes baseline without false PR spam", baselineEvent)

        val (updatedPr, prEvent) = com.example.domain.WorkoutPerformanceEngine.evaluateSetForPr(
            exerciseName = "Barbell Bench Press",
            normalizedKey = "barbell bench press",
            weightKg = 85f,
            repsOrSeconds = 8,
            isTimedSeconds = false,
            dateIso = "2026-12-18",
            existingPr = baselinePr,
            useMetricUnits = true
        )
        org.junit.Assert.assertNotNull(updatedPr)
        org.junit.Assert.assertNotNull(prEvent)
        assertEquals(85f, updatedPr!!.bestWeightKg, 0.01f)
        org.junit.Assert.assertTrue(prEvent!!.newBestLabel.contains("85 kg"))

        // ExercisePrRecord encode/decode & ApexBackupManager round-trip
        val decodedPr = com.example.domain.ExercisePrRecord.decode(updatedPr.encode())
        org.junit.Assert.assertNotNull(decodedPr)
        assertEquals(updatedPr.normalizedKey, decodedPr!!.normalizedKey)
        assertEquals(updatedPr.bestWeightKg, decodedPr.bestWeightKg, 0.01f)
        assertEquals(updatedPr.bestEstimated1RmKg, decodedPr.bestEstimated1RmKg, 0.01f)

        val prProfile = com.example.data.local.CalibrationProfileState(
            exercisePrRecords = mapOf(updatedPr.normalizedKey to updatedPr)
        )
        val prBackupJson = com.example.data.ApexBackupManager.exportBackupJson(prProfile, 1797600000000L)
        val restoredBundle = com.example.data.ApexBackupManager.parseBackupJson(prBackupJson).getOrThrow()
        assertEquals(1, restoredBundle.exercisePrRecords.size)
        assertEquals(85f, restoredBundle.exercisePrRecords.first().bestWeightKg, 0.01f)

        // 4. Persona PR Celebration Voice Lines across all 5 personas
        com.example.domain.CoachPersona.entries.forEach { persona ->
            val line = com.example.domain.CoachPersonaCatalog.prCelebrationLine(
                persona = persona,
                exerciseName = "Barbell Bench Press",
                newBestLabel = "85 kg × 8",
                userName = "Alex"
            )
            org.junit.Assert.assertTrue("PR line for $persona must be non-blank", line.isNotBlank())
            org.junit.Assert.assertTrue("PR line for $persona must mention exercise", line.contains("Barbell Bench Press"))
        }

        // 5. 15m / 30m / 45m Time-Budget Reshaper
        val sampleDayExercises = com.example.domain.CombatSplitCatalog.FOUR_DAY_SPLIT.first().exercises
        val express15 = com.example.domain.WorkoutPerformanceEngine.reshapeExercisesForBudget(
            sampleDayExercises,
            com.example.domain.WorkoutTimeBudget.EXPRESS_15
        )
        org.junit.Assert.assertTrue(express15.size <= 3)
        org.junit.Assert.assertTrue(express15.all { it.totalSets <= 2 })
        val focused30 = com.example.domain.WorkoutPerformanceEngine.reshapeExercisesForBudget(
            sampleDayExercises,
            com.example.domain.WorkoutTimeBudget.FOCUSED_30
        )
        org.junit.Assert.assertTrue(focused30.size <= 4)
        org.junit.Assert.assertTrue(focused30.all { it.totalSets <= 3 })

        // 6. Barbell Plate Calculator (Metric 100 kg on 20 kg bar = 40 kg/side -> 1x25 + 1x15; Imperial 135 lb on 45 lb bar -> 1x45)
        val metric100 = com.example.domain.WorkoutPerformanceEngine.calculateBarbellPlates(100f, 20f, true)
        assertEquals(100f, metric100.achievableTotal, 0.01f)
        assertEquals(40f, metric100.perSideLoad, 0.01f)
        assertEquals(listOf("25" to 1, "15" to 1), metric100.platesPerSide.map { it.spec.label to it.countPerSide })

        val imperial135 = com.example.domain.WorkoutPerformanceEngine.calculateBarbellPlates(135f, 45f, false)
        assertEquals(135f, imperial135.achievableTotal, 0.01f)
        assertEquals(listOf("45" to 1), imperial135.platesPerSide.map { it.spec.label to it.countPerSide })

        val rampSteps = com.example.domain.WorkoutPerformanceEngine.buildWarmupRamp(100f, 20f, true)
        assertEquals(3, rampSteps.size)
        org.junit.Assert.assertTrue(rampSteps[0].loadValue <= rampSteps[1].loadValue)
        org.junit.Assert.assertTrue(rampSteps[1].loadValue <= rampSteps[2].loadValue)

        // 7. Shareable Post-Workout Victory Card Bitmap & PNG export (zero storage permissions)
        val victorySummary = com.example.system.VictoryCardSummary(
            workoutTitle = "Upper Push & Core",
            durationMinutes = 30,
            setsCompleted = 14,
            estimatedKcal = 280,
            totalVolumeLabel = "5,420 kg",
            streakDays = 7,
            persona = com.example.domain.CoachPersona.MILITARY_DRILL,
            prEvents = listOf(prEvent)
        )
        val bmp = com.example.system.VictoryShareCardRenderer.renderVictoryBitmap(victorySummary)
        assertEquals(com.example.system.VictoryShareCardRenderer.CARD_WIDTH_PX, bmp.width)
        assertEquals(com.example.system.VictoryShareCardRenderer.CARD_HEIGHT_PX, bmp.height)
        bmp.recycle()

        val pngFile = com.example.system.VictoryShareCardRenderer.writeVictoryCardPng(context, victorySummary)
        org.junit.Assert.assertTrue("Victory PNG should exist", pngFile.exists())
        org.junit.Assert.assertTrue("Victory PNG should be > 1 KB", pngFile.length() > 1024L)
    }

    @Test
    fun `verify sprint 3 alarm missions muscle heatmap weekly report saved meals streak freeze and widget`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Wake-up Alarm Dismiss Missions (Math validation + SharedPrefs persistence)
        val challenge = com.example.domain.Sprint3IntelligenceEngine.generateWakeupMathChallenge(seed = 42L)
        org.junit.Assert.assertTrue("Math prompt should be non-blank", challenge.prompt.isNotBlank())
        org.junit.Assert.assertTrue(
            "Exact answer must pass",
            com.example.domain.Sprint3IntelligenceEngine.isValidMathAnswer(challenge, challenge.expectedAnswer.toString())
        )
        org.junit.Assert.assertFalse(
            "Wrong answer must fail",
            com.example.domain.Sprint3IntelligenceEngine.isValidMathAnswer(challenge, (challenge.expectedAnswer + 7).toString())
        )
        com.example.system.ApexNotificationScheduler.setAlarmDismissMissionInPrefs(
            context,
            com.example.domain.AlarmDismissMission.SHAKE_15
        )
        assertEquals(
            com.example.domain.AlarmDismissMission.SHAKE_15,
            com.example.system.ApexNotificationScheduler.getAlarmDismissMissionInPrefs(context)
        )
        com.example.system.ApexNotificationScheduler.setAlarmDismissMissionInPrefs(
            context,
            com.example.domain.AlarmDismissMission.MATH_SOLVE
        )
        assertEquals(
            com.example.domain.AlarmDismissMission.MATH_SOLVE,
            com.example.system.ApexNotificationScheduler.getAlarmDismissMissionInPrefs(context)
        )

        // 2. Muscle Recovery Heatmap (recent Chest/Push 4h ago -> Chest FATIGUED, Legs FRESH 100%)
        val nowMs = 1_797_600_000_000L
        val fourHoursAgoMs = nowMs - (4L * 3_600_000L)
        val recentChestWorkout = com.example.domain.WorkoutHistoryRecord(
            id = "w_chest_1",
            dateIso = "2026-12-18",
            epochMs = fourHoursAgoMs,
            title = "Upper Push Chest & Triceps",
            durationMinutes = 35,
            setsCompleted = 14,
            estimatedKcal = 290
        )
        val heatmap = com.example.domain.Sprint3IntelligenceEngine.computeMuscleRecoveryHeatmap(
            workoutHistory = listOf(recentChestWorkout),
            nowEpochMs = nowMs
        )
        assertEquals(com.example.domain.MuscleRecoveryZone.entries.size, heatmap.size)
        val chestStatus = heatmap.first { it.zone == com.example.domain.MuscleRecoveryZone.CHEST }
        val legsStatus = heatmap.first { it.zone == com.example.domain.MuscleRecoveryZone.LEGS }
        assertEquals(com.example.domain.RecoveryReadinessTier.FATIGUED, chestStatus.tier)
        org.junit.Assert.assertTrue("Chest recovery should be < 48% right after push day", chestStatus.recoveryPercent < 48)
        assertEquals(com.example.domain.RecoveryReadinessTier.FRESH, legsStatus.tier)
        assertEquals(100, legsStatus.recoveryPercent)

        // 3. Weekly Coach Report Card (4 sessions in 7 days on 4-day split -> Grade A/A+, non-blank verdict)
        val fourRecentSessions = (0 until 4).map { idx ->
            com.example.domain.WorkoutHistoryRecord(
                id = "w_$idx",
                dateIso = "2026-12-${15 + idx}",
                epochMs = nowMs - (idx.toLong() * 24L * 3_600_000L),
                title = "Upper Push",
                durationMinutes = 30,
                setsCompleted = 12,
                estimatedKcal = 260
            )
        }
        val customMeal = com.example.domain.SavedGoToMeal(
            id = "meal_1",
            name = "Chicken Rice Bowl",
            proteinGrams = 48,
            caloriesKcal = 540,
            mealSlot = "Lunch"
        )
        val reportProfile = com.example.data.local.CalibrationProfileState(
            userFirstName = "Jordan",
            coachPersona = com.example.domain.CoachPersona.MILITARY_DRILL,
            weeklyFrequency = com.example.domain.WeeklyFrequency.FOUR_DAYS,
            consumedProteinGrams = 155,
            workoutHistory = fourRecentSessions,
            alarmDismissMission = com.example.domain.AlarmDismissMission.SHAKE_15,
            savedGoToMeals = listOf(customMeal),
            lastStreakFreezeIso = "2026-12-16",
            streakFreezesUsedCount = 2
        )
        val reportCard = com.example.domain.Sprint3IntelligenceEngine.buildWeeklyCoachReportCard(
            profile = reportProfile,
            currentStreakDays = 6,
            dailyProteinFloorG = 150,
            nowEpochMs = nowMs
        )
        org.junit.Assert.assertTrue(
            "Expected A or A+ grade for hitting 4/4 weekly sessions + protein floor, got ${reportCard.grade}",
            reportCard.grade == "A+" || reportCard.grade == "A"
        )
        assertEquals(4, reportCard.sessionsCompleted7d)
        org.junit.Assert.assertTrue(reportCard.coachVerdict.contains("Jordan"))

        // 4. Protein Gap Helper + Saved Go-To Meal & Progress Photo encode/decode + Backup round-trip
        val gapSuggestions = com.example.domain.Sprint3IntelligenceEngine.buildProteinGapSuggestions(
            remainingProteinG = 35,
            remainingKcal = 400
        )
        assertEquals(3, gapSuggestions.size)
        org.junit.Assert.assertTrue(gapSuggestions.all { it.proteinGrams > 0 && it.title.isNotBlank() })

        val decodedMeal = com.example.domain.SavedGoToMeal.decode(customMeal.encode())
        org.junit.Assert.assertNotNull(decodedMeal)
        assertEquals(customMeal.name, decodedMeal!!.name)
        assertEquals(customMeal.proteinGrams, decodedMeal.proteinGrams)
        assertEquals(customMeal.caloriesKcal, decodedMeal.caloriesKcal)

        val photoEntry = com.example.domain.ProgressPhotoEntry(
            id = "photo_1",
            dateIso = "2026-12-18",
            filePath = "/tmp/progress_photos/check_in_1.jpg",
            weightKg = 78.4f,
            label = "Week 4 Check-in"
        )
        val decodedPhoto = com.example.domain.ProgressPhotoEntry.decode(photoEntry.encode())
        org.junit.Assert.assertNotNull(decodedPhoto)
        assertEquals(photoEntry.filePath, decodedPhoto!!.filePath)
        assertEquals(78.4f, decodedPhoto.weightKg, 0.05f)

        val backupJson = com.example.data.ApexBackupManager.exportBackupJson(reportProfile, nowMs)
        val restored = com.example.data.ApexBackupManager.parseBackupJson(backupJson).getOrThrow()
        assertEquals(com.example.domain.AlarmDismissMission.SHAKE_15, restored.alarmDismissMission)
        assertEquals(1, restored.savedGoToMeals.size)
        assertEquals("Chicken Rice Bowl", restored.savedGoToMeals.first().name)
        assertEquals("2026-12-16", restored.lastStreakFreezeIso)
        assertEquals(2, restored.streakFreezesUsedCount)

        // 5. Weekly Streak Freeze Shield cooldown logic
        org.junit.Assert.assertTrue(
            com.example.domain.Sprint3IntelligenceEngine.isWeeklyStreakFreezeAvailable(null, "2026-12-18")
        )
        org.junit.Assert.assertTrue(
            com.example.domain.Sprint3IntelligenceEngine.isWeeklyStreakFreezeAvailable("2026-12-10", "2026-12-18")
        )
        org.junit.Assert.assertFalse(
            com.example.domain.Sprint3IntelligenceEngine.isWeeklyStreakFreezeAvailable("2026-12-16", "2026-12-18")
        )
        assertEquals(
            5,
            com.example.domain.Sprint3IntelligenceEngine.daysUntilNextStreakFreeze("2026-12-16", "2026-12-18")
        )
        org.junit.Assert.assertTrue(
            com.example.domain.Sprint3IntelligenceEngine.isStreakProtectedToday("2026-12-18", "2026-12-18")
        )

        // 6. Native Home Screen Widget live snapshot & RemoteViews builder
        com.example.system.ApexNotificationScheduler.syncLiveCoachContextSnapshot(
            context = context,
            lastTrainedDateIso = "2026-12-17",
            todayFocusTitle = "Lower Strength & Core",
            coachTierTitle = "Apex Pro",
            targetProteinGrams = 165,
            consumedProteinGrams = 110,
            streakDays = 9,
            userFirstName = "Jordan"
        )
        val snapshot = com.example.system.ApexCoachWidgetProvider.readLiveSnapshot(context)
        assertEquals("Lower Strength & Core", snapshot.todayFocusTitle)
        assertEquals(9, snapshot.streakDays)
        assertEquals(110, snapshot.consumedProteinG)
        assertEquals(165, snapshot.targetProteinG)
        assertEquals("Jordan", snapshot.userFirstName)

        val remoteViews = com.example.system.ApexCoachWidgetProvider.buildRemoteViews(context, snapshot)
        org.junit.Assert.assertNotNull(remoteViews)
    }

    @Test
    fun `verify sprint 4 onboarding coach quotes billing v7 tiers paywall gates and smart post pr review policy`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Play Billing v7 SKU catalog & tier precedence (Lifetime > Yearly > Monthly > Free)
        assertEquals(
            com.example.domain.ApexPlanTier.FREE,
            com.example.domain.ApexMonetizationEngine.resolveHighestTier(emptyList())
        )
        assertEquals(
            com.example.domain.ApexPlanTier.PRO_MONTHLY,
            com.example.domain.ApexMonetizationEngine.resolveHighestTier(listOf("apex_pro_monthly"))
        )
        assertEquals(
            com.example.domain.ApexPlanTier.PRO_YEARLY,
            com.example.domain.ApexMonetizationEngine.resolveHighestTier(listOf("apex_pro_monthly", "apex_pro_yearly"))
        )
        assertEquals(
            com.example.domain.ApexPlanTier.PRO_LIFETIME,
            com.example.domain.ApexMonetizationEngine.resolveHighestTier(listOf("apex_pro_yearly", "apex_pro_lifetime"))
        )

        // 2. Freemium-vs-Pro Persona Gating + Personalized Onboarding Aha! Voice Quotes
        org.junit.Assert.assertTrue(
            com.example.domain.ApexMonetizationEngine.isPersonaUnlocked(
                com.example.domain.CoachPersona.MILITARY_DRILL,
                com.example.domain.ApexPlanTier.FREE
            )
        )
        org.junit.Assert.assertTrue(
            com.example.domain.ApexMonetizationEngine.isPersonaUnlocked(
                com.example.domain.CoachPersona.KIND_COACH,
                com.example.domain.ApexPlanTier.FREE
            )
        )
        org.junit.Assert.assertFalse(
            com.example.domain.ApexMonetizationEngine.isPersonaUnlocked(
                com.example.domain.CoachPersona.BOXING_CORNER,
                com.example.domain.ApexPlanTier.FREE
            )
        )
        org.junit.Assert.assertTrue(
            com.example.domain.ApexMonetizationEngine.isPersonaUnlocked(
                com.example.domain.CoachPersona.BOXING_CORNER,
                com.example.domain.ApexPlanTier.PRO_YEARLY
            )
        )
        com.example.domain.CoachPersona.entries.forEach { persona ->
            val quote = com.example.domain.ApexMonetizationEngine.onboardingPreviewQuote(persona, "Sam")
            org.junit.Assert.assertTrue("Onboarding quote for $persona must personalize athlete name", quote.contains("Sam"))
        }

        // 3. Smart Post-PR Google Play Review Trigger Policy
        val nowMs = 1_800_000_000_000L
        val tenDaysAgoMs = nowMs - (10L * 24L * 3_600_000L)
        val sixtyFiveDaysAgoMs = nowMs - (65L * 24L * 3_600_000L)

        // Blocks on Workout #1 with no PR
        org.junit.Assert.assertFalse(
            com.example.domain.SmartReviewPromptPolicy.shouldShowPostWorkoutReviewPrompt(
                prCountThisSession = 0,
                totalCompletedWorkouts = 1,
                activeStreakDays = 1,
                lastReviewPromptEpochMs = 0L,
                reviewPromptCount = 0,
                nowEpochMs = nowMs
            )
        )
        // Triggers immediately on a PR breakthrough
        org.junit.Assert.assertTrue(
            com.example.domain.SmartReviewPromptPolicy.shouldShowPostWorkoutReviewPrompt(
                prCountThisSession = 1,
                totalCompletedWorkouts = 1,
                activeStreakDays = 1,
                lastReviewPromptEpochMs = 0L,
                reviewPromptCount = 0,
                nowEpochMs = nowMs
            )
        )
        // Enforces 60-day cooldown
        org.junit.Assert.assertFalse(
            com.example.domain.SmartReviewPromptPolicy.shouldShowPostWorkoutReviewPrompt(
                prCountThisSession = 2,
                totalCompletedWorkouts = 10,
                activeStreakDays = 7,
                lastReviewPromptEpochMs = tenDaysAgoMs,
                reviewPromptCount = 1,
                nowEpochMs = nowMs
            )
        )
        // Re-eligible after 60+ days if under lifetime cap
        org.junit.Assert.assertTrue(
            com.example.domain.SmartReviewPromptPolicy.shouldShowPostWorkoutReviewPrompt(
                prCountThisSession = 0,
                totalCompletedWorkouts = 12,
                activeStreakDays = 5,
                lastReviewPromptEpochMs = sixtyFiveDaysAgoMs,
                reviewPromptCount = 1,
                nowEpochMs = nowMs
            )
        )
        // Respects max 2 lifetime prompts forever
        org.junit.Assert.assertFalse(
            com.example.domain.SmartReviewPromptPolicy.shouldShowPostWorkoutReviewPrompt(
                prCountThisSession = 3,
                totalCompletedWorkouts = 30,
                activeStreakDays = 14,
                lastReviewPromptEpochMs = sixtyFiveDaysAgoMs,
                reviewPromptCount = 2,
                nowEpochMs = nowMs
            )
        )

        // 4. ApexBillingManager safe Robolectric init + 3 fallback Play SKUs
        val billingManager = com.example.system.ApexBillingManager(context) {}
        val initialOffers = billingManager.billingState.value.offers
        assertEquals(3, initialOffers.size)
        org.junit.Assert.assertTrue(initialOffers[com.example.domain.ApexBillingPlanOption.YEARLY]!!.hasFreeTrialOffer)
        org.junit.Assert.assertFalse(initialOffers[com.example.domain.ApexBillingPlanOption.LIFETIME]!!.hasFreeTrialOffer)
        billingManager.endConnection()
    }

    @Test
    fun `verify sprint 5 play store policy compliance manifest permissions metadata widget export and billing skus`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Play Store App Title Policy Compliance (<= 30 chars, no buzzwords, no ALL CAPS, no emojis)
        val appName = context.getString(R.string.app_name)
        assertEquals("Apex Coach", appName)
        org.junit.Assert.assertTrue("App name must be <= 30 chars", appName.length <= 30)
        org.junit.Assert.assertNotEquals("App name must not be ALL CAPS", appName.uppercase(), appName)
        val forbiddenBuzzwords = listOf("free", "best", "#1", "top", "download now")
        org.junit.Assert.assertTrue(
            "App name must not contain promotional buzzwords",
            forbiddenBuzzwords.none { it in appName.lowercase() }
        )
        org.junit.Assert.assertTrue(
            "Widget description string must be populated",
            context.getString(R.string.widget_apex_description).isNotBlank()
        )

        // 2. Manifest Permission Hygiene Audit (Zero broad storage or restricted Play permissions)
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS or
                android.content.pm.PackageManager.GET_RECEIVERS or
                android.content.pm.PackageManager.GET_SERVICES
        )
        val requestedPerms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        val prohibitedPermissions = setOf(
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.USE_EXACT_ALARM",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.QUERY_ALL_PACKAGES",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.ACCESS_BACKGROUND_LOCATION"
        )
        val foundProhibited = requestedPerms.intersect(prohibitedPermissions)
        org.junit.Assert.assertTrue(
            "Prohibited Play Store permissions detected: $foundProhibited",
            foundProhibited.isEmpty()
        )
        org.junit.Assert.assertTrue(
            "POST_NOTIFICATIONS must be declared",
            "android.permission.POST_NOTIFICATIONS" in requestedPerms
        )
        org.junit.Assert.assertTrue(
            "SCHEDULE_EXACT_ALARM must be declared",
            "android.permission.SCHEDULE_EXACT_ALARM" in requestedPerms
        )
        org.junit.Assert.assertTrue(
            "FOREGROUND_SERVICE_MEDIA_PLAYBACK must be declared",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" in requestedPerms
        )

        // 3. Home Screen Widget Receiver MUST be exported=true so Android launcher can send APPWIDGET_UPDATE
        val widgetReceiver = pkgInfo.receivers?.firstOrNull {
            it.name.endsWith("ApexCoachWidgetProvider")
        }
        org.junit.Assert.assertNotNull("ApexCoachWidgetProvider must be registered in manifest", widgetReceiver)
        org.junit.Assert.assertTrue("ApexCoachWidgetProvider must be exported=true", widgetReceiver!!.exported)

        // 4. WorkoutAlarmService must be registered with mediaPlayback foreground service type
        val alarmService = pkgInfo.services?.firstOrNull {
            it.name.endsWith("WorkoutAlarmService")
        }
        org.junit.Assert.assertNotNull("WorkoutAlarmService must be registered in manifest", alarmService)
        org.junit.Assert.assertFalse("WorkoutAlarmService should stay exported=false", alarmService!!.exported)

        // 5. Google Play Console Billing SKU format audit (lowercase alphanumeric + underscores only)
        val skuRegex = Regex("^[a-z0-9_]+$")
        com.example.domain.ApexBillingPlanOption.entries.forEach { option ->
            org.junit.Assert.assertTrue(
                "Invalid Play Console SKU format: ${option.productId}",
                skuRegex.matches(option.productId)
            )
        }
    }

    @Test
    fun preLaunchQaFixes_proPaywallGatingFemalePhotoAndDarkModeOnboarding() {
        // 1. Pro Entitlement Logic: Free tier unlocks Tap-to-Dismiss + Military/Kind only
        org.junit.Assert.assertTrue(
            com.example.domain.ApexMonetizationEngine.isAlarmMissionUnlocked(
                com.example.domain.AlarmDismissMission.STANDARD_TAP,
                com.example.domain.ApexPlanTier.FREE
            )
        )
        org.junit.Assert.assertFalse(
            com.example.domain.ApexMonetizationEngine.isAlarmMissionUnlocked(
                com.example.domain.AlarmDismissMission.SHAKE_15,
                com.example.domain.ApexPlanTier.FREE
            )
        )
        org.junit.Assert.assertTrue(
            com.example.domain.ApexMonetizationEngine.isAlarmMissionUnlocked(
                com.example.domain.AlarmDismissMission.MATH_SOLVE,
                com.example.domain.ApexPlanTier.PRO_LIFETIME
            )
        )
        org.junit.Assert.assertEquals(
            com.example.domain.CoachPersona.MILITARY_DRILL,
            com.example.domain.ApexMonetizationEngine.fallbackFreePersona(
                com.example.domain.CoachPersona.BOXING_CORNER
            )
        )
        org.junit.Assert.assertEquals(
            com.example.domain.CoachPersona.KIND_COACH,
            com.example.domain.ApexMonetizationEngine.fallbackFreePersona(
                com.example.domain.CoachPersona.KIND_COACH
            )
        )

        // 2. Female Step 2 Starting Body resolves to the new photorealistic v3 studio lineup
        val femaleStartRes = com.example.ui.components.PhysiqueSheetSlicer.resolveSheetResId(
            sex = com.example.domain.BiologicalSex.FEMALE,
            isStartingLineup = true
        )
        org.junit.Assert.assertEquals(R.drawable.img_female_start_v3_1797626285074, femaleStartRes)

        // 3. Settings Pro Gating UI: Free user tapping Pro Persona triggers Paywall instead of activating
        var unlockedPersonaCalls = 0
        var openedGate: com.example.domain.ApexProFeatureGate? = null
        val freeProfile = com.example.data.local.CalibrationProfileState(
            biologicalSex = com.example.domain.BiologicalSex.FEMALE,
            apexPlanTier = com.example.domain.ApexPlanTier.FREE,
            coachPersona = com.example.domain.CoachPersona.MILITARY_DRILL,
            loudAlarmModeEnabled = true,
            appThemeMode = com.example.ui.theme.AppThemeMode.DARK
        )

        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme(themeMode = com.example.ui.theme.AppThemeMode.DARK) {
                com.example.ui.screens.PlanCalibrationHubScreen(
                    uiState = com.example.ui.ApexUiState(profile = freeProfile),
                    initialTab = 0,
                    onUpdateBiometrics = { _, _, _ -> },
                    onSelectBiologicalSex = {},
                    onSelectCurrentBracket = {},
                    onSelectGoalBracket = {},
                    onUpdateSelectedShapeCardIds = { _, _ -> },
                    onSelectWeeklyFrequency = {},
                    onSelectTrainingEnvironment = {},
                    onSelectExperienceLevel = {},
                    onToggleBackgroundAlarms = {},
                    onSetCoachPersona = { unlockedPersonaCalls += 1 },
                    onOpenProPaywallForFeature = { gate -> openedGate = gate },
                    onTestCheckpointAlarm = {},
                    onRerunFullOnboardingWizard = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("persona_card_boxing_corner"))
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        org.junit.Assert.assertEquals(
            "Free user tapping Pro persona must NOT silently activate it",
            0,
            unlockedPersonaCalls
        )
        org.junit.Assert.assertEquals(
            com.example.domain.ApexProFeatureGate.PREMIUM_COACH_PERSONAS,
            openedGate
        )
        // Verify locked Pro persona has NO Listen button and instead exposes Locked button opening paywall
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_preview_persona_boxing_corner"))
            .assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("btn_locked_persona_boxing_corner"))
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        org.junit.Assert.assertEquals(
            com.example.domain.ApexProFeatureGate.PREMIUM_COACH_PERSONAS,
            openedGate
        )
    }

    @Test
    fun strictProVoiceLock_onboardingBlocksFreeUsersFromListeningOrSelectingProPersonas() {
        val selectedLog = mutableListOf<com.example.domain.CoachPersona>()
        val previewLog = mutableListOf<com.example.domain.CoachPersona>()

        composeTestRule.setContent {
            com.example.ui.theme.ApexProtocolTheme(themeMode = com.example.ui.theme.AppThemeMode.DARK) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())
                ) {
                    com.example.ui.components.OnboardingCoachAhaStep(
                        userFirstName = "Jordan",
                        selectedPersona = com.example.domain.CoachPersona.MILITARY_DRILL,
                        selectedVoiceGender = com.example.domain.CoachVoiceGender.AUTO,
                        onSelectPersona = { selectedLog += it },
                        onSelectVoiceGender = {},
                        onPreviewPersonaVoice = { persona, _ -> previewLog += persona },
                        isProUnlocked = false
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // During Free onboarding, locked Pro personas MUST NOT appear at all (zero paywall/lock friction)
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("onboarding_persona_boxing_corner"))
            .assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("onboarding_persona_tough_love"))
            .assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("onboarding_persona_warrior_arc"))
            .assertDoesNotExist()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("banner_onboarding_pro_persona_locked"))
            .assertDoesNotExist()

        // Available free coaches (Direct Coach + Calm & Supportive) work cleanly and smoothly
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("onboarding_persona_military_drill"))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNode(androidx.compose.ui.test.hasTestTag("onboarding_persona_kind_coach"))
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        org.junit.Assert.assertEquals(
            listOf(com.example.domain.CoachPersona.KIND_COACH),
            selectedLog
        )
        org.junit.Assert.assertEquals(
            listOf(com.example.domain.CoachPersona.KIND_COACH),
            previewLog
        )
    }
}
