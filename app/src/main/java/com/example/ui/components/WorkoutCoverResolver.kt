package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R
import com.example.data.local.TrainingEnvironment
import com.example.domain.BiologicalSex
import com.example.domain.CombatDaySpec
import com.example.domain.QuickStrikeWorkout

/**
 * Resolves 100% gender-matched studio athletic photography across Splash, Onboarding,
 * Dashboard, Body Focus Tiers (Beginner/Intermediate/Advanced), Challenges, Popular Goals,
 * Scheduled Days, and Progress so adjacent cards never display duplicate covers.
 */
object WorkoutCoverResolver {

    @DrawableRes
    fun bannerForSplash(sex: BiologicalSex): Int {
        return if (sex == BiologicalSex.FEMALE) {
            R.drawable.img_female_hero_studio_1797800769971
        } else {
            R.drawable.img_hero_idol_splash_1794508264671
        }
    }

    internal val HOME_LIVING_ROOM_DRAWABLES = setOf(
        R.drawable.img_cover_home_wakeup_1794570079145,
        R.drawable.img_female_home_1795026870729
    )

    internal val COMMERCIAL_GYM_RACK_DRAWABLES = setOf(
        R.drawable.img_cover_gym_program_1794570078368,
        R.drawable.img_workout_hub_banner_1794761668870,
        R.drawable.img_cover_raw_strength_1794572460981
    )

    @DrawableRes
    private fun sanitizeCoverForEnvironment(
        @DrawableRes candidate: Int,
        sex: BiologicalSex,
        environment: TrainingEnvironment
    ): Int {
        if (environment == TrainingEnvironment.GYM && candidate in HOME_LIVING_ROOM_DRAWABLES) {
            return if (sex == BiologicalSex.FEMALE) {
                R.drawable.img_cover_leg_day_power_1794761630544
            } else {
                R.drawable.img_cover_gym_program_1794570078368
            }
        }
        if (environment == TrainingEnvironment.HOME && candidate in COMMERCIAL_GYM_RACK_DRAWABLES) {
            return if (sex == BiologicalSex.FEMALE) {
                R.drawable.img_female_home_1795026870729
            } else {
                R.drawable.img_cover_home_wakeup_1794570079145
            }
        }
        return candidate
    }

    @DrawableRes
    fun bannerForWorkoutHub(
        sex: BiologicalSex,
        environment: TrainingEnvironment = TrainingEnvironment.GYM
    ): Int {
        val raw = if (sex == BiologicalSex.FEMALE) {
            if (environment == TrainingEnvironment.HOME) {
                R.drawable.img_female_home_1795026870729
            } else {
                R.drawable.img_cover_back_shoulders_1794761630996
            }
        } else {
            if (environment == TrainingEnvironment.HOME) {
                R.drawable.img_cover_home_wakeup_1794570079145
            } else {
                R.drawable.img_workout_hub_banner_1794761668870
            }
        }
        return sanitizeCoverForEnvironment(raw, sex, environment)
    }

    @DrawableRes
    fun bannerForProgress(sex: BiologicalSex): Int {
        return if (sex == BiologicalSex.FEMALE) {
            R.drawable.img_female_hero_studio_1797800769971
        } else {
            R.drawable.img_cover_raw_strength_1794572460981
        }
    }

    @DrawableRes
    fun coverForRestDay(sex: BiologicalSex): Int {
        return if (sex == BiologicalSex.FEMALE) {
            R.drawable.img_female_hero_studio_1797800769971
        } else {
            R.drawable.img_cover_posture_stretch_1794570082806
        }
    }

    @DrawableRes
    fun bannerForOnboardingStep(
        step: Int,
        sex: BiologicalSex,
        environment: TrainingEnvironment = TrainingEnvironment.GYM
    ): Int {
        return if (sex == BiologicalSex.FEMALE) {
            when (step) {
                1 -> R.drawable.img_female_hero_studio_1797800769971
                2 -> R.drawable.img_cover_leg_day_power_1794761630544
                3 -> R.drawable.img_cover_back_shoulders_1794761630996
                4 -> if (environment == TrainingEnvironment.HOME) {
                    R.drawable.img_female_home_1795026870729
                } else {
                    R.drawable.img_cover_leg_day_power_1794761630544
                }
                else -> R.drawable.img_female_hero_studio_1797800769971
            }
        } else {
            when (step) {
                1 -> R.drawable.img_workout_hub_banner_1794761668870
                2 -> R.drawable.img_cover_chest_arms_1794570080759
                3 -> R.drawable.img_male_back_1795026866340
                4 -> if (environment == TrainingEnvironment.HOME) {
                    R.drawable.img_cover_home_wakeup_1794570079145
                } else {
                    R.drawable.img_cover_gym_program_1794570078368
                }
                else -> R.drawable.img_workout_hub_banner_1794761668870
            }
        }
    }

