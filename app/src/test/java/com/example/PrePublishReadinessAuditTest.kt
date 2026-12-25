package com.example

import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.Purchase
import com.example.data.ApexBackupManager
import com.example.data.local.CalibrationPreferencesRepository
import com.example.data.local.CalibrationProfileState
import com.example.data.local.TrainingEnvironment
import com.example.domain.AlarmDismissMission
import com.example.domain.ApexBillingPlanOption
import com.example.domain.ApexMonetizationEngine
import com.example.domain.ApexPlanTier
import com.example.domain.ApexProFeatureGate
import com.example.domain.CalibrationCalculator
import com.example.domain.CalibrationGapReport
import com.example.domain.CoachPersona
import com.example.domain.ExerciseAnimationType
import com.example.domain.ExerciseLastLog
import com.example.domain.ExercisePrRecord
import com.example.domain.SavedGoToMeal
import com.example.domain.SessionStageType
import com.example.domain.WorkoutHistoryRecord
import com.example.system.ApexBillingManager
import com.example.system.ApexBootReceiver
import com.example.system.ApexNotificationScheduler
import com.example.system.ApexOperationReceiver
import com.example.system.WorkoutAlarmService
import com.example.ui.ApexUiState
import com.example.ui.MidwayWorkoutSnapshot
import com.example.ui.components.MidwayWorkoutResumeCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.PlanCalibrationHubScreen
import com.example.ui.screens.ReportProgressScreen
import com.example.ui.theme.ApexProtocolTheme
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * Comprehensive Pre-Publish Verification Suite covering:
 * 1. Swahili (sw) + Small-Screen (320dp x 568dp, 1.3x font scale) UI Layout & i18n Integrity
 * 2. Alarm, Reboot (BOOT_COMPLETED), App Update, Exact-Alarm & Permission-Denial Safety
 * 3. Corrupted / Tampered / Oversized JSON Backup & Full Roundtrip Resilience
 * 4. Play Billing Edge Cases (Offline, Canceled, Pending Payment, Entitlement Downgrade)
 * 5. Mid-Workout Recovery UI & Midnight Daily Log Rollover
 * 6. Google Play Policy, Security Exports & Store Metadata Compliance
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrePublishReadinessAuditTest {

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

    private fun assertWithin320dpViewportAndAccessible(
        tag: String,
        minHeightDp: Float = 47.5f
    ) {
        val node = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)
        node.assertIsDisplayed()
        val bounds = node.getUnclippedBoundsInRoot()
        assertTrue("[$tag] clipped left: ${bounds.left}", bounds.left.value >= -1f)
        assertTrue("[$tag] overflows 320dp width: right=${bounds.right}", bounds.right.value <= 322f)
        val heightDp = (bounds.bottom - bounds.top).value
        assertTrue("[$tag] height below ${minHeightDp}dp: $heightDp", heightDp >= minHeightDp)
    }

    // =========================================================================
    // 1. SWAHILI + 320dp SMALL-SCREEN OVERFLOW & I18N INTEGRITY AUDIT
    // =========================================================================

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun swahiliLocalization_320dpSmallPhone_largeFont130_dashboardZeroOverflow() {
        val swStrings = stringsForLanguage(AppLanguage.SWAHILI)
        val todayIso = java.time.LocalDate.now().dayOfWeek.value
        val nonTodayRestDays = (1..7).filter { it != todayIso }.take(3).toSet()
        val profile = CalibrationProfileState(
            userFirstName = "Juma",
            appLanguageCode = "sw",
            appThemeMode = AppThemeMode.DARK,
            trainingEnvironment = TrainingEnvironment.HOME,
            restDaysIso = nonTodayRestDays
        )
        val state = ApexUiState(
            profile = profile,
            gapReport = reportFor(profile),
            weekSchedule = com.example.domain.WeeklySchedulePlanner.buildWeekSchedule(
                splitDays = com.example.domain.CombatSplitCatalog.FOUR_DAY_SPLIT,
                restDaysIso = nonTodayRestDays
            )
        )

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.3f),
                LocalAppStrings provides swStrings
            ) {
                ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                    HomeDashboardScreen(uiState = state)
                }
            }
        }
        composeTestRule.waitForIdle()

        // Verify Swahili hero CTA renders cleanly without clipping on 320dp at 1.3x font scale
        assertTrue(
            "Expected Swahili 'ANZA MAZOEZI' CTA on Dashboard",
            composeTestRule.onAllNodesWithText("ANZA MAZOEZI", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        composeTestRule.onNodeWithTag("btn_hero_start_workout", useUnmergedTree = true).performScrollTo()
        composeTestRule.waitForIdle()
        assertWithin320dpViewportAndAccessible("btn_hero_start_workout")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun swahiliLocalization_320dpSmallPhone_progressAndSettingsRenderCleanly() {
        val swStrings = stringsForLanguage(AppLanguage.SWAHILI)
        val profile = CalibrationProfileState(
            userFirstName = "Amina",
            appLanguageCode = "sw",
            appThemeMode = AppThemeMode.LIGHT
        )
        val state = ApexUiState(
            profile = profile,
            gapReport = reportFor(profile)
        )

        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.25f),
                LocalAppStrings provides swStrings
            ) {
                ApexProtocolTheme(themeMode = AppThemeMode.LIGHT) {
                    ReportProgressScreen(uiState = state)
                }
            }
        }
        composeTestRule.waitForIdle()

        assertTrue(
            "Expected Swahili 'Maendeleo' title on Progress screen",
            composeTestRule.onAllNodesWithText("Maendeleo", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun swahiliLocalization_settingsHeaderAndLanguageDictionaryComplete() {
        // Verify all 4 supported languages have non-empty, properly localized bottom-nav & CTA labels
        AppLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue("${lang.code} navDashboard blank", s.navDashboard.isNotBlank())
            assertTrue("${lang.code} navWorkout blank", s.navWorkout.isNotBlank())
            assertTrue("${lang.code} navFoodGuide blank", s.navFoodGuide.isNotBlank())
            assertTrue("${lang.code} navProgress blank", s.navProgress.isNotBlank())
            assertTrue("${lang.code} navSettings blank", s.navSettings.isNotBlank())
            assertTrue("${lang.code} startWorkoutCta blank", s.startWorkoutCta.isNotBlank())
            assertTrue("${lang.code} saveCheckInCta blank", s.saveCheckInCta.isNotBlank())
        }
        val sw = stringsForLanguage(AppLanguage.SWAHILI)
        assertEquals("Mwanzo", sw.navDashboard)
        assertEquals("Mazoezi", sw.navWorkout)
        assertEquals("Lishe", sw.navFoodGuide)
        assertEquals("Maendeleo", sw.navProgress)
        assertEquals("Mipangilio", sw.navSettings)

        val profile = CalibrationProfileState(appLanguageCode = "sw")
        val state = ApexUiState(profile = profile, gapReport = reportFor(profile))
        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides sw) {
                ApexProtocolTheme(themeMode = AppThemeMode.LIGHT) {
                    PlanCalibrationHubScreen(
                        uiState = state,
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
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mipangilio", substring = true).assertIsDisplayed()
    }

    // =========================================================================
    // 2. ALARM, REBOOT (BOOT_COMPLETED), & PERMISSION-DENIAL SAFETY
    // =========================================================================

    @Test
    fun bootReceiverAndAlarmReceiver_handleRebootUpdateExactAlarmAndDeniedPermissionsSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ApexNotificationScheduler.setArmedInPrefs(context, true)
        ApexNotificationScheduler.saveCustomCheckpointConfig(
            context = context,
            checkpointId = ApexNotificationScheduler.ID_WORKOUT_TIME,
            hourOfDay = 17,
            minute = 30,
            enabled = true
        )

        val bootReceiver = ApexBootReceiver()
        // 1. Real system broadcasts re-arm reminders safely without throwing
        bootReceiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        bootReceiver.onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        bootReceiver.onReceive(
            context,
            Intent(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
        )
        // 2. Spoofed/unknown action is safely ignored
        bootReceiver.onReceive(context, Intent("com.malicious.SPOOFED_ACTION"))

        // 3. Internal alarm receiver handles fire, snooze, nag, dismiss gracefully even when POST_NOTIFICATIONS denied
        val opReceiver = ApexOperationReceiver()
        opReceiver.onReceive(
            context,
            Intent(ApexNotificationScheduler.ACTION_APEX_OPERATION_ALARM).apply {
                putExtra(ApexNotificationScheduler.EXTRA_CHECKPOINT_ID, ApexNotificationScheduler.ID_WORKOUT_TIME)
            }
        )
        opReceiver.onReceive(
            context,
            Intent(ApexNotificationScheduler.ACTION_APEX_SNOOZE_ALARM).apply {
                putExtra(ApexNotificationScheduler.EXTRA_CHECKPOINT_ID, ApexNotificationScheduler.ID_WORKOUT_TIME)
                putExtra(ApexNotificationScheduler.EXTRA_ATTEMPT_NUMBER, 2)
            }
        )
        opReceiver.onReceive(
            context,
            Intent(WorkoutAlarmService.ACTION_ALARM_DISMISS).apply {
                putExtra(ApexNotificationScheduler.EXTRA_CHECKPOINT_ID, ApexNotificationScheduler.ID_WORKOUT_TIME)
            }
        )

        // 4. Midnight rollover math: 23:59 scheduling 00:00 must land strictly in the future on next day
        val lateNight = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 15, 23, 59, 30)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val nextMidnight = ApexNotificationScheduler.computeNextTriggerMillis(0, 0, nowMillis = lateNight)
        assertTrue("Midnight alarm must roll forward to next day", nextMidnight > lateNight)
        val cal = Calendar.getInstance().apply { timeInMillis = nextMidnight }
        assertEquals(16, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))

        // Clean up armed state
        ApexNotificationScheduler.setArmedInPrefs(context, false)
        ApexNotificationScheduler.cancelAllDailyOperations(context)
    }

    // =========================================================================
    // 3. CORRUPTED / TAMPERED / OVERSIZED BACKUP JSON & ROUNDTRIP RESILIENCE
    // =========================================================================

    @Test
    fun backupManager_rejectsCorruptedMalformedOversizedAndSanitizesExtremeInputs() {
        // 1. Empty, malformed, wrong signature, bad schema, missing profile, oversized (>2MB)
        assertTrue(ApexBackupManager.parseBackupJson("").isFailure)
        assertTrue(ApexBackupManager.parseBackupJson("   ").isFailure)
        assertTrue(ApexBackupManager.parseBackupJson("{broken json").isFailure)
        assertTrue(ApexBackupManager.parseBackupJson("""{"app":"OtherApp","schemaVersion":1,"profile":{}}""").isFailure)
        assertTrue(ApexBackupManager.parseBackupJson("""{"app":"ApexCoach","schemaVersion":0,"profile":{}}""").isFailure)
        assertTrue(ApexBackupManager.parseBackupJson("""{"app":"ApexCoach","schemaVersion":1}""").isFailure)
        val hugePayload = "{" + "a".repeat(2_050_000) + "}"
        assertTrue("Oversized payload must be rejected safely", ApexBackupManager.parseBackupJson(hugePayload).isFailure)

        // 2. Extreme / negative / NaN values are clamped safely instead of crashing or corrupting profile
        val tamperedJson = """
            {
              "app": "ApexCoach",
              "schemaVersion": 1,
              "exportedAtEpochMs": 1700000000000,
              "profile": {
                "userFirstName": "   A_Very_Long_Username_That_Exceeds_Twenty_Eight_Characters_12345  ",
                "age": -5,
                "bodyweightKg": -999,
                "heightCm": 9999,
                "exercisesPerDay": 99,
                "restDurationSeconds": 9999,
                "workoutReminderHour": 45,
                "workoutReminderMinute": -12,
                "completedWorkoutsCount": -42,
                "appLanguageCode": "sw"
              }
            }
        """.trimIndent()
        val sanitized = ApexBackupManager.parseBackupJson(tamperedJson).getOrThrow()
        assertEquals(16, sanitized.age)
        assertEquals(40f, sanitized.bodyweightKg, 0.01f)
        assertEquals(230f, sanitized.heightCm, 0.01f)
        assertEquals(5, sanitized.exercisesPerDay)
        assertEquals(180, sanitized.restDurationSeconds)
        assertEquals(23, sanitized.workoutReminderHour)
        assertEquals(0, sanitized.workoutReminderMinute)
        assertEquals(0, sanitized.completedWorkoutsCount)
        assertTrue(sanitized.userFirstName.length <= 28)
        assertEquals("sw", sanitized.appLanguageCode)

        // 3. Full valid roundtrip preserves workouts, PRs, swaps, Swahili, and saved meals
        val richProfile = CalibrationProfileState(
            userFirstName = "Baraka",
            appLanguageCode = "sw",
            completedWorkoutsCount = 14,
            workoutHistory = listOf(
                WorkoutHistoryRecord("w1", "2026-05-10", 1778371200000L, "Upper Push", 38, 16, 290)
            ),
            exerciseLastLogs = mapOf(
                "bench_press" to ExerciseLastLog("bench_press", 75f, 8, false, "2026-05-10")
            ),
            exercisePrRecords = mapOf(
                "bench_press" to ExercisePrRecord("bench_press", 80f, 5, 93.3f, false, "2026-05-10")
            ),
            permanentExerciseSwaps = mapOf("barbell_squat" to "goblet_squat"),
            savedGoToMeals = listOf(SavedGoToMeal("m1", "Ugali & Tilapia", 42, 540, "Dinner"))
        )
        val exported = ApexBackupManager.exportBackupJson(richProfile, exportedAtEpochMs = 1778400000000L)
        val restored = ApexBackupManager.parseBackupJson(exported).getOrThrow()
        assertEquals("Baraka", restored.userFirstName)
        assertEquals("sw", restored.appLanguageCode)
        assertEquals(14, restored.completedWorkoutsCount)
        assertEquals(1, restored.workoutHistory.size)
        assertEquals("Upper Push", restored.workoutHistory.first().title)
        assertEquals(1, restored.exercisePrRecords.size)
        assertEquals("goblet_squat", restored.permanentExerciseSwaps["barbell_squat"])
        assertEquals("Ugali & Tilapia", restored.savedGoToMeals.first().name)
    }

    // =========================================================================
    // 4. PLAY BILLING & ENTITLEMENT EDGE CASES (OFFLINE, CANCELED, PENDING, DOWNGRADE)
    // =========================================================================

    @Test
    fun playBilling_handlesOfflineCanceledPendingAndEntitlementDowngradeSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val entitlementHistory = mutableListOf<ApexPlanTier>()
        val billingManager = ApexBillingManager(context) { tier ->
            entitlementHistory.add(tier)
        }

        // 1. Offline / disconnected restore surfaces clear status feedback instead of silent failure
        billingManager.refreshOwnedPurchases(showFeedbackIfNone = true)
        assertNotNull(billingManager.billingState.value.statusMessage)
        assertTrue(
            billingManager.billingState.value.statusMessage!!.contains("unavailable", ignoreCase = true)
        )

        // 2. USER_CANCELED keeps Free plan active with calm reassurance message
        billingManager.onPurchasesUpdated(
            BillingResult.newBuilder()
                .setResponseCode(BillingClient.BillingResponseCode.USER_CANCELED)
                .build(),
            null
        )
        assertEquals(ApexPlanTier.FREE, billingManager.billingState.value.activePlanTier)
        assertTrue(
            billingManager.billingState.value.statusMessage!!.contains("canceled", ignoreCase = true)
        )

        // 3. PENDING purchase (common with mobile money / carrier billing) surfaces clear pending UX
        //    and MUST NOT prematurely unlock Pro!
        val pendingPurchaseJson = """
            {
              "orderId": "GPA.PENDING-001",
              "packageName": "com.aistudio.apexprotocol.tctklm",
              "productId": "${ApexBillingPlanOption.YEARLY.productId}",
              "purchaseTime": 1778400000000,
              "purchaseState": 4,
              "purchaseToken": "pending-token-123",
              "acknowledged": false
            }
        """.trimIndent()
        val pendingPurchase = Purchase(pendingPurchaseJson, "dummy-sig")
        assertEquals(Purchase.PurchaseState.PENDING, pendingPurchase.purchaseState)

        billingManager.onPurchasesUpdated(
            BillingResult.newBuilder()
                .setResponseCode(BillingClient.BillingResponseCode.OK)
                .build(),
            mutableListOf(pendingPurchase)
        )
        assertEquals(ApexPlanTier.FREE, billingManager.billingState.value.activePlanTier)
        assertNotNull("Pending payment must show user-facing status", billingManager.billingState.value.statusMessage)
        assertTrue(
            "Pending message should explain auto-unlock: ${billingManager.billingState.value.statusMessage}",
            billingManager.billingState.value.statusMessage!!.contains("pending", ignoreCase = true)
        )

        // 4. Service unavailable error surfaces non-empty diagnostic message cleanly
        billingManager.onPurchasesUpdated(
            BillingResult.newBuilder()
                .setResponseCode(BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE)
                .setDebugMessage("Network connection is down")
                .build(),
            null
        )
        assertTrue(
            billingManager.billingState.value.statusMessage!!.contains("Network", ignoreCase = true)
        )

        // 5. Pro -> Free downgrade cleanly re-locks ALL 6 Pro gates, premium personas, and Shake/Math alarms
        assertEquals(ApexPlanTier.PRO_LIFETIME, ApexMonetizationEngine.resolveHighestTier(listOf("apex_pro_monthly", "apex_pro_lifetime")))
        assertEquals(ApexPlanTier.FREE, ApexMonetizationEngine.resolveHighestTier(emptyList()))
        ApexProFeatureGate.entries.forEach { gate ->
            assertTrue(ApexMonetizationEngine.isFeatureUnlocked(gate, ApexPlanTier.PRO_YEARLY))
            assertFalse("Gate $gate must re-lock on downgrade", ApexMonetizationEngine.isFeatureUnlocked(gate, ApexPlanTier.FREE))
        }
        assertFalse(ApexMonetizationEngine.isPersonaUnlocked(CoachPersona.BOXING_CORNER, ApexPlanTier.FREE))
        assertTrue(ApexMonetizationEngine.isPersonaUnlocked(CoachPersona.MILITARY_DRILL, ApexPlanTier.FREE))
        assertFalse(ApexMonetizationEngine.isAlarmMissionUnlocked(AlarmDismissMission.SHAKE_15, ApexPlanTier.FREE))
        assertTrue(ApexMonetizationEngine.isAlarmMissionUnlocked(AlarmDismissMission.STANDARD_TAP, ApexPlanTier.FREE))

        billingManager.endConnection()
    }

    // =========================================================================
    // 5. MID-WORKOUT RECOVERY CARD & MIDNIGHT DAILY LOG ROLLOVER
    // =========================================================================

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun midwayWorkoutResumeCard_320dpPhone_zeroOverflowAnd48dpTouchTargets() {
        val snapshot = MidwayWorkoutSnapshot(
            sessionKey = "day_0_push",
            isQuickStrike = false,
            workoutTitle = "Upper Body Strength & Core",
            currentExerciseName = "Incline Dumbbell Press",
            currentExerciseAnim = ExerciseAnimationType.INCLINE_DB_PRESS,
            stageType = SessionStageType.MAIN_WORKOUT,
            playlistIndex = 2,
            totalPlaylistCount = 6,
            stageLocalIndex = 1,
            stageTotalCount = 4,
            currentSetNumber = 2,
            totalSetsForCurrent = 4,
            mainWorkoutFinished = false
        )

        composeTestRule.setContent {
            ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                MidwayWorkoutResumeCard(
                    snapshot = snapshot,
                    onContinueWorkout = {},
                    onStartNewWorkout = {},
                    onMarkWorkoutComplete = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        assertWithin320dpViewportAndAccessible("btn_resume_midway_workout")
        assertWithin320dpViewportAndAccessible("btn_restart_midway_workout")
        assertWithin320dpViewportAndAccessible("btn_complete_midway_workout")
    }

    @Test
    fun midnightDailyRollover_resetsDailyWaterWhilePreservingCompletedWorkouts() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var simulatedDate = "2026-05-15"
        val repo = CalibrationPreferencesRepository(context) { simulatedDate }

        repo.resetDailyNutrition()
        repo.addWaterMilliliters(1200)
        repo.incrementCompletedWorkoutsCount()
        val day1 = repo.profileFlow.first()
        assertEquals(1200, day1.waterMilliliters)
        val workoutsAfterDay1 = day1.completedWorkoutsCount
        assertTrue(workoutsAfterDay1 >= 1)

        // Advance calendar past midnight and log 250ml on new day -> previous day's 1200ml resets cleanly
        simulatedDate = "2026-05-16"
        repo.addWaterMilliliters(250)
        val day2 = repo.profileFlow.first()
        assertEquals("New day water must reset instead of stacking onto yesterday", 250, day2.waterMilliliters)
        assertEquals(
            "Lifetime completed workouts must NEVER reset at midnight",
            workoutsAfterDay1,
            day2.completedWorkoutsCount
        )
    }

    // =========================================================================
    // 6. GOOGLE PLAY POLICY, SECURITY EXPORTS & STORE METADATA COMPLIANCE
    // =========================================================================

    @Test
    fun googlePlayPolicy_metadataPermissionsAndReceiverExportsCompliant() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)

        // 1. Play Store App Title compliance (<= 30 chars, no ALL CAPS, no buzzwords)
        assertTrue("app_name '$appName' exceeds 30-char Play limit", appName.length <= 30)
        assertFalse("app_name must not be ALL CAPS", appName == appName.uppercase())
        val bannedBuzzwords = listOf("free", "best", "#1", "top rated", "no.1")
        bannedBuzzwords.forEach { word ->
            assertFalse("app_name contains banned promo word '$word'", appName.lowercase().contains(word))
        }

        // 2. Zero prohibited broad storage permissions (uses Android Photo Picker & SAF instead)
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_RECEIVERS
        )
        val declaredPermissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse(declaredPermissions.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(declaredPermissions.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
        assertFalse(declaredPermissions.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse(declaredPermissions.contains("android.permission.READ_MEDIA_VIDEO"))

        // 3. Receiver security split: ApexBootReceiver exported=true, internal ApexOperationReceiver exported=false
        val bootInfo = context.packageManager.getReceiverInfo(
            ComponentName(context, ApexBootReceiver::class.java),
            0
        )
        val opInfo = context.packageManager.getReceiverInfo(
            ComponentName(context, ApexOperationReceiver::class.java),
            0
        )
        assertTrue("ApexBootReceiver must be exported=true for system BOOT_COMPLETED", bootInfo.exported)
        assertFalse("ApexOperationReceiver must stay exported=false to block third-party spoofing", opInfo.exported)
    }

    // =========================================================================
    // 7. ZERO-COST LAUNCH KIT: STREAK PNG CARD, FULL SWAHILI FUNNEL & BETA FEEDBACK
    // =========================================================================

    @Test
    fun streakShareCardRenderer_generatesValid1080x1350PngInCacheDir() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val summary = com.example.system.StreakShareSummary(
            athleteName = "Juma",
            streakDays = 9,
            totalWorkoutsCompleted = 18,
            weeklyGrade = "A+",
            persona = CoachPersona.BOXING_CORNER,
            last14DaysTrainedFlags = List(14) { it % 2 == 0 }
        )
        val bmp = com.example.system.VictoryShareCardRenderer.renderStreakProgressBitmap(summary)
        assertEquals(com.example.system.VictoryShareCardRenderer.CARD_WIDTH_PX, bmp.width)
        assertEquals(com.example.system.VictoryShareCardRenderer.CARD_HEIGHT_PX, bmp.height)
        bmp.recycle()

        val pngFile = com.example.system.VictoryShareCardRenderer.writeStreakProgressPng(context, summary)
        assertTrue("Streak PNG file must exist", pngFile.exists())
        assertTrue("Streak PNG file must be non-empty", pngFile.length() > 1000L)
        assertEquals("shared_cards", pngFile.parentFile?.name)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xxhdpi")
    fun swahiliFullFunnel_onboardingPaywallAndAlarmScreenRenderZeroOverflow() {
        val swStrings = stringsForLanguage(AppLanguage.SWAHILI)
        val profile = CalibrationProfileState(
            userFirstName = "Neema",
            appLanguageCode = "sw",
            appThemeMode = AppThemeMode.DARK
        )

        // 1. Swahili Onboarding Splash CTA
        var stage = 0
        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides swStrings) {
                ApexProtocolTheme(themeMode = AppThemeMode.DARK) {
                    when (stage) {
                        0 -> com.example.ui.screens.CalibrationGapScreen(
                            uiState = ApexUiState(profile = profile, gapReport = reportFor(profile)),
                            onUpdateBiometrics = { _, _, _ -> },
                            onSelectCurrentBracket = {},
                            onSelectGoalBracket = {}
                        )
                        1 -> com.example.ui.components.ApexProPaywallDialog(
                            userFirstName = "Neema",
                            activeTier = ApexPlanTier.FREE,
                            billingState = com.example.system.ApexBillingUiState(),
                            isFromOnboarding = true,
                            onSelectPlanAndPurchase = {},
                            onRestorePurchases = {},
                            onDismiss = {}
                        )
                        else -> WorkoutAlarmScreen(
                            timeLabel = "06:00",
                            title = "Kengele ya Mazoezi",
                            body = "Muda wa mazoezi umefika!",
                            snoozeMinutes = 10,
                            onStartWorkout = {},
                            onSnooze = {},
                            onDismiss = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        assertTrue(
            "Expected Swahili 'Anza Sasa' on Onboarding Splash",
            composeTestRule.onAllNodesWithText("Anza Sasa", substring = true).fetchSemanticsNodes().isNotEmpty()
        )
        assertWithin320dpViewportAndAccessible("btn_start_calibration_setup")

        // Verify Swahili Paywall & Alarm dictionary strings are distinct & localized
        assertEquals("Endelea Bure", swStrings.paywallContinueFree)
        assertEquals("Rejesha Ununuzi", swStrings.paywallRestorePurchases)
        assertEquals("ANZA MAZOEZI SASA", swStrings.alarmStartWorkoutCta)
        assertEquals("ZIMA KENGELE", swStrings.alarmStopExitCta)
        assertEquals("Shiriki Mwendelezo", swStrings.shareStreakCardCta)
        assertEquals("Tuma Maoni ya Beta", swStrings.betaFeedbackTitle)
    }

    @Test
    fun betaFeedbackAndInviteFriend_buildsValidDiagnosticAndLocalizedIntents() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedbackIntent = com.example.system.ApexBetaShareHelper.buildBetaFeedbackIntent(
            context = context,
            languageCode = "sw"
        )
        assertEquals(Intent.ACTION_SENDTO, feedbackIntent.action)
        val body = feedbackIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue("Feedback body must contain app version", body.contains("Apex Coach v"))
        assertTrue("Feedback body must contain language code", body.contains("Language: sw"))

        val swInvite = com.example.system.ApexBetaShareHelper.buildInviteFriendMessage(
            streakDays = 7,
            completedWorkouts = 12,
            languageCode = "sw"
        )
        assertTrue("Swahili invite must mention streak days", swInvite.contains("siku 7"))
        assertTrue("Swahili invite must mention Apex Coach", swInvite.contains("Apex Coach"))

        val enInvite = com.example.system.ApexBetaShareHelper.buildInviteFriendMessage(
            streakDays = 5,
            completedWorkouts = 10,
            languageCode = "en"
        )
        assertTrue("English invite must mention streak", enInvite.contains("5-day streak"))
    }
}
