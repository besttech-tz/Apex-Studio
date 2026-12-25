package com.example.domain

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Unified Coach Personalities that drive BOTH wake-up workout alarms AND live mid-workout
 * voice coaching — powered by expressive neural TTS (cached locally offline at $0 cost)
 * with phrase-chunked local Android TTS fallback.
 *
 * Pitch and speech rate stay strictly within natural human bounds (0.94f–1.04f) so fallback
 * offline voices never sound pitch-warped or synthetic.
 */
enum class CoachPersona(
    val id: String,
    val title: String,
    val shortLabel: String,
    val badgeTag: String,
    val subtitle: String,
    val soundscapeTitle: String,
    val preferredGender: CoachVoiceGender,
    val ttsPitch: Float,
    val ttsSpeechRate: Float,
    val isOptInRoast: Boolean = false
) {
    MILITARY_DRILL(
        id = "MILITARY_DRILL",
        title = "Direct Coach",
        shortLabel = "Direct",
        badgeTag = "DIRECT & STRUCTURED",
        subtitle = "Steady, grounded gym-floor coaching without wasted words",
        soundscapeTitle = "Clean Steady Pulse",
        preferredGender = CoachVoiceGender.MALE,
        ttsPitch = 0.96f,
        ttsSpeechRate = 1.01f
    ),
    TOUGH_LOVE(
        id = "TOUGH_LOVE",
        title = "Tough Love",
        shortLabel = "Tough Love",
        badgeTag = "HONEST PARTNER",
        subtitle = "Candid training-partner push when you're tempted to quit",
        soundscapeTitle = "Firm Interval Pulse",
        preferredGender = CoachVoiceGender.MALE,
        ttsPitch = 0.98f,
        ttsSpeechRate = 1.01f,
        isOptInRoast = true
    ),
    KIND_COACH(
        id = "KIND_COACH",
        title = "Calm & Supportive",
        shortLabel = "Calm",
        badgeTag = "CALM TRAINER",
        subtitle = "Warm, unhurried encouragement with steady breathing cues",
        soundscapeTitle = "Soft Wake Pulse",
        preferredGender = CoachVoiceGender.FEMALE,
        ttsPitch = 1.01f,
        ttsSpeechRate = 0.96f
    ),
    BOXING_CORNER(
        id = "BOXING_CORNER",
        title = "Corner Coach",
        shortLabel = "Corner",
        badgeTag = "ROUND PACING",
        subtitle = "Calm, sharp ringside pacing that keeps you locked in",
        soundscapeTitle = "Crisp Round Pulse",
        preferredGender = CoachVoiceGender.MALE,
        ttsPitch = 0.97f,
        ttsSpeechRate = 1.00f
    ),
    WARRIOR_ARC(
        id = "WARRIOR_ARC",
        title = "Stoic Focus",
        shortLabel = "Stoic",
        badgeTag = "QUIET DISCIPLINE",
        subtitle = "Minimal, unhurried cues built around calm focus under load",
        soundscapeTitle = "Low Steady Pulse",
        preferredGender = CoachVoiceGender.AUTO,
        ttsPitch = 0.95f,
        ttsSpeechRate = 0.96f
    );

    companion object {
        fun fromId(raw: String?): CoachPersona =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: MILITARY_DRILL
    }
}