    @DrawableRes
    private fun coverForBodyFocusTier(idLow: String, sex: BiologicalSex): Int {
        val tier = when {
            idLow.endsWith("_t1") -> 1
            idLow.endsWith("_t2") -> 2
            else -> 3
        }
        if (sex == BiologicalSex.FEMALE) {
            return when {
                "bf_abs_" in idLow -> when (tier) {
                    1 -> R.drawable.img_focus_female_abs_waist_1795253810812
                    2 -> R.drawable.img_cover_abs_core_1794570081800
                    else -> R.drawable.img_female_home_1795026870729
                }
                "bf_arm_" in idLow -> when (tier) {
                    1 -> R.drawable.img_female_home_1795026870729
                    2 -> R.drawable.img_cover_back_shoulders_1794761630996
                    else -> R.drawable.img_calisthenics_female_bars_1795114084511
                }
                "bf_chest_" in idLow -> when (tier) {
                    1 -> R.drawable.img_female_hero_studio_1797800769971
                    2 -> R.drawable.img_cover_back_shoulders_1794761630996
                    else -> R.drawable.img_calisthenics_female_handstand_1795114083854
                }
                "bf_leg_" in idLow -> when (tier) {
                    1 -> R.drawable.img_female_home_1795026870729
                    2 -> R.drawable.img_cover_leg_day_power_1794761630544
                    else -> R.drawable.img_focus_female_abs_waist_1795253810812
                }
                "bf_glutes_" in idLow -> when (tier) {
                    1 -> R.drawable.img_cover_leg_day_power_1794761630544
                    2 -> R.drawable.img_female_home_1795026870729
                    else -> R.drawable.img_female_hero_studio_1797800769971
                }
                "bf_shoulder_back_" in idLow -> when (tier) {
                    1 -> R.drawable.img_cover_back_shoulders_1794761630996
                    2 -> R.drawable.img_calisthenics_female_bars_1795114084511
                    else -> R.drawable.img_calisthenics_female_handstand_1795114083854
                }
                else -> when (tier) {
                    1 -> R.drawable.img_female_home_1795026870729
                    2 -> R.drawable.img_calisthenics_female_bars_1795114084511
                    else -> R.drawable.img_calisthenics_female_handstand_1795114083854
                }
            }
        }

        // Male Body Focus Tiers — 3 distinct athletic covers per stacked section
        return when {
            "bf_abs_" in idLow -> when (tier) {
                1 -> R.drawable.img_male_abs_1795026870074
                2 -> R.drawable.img_focus_sixpack_abs_1795253810817
                else -> R.drawable.img_cover_core_vitality_1794572439738
            }
            "bf_arm_" in idLow -> when (tier) {
                1 -> R.drawable.img_focus_arms_biceps_1795253811844
                2 -> R.drawable.img_cover_grip_power_1794572439024
                else -> R.drawable.img_cover_chest_arms_1794570080759
            }
            "bf_chest_" in idLow -> when (tier) {
                1 -> R.drawable.img_cover_chest_arms_1794570080759
                2 -> R.drawable.img_focus_chest_pecs_1795253811417
                else -> R.drawable.img_cover_raw_strength_1794572460981
            }
            "bf_leg_" in idLow -> when (tier) {
                1 -> R.drawable.img_cover_home_wakeup_1794570079145
                2 -> R.drawable.img_male_legs_1795026867840
                else -> R.drawable.img_cover_gym_program_1794570078368
            }
            "bf_glutes_" in idLow -> when (tier) {
                1 -> R.drawable.img_male_legs_1795026867840
                2 -> R.drawable.img_cover_raw_strength_1794572460981
                else -> R.drawable.img_workout_hub_banner_1794761668870
            }
            "bf_shoulder_back_" in idLow -> when (tier) {
                1 -> R.drawable.img_focus_shoulders_delts_1795253811169
                2 -> R.drawable.img_male_back_1795026866340
                else -> R.drawable.img_calisthenics_male_bars_1795114084816
            }
            else -> when (tier) {
                1 -> R.drawable.img_cover_home_wakeup_1794570079145
                2 -> R.drawable.img_calisthenics_male_bars_1795114084816
                else -> R.drawable.img_calisthenics_male_planche_1795114083910
            }
        }
    }

