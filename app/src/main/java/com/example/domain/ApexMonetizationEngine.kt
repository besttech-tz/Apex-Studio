package com.example.domain

/**
 * Subscription & Lifetime product catalog + ethical Freemium-to-Pro entitlement gating
 * and Smart Post-PR Play Store Review trigger policy for Apex Coach.
 */
enum class ApexPlanTier(
    val id: String,
    val displayTitle: String,
    val shortBadge: String,
    val isPro: Boolean
) {
    FREE(
        id = "FREE",
        displayTitle = "Apex Free",
        shortBadge = "FREE",
        isPro = false
    ),
    PRO_MONTHLY(
        id = "PRO_MONTHLY",
        displayTitle = "Apex Pro Monthly",
        shortBadge = "PRO MONTHLY",
        isPro = true
    ),
    PRO_YEARLY(
        id = "PRO_YEARLY",
        displayTitle = "Apex Pro Annual",
        shortBadge = "PRO ANNUAL",
        isPro = true
    ),
    PRO_LIFETIME(
        id = "PRO_LIFETIME",
        displayTitle = "Apex Founder Lifetime",
        shortBadge = "LIFETIME",
        isPro = true
    );

    companion object {
        fun fromId(raw: String?): ApexPlanTier =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: FREE
    }
}

enum class ApexBillingPlanOption(
    val productId: String,
    val isSubscription: Boolean,
    val tier: ApexPlanTier,
    val title: String,
    val badgeText: String?,
    val fallbackPriceLabel: String,
    val fallbackBillingNote: String,
    val ctaLabel: String
) {
    YEARLY(
        productId = "apex_pro_yearly",
        isSubscription = true,
        tier = ApexPlanTier.PRO_YEARLY,
        title = "Annual Pro",
        badgeText = "BEST VALUE • SAVE 50%",
        fallbackPriceLabel = "$29.99 / yr",
        fallbackBillingNote = "7-day free trial, then $2.50/mo billed annually",
        ctaLabel = "START 7-DAY FREE TRIAL"
    ),
    LIFETIME(
        productId = "apex_pro_lifetime",
        isSubscription = false,
        tier = ApexPlanTier.PRO_LIFETIME,
        title = "Founder Lifetime",
        badgeText = "PAY ONCE • OWN FOREVER",
        fallbackPriceLabel = "$69.99 once",
        fallbackBillingNote = "One-time purchase — zero recurring fees ever",
        ctaLabel = "UNLOCK LIFETIME ACCESS"
    ),
    MONTHLY(
        productId = "apex_pro_monthly",
        isSubscription = true,
        tier = ApexPlanTier.PRO_MONTHLY,
        title = "Monthly Pro",
        badgeText = null,
        fallbackPriceLabel = "$4.99 / mo",
        fallbackBillingNote = "Flexible monthly access • Cancel anytime",
        ctaLabel = "SUBSCRIBE MONTHLY"
    );

    companion object {
        fun fromProductId(productId: String): ApexBillingPlanOption? =
            entries.firstOrNull { it.productId.equals(productId, ignoreCase = true) }
    }
}

enum class ApexProFeatureGate(
    val title: String,
    val benefitLine: String
) {
    UNLIMITED_ENERGY_AND_PROGRESSION(
        title = "Weeks 2–4 Overload & Unlimited Swaps",
        benefitLine = "Unlock auto-escalating Weeks 2–4 progressive overload plus unlimited exercise swaps every session"
    ),
    FULL_WORKOUT_LIBRARY(
        title = "All 25+ Specialist Packs & Custom Builder",
        benefitLine = "Unlock every multi-day challenge, targeted muscle program & custom routine builder"
    ),
    STREAK_FREEZE_AND_MEALS(
        title = "Auto-Scaled Meal Plans & Grocery Lists",
        benefitLine = "Exact daily portions calibrated to your calories & protein, plus weekly grocery lists & streak freeze"
    ),
    MUSCLE_HEATMAP_AND_REPORT(
        title = "Live Muscle Recovery & Weekly Grade",
        benefitLine = "Know which muscles are ready to train, see recovery hours & earn weekly A+ to C coach report cards"
    ),
    PREMIUM_COACH_PERSONAS(
        title = "All 5 Expressive Human Coach Voices",
        benefitLine = "Train with Boxing Cornerman, Warrior Arc & Tough Love natural voice coaching"
    ),
    EXPRESS_BUDGET_AND_PLATES(
        title = "15m/30m Workout Reshaper & Plates",
        benefitLine = "Compress any workout for busy days + visual barbell plate loading & warm-up ramps"
    ),
    PROGRESS_PHOTO_SLIDER(
        title = "Private Before / After Transformation",
        benefitLine = "Side-by-side physique comparison slider stored 100% privately on your device"
    ),
    ALARM_MISSIONS(
        title = "No-Excuse Wake-Up Missions",
        benefitLine = "Get up on tough mornings with 15× shake or arithmetic dismiss alarm missions"
    )
}

