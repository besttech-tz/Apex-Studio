package com.example

import com.example.data.local.TrainingEnvironment
import com.example.domain.ApexMonetizationEngine
import com.example.domain.ApexPlanTier
import com.example.domain.ApexProFeatureGate
import com.example.domain.BiologicalSex
import com.example.domain.TargetBodyZone
import com.example.domain.TargetExerciseDirectory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies Audit Phase 1 fixes:
 * 1. All 6 ApexProFeatureGate entries are strictly locked on FREE and unlocked on PRO tiers.
 * 2. Women's Target Exercise priority ranks core fitness targets ahead of posture/breath drills.
 * 3. Calisthenics Lab remains accessible in both HOME and GYM environments.
 * 4. Jawline/Neck posture title avoids TikTok "Mewing" stigma while keeping honest disclaimers.
 */
class Phase4MonetizationAndTrustTest {

    @Test
    fun allSixProFeatureGates_areLockedOnFree_andUnlockedOnEveryProTier() {
        val proTiers = listOf(
            ApexPlanTier.PRO_MONTHLY,
            ApexPlanTier.PRO_YEARLY,
            ApexPlanTier.PRO_LIFETIME
        )
        ApexProFeatureGate.entries.forEach { gate ->
            assertFalse(
                "Gate ${gate.name} must be locked on FREE tier",
                ApexMonetizationEngine.isFeatureUnlocked(gate, ApexPlanTier.FREE)
            )
            proTiers.forEach { tier ->
                assertTrue(
                    "Gate ${gate.name} must be unlocked on ${tier.name}",
                    ApexMonetizationEngine.isFeatureUnlocked(gate, tier)
                )
            }
        }
    }

    @Test
    fun targetExerciseDirectory_keepsCalisthenicsInGym_andPrioritizesFitnessForWomen() {
        val gymAll = TargetExerciseDirectory.groupsForZone(
            zone = TargetBodyZone.ALL,
            sex = BiologicalSex.MALE,
            environment = TrainingEnvironment.GYM
        )
        assertTrue(
            "Calisthenics Lab must be available to Gym users as well",
            gymAll.any { it.id == "target_ex_calisthenics" }
        )

        val femaleTop5 = TargetExerciseDirectory.groupsForZone(
            zone = TargetBodyZone.ALL,
            sex = BiologicalSex.FEMALE,
            environment = TrainingEnvironment.GYM
        ).take(5).map { it.id }

        assertFalse(
            "Women's top 5 targets should prioritize core fitness over jaw/tongue drills",
            "target_ex_jaw_neck_tongue" in femaleTop5
        )
        assertFalse(
            "Women's top 5 targets should prioritize core fitness over voice/breath drills",
            "target_ex_voice_breath" in femaleTop5
        )
        assertTrue(
            "Women's top 5 must include Glutes and Waist",
            "target_ex_glutes" in femaleTop5 && "target_ex_waist" in femaleTop5
        )

        val jawGroup = TargetExerciseDirectory.ALL_GROUPS.first { it.id == "target_ex_jaw_neck_tongue" }
        assertFalse("Title should not contain Mewing stigma", "mewing" in jawGroup.title.lowercase())
        assertTrue(
            "Timeline must keep honest anatomical disclaimer",
            "does not reshape adult jawbone" in jawGroup.expectedResultsTimeline.lowercase()
        )
    }
}