    @DrawableRes
    fun coverForQuickWorkout(
        workout: QuickStrikeWorkout,
        sex: BiologicalSex = BiologicalSex.MALE,
        environment: TrainingEnvironment? = null
    ): Int {
        val resolvedEnv = environment ?: when (workout.equipmentMode) {
            com.example.domain.PackEquipmentMode.NO_EQUIPMENT_HOME -> TrainingEnvironment.HOME
            else -> TrainingEnvironment.GYM
        }
        val raw = rawCoverForQuickWorkout(workout, sex)
        return sanitizeCoverForEnvironment(raw, sex, resolvedEnv)
    }

    @DrawableRes
    private fun rawCoverForQuickWorkout(
        workout: QuickStrikeWorkout,
        sex: BiologicalSex
    ): Int {
        val idLower = workout.id.lowercase()
        if (idLower.startsWith("bf_")) {
            return coverForBodyFocusTier(idLower, sex)
        }

        if (sex == BiologicalSex.FEMALE) {
            if (idLower.startsWith("target_ex_")) {
                return when {
                    "calisthenics" in idLower || "handstand" in idLower -> R.drawable.img_calisthenics_female_handstand_1795114083854
                    "abs" in idLower -> R.drawable.img_focus_female_abs_waist_1795253810812
                    "waist" in idLower || "kegel" in idLower -> R.drawable.img_cover_abs_core_1794570081800
                    "glutes" in idLower || "quads" in idLower -> R.drawable.img_cover_leg_day_power_1794761630544
                    "hamstrings" in idLower || "stamina" in idLower -> R.drawable.img_female_home_1795026870729
                    "calves" in idLower || "flexibility" in idLower || "voice" in idLower -> R.drawable.img_female_hero_studio_1797800769971
                    "back" in idLower || "height" in idLower -> R.drawable.img_calisthenics_female_bars_1795114084511
                    "shoulders" in idLower -> R.drawable.img_calisthenics_female_handstand_1795114083854
                    "arms" in idLower || "grip" in idLower -> R.drawable.img_female_home_1795026870729
                    else -> R.drawable.img_cover_back_shoulders_1794761630996
                }
            }
            return when (workout.id) {
                // Distinct 7-Day, 14-Day, 21-Day & 28-Day Challenge Covers (Female)
                "challenge_7d_fat_ignition" -> R.drawable.img_female_home_1795026870729
                "challenge_14d_fat_burnout" -> R.drawable.img_calisthenics_female_bars_1795114084511
                "challenge_21d_waist_shred" -> R.drawable.img_focus_female_abs_waist_1795253810812
                "challenge_7d_core_waist" -> R.drawable.img_cover_abs_core_1794570081800
                "challenge_7d_pushup_chest" -> R.drawable.img_calisthenics_female_handstand_1795114083854
                "challenge_7d_booty_lift" -> R.drawable.img_cover_leg_day_power_1794761630544
                "challenge_7d_toned_arms_collarbone" -> R.drawable.img_cover_back_shoulders_1794761630996
                "challenge_7d_joint_balance_knees" -> R.drawable.img_female_hero_studio_1797800769971
                "challenge_14d_hips_wider_curves" -> R.drawable.img_cover_leg_day_power_1794761630544
                "challenge_14d_flat_tummy_corset" -> R.drawable.img_focus_female_abs_waist_1795253810812
                "challenge_14d_flexibility_mobility" -> R.drawable.img_female_hero_studio_1797800769971
                "challenge_14d_posture_height" -> R.drawable.img_cover_back_shoulders_1794761630996
                "challenge_14d_kegel_pelvic" -> R.drawable.img_cover_abs_core_1794570081800
                "challenge_14d_strength_power" -> R.drawable.img_calisthenics_female_bars_1795114084511
                "challenge_14d_pullup_vtaper_mastery" -> R.drawable.img_calisthenics_female_bars_1795114084511
                "challenge_14d_calisthenics_mastery" -> R.drawable.img_calisthenics_female_handstand_1795114083854
                "challenge_14d_handstand_lsit_skill" -> R.drawable.img_calisthenics_female_handstand_1795114083854
                "challenge_28d_calisthenics_elite_skills" -> R.drawable.img_calisthenics_female_bars_1795114084511
                "challenge_14d_stamina_endurance" -> R.drawable.img_female_home_1795026870729
                "challenge_28d_full_body" -> R.drawable.img_cover_back_shoulders_1794761630996
                "challenge_28d_home_lean" -> R.drawable.img_female_home_1795026870729
                "challenge_28d_hourglass_curves" -> R.drawable.img_cover_leg_day_power_1794761630544
                "challenge_28d_female_gym_curves" -> R.drawable.img_focus_female_abs_waist_1795253810812

                // Female Shaping, Booty, Arms, Calisthenics & Slimming Packs
                "track_glute_shelf_sculpt" -> R.drawable.img_cover_leg_day_power_1794761630544
                "track_female_dumbbell_curves" -> R.drawable.img_cover_back_shoulders_1794761630996
                "track_female_home_booty_sculpt" -> R.drawable.img_female_home_1795026870729
                "track_female_calisthenics_sculpt" -> R.drawable.img_calisthenics_female_handstand_1795114083854
                "track_female_toned_arms_posture" -> R.drawable.img_calisthenics_female_bars_1795114084511
                "track_female_home_arms_posture" -> R.drawable.img_female_hero_studio_1797800769971
                "track_female_corset_waist" -> R.drawable.img_cover_abs_core_1794570081800
                "track_female_gym_fat_burn_sculpt" -> R.drawable.img_focus_female_abs_waist_1795253810812
                "quick_slim_waist_legs" -> R.drawable.img_female_home_1795026870729

                "track_calisthenics_stage1_foundation" -> R.drawable.img_female_home_1795026870729
                "track_gym_calisthenics_hybrid" -> R.drawable.img_cover_back_shoulders_1794761630996
                "track_home_calisthenics_strength" -> R.drawable.img_calisthenics_female_bars_1795114084511
                "track_calisthenics_stage4_elite" -> R.drawable.img_calisthenics_female_handstand_1795114083854

                "track_zero_jump_fat_burn" -> R.drawable.img_female_home_1795026870729
                "track_calisthenics_fat_burn_flow" -> R.drawable.img_calisthenics_female_bars_1795114084511
                "track_gym_athletic_stamina" -> R.drawable.img_cover_leg_day_power_1794761630544
                "track_gym_functional_strength" -> R.drawable.img_cover_back_shoulders_1794761630996
                "track_grip_power" -> R.drawable.img_calisthenics_female_bars_1795114084511
                "track_raw_strength" -> R.drawable.img_cover_leg_day_power_1794761630544
                "track_pelvic_kegel" -> R.drawable.img_cover_abs_core_1794570081800
                "track_full_body_evening_stretch" -> R.drawable.img_female_hero_studio_1797800769971

                "rescue_5min_no_zero_day" -> R.drawable.img_female_hero_studio_1797800769971
                "quick_home_wake_up" -> R.drawable.img_female_home_1795026870729
                else -> R.drawable.img_cover_leg_day_power_1794761630544
            }
        }

        // Male Studio Covers — Distinct Muscle-Focus Covers
        if (idLower.startsWith("target_ex_")) {
            return when {
                "chest" in idLower -> R.drawable.img_focus_chest_pecs_1795253811417
                "shoulders" in idLower -> R.drawable.img_focus_shoulders_delts_1795253811169
                "back" in idLower -> R.drawable.img_male_back_1795026866340
                "arms" in idLower -> R.drawable.img_focus_arms_biceps_1795253811844
                "grip" in idLower -> R.drawable.img_cover_grip_power_1794572439024
                "abs" in idLower -> R.drawable.img_focus_sixpack_abs_1795253810817
                "waist" in idLower -> R.drawable.img_male_abs_1795026870074
                "kegel" in idLower -> R.drawable.img_cover_core_vitality_1794572439738
                "quads" in idLower -> R.drawable.img_male_legs_1795026867840
                "glutes" in idLower -> R.drawable.img_cover_raw_strength_1794572460981
                "hamstrings" in idLower -> R.drawable.img_cover_gym_program_1794570078368
                "calves" in idLower -> R.drawable.img_cover_home_wakeup_1794570079145
                "calisthenics" in idLower -> R.drawable.img_calisthenics_male_planche_1795114083910
                "height" in idLower -> R.drawable.img_calisthenics_male_bars_1795114084816
                "flexibility" in idLower -> R.drawable.img_cover_posture_stretch_1794570082806
                "jaw" in idLower -> R.drawable.img_hero_idol_splash_1794508264671
                "voice" in idLower -> R.drawable.img_cover_chest_arms_1794570080759
                "stamina" in idLower -> R.drawable.img_workout_hub_banner_1794761668870
                else -> R.drawable.img_cover_gym_program_1794570078368
            }
        }

        return when (workout.id) {
            "challenge_7d_fat_ignition" -> R.drawable.img_cover_home_wakeup_1794570079145
            "challenge_14d_fat_burnout" -> R.drawable.img_workout_hub_banner_1794761668870
            "challenge_21d_waist_shred" -> R.drawable.img_focus_sixpack_abs_1795253810817
            "challenge_7d_core_waist" -> R.drawable.img_male_abs_1795026870074
            "challenge_7d_pushup_chest" -> R.drawable.img_focus_chest_pecs_1795253811417
            "challenge_7d_booty_lift" -> R.drawable.img_male_legs_1795026867840
            "challenge_7d_toned_arms_collarbone" -> R.drawable.img_focus_arms_biceps_1795253811844
            "challenge_7d_joint_balance_knees" -> R.drawable.img_cover_posture_stretch_1794570082806
            "challenge_14d_hips_wider_curves" -> R.drawable.img_male_legs_1795026867840
            "challenge_14d_flat_tummy_corset" -> R.drawable.img_cover_core_vitality_1794572439738
            "challenge_14d_flexibility_mobility" -> R.drawable.img_cover_posture_stretch_1794570082806
            "challenge_14d_posture_height" -> R.drawable.img_focus_shoulders_delts_1795253811169
            "challenge_14d_kegel_pelvic" -> R.drawable.img_cover_core_vitality_1794572439738
            "challenge_14d_strength_power" -> R.drawable.img_cover_raw_strength_1794572460981
            "challenge_14d_pullup_vtaper_mastery" -> R.drawable.img_male_back_1795026866340
            "challenge_14d_calisthenics_mastery" -> R.drawable.img_calisthenics_male_bars_1795114084816
            "challenge_14d_handstand_lsit_skill" -> R.drawable.img_calisthenics_male_planche_1795114083910
            "challenge_28d_calisthenics_elite_skills" -> R.drawable.img_calisthenics_male_planche_1795114083910
            "challenge_14d_stamina_endurance" -> R.drawable.img_onboarding_fitness_banner_1794766376674
            "challenge_28d_full_body" -> R.drawable.img_cover_gym_program_1794570078368
            "challenge_28d_home_lean" -> R.drawable.img_cover_chest_arms_1794570080759
            "challenge_28d_hourglass_curves" -> R.drawable.img_male_legs_1795026867840
            "challenge_28d_female_gym_curves" -> R.drawable.img_male_legs_1795026867840

            "track_chest_power" -> R.drawable.img_focus_chest_pecs_1795253811417
            "track_wide_back" -> R.drawable.img_male_back_1795026866340
            "track_leg_drive" -> R.drawable.img_male_legs_1795026867840
            "track_male_dumbbell_upper_lower" -> R.drawable.img_cover_gym_program_1794570078368
            "track_male_home_legs_glutes" -> R.drawable.img_male_legs_1795026867840
            "track_arms_3d_delts" -> R.drawable.img_focus_shoulders_delts_1795253811169
            "track_male_home_arms_delts" -> R.drawable.img_focus_arms_biceps_1795253811844
            "track_male_gym_sixpack_core" -> R.drawable.img_focus_sixpack_abs_1795253810817
            "track_male_gym_fat_furnace" -> R.drawable.img_workout_hub_banner_1794761668870
            "track_zero_jump_fat_burn" -> R.drawable.img_cover_home_wakeup_1794570079145

            "track_calisthenics_stage1_foundation" -> R.drawable.img_cover_home_wakeup_1794570079145
            "track_gym_calisthenics_hybrid" -> R.drawable.img_male_back_1795026866340
            "track_home_calisthenics_strength" -> R.drawable.img_calisthenics_male_bars_1795114084816
            "track_calisthenics_stage4_elite" -> R.drawable.img_calisthenics_male_planche_1795114083910

            "track_calisthenics_fat_burn_flow" -> R.drawable.img_cover_chest_arms_1794570080759
            "track_gym_athletic_stamina" -> R.drawable.img_onboarding_fitness_banner_1794766376674
            "track_gym_functional_strength" -> R.drawable.img_cover_raw_strength_1794572460981
            "track_grip_power" -> R.drawable.img_cover_grip_power_1794572439024
            "track_raw_strength" -> R.drawable.img_cover_raw_strength_1794572460981
            "track_pelvic_kegel" -> R.drawable.img_cover_core_vitality_1794572439738
            "track_full_body_evening_stretch" -> R.drawable.img_cover_posture_stretch_1794570082806

            "rescue_5min_no_zero_day" -> R.drawable.img_cover_posture_stretch_1794570082806
            "quick_home_wake_up" -> R.drawable.img_cover_home_wakeup_1794570079145
            else -> R.drawable.img_cover_gym_program_1794570078368
        }
    }