object ApexMonetizationEngine {

    /**
     * Serious-Athlete Freemium-to-Pro Tier Architecture:
     * - Free: Full Week 1 training plan, starter packs (#1–2), Challenge #1, 1 smart exercise swap
     *   per session, core nutrition/hydration/steps tracking, and 2 coach voices.
     * - Pro: Auto-escalating Weeks 2–4 progressive overload, unlimited exercise swaps, all 25+
     *   specialist workout packs, Challenges #2–6, Custom Routine Builder, 15m/30m Express Reshaper,
     *   auto-scaled meal plans, Live Muscle Recovery Heatmap, Weekly Grade & all 5 coach voices.
     */
    const val FREE_SWAPS_PER_SESSION_MAX: Int = 1
    const val FREE_STARTER_PACKS_COUNT: Int = 2
    const val FREE_STARTER_CHALLENGES_COUNT: Int = 1

    val FREE_COACH_PERSONAS: Set<CoachPersona> = setOf(
        CoachPersona.MILITARY_DRILL,
        CoachPersona.KIND_COACH
    )

    val FREE_ALARM_DISMISS_MISSIONS: Set<AlarmDismissMission> = setOf(
        AlarmDismissMission.STANDARD_TAP
    )

    fun isSwapAllowedForSession(swapsUsedInSession: Int, activeTier: ApexPlanTier): Boolean {
        return activeTier.isPro || swapsUsedInSession < FREE_SWAPS_PER_SESSION_MAX
    }

    fun isRotationWeekUnlocked(week: Int, activeTier: ApexPlanTier): Boolean {
        return activeTier.isPro || week <= 1
    }

    fun isWorkoutPackUnlocked(indexInList: Int, activeTier: ApexPlanTier): Boolean {
        return activeTier.isPro || indexInList < FREE_STARTER_PACKS_COUNT
    }

    fun isChallengeUnlocked(indexInList: Int, activeTier: ApexPlanTier): Boolean {
        return activeTier.isPro || indexInList < FREE_STARTER_CHALLENGES_COUNT
    }

    fun isPersonaUnlocked(persona: CoachPersona, activeTier: ApexPlanTier): Boolean {
        if (activeTier.isPro) return true
        return persona in FREE_COACH_PERSONAS
    }

    fun fallbackFreePersona(persona: CoachPersona): CoachPersona {
        return if (persona in FREE_COACH_PERSONAS) persona else CoachPersona.MILITARY_DRILL
    }

    fun isAlarmMissionUnlocked(mission: AlarmDismissMission, activeTier: ApexPlanTier): Boolean {
        if (activeTier.isPro) return true
        return mission in FREE_ALARM_DISMISS_MISSIONS
    }

    fun isFeatureUnlocked(feature: ApexProFeatureGate, activeTier: ApexPlanTier): Boolean {
        return activeTier.isPro
    }

    fun resolveHighestTier(activeProductIds: Collection<String>): ApexPlanTier {
        val normalized = activeProductIds.map { it.lowercase() }.toSet()
        return when {
            ApexBillingPlanOption.LIFETIME.productId in normalized -> ApexPlanTier.PRO_LIFETIME
            ApexBillingPlanOption.YEARLY.productId in normalized -> ApexPlanTier.PRO_YEARLY
            ApexBillingPlanOption.MONTHLY.productId in normalized -> ApexPlanTier.PRO_MONTHLY
            else -> ApexPlanTier.FREE
        }
    }

    fun onboardingPreviewQuote(persona: CoachPersona, userName: String): String {
        return CoachPersonaCatalog.onboardingPreviewLine(persona, userName)
    }
}

/**
 * Deterministic, respectful Google Play In-App Review trigger policy.
 * Only asks at genuine moments of pride (a new Personal Record, 3+ completed workouts, or 3+ day streak),
 * with a strict 60-day cooldown and maximum 2 lifetime prompts.
 */
object SmartReviewPromptPolicy {
    const val COOLDOWN_DAYS: Long = 60L
    const val MAX_LIFETIME_PROMPTS: Int = 2
    const val MIN_WORKOUTS_WITHOUT_PR: Int = 3
    const val MIN_STREAK_WITHOUT_PR: Int = 3

    fun shouldShowPostWorkoutReviewPrompt(
        prCountThisSession: Int,
        totalCompletedWorkouts: Int,
        activeStreakDays: Int,
        lastReviewPromptEpochMs: Long,
        reviewPromptCount: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (reviewPromptCount >= MAX_LIFETIME_PROMPTS) return false
        if (lastReviewPromptEpochMs > 0L) {
            val cooldownMs = COOLDOWN_DAYS * 24L * 3_600_000L
            if (nowEpochMs - lastReviewPromptEpochMs < cooldownMs) return false
        }
        return prCountThisSession > 0 ||
            totalCompletedWorkouts >= MIN_WORKOUTS_WITHOUT_PR ||
            activeStreakDays >= MIN_STREAK_WITHOUT_PR
    }
}