enum class CoachVoiceGender(
    val id: String,
    val label: String
) {
    AUTO("AUTO", "Auto"),
    MALE("MALE", "Male"),
    FEMALE("FEMALE", "Female"),
    SYSTEM_DEFAULT("SYSTEM_DEFAULT", "Phone Default");

    companion object {
        fun fromId(raw: String?): CoachVoiceGender =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

enum class AlarmSoundSource(
    val id: String,
    val label: String,
    val description: String
) {
    PHONE_RINGTONE(
        id = "PHONE_RINGTONE",
        label = "Phone Alarm",
        description = "Use your own Android alarm ringtone"
    ),
    DEVICE_AUDIO_FILE(
        id = "DEVICE_AUDIO_FILE",
        label = "Your Song / MP3",
        description = "Pick any track or audio file from your phone"
    ),
    PERSONA_SOUNDSCAPE(
        id = "PERSONA_SOUNDSCAPE",
        label = "Clean Pulse",
        description = "Simple, restrained wake-up tone without melodies"
    );

    companion object {
        fun fromId(raw: String?): AlarmSoundSource =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: PHONE_RINGTONE
    }
}

/**
 * Emotional arc stage used to direct vocal warmth, pacing, and breathing in neural TTS.
 */
enum class CoachEmotionalMoment(val id: String, val deliveryDirection: String) {
    PREVIEW(
        id = "preview",
        deliveryDirection = "Natural, authentic one-on-one greeting from a real trainer—relaxed cadence, warm breath, zero sales pitch or announcer hype."
    ),
    LEAD_IN(
        id = "lead_in",
        deliveryDirection = "Calm, conversational setup while getting into position—unhurried phrasing with a short natural breath pause between thoughts."
    ),
    KICKOFF(
        id = "kickoff",
        deliveryDirection = "Clean, focused start cue—crisp and grounded, never yelling."
    ),
    HALFWAY(
        id = "halfway",
        deliveryDirection = "Steady mid-set encouragement from someone watching your form—reassuring, focused, calm breathing."
    ),
    FINAL_PUSH(
        id = "final_push",
        deliveryDirection = "Lower, focused, gritty intensity—short natural pauses like spotting a friend on their last two tough reps."
    ),
    SET_DONE(
        id = "set_done",
        deliveryDirection = "Warm exhale of relief and genuine approval—slightly slower pace so the listener feels permission to catch their breath."
    ),
    REST_REMINDER(
        id = "rest_reminder",
        deliveryDirection = "Easygoing, relaxed check-in during recovery—casual and grounded."
    ),
    REST_DONE(
        id = "rest_done",
        deliveryDirection = "Focused, ready-to-move nudge—composed energy, back to work."
    ),
    PR_CELEBRATION(
        id = "pr_celebration",
        deliveryDirection = "Genuine, unforced pride and warmth—like a coach smiling when someone just broke their own record."
    ),
    ALARM_WAKE(
        id = "alarm_wake",
        deliveryDirection = "Clear, grounded morning check-in—human, reassuring, steady enough to cut through grogginess without sounding harsh or robotic."
    ),
    REP_COUNT(
        id = "rep_count",
        deliveryDirection = "Crisp, natural spoken tempo count—light, rhythmic, never monotone."
    )
}

/**
 * Human-first emotional coaching scripts for Alarms and Live Workout Coaching.
 * Every moment draws from a 5–8 variant pool via an anti-repeat rotating selector so the coach
 * sounds like a real human standing beside you instead of a repeating script or AI cliché generator.
 */
object CoachPersonaCatalog {

    private val variantCursorMap = ConcurrentHashMap<String, AtomicInteger>()

    /**
     * Rotates cleanly through variants without ever repeating the exact same phrase back-to-back.
     */
    private fun pickVaried(bucketKey: String, variants: List<String>): String {
        if (variants.isEmpty()) return ""
        if (variants.size == 1) return variants.first()
        val cursor = variantCursorMap.computeIfAbsent(bucketKey) { AtomicInteger(0) }
        val index = Math.floorMod(cursor.getAndIncrement(), variants.size)
        return variants[index]
    }

    /**
     * Resets variant rotation cursors (useful for deterministic unit tests).
     */
    fun resetVariantCursorsForTest() {
        variantCursorMap.clear()
    }

    /**
     * Resolves AUTO / SYSTEM_DEFAULT to an actual Male or Female vocal profile.
     */
    fun resolveVoiceGender(persona: CoachPersona, genderPref: CoachVoiceGender): CoachVoiceGender {
        return when (genderPref) {
            CoachVoiceGender.MALE -> CoachVoiceGender.MALE
            CoachVoiceGender.FEMALE -> CoachVoiceGender.FEMALE
            CoachVoiceGender.AUTO, CoachVoiceGender.SYSTEM_DEFAULT -> when (persona.preferredGender) {
                CoachVoiceGender.FEMALE -> CoachVoiceGender.FEMALE
                else -> CoachVoiceGender.MALE
            }
        }
    }

    /**
     * Distinct, expressive Gemini prebuilt neural voices mapped per Persona x Gender.
     */
    fun prebuiltGeminiVoiceName(persona: CoachPersona, genderPref: CoachVoiceGender): String {
        val resolved = resolveVoiceGender(persona, genderPref)
        return when (persona) {
            CoachPersona.MILITARY_DRILL -> if (resolved == CoachVoiceGender.FEMALE) "Kore" else "Charon"
            CoachPersona.KIND_COACH -> if (resolved == CoachVoiceGender.FEMALE) "Aoede" else "Puck"
            CoachPersona.TOUGH_LOVE -> if (resolved == CoachVoiceGender.FEMALE) "Leda" else "Fenrir"
            CoachPersona.BOXING_CORNER -> if (resolved == CoachVoiceGender.FEMALE) "Zephyr" else "Orus"
            CoachPersona.WARRIOR_ARC -> if (resolved == CoachVoiceGender.FEMALE) "Sulafat" else "Enceladus"
        }
    }

    /**
     * Concise, natural-language vocal direction formatted specifically for Gemini Flash TTS
     * (avoids multi-line meta-instructions that can stiffen delivery or be read aloud).
     */
    fun voiceDirectionFor(persona: CoachPersona, moment: CoachEmotionalMoment): String {
        val personaBase = when (persona) {
            CoachPersona.MILITARY_DRILL ->
                "grounded, steady fitness strength coach in a training studio with calm clarity and natural pacing"
            CoachPersona.KIND_COACH ->
                "warm, encouraging personal fitness trainer with relaxed, reassuring cadence and natural breathing"
            CoachPersona.TOUGH_LOVE ->
                "direct, supportive athletic trainer with candid everyday rhythm and focused coaching energy"
            CoachPersona.BOXING_CORNER ->
                "sharp, composed athletic corner coach with crisp timing and steady breathing between rounds"
            CoachPersona.WARRIOR_ARC ->
                "calm, centered endurance fitness coach with unhurried, minimal, grounded vocal pacing"
        }
        val momentTone = when (moment) {
            CoachEmotionalMoment.PREVIEW -> "conversational and welcoming fitness introduction"
            CoachEmotionalMoment.LEAD_IN -> "relaxed and clear setup before starting the set"
            CoachEmotionalMoment.KICKOFF -> "clean, focused, ready-to-move workout cue"
            CoachEmotionalMoment.HALFWAY -> "steady, reassuring mid-set athletic encouragement"
            CoachEmotionalMoment.FINAL_PUSH -> "focused, determined athletic motivation for the final reps"
            CoachEmotionalMoment.SET_DONE -> "warm tone of relief and genuine athletic approval"
            CoachEmotionalMoment.REST_REMINDER -> "easygoing and relaxed check-in during rest"
            CoachEmotionalMoment.REST_DONE -> "composed, ready-to-start next set cue"
            CoachEmotionalMoment.PR_CELEBRATION -> "genuine, unforced pride celebrating a personal fitness record"
            CoachEmotionalMoment.ALARM_WAKE -> "clear, warm, grounded morning workout reminder"
            CoachEmotionalMoment.REP_COUNT -> "crisp, rhythmic fitness tempo count"
        }
        return "$personaBase; $momentTone"
    }

    /**
     * Single warm, natural spoken preview greeting per persona so the on-screen quote matches
     * the spoken audio word-for-word and caches cleanly on device after first play.
     */
    fun onboardingPreviewLine(persona: CoachPersona, userName: String): String {
        val clean = userName.trim()
        val greet = if (clean.isNotEmpty()) "Hey $clean — " else "Hey — "
        return when (persona) {
            CoachPersona.MILITARY_DRILL ->
                "${greet}good to see you. Grab some water, take a steady breath, and let's start set one clean."
            CoachPersona.KIND_COACH ->
                "${greet}really glad you're here today. Drop your shoulders, take a slow breath, and we'll take set one at your pace."
            CoachPersona.TOUGH_LOVE ->
                "${greet}you know you'll feel way better twenty minutes from now. Stand up, shake it out, and let's hit set one."
            CoachPersona.BOXING_CORNER ->
                "${greet}round one is ours. Loosen your shoulders, breathe steady, and let's work clean reps."
            CoachPersona.WARRIOR_ARC ->
                "${greet}leave the noise outside for twenty minutes. Breathe out slow, and let's begin set one."
        }
    }

    // =========================================================================
    // VOICE PREVIEW SAMPLES (Human, conversational, emotionally distinct)
    // =========================================================================

    fun previewSampleLine(persona: CoachPersona, userName: String): String {
        val name = userName.trim().takeIf { it.isNotEmpty() }?.let { "Hey $it — " } ?: "Hey — "
        return when (persona) {
            CoachPersona.MILITARY_DRILL -> pickVaried(
                "preview_${persona.id}",
                listOf(
                    "${name}good to see you. Grab some water, shake out your hands, and let's get into set one.",
                    "${name}let's keep this simple today. Phone down, breathe steady, and let's start clean.",
                    "${name}you showed up, and that's half the job. Get set — I've got your pace."
                )
            )
            CoachPersona.TOUGH_LOVE -> pickVaried(
                "preview_${persona.id}",
                listOf(
                    "${name}you know you'll feel way better in twenty minutes. Stop overthinking it and let's hit set one.",
                    "${name}don't negotiate with yourself right now. Stand up, grab your spot, and let's go.",
                    "${name}we both know the first five minutes are the hardest. Just get through set one with me."
                )
            )
            CoachPersona.KIND_COACH -> pickVaried(
                "preview_${persona.id}",
                listOf(
                    "${name}really glad you're here today. Take one slow breath in... drop your shoulders, and let's ease into set one together.",
                    "${name}no rush at all today. Grab your water, find your footing, and we'll take this one rep at a time.",
                    "${name}it's good to have you back. Let's shake off the day and start gently with set one."
                )
            )
            CoachPersona.BOXING_CORNER -> pickVaried(
                "preview_${persona.id}",
                listOf(
                    "${name}alright, round one is ours. Loosen your shoulders, breathe through your nose, and stay sharp.",
                    "${name}shake your arms out, eyes forward. Let's open this session clean and steady.",
                    "${name}deep breath in, slow breath out. I'm right in your corner — let's work."
                )
            )
            CoachPersona.WARRIOR_ARC -> pickVaried(
                "preview_${persona.id}",
                listOf(
                    "${name}leave the noise outside for twenty minutes. Breathe out slow... and let's begin set one.",
                    "${name}nothing fancy today. Just clear your space, steady your breath, and take it one set at a time.",
                    "${name}take a quiet second to settle in. When you're ready, we start clean."
                )
            )
        }
    }

    // =========================================================================
    // ALARM HEADLINES & VOICE CHECK-INS (Grounded, human, zero guilt-robot)
    // =========================================================================

    fun alarmNotificationHeadline(
        persona: CoachPersona,
        attemptNumber: Int,
        todayFocus: String,
        streakDays: Int
    ): Pair<String, String> {
        val attempt = attemptNumber.coerceIn(1, 3)
        return when (persona) {
            CoachPersona.MILITARY_DRILL -> when (attempt) {
                2 -> "Still here — $todayFocus" to "Grab water and get through the warm-up. Five minutes in, you'll be glad you started."
                3 -> "Last check-in — $todayFocus" to "Even ten honest minutes of $todayFocus counts today. Step in when you're ready."
                else -> "Time for $todayFocus" to "Water ready, space clear — let's knock out set one."
            }
            CoachPersona.TOUGH_LOVE -> when (attempt) {
                2 -> "Don't talk yourself out of $todayFocus" to "You picked this time yourself. Stand up and do just the first set."
                3 -> "One last call — $todayFocus" to "Almost everyone skips right here. Don't — just try five minutes."
                else -> "You're up — $todayFocus" to "Don't wait to feel motivated. Stand up and let's get set one out of the way."
            }
            CoachPersona.KIND_COACH -> when (attempt) {
                2 -> "Checking in — $todayFocus" to "No need for a perfect workout today. Even ten gentle minutes will clear your head."
                3 -> "One gentle nudge — $todayFocus" to "Just try set one with me. If you want to stop after five minutes, that's okay."
                else -> "Ready when you are — $todayFocus" to "Take a slow breath, grab some water, and let's ease in together."
            }
            CoachPersona.BOXING_CORNER -> when (attempt) {
                2 -> "Second call — $todayFocus" to "Don't leave this session sitting there. Loosen up and step into round one."
                3 -> "Final call — $todayFocus" to if (streakDays > 0) {
                    "You've built a ${streakDays}-day run — protect it with one solid round of $todayFocus."
                } else {
                    "Give me one clean round of $todayFocus and see how you feel."
                }
                else -> "Round one — $todayFocus" to "Shake your arms out, breathe steady, and let's start."
            }
            CoachPersona.WARRIOR_ARC -> when (attempt) {
                2 -> "Second check-in — $todayFocus" to "The hardest rep is standing up. Begin $todayFocus slowly."
                3 -> "Final check-in — $todayFocus" to "Keep the small promise you made to yourself today — start set one."
                else -> "Session ready — $todayFocus" to "Clear your space, exhale once, and start set one."
            }
        }
    }

    fun alarmVoiceCallouts(
        persona: CoachPersona,
        attemptNumber: Int,
        todayFocus: String,
        userName: String
    ): List<String> {
        val cleanName = userName.trim()
        val greet = if (cleanName.isNotEmpty()) "Hey $cleanName," else "Hey,"
        val nameSuffix = if (cleanName.isNotEmpty()) ", $cleanName" else ""
        val attempt = attemptNumber.coerceIn(1, 3)

        return when (persona) {
            CoachPersona.MILITARY_DRILL -> when (attempt) {
                2 -> listOf(
                    "$greet checking back in on $todayFocus.",
                    "Put the phone down for a minute, grab some water, and just get through the warm-up.",
                    "Tap Start Workout — I'll walk you through set one."
                )
                3 -> listOf(
                    "$greet last reminder for today.",
                    "Even ten honest minutes of $todayFocus beats skipping completely.",
                    "Stand up, take a breath, and tap Start Workout."
                )
                else -> listOf(
                    "$greet it's time for $todayFocus.",
                    "Stand up, shake your shoulders out, and grab your water.",
                    "Tap Start Workout whenever you're on your feet."
                )
            }
            CoachPersona.TOUGH_LOVE -> when (attempt) {
                2 -> listOf(
                    "$greet second call. Don't talk yourself out of $todayFocus right now.",
                    "You don't need to feel pumped — you just need to stand up.",
                    "Close the other apps and let's knock out set one."
                )
                3 -> listOf(
                    "$greet last call for $todayFocus.",
                    "Five minutes from now you're going to be so glad you didn't skip.",
                    "Get on your feet and tap Start Workout."
                )
                else -> listOf(
                    "$greet you set this alarm so you wouldn't bail on yourself.",
                    "Today's $todayFocus. Stand up and get the first set out of the way.",
                    "Tap Start Workout — let's get moving."
                )
            }
            CoachPersona.KIND_COACH -> when (attempt) {
                2 -> listOf(
                    "$greet just checking in. You don't have to crush it today — just show up for $todayFocus.",
                    "Even a shorter, lighter session will make the rest of your day feel better.",
                    "Take a slow breath, stand up, and tap Start Workout."
                )
                3 -> listOf(
                    "$greet one last gentle nudge. You always feel better once you start moving.",
                    "We can take $todayFocus at whatever pace feels right today.",
                    "Just try set one with me. Tap Start Workout when you're ready."
                )
                else -> listOf(
                    "$greet it's time for $todayFocus.",
                    "Grab some water, roll your shoulders back, and let's ease into set one together.",
                    "Tap Start Workout whenever you're ready."
                )
            }
            CoachPersona.BOXING_CORNER -> when (attempt) {
                2 -> listOf(
                    "Alright$nameSuffix, second call for $todayFocus.",
                    "Don't lose the round before you even step in.",
                    "Get on your feet and tap Start Workout."
                )
                3 -> listOf(
                    "Final call$nameSuffix — let's get $todayFocus in.",
                    "Tired days are where the real work counts.",
                    "Shake your arms out and tap Start Workout."
                )
                else -> listOf(
                    "Time to work$nameSuffix. Today we've got $todayFocus.",
                    "Loosen up, breathe steady, and let's start round one clean.",
                    "Tap Start Workout when you're up."
                )
            }
            CoachPersona.WARRIOR_ARC -> when (attempt) {
                2 -> listOf(
                    "$greet second check-in for $todayFocus.",
                    "The whole trick is just starting when it feels slightly inconvenient.",
                    "Stand up and tap Start Workout."
                )
                3 -> listOf(
                    "$greet final check-in. Keep the small promise you made to yourself today.",
                    "Start $todayFocus slow — let your body warm into it.",
                    "Tap Start Workout when you're ready."
                )
                else -> listOf(
                    "$greet it's time for $todayFocus.",
                    "Step away from the screen for a bit and give yourself one focused set.",
                    "Tap Start Workout to begin."
                )
            }
        }
    }

    fun alarmScreenHypeLines(persona: CoachPersona): List<String> = when (persona) {
        CoachPersona.MILITARY_DRILL -> listOf(
            "START WITH SET ONE. THAT'S ALL IT TAKES.",
            "GRAB WATER AND GET ON YOUR FEET.",
            "FIVE MINUTES IN, YOU'LL BE GLAD YOU STARTED.",
            "ONE CLEAN SET AT A TIME."
        )
        CoachPersona.TOUGH_LOVE -> listOf(
            "YOU PICKED THIS TIME. FOLLOW THROUGH.",
            "DON'T WAIT TO FEEL READY.",
            "START NOW — THANK YOURSELF TONIGHT.",
            "JUST BREAK THE HESITATION ON SET ONE."
        )
        CoachPersona.KIND_COACH -> listOf(
            "REALLY GLAD YOU'RE HERE TODAY.",
            "START GENTLE — NO NEED TO BE PERFECT.",
            "YOU ALWAYS FEEL BETTER ONCE YOU MOVE.",
            "SLOW BREATH IN. ONE REP AT A TIME."
        )
        CoachPersona.BOXING_CORNER -> listOf(
            "ROUND ONE STARTS WHEN YOU STAND UP.",
            "LOOSEN YOUR SHOULDERS. BREATHE STEADY.",
            "TIRED DAYS COUNT THE MOST.",
            "STEP IN AND WORK CLEAN REPS."
        )
        CoachPersona.WARRIOR_ARC -> listOf(
            "LEAVE THE NOISE OUTSIDE FOR TWENTY MINUTES.",
            "KEEP THE SMALL PROMISE YOU MADE TODAY.",
            "START SLOW. LET YOUR BODY WARM IN.",
            "ONE FOCUSED SET AT A TIME."
        )
    }

    fun dismissGuardNudge(persona: CoachPersona): String = when (persona) {
        CoachPersona.MILITARY_DRILL -> "Try just five minutes instead of calling the whole day off."
        CoachPersona.TOUGH_LOVE -> "Don't bail before set one. Do one set and decide after."
        CoachPersona.KIND_COACH -> "Even five easy minutes counts today. Want to try just set one?"
        CoachPersona.BOXING_CORNER -> "Don't throw in the towel before round one. Give me five minutes."
        CoachPersona.WARRIOR_ARC -> "Do just the opening set. Keep the habit alive."
    }

    // =========================================================================
    // LIVE MID-WORKOUT COACHING LINES (Varied 5–7 line emotional pools)
    // =========================================================================

    fun workoutLeadInLine(
        persona: CoachPersona,
        setNumber: Int,
        exerciseName: String,
        amountPhrase: String,
        isFirstInSession: Boolean
    ): String {
        val bucket = "lead_${persona.id}_${if (isFirstInSession) "first" else "s${setNumber.coerceAtMost(3)}"}"
        return when (persona) {
            CoachPersona.MILITARY_DRILL -> when {
                isFirstInSession && setNumber == 1 -> pickVaried(
                    bucket,
                    listOf(
                        "Alright, first up — $exerciseName. $amountPhrase, smooth and controlled.",
                        "Let's open with $exerciseName. $amountPhrase — find your groove early.",
                        "Starting off with $exerciseName. Take a breath, get set for $amountPhrase.",
                        "First movement today is $exerciseName. $amountPhrase, nice and clean.",
                        "Let's warm into it with $exerciseName. $amountPhrase at your own steady pace."
                    )
                )
                setNumber == 2 -> pickVaried(
                    bucket,
                    listOf(
                        "Back into $exerciseName — set two. $amountPhrase, stay sharp.",
                        "Set two on $exerciseName. You already felt the first one, now lock in $amountPhrase.",
                        "Second round of $exerciseName. $amountPhrase — keep your breathing steady.",
                        "Here we go, set two of $exerciseName. $amountPhrase, clean reps.",
                        "Alright, $exerciseName set two. Take a breath and give me $amountPhrase."
                    )
                )
                setNumber >= 3 -> pickVaried(
                    bucket,
                    listOf(
                        "Set $setNumber on $exerciseName. Legs or arms might feel heavy — stay tight through $amountPhrase.",
                        "Deep into $exerciseName now — set $setNumber. $amountPhrase, don't rush the form.",
                        "Alright, set $setNumber of $exerciseName. This is where it counts — $amountPhrase.",
                        "Set $setNumber, $exerciseName. Breathe through the burn and finish $amountPhrase.",
                        "Last push on $exerciseName — set $setNumber. $amountPhrase, stay steady."
                    )
                )
                else -> pickVaried(
                    bucket,
                    listOf(
                        "Next up, $exerciseName. $amountPhrase — get yourself comfortable.",
                        "Moving on to $exerciseName. $amountPhrase, clean form.",
                        "Alright, switching to $exerciseName. Set up for $amountPhrase.",
                        "Next movement is $exerciseName. Take a second, then $amountPhrase.",
                        "Over to $exerciseName now. $amountPhrase, steady pace."
                    )
                )
            }
            CoachPersona.TOUGH_LOVE -> when {
                isFirstInSession && setNumber == 1 -> pickVaried(
                    bucket,
                    listOf(
                        "Alright, no easing around — $exerciseName first. $amountPhrase, full range.",
                        "First up, $exerciseName. $amountPhrase — don't cheat yourself on rep one.",
                        "Let's get right into $exerciseName. $amountPhrase, wake the muscles up.",
                        "Opening with $exerciseName. $amountPhrase — make every single one count.",
                        "Here we go, $exerciseName to start. $amountPhrase, honest reps."
                    )
                )
                setNumber == 2 -> pickVaried(
                    bucket,
                    listOf(
                        "Set two of $exerciseName. Now you know how it feels — give me $amountPhrase.",
                        "Back at $exerciseName. Don't coast on set two — $amountPhrase.",
                        "Round two, $exerciseName. $amountPhrase, stay with me.",
                        "Set two, $exerciseName. Keep the pace honest for $amountPhrase.",
                        "Alright, second set of $exerciseName. $amountPhrase — no shortcuts."
                    )
                )
                setNumber >= 3 -> pickVaried(
                    bucket,
                    listOf(
                        "Set $setNumber on $exerciseName. Yeah, it's supposed to burn right now — $amountPhrase.",
                        "Here's the real set — set $setNumber of $exerciseName. Earn all $amountPhrase.",
                        "Set $setNumber, $exerciseName. Don't back off now, push through $amountPhrase.",
                        "Big set right here — set $setNumber of $exerciseName. $amountPhrase, let's finish it.",
                        "Last stretch on $exerciseName — set $setNumber. $amountPhrase, dig in."
                    )
                )
                else -> pickVaried(
                    bucket,
                    listOf(
                        "Next up, $exerciseName. Shake it off and get set for $amountPhrase.",
                        "Moving right into $exerciseName. $amountPhrase — stay focused.",
                        "Over to $exerciseName now. $amountPhrase, let's work.",
                        "Next one's $exerciseName. Get in position for $amountPhrase.",
                        "Alright, $exerciseName is up. $amountPhrase — bring it."
                    )
                )
            }
            CoachPersona.KIND_COACH -> when {
                isFirstInSession && setNumber == 1 -> pickVaried(
                    bucket,
                    listOf(
                        "Let's ease in gently with $exerciseName. $amountPhrase at whatever pace feels good.",
                        "Starting out with $exerciseName — $amountPhrase. Take a slow breath and settle in.",
                        "First up is $exerciseName. No rush at all — $amountPhrase, nice and smooth.",
                        "Let's wake your body up with $exerciseName. $amountPhrase, easy breathing.",
                        "We're opening with $exerciseName today. Get comfortable for $amountPhrase."
                    )
                )
                setNumber >= 2 -> pickVaried(
                    bucket,
                    listOf(
                        "You're doing great — set $setNumber of $exerciseName. $amountPhrase, keep breathing with it.",
                        "Back for set $setNumber of $exerciseName. Take a nice breath, then $amountPhrase.",
                        "Set $setNumber on $exerciseName. Listen to your body and move smoothly for $amountPhrase.",
                        "Here comes set $setNumber of $exerciseName. $amountPhrase — calm and steady.",
                        "Really nice pace so far. Set $setNumber of $exerciseName, $amountPhrase."
                    )
                )
                else -> pickVaried(
                    bucket,
                    listOf(
                        "Next up, $exerciseName. Take your time setting up for $amountPhrase.",
                        "Let's move gently into $exerciseName — $amountPhrase.",
                        "Coming up next is $exerciseName. Find your balance for $amountPhrase.",
                        "Whenever you're ready, we've got $exerciseName for $amountPhrase.",
                        "Next movement is $exerciseName. Relax your jaw, breathe, and let's do $amountPhrase."
                    )
                )
            }
            CoachPersona.BOXING_CORNER -> when {
                isFirstInSession && setNumber == 1 -> pickVaried(
                    bucket,
                    listOf(
                        "Round one — $exerciseName. $amountPhrase, stay loose and crisp.",
                        "Opening round, $exerciseName. Breathe through your nose, $amountPhrase.",
                        "Alright, stepping into $exerciseName. $amountPhrase — clean rhythm.",
                        "First round is $exerciseName. Set your stance for $amountPhrase.",
                        "Let's open sharp on $exerciseName. $amountPhrase, stay composed."
                    )
                )
                setNumber == 2 -> pickVaried(
                    bucket,
                    listOf(
                        "Round two, $exerciseName. Keep that rhythm — $amountPhrase.",
                        "Back out for round two of $exerciseName. $amountPhrase, stay tidy.",
                        "Second round, $exerciseName. Eyes up, breathe out on the work — $amountPhrase.",
                        "Round two on $exerciseName. Don't tighten up, stay smooth for $amountPhrase.",
                        "Alright, $exerciseName round two. Give me $amountPhrase."
                    )
                )
                setNumber >= 3 -> pickVaried(
                    bucket,
                    listOf(
                        "Championship round — round $setNumber of $exerciseName. Stay calm and work $amountPhrase.",
                        "Round $setNumber, $exerciseName. Deep breath, keep your form sharp for $amountPhrase.",
                        "Big round right here — $exerciseName, round $setNumber. $amountPhrase.",
                        "Round $setNumber on $exerciseName. Stay relaxed in the shoulders, finish $amountPhrase.",
                        "Final push on $exerciseName — round $setNumber. $amountPhrase, right to the bell."
                    )
                )
                else -> pickVaried(
                    bucket,
                    listOf(
                        "Next up, $exerciseName. Reset your breath for $amountPhrase.",
                        "Switching to $exerciseName. $amountPhrase — stay sharp.",
                        "Next round is $exerciseName. Step in for $amountPhrase.",
                        "Over to $exerciseName now. Loosen up for $amountPhrase.",
                        "Alright, $exerciseName next. $amountPhrase, clean work."
                    )
                )
            }
            CoachPersona.WARRIOR_ARC -> when {
                isFirstInSession && setNumber == 1 -> pickVaried(
                    bucket,
                    listOf(
                        "Opening set — $exerciseName. $amountPhrase, calm and deliberate.",
                        "Begin with $exerciseName. Exhale once, then $amountPhrase.",
                        "First movement, $exerciseName. $amountPhrase, unhurried control.",
                        "Settle into $exerciseName. $amountPhrase, full presence.",
                        "Starting with $exerciseName. Quiet breath, $amountPhrase."
                    )
                )
                setNumber == 2 -> pickVaried(
                    bucket,
                    listOf(
                        "Set two, $exerciseName. Stay unhurried through $amountPhrase.",
                        "Return to $exerciseName. Hold your form for $amountPhrase.",
                        "Second set of $exerciseName. Calm breath, $amountPhrase.",
                        "Set two on $exerciseName. Same poise for $amountPhrase.",
                        "Back into $exerciseName — $amountPhrase, steady control."
                    )
                )
                setNumber >= 3 -> pickVaried(
                    bucket,
                    listOf(
                        "Set $setNumber, $exerciseName. Stay calm inside the effort — $amountPhrase.",
                        "Late set on $exerciseName. Slow the mind down, finish $amountPhrase.",
                        "Set $setNumber of $exerciseName. Hold your posture through $amountPhrase.",
                        "Deep set — $exerciseName, set $setNumber. Breathe out and complete $amountPhrase.",
                        "Set $setNumber on $exerciseName. Quiet strength for $amountPhrase."
                    )
                )
                else -> pickVaried(
                    bucket,
                    listOf(
                        "Next movement, $exerciseName. Find your footing for $amountPhrase.",
                        "Move cleanly to $exerciseName. $amountPhrase.",
                        "Over to $exerciseName. Settle your breath, $amountPhrase.",
                        "Next up, $exerciseName. $amountPhrase, full control.",
                        "Transition to $exerciseName. $amountPhrase, stay centered."
                    )
                )
            }
        }
    }

    fun kickoffGoLine(persona: CoachPersona, exerciseName: String, isTimed: Boolean, targetCount: Int): String {
        val bucket = "kickoff_${persona.id}_${if (isTimed) "timed" else "rep"}"
        if (isTimed) {
            return when (persona) {
                CoachPersona.MILITARY_DRILL -> pickVaried(
                    bucket,
                    listOf(
                        "Alright, go — $targetCount seconds of $exerciseName.",
                        "Clock's on. $targetCount seconds, $exerciseName.",
                        "Here we go — $targetCount seconds on $exerciseName.",
                        "Let's move. $targetCount seconds, stay steady.",
                        "Start now — $targetCount seconds of $exerciseName."
                    )
                )
                CoachPersona.TOUGH_LOVE -> pickVaried(
                    bucket,
                    listOf(
                        "Go! $targetCount seconds of $exerciseName — stay in it.",
                        "You're on the clock — $targetCount seconds, don't drop early.",
                        "Let's go — $targetCount seconds, $exerciseName.",
                        "Hit it — $targetCount seconds, hold your line.",
                        "Time's running — $targetCount seconds of $exerciseName."
                    )
                )
                CoachPersona.KIND_COACH -> pickVaried(
                    bucket,
                    listOf(
                        "And begin — $targetCount seconds of $exerciseName, easy breaths.",
                        "Here we go — $targetCount seconds, right at your pace.",
                        "Start whenever you're settled — $targetCount seconds of $exerciseName.",
                        "Let's begin — $targetCount seconds, nice and smooth.",
                        "Time's started — $targetCount seconds of $exerciseName, breathe with it."
                    )
                )
                CoachPersona.BOXING_CORNER -> pickVaried(
                    bucket,
                    listOf(
                        "Bell's on — $targetCount seconds of $exerciseName.",
                        "Time starts — $targetCount seconds, stay crisp.",
                        "Work! $targetCount seconds on $exerciseName.",
                        "Let's go — $targetCount seconds, keep your rhythm.",
                        "In you go — $targetCount seconds of $exerciseName."
                    )
                )
                CoachPersona.WARRIOR_ARC -> pickVaried(
                    bucket,
                    listOf(
                        "Begin. $targetCount seconds of $exerciseName.",
                        "Start — $targetCount seconds, steady breath.",
                        "Clock is moving. $targetCount seconds, stay calm.",
                        "Hold steady — $targetCount seconds of $exerciseName.",
                        "Begin now. $targetCount seconds, quiet focus."
                    )
                )
            }
        }
        return when (persona) {
            CoachPersona.MILITARY_DRILL -> pickVaried(bucket, listOf("Let's go.", "Begin.", "Here we go.", "Start clean.", "Go."))
            CoachPersona.TOUGH_LOVE -> pickVaried(bucket, listOf("Go.", "Hit it.", "Let's move.", "Work.", "Go now."))
            CoachPersona.KIND_COACH -> pickVaried(bucket, listOf("Whenever you're ready.", "Let's begin.", "Here we go.", "Start gently.", "And begin."))
            CoachPersona.BOXING_CORNER -> pickVaried(bucket, listOf("Work.", "Let's go.", "Time's on.", "Step in.", "Go."))
            CoachPersona.WARRIOR_ARC -> pickVaried(bucket, listOf("Begin.", "Start.", "Move.", "Go slow.", "Begin now."))
        }
    }

    fun halfwayMilestoneLine(persona: CoachPersona): String = when (persona) {
        CoachPersona.MILITARY_DRILL -> pickVaried(
            "half_${persona.id}",
            listOf(
                "Halfway there — looking really solid.",
                "Right at the halfway mark. Keep that exact rhythm.",
                "Halfway done. Breathe out on the hard part.",
                "You're halfway — don't rush it, stay sharp.",
                "Halfway through. Good control right there."
            )
        )
        CoachPersona.TOUGH_LOVE -> pickVaried(
            "half_${persona.id}",
            listOf(
                "Halfway. Don't speed up to escape it — own every rep.",
                "Halfway there — you've got plenty left in the tank.",
                "Middle of the set. Stay tight, don't get sloppy now.",
                "Halfway done. Keep your form honest on the back half.",
                "Halfway — stay with me, don't check out early."
            )
        )
        CoachPersona.KIND_COACH -> pickVaried(
            "half_${persona.id}",
            listOf(
                "Halfway through — you're doing really well, keep breathing.",
                "Already halfway. Unclench your jaw and stay smooth.",
                "Right at the middle — nice steady control.",
                "Halfway there, love that pace. Stay right with your breath.",
                "You're halfway done — smooth and gentle on the way back."
            )
        )
        CoachPersona.BOXING_CORNER -> pickVaried(
            "half_${persona.id}",
            listOf(
                "Halfway through the round — stay relaxed, keep working.",
                "Middle of the round. Good rhythm, breathe through it.",
                "Halfway there — shoulders down, stay crisp.",
                "Halfway mark. Don't tighten up, keep moving clean.",
                "Right in the middle — strong round so far."
            )
        )
        CoachPersona.WARRIOR_ARC -> pickVaried(
            "half_${persona.id}",
            listOf(
                "Halfway. Exhale slow, hold your form.",
                "Middle of the set. Stay unhurried.",
                "Halfway through — keep your breath even.",
                "Halfway. Quiet shoulders, steady core.",
                "Halfway done. Stay present right here."
            )
        )
    }

    fun tenSecondsLeftLine(persona: CoachPersona): String = when (persona) {
        CoachPersona.MILITARY_DRILL -> pickVaried(
            "ten_${persona.id}",
            listOf(
                "Ten seconds left — hold it right there.",
                "Last ten seconds. Stay steady all the way through.",
                "Ten seconds — don't drop early, you've got this.",
                "Only ten seconds left. Finish it clean.",
                "Ten seconds to go — stay strong."
            )
        )
        CoachPersona.TOUGH_LOVE -> pickVaried(
            "ten_${persona.id}",
            listOf(
                "Ten seconds! Do not quit at nine.",
                "Last ten — embrace the burn and stay in it.",
                "Ten seconds left. You can hold anything for ten seconds.",
                "Ten to go — finish what you started.",
                "Last ten seconds — dig in right here."
            )
        )
        CoachPersona.KIND_COACH -> pickVaried(
            "ten_${persona.id}",
            listOf(
                "Just ten seconds left — you're doing amazing, breathe through it.",
                "Last ten seconds. Stay smooth, almost done.",
                "Ten little seconds to go — right to the finish.",
                "Almost there, ten seconds left — keep breathing.",
                "Ten seconds — finish gently and strong."
            )
        )
        CoachPersona.BOXING_CORNER -> pickVaried(
            "ten_${persona.id}",
            listOf(
                "Ten seconds — finish the round strong.",
                "Clapper's right there, ten seconds — stay busy.",
                "Last ten seconds. Don't coast to the bell.",
                "Ten seconds left — clean work all the way out.",
                "Ten to go — close this round right."
            )
        )
        CoachPersona.WARRIOR_ARC -> pickVaried(
            "ten_${persona.id}",
            listOf(
                "Ten seconds. Stay calm to the end.",
                "Last ten. Breathe steady, hold your line.",
                "Ten seconds remaining. Don't rush the finish.",
                "Ten seconds. Quiet control.",
                "Almost done — ten steady seconds."
            )
        )
    }

    fun finalRepsLine(persona: CoachPersona): String = when (persona) {
        CoachPersona.MILITARY_DRILL -> pickVaried(
            "final_${persona.id}",
            listOf(
                "Last two reps — make these your cleanest ones.",
                "Two more right here. Breathe out and drive.",
                "Just two left — stay tight and finish strong.",
                "Final two reps. Don't rush them — own them.",
                "Two to go — right here with you."
            )
        )
        CoachPersona.TOUGH_LOVE -> pickVaried(
            "final_${persona.id}",
            listOf(
                "Last two reps — this is the whole point of the set.",
                "Two more! Don't cut the depth now.",
                "Final two — fight for every inch of them.",
                "Two left — show yourself you've got it.",
                "Last two reps right here. Finish them clean."
            )
        )
        CoachPersona.KIND_COACH -> pickVaried(
            "final_${persona.id}",
            listOf(
                "Just two more reps — you've got this, nice and smooth.",
                "Final two — take a breath and bring it home.",
                "Last two reps, almost there — stay gentle on your joints.",
                "Two more to finish — really proud of how steady you are.",
                "Last two — breathe out and finish clean."
            )
        )
        CoachPersona.BOXING_CORNER -> pickVaried(
            "final_${persona.id}",
            listOf(
                "Last two reps — finish right through the bell.",
                "Two more! Stay crisp, don't drop your hands.",
                "Final two — strong finish right here.",
                "Two left — close the round clean.",
                "Last two reps — bring it home."
            )
        )
        CoachPersona.WARRIOR_ARC -> pickVaried(
            "final_${persona.id}",
            listOf(
                "Last two reps. Full control.",
                "Two more. Slow breath, clean line.",
                "Final two — stay calm through the burn.",
                "Two left. Finish with poise.",
                "Last two. Deliberate and steady."
            )
        )
    }

    fun setCompletedLine(
        persona: CoachPersona,
        setNumber: Int,
        nextLabel: String,
        restSeconds: Int
    ): String {
        val nextTail = nextLabel.trim().takeIf { it.isNotEmpty() }?.let { " $it." }.orEmpty()
        return when (persona) {
            CoachPersona.MILITARY_DRILL -> pickVaried(
                "done_${persona.id}",
                listOf(
                    "Good set — that's set $setNumber in the bank. Take $restSeconds seconds and breathe.$nextTail",
                    "Nice work on set $setNumber. Shake it out for $restSeconds seconds.$nextTail",
                    "Set $setNumber done — clean effort. Grab a sip of water, $restSeconds seconds rest.$nextTail",
                    "Solid work right there — set $setNumber finished. $restSeconds seconds to recover.$nextTail",
                    "Alright, set $setNumber's done. Catch your breath for $restSeconds seconds.$nextTail"
                )
            )
            CoachPersona.TOUGH_LOVE -> pickVaried(
                "done_${persona.id}",
                listOf(
                    "There you go — set $setNumber done. Grab $restSeconds seconds and shake it off.$nextTail",
                    "Respect — you didn't cut set $setNumber short. Take $restSeconds seconds.$nextTail",
                    "Set $setNumber's in the books. Catch your breath for $restSeconds seconds.$nextTail",
                    "Good grit on set $setNumber. $restSeconds seconds on the clock.$nextTail",
                    "Yeah, that's how you finish set $setNumber. Recover for $restSeconds seconds.$nextTail"
                )
            )
            CoachPersona.KIND_COACH -> pickVaried(
                "done_${persona.id}",
                listOf(
                    "Really nice work on set $setNumber. Let your breath slow down for $restSeconds seconds.$nextTail",
                    "Awesome job — set $setNumber is done. Take $restSeconds seconds, grab some water.$nextTail",
                    "You did great on set $setNumber. Drop your shoulders and rest for $restSeconds seconds.$nextTail",
                    "Set $setNumber finished — take a well-earned $restSeconds seconds to recover.$nextTail",
                    "Love that effort on set $setNumber. Breathe easy for $restSeconds seconds.$nextTail"
                )
            )
            CoachPersona.BOXING_CORNER -> pickVaried(
                "done_${persona.id}",
                listOf(
                    "Time! Strong round $setNumber — take $restSeconds seconds in the corner.$nextTail",
                    "Good round $setNumber. Big breath in, shake your arms out for $restSeconds seconds.$nextTail",
                    "Round $setNumber's yours. Recover for $restSeconds seconds.$nextTail",
                    "Clean work on round $setNumber. Catch your wind — $restSeconds seconds.$nextTail",
                    "That's round $setNumber done. Stay loose for $restSeconds seconds.$nextTail"
                )
            )
            CoachPersona.WARRIOR_ARC -> pickVaried(
                "done_${persona.id}",
                listOf(
                    "Set $setNumber complete. Exhale and take $restSeconds seconds.$nextTail",
                    "Well held on set $setNumber. Recover your breath for $restSeconds seconds.$nextTail",
                    "Set $setNumber is done. Be still for $restSeconds seconds.$nextTail",
                    "Good composure on set $setNumber. $restSeconds seconds to reset.$nextTail",
                    "Set $setNumber finished. Slow breath for $restSeconds seconds.$nextTail"
                )
            )
        }
    }

    fun restReminderLine(persona: CoachPersona, remainingSec: Int, nextExerciseName: String): String =
        if (remainingSec >= 25) {
            when (persona) {
                CoachPersona.MILITARY_DRILL -> pickVaried(
                    "rest30_${persona.id}",
                    listOf(
                        "About thirty seconds left. Grab a sip of water — $nextExerciseName is next.",
                        "Thirty seconds to go. Shake out your legs and get ready for $nextExerciseName.",
                        "Half a minute left on rest. Next up is $nextExerciseName.",
                        "Thirty seconds. Take a couple deep breaths before $nextExerciseName."
                    )
                )
                CoachPersona.TOUGH_LOVE -> pickVaried(
                    "rest30_${persona.id}",
                    listOf(
                        "Thirty seconds left — don't get too cozy on the couch, $nextExerciseName is up next.",
                        "Half a minute left. Put the phone down — $nextExerciseName is coming.",
                        "Thirty seconds. Catch your breath, we've got $nextExerciseName next.",
                        "Thirty seconds on the clock. Head back in the game for $nextExerciseName."
                    )
                )
                CoachPersona.KIND_COACH -> pickVaried(
                    "rest30_${persona.id}",
                    listOf(
                        "Thirty seconds left to rest. Shake out your arms — $nextExerciseName is coming up.",
                        "You've got thirty seconds. Take a sip of water, next up is $nextExerciseName.",
                        "Half a minute left. Breathe easy — we'll move into $nextExerciseName soon.",
                        "Thirty seconds of rest left. No rush, $nextExerciseName is next."
                    )
                )
                CoachPersona.BOXING_CORNER -> pickVaried(
                    "rest30_${persona.id}",
                    listOf(
                        "Thirty seconds in the corner. Stay loose — $nextExerciseName is up next.",
                        "Half a minute left. Slow your heart rate down before $nextExerciseName.",
                        "Thirty seconds. Shake your hands out, $nextExerciseName is coming.",
                        "Thirty seconds to go. Eyes up for $nextExerciseName."
                    )
                )
                CoachPersona.WARRIOR_ARC -> pickVaried(
                    "rest30_${persona.id}",
                    listOf(
                        "Thirty seconds. Settle your breath before $nextExerciseName.",
                        "Half a minute left. Prepare calmly for $nextExerciseName.",
                        "Thirty seconds to reset — $nextExerciseName is next.",
                        "Thirty seconds. Stay loose for $nextExerciseName."
                    )
                )
            }
        } else {
            when (persona) {
                CoachPersona.MILITARY_DRILL -> pickVaried(
                    "rest15_${persona.id}",
                    listOf(
                        "Fifteen seconds — start getting set for $nextExerciseName.",
                        "Fifteen seconds left. Step into position for $nextExerciseName.",
                        "Almost up — fifteen seconds till $nextExerciseName.",
                        "Fifteen seconds. Take one good breath for $nextExerciseName."
                    )
                )
                CoachPersona.TOUGH_LOVE -> pickVaried(
                    "rest15_${persona.id}",
                    listOf(
                        "Fifteen seconds — up you go, $nextExerciseName is right here.",
                        "Fifteen seconds left. Eyes up for $nextExerciseName.",
                        "Almost time — get in position for $nextExerciseName.",
                        "Fifteen seconds. Lock in for $nextExerciseName."
                    )
                )
                CoachPersona.KIND_COACH -> pickVaried(
                    "rest15_${persona.id}",
                    listOf(
                        "Fifteen seconds left — gently make your way into position for $nextExerciseName.",
                        "Almost ready — fifteen seconds before $nextExerciseName.",
                        "Fifteen seconds. Find a comfy stance for $nextExerciseName.",
                        "Just fifteen seconds left — take one slow breath before $nextExerciseName."
                    )
                )
                CoachPersona.BOXING_CORNER -> pickVaried(
                    "rest15_${persona.id}",
                    listOf(
                        "Fifteen seconds — off the stool, $nextExerciseName is up.",
                        "Fifteen seconds left. Step back in for $nextExerciseName.",
                        "Almost bell time — get set for $nextExerciseName.",
                        "Fifteen seconds. Stay sharp for $nextExerciseName."
                    )
                )
                CoachPersona.WARRIOR_ARC -> pickVaried(
                    "rest15_${persona.id}",
                    listOf(
                        "Fifteen seconds. Take your stance for $nextExerciseName.",
                        "Almost time. Quiet focus for $nextExerciseName.",
                        "Fifteen seconds left. Settle in for $nextExerciseName.",
                        "Fifteen seconds. Ready yourself for $nextExerciseName."
                    )
                )
            }
        }

    fun restCompleteLine(persona: CoachPersona, nextExercise: String): String = when (persona) {
        CoachPersona.MILITARY_DRILL -> pickVaried(
            "restdone_${persona.id}",
            listOf(
                "Rest is up — let's get into $nextExercise.",
                "Alright, time's up. Back to work on $nextExercise.",
                "Here we go — $nextExercise.",
                "Ready — let's start $nextExercise.",
                "Rest done. Step into $nextExercise."
            )
        )
        CoachPersona.TOUGH_LOVE -> pickVaried(
            "restdone_${persona.id}",
            listOf(
                "Time's up — back at it on $nextExercise.",
                "Break's over — let's hit $nextExercise.",
                "Alright, no stalling — $nextExercise, let's go.",
                "Clock's done. Show up on $nextExercise.",
                "Back to work — $nextExercise."
            )
        )
        CoachPersona.KIND_COACH -> pickVaried(
            "restdone_${persona.id}",
            listOf(
                "Rest is done — whenever you're ready, let's start $nextExercise.",
                "Alright, let's ease into $nextExercise together.",
                "Break's wrapped up — nice slow breath, into $nextExercise.",
                "Ready when you are for $nextExercise.",
                "Let's move gently into $nextExercise."
            )
        )
        CoachPersona.BOXING_CORNER -> pickVaried(
            "restdone_${persona.id}",
            listOf(
                "Time — back in for $nextExercise.",
                "Bell's ringing — step into $nextExercise.",
                "Hands up — let's work $nextExercise.",
                "Round's starting — $nextExercise.",
                "Back out there for $nextExercise."
            )
        )
        CoachPersona.WARRIOR_ARC -> pickVaried(
            "restdone_${persona.id}",
            listOf(
                "Rest complete. Begin $nextExercise.",
                "Breathe out, and step into $nextExercise.",
                "Time. Move calmly into $nextExercise.",
                "Begin $nextExercise.",
                "Back to work — $nextExercise."
            )
        )
    }

    fun targetRepsCompleteLine(persona: CoachPersona): String = when (persona) {
        CoachPersona.MILITARY_DRILL -> pickVaried(
            "repsdone_${persona.id}",
            listOf(
                "Good set — take your breather.",
                "Nice work right there. Rest up.",
                "Clean reps all the way through. Catch your breath.",
                "That's a wrap on that set — well done.",
                "Solid work. Take a second to shake it out."
            )
        )
        CoachPersona.TOUGH_LOVE -> pickVaried(
            "repsdone_${persona.id}",
            listOf(
                "There you go — honest set. Catch your breath.",
                "Solid grit right there. Take your rest.",
                "You earned that breather — good set.",
                "Boom — every single rep counted. Shake it off.",
                "Respect. That was a real set."
            )
        )
        CoachPersona.KIND_COACH -> pickVaried(
            "repsdone_${persona.id}",
            listOf(
                "Really nice job — all done, take a big slow breath.",
                "Awesome set! Drop your shoulders and rest.",
                "You handled that so well — take a breather.",
                "All reps done, great control. Catch your breath.",
                "Proud of you on that one — rest easy."
            )
        )
        CoachPersona.BOXING_CORNER -> pickVaried(
            "repsdone_${persona.id}",
            listOf(
                "Clean round — shake your arms out and breathe.",
                "Good round right there. Back to the corner.",
                "Sharp work. Catch your wind.",
                "That's how you close a round — recover.",
                "Strong finish. Take your breather."
            )
        )
        CoachPersona.WARRIOR_ARC -> pickVaried(
            "repsdone_${persona.id}",
            listOf(
                "Set complete. Let your breath settle.",
                "Well done. Recover quietly.",
                "Clean control. Take your rest.",
                "Finished. Exhale and reset.",
                "Good poise. Rest now."
            )
        )
    }

    fun prCelebrationLine(
        persona: CoachPersona,
        exerciseName: String,
        newBestLabel: String,
        userName: String = ""
    ): String {
        val cleanName = userName.trim()
        val prefix = if (cleanName.isNotEmpty()) "$cleanName, " else ""
        return when (persona) {
            CoachPersona.MILITARY_DRILL -> pickVaried(
                "pr_${persona.id}",
                listOf(
                    "${prefix}hold on — you just set a new personal best on $exerciseName, $newBestLabel. Really well earned.",
                    "${prefix}that's a brand-new personal record on $exerciseName, $newBestLabel. You worked for that one.",
                    "${prefix}new personal best on $exerciseName, $newBestLabel. Take a second to feel proud of that."
                )
            )
            CoachPersona.TOUGH_LOVE -> pickVaried(
                "pr_${persona.id}",
                listOf(
                    "${prefix}there it is — new personal record on $exerciseName, $newBestLabel. Told you that you had more in you.",
                    "${prefix}new personal best on $exerciseName, $newBestLabel. That's real progress — nobody handed you that.",
                    "${prefix}you just beat your best on $exerciseName, $newBestLabel. Respect."
                )
            )
            CoachPersona.KIND_COACH -> pickVaried(
                "pr_${persona.id}",
                listOf(
                    "${prefix}oh, that was awesome — you just hit a brand-new personal best on $exerciseName, $newBestLabel!",
                    "${prefix}I'm genuinely proud of you — new personal best on $exerciseName, $newBestLabel.",
                    "${prefix}you did it! A new personal record on $exerciseName, $newBestLabel. Soak that in."
                )
            )
            CoachPersona.BOXING_CORNER -> pickVaried(
                "pr_${persona.id}",
                listOf(
                    "${prefix}new personal best on $exerciseName, $newBestLabel. That's real growth right there.",
                    "${prefix}you just topped your record on $exerciseName, $newBestLabel. Sharp work.",
                    "${prefix}brand-new best on $exerciseName, $newBestLabel — that's what showing up builds."
                )
            )
            CoachPersona.WARRIOR_ARC -> pickVaried(
                "pr_${persona.id}",
                listOf(
                    "${prefix}new personal best on $exerciseName, $newBestLabel. Earned cleanly, rep by rep.",
                    "${prefix}you just moved past your old limit on $exerciseName, $newBestLabel. Well done.",
                    "${prefix}new personal record on $exerciseName, $newBestLabel. Quiet strength."
                )
            )
        }
    }

    /**
     * Core high-frequency cues that can be quietly pre-warmed into the on-device neural cache
     * when a user opens a workout so mid-set audio plays with zero latency and 100% offline.
     */
    fun corePrefetchCuesForPersona(persona: CoachPersona): List<Pair<CoachEmotionalMoment, String>> {
        return listOf(
            CoachEmotionalMoment.REP_COUNT to "Three",
            CoachEmotionalMoment.REP_COUNT to "Two",
            CoachEmotionalMoment.REP_COUNT to "One",
            CoachEmotionalMoment.KICKOFF to kickoffGoLine(persona, "", isTimed = false, targetCount = 0),
            CoachEmotionalMoment.HALFWAY to halfwayMilestoneLine(persona),
            CoachEmotionalMoment.FINAL_PUSH to tenSecondsLeftLine(persona),
            CoachEmotionalMoment.FINAL_PUSH to finalRepsLine(persona),
            CoachEmotionalMoment.SET_DONE to targetRepsCompleteLine(persona)
        )
    }
}