    @DrawableRes
    fun coverForScheduledDay(
        day: CombatDaySpec,
        environment: TrainingEnvironment,
        sex: BiologicalSex = BiologicalSex.MALE
    ): Int {
        val lowerTitle = day.title.lowercase()
        val isLowerFocus = lowerTitle.contains("leg") ||
            lowerTitle.contains("glute") ||
            lowerTitle.contains("lower") ||
            lowerTitle.contains("quad") ||
            lowerTitle.contains("hamstring")
        val isPullBackFocus = lowerTitle.contains("back") ||
            lowerTitle.contains("pull") ||
            lowerTitle.contains("lat")
        val isChestFocus = lowerTitle.contains("chest") || lowerTitle.contains("push")
        val isShoulderFocus = lowerTitle.contains("shoulder") || lowerTitle.contains("delt")
        val isArmFocus = lowerTitle.contains("arm") || lowerTitle.contains("bicep") || lowerTitle.contains("tricep")
        val isCoreFocus = lowerTitle.contains("stomach") ||
            lowerTitle.contains("core") ||
            lowerTitle.contains("abs") ||
            lowerTitle.contains("waist")

        if (sex == BiologicalSex.FEMALE) {
            return if (environment == TrainingEnvironment.HOME) {
                when {
                    isLowerFocus -> R.drawable.img_female_home_1795026870729
                    isCoreFocus -> R.drawable.img_focus_female_abs_waist_1795253810812
                    isPullBackFocus || isShoulderFocus || isArmFocus -> R.drawable.img_female_hero_studio_1797800769971
                    else -> R.drawable.img_female_home_1795026870729
                }
            } else {
                when {
                    isLowerFocus -> R.drawable.img_cover_leg_day_power_1794761630544
                    isCoreFocus -> R.drawable.img_focus_female_abs_waist_1795253810812
                    isPullBackFocus || isShoulderFocus || isArmFocus -> R.drawable.img_cover_back_shoulders_1794761630996
                    else -> R.drawable.img_cover_leg_day_power_1794761630544
                }
            }
        }

        // Male Scheduled Day Studio Covers
        return if (environment == TrainingEnvironment.HOME) {
            when {
                isLowerFocus -> R.drawable.img_male_legs_1795026867840
                isPullBackFocus -> R.drawable.img_male_back_1795026866340
                isShoulderFocus -> R.drawable.img_focus_shoulders_delts_1795253811169
                isArmFocus -> R.drawable.img_focus_arms_biceps_1795253811844
                isChestFocus -> R.drawable.img_cover_chest_arms_1794570080759
                isCoreFocus -> R.drawable.img_focus_sixpack_abs_1795253810817
                else -> R.drawable.img_cover_chest_arms_1794570080759
            }
        } else {
            when {
                isLowerFocus -> R.drawable.img_male_legs_1795026867840
                isPullBackFocus -> R.drawable.img_male_back_1795026866340
                isChestFocus -> R.drawable.img_focus_chest_pecs_1795253811417
                isShoulderFocus -> R.drawable.img_focus_shoulders_delts_1795253811169
                isArmFocus -> R.drawable.img_focus_arms_biceps_1795253811844
                isCoreFocus -> R.drawable.img_focus_sixpack_abs_1795253810817
                else -> R.drawable.img_cover_gym_program_1794570078368
            }
        }
    }

    fun distinctCoversForWorkouts(
        workouts: List<QuickStrikeWorkout>,
        sex: BiologicalSex = BiologicalSex.MALE,
        environment: TrainingEnvironment? = null
    ): List<Int> {
        if (workouts.isEmpty()) return emptyList()
        val inferredEnv = environment ?: if (
            workouts.first().equipmentMode == com.example.domain.PackEquipmentMode.NO_EQUIPMENT_HOME
        ) {
            TrainingEnvironment.HOME
        } else {
            TrainingEnvironment.GYM
        }
        val baseRotationPool = if (sex == BiologicalSex.FEMALE) {
            listOf(
                R.drawable.img_female_home_1795026870729,
                R.drawable.img_cover_leg_day_power_1794761630544,
                R.drawable.img_focus_female_abs_waist_1795253810812,
                R.drawable.img_cover_back_shoulders_1794761630996,
                R.drawable.img_calisthenics_female_bars_1795114084511,
                R.drawable.img_cover_abs_core_1794570081800,
                R.drawable.img_calisthenics_female_handstand_1795114083854,
                R.drawable.img_female_hero_studio_1797800769971
            )
        } else {
            listOf(
                R.drawable.img_cover_gym_program_1794570078368,
                R.drawable.img_focus_chest_pecs_1795253811417,
                R.drawable.img_male_back_1795026866340,
                R.drawable.img_male_legs_1795026867840,
                R.drawable.img_focus_shoulders_delts_1795253811169,
                R.drawable.img_focus_arms_biceps_1795253811844,
                R.drawable.img_focus_sixpack_abs_1795253810817,
                R.drawable.img_cover_raw_strength_1794572460981,
                R.drawable.img_cover_home_wakeup_1794570079145,
                R.drawable.img_cover_chest_arms_1794570080759,
                R.drawable.img_calisthenics_male_bars_1795114084816,
                R.drawable.img_calisthenics_male_planche_1795114083910,
                R.drawable.img_cover_core_vitality_1794572439738,
                R.drawable.img_cover_grip_power_1794572439024,
                R.drawable.img_cover_posture_stretch_1794570082806,
                R.drawable.img_workout_hub_banner_1794761668870
            )
        }
        val rotationPool = baseRotationPool.filterNot { candidate ->
            (inferredEnv == TrainingEnvironment.GYM && candidate in HOME_LIVING_ROOM_DRAWABLES) ||
                (inferredEnv == TrainingEnvironment.HOME && candidate in COMMERCIAL_GYM_RACK_DRAWABLES)
        }

        val result = ArrayList<Int>(workouts.size)
        var fallbackCursor = 0
        for (workout in workouts) {
            val preferred = coverForQuickWorkout(workout, sex, inferredEnv)
            val recentWindow = result.takeLast(minOf(3, (rotationPool.size - 1).coerceAtLeast(1)))
            if (preferred !in recentWindow) {
                result.add(preferred)
            } else {
                var picked = preferred
                for (offset in rotationPool.indices) {
                    val candidate = rotationPool[(fallbackCursor + offset) % rotationPool.size]
                    if (candidate !in recentWindow) {
                        picked = candidate
                        fallbackCursor = (fallbackCursor + offset + 1) % rotationPool.size
                        break
                    }
                }
                result.add(picked)
            }
        }
        return result
    }
}

