package com.example

import com.example.data.local.CalibrationProfileState
import com.example.domain.AlarmSoundSource
import com.example.domain.ApexMonetizationEngine
import com.example.domain.CoachEmotionalMoment
import com.example.domain.CoachPersona
import com.example.domain.CoachPersonaCatalog
import com.example.domain.CoachVoiceGender
import com.example.system.CoachPersonaAudioEngine
import com.example.system.ExpressiveCoachVoiceEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the natural audio, expressive neural voice, and human coaching script invariants:
 * - Natural TTS pitch/rate ranges (zero robotic distortion)
 * - Zero AI-template clichés or synthetic theme-sound promises across ALL variant pools
 * - Anti-repeat rotation so consecutive workout cues never repeat the same canned line
 * - Distinct Gemini prebuilt voices + emotional acting directions per Persona x Gender x Moment
 * - Phrase-chunked breath pauses for offline local TTS fallback
 * - Deterministic local WAV cache keys and valid RIFF/WAVE wrapping
 */
class NaturalAudioAndVoiceAuditTest {

    @Test
    fun allCoachPersonas_useNaturalHumanPitchAndSpeechRateBounds() {
        CoachPersona.entries.forEach { persona ->
            assertTrue(
                "${persona.id} pitch ${persona.ttsPitch} out of natural range [0.94..1.04]",
                persona.ttsPitch in 0.94f..1.04f
            )
            assertTrue(
                "${persona.id} speechRate ${persona.ttsSpeechRate} out of natural range [0.94..1.05]",
                persona.ttsSpeechRate in 0.94f..1.05f
            )
        }
    }

    @Test
    fun defaultAlarmSoundSource_isPhoneRingtone_notSyntheticSoundscape() {
        assertEquals(AlarmSoundSource.PHONE_RINGTONE, AlarmSoundSource.fromId(null))
        assertEquals(AlarmSoundSource.PHONE_RINGTONE, AlarmSoundSource.fromId(""))
        assertEquals(AlarmSoundSource.PHONE_RINGTONE, CalibrationProfileState().alarmSoundSource)
    }

    @Test
    fun coachScriptsAndMetadata_containZeroSyntheticThemeOrAiClicheStringsAcrossAllVariants() {
        CoachPersonaCatalog.resetVariantCursorsForTest()
        val bannedFragments = listOf(
            "ding ding",
            "war drums",
            "main character",
            "soldier, negative",
            "unleash!",
            "boom!",
            "getting spicy",
            "bugle",
            "marimba",
            "taiko",
            "siren",
            "drill sergeant",
            "momentum intact",
            "consistency beats mood",
            "quiet work pays off",
            "keep the same standard"
        )

        val allStrings = buildList {
            CoachPersona.entries.forEach { p ->
                add(p.title)
                add(p.badgeTag)
                add(p.subtitle)
                add(p.soundscapeTitle)
                add(ApexMonetizationEngine.onboardingPreviewQuote(p, "Alex"))
                addAll(CoachPersonaCatalog.alarmScreenHypeLines(p))
                add(CoachPersonaCatalog.dismissGuardNudge(p))
                for (attempt in 1..3) {
                    val (h, b) = CoachPersonaCatalog.alarmNotificationHeadline(p, attempt, "Upper Push", 7)
                    add(h)
                    add(b)
                    addAll(CoachPersonaCatalog.alarmVoiceCallouts(p, attempt, "Upper Push", "Alex"))
                }
                repeat(7) {
                    add(CoachPersonaCatalog.previewSampleLine(p, "Alex"))
                    for (set in 1..3) {
                        add(CoachPersonaCatalog.workoutLeadInLine(p, set, "Push-Ups", "12 reps", set == 1))
                    }
                    add(CoachPersonaCatalog.kickoffGoLine(p, "Plank", true, 45))
                    add(CoachPersonaCatalog.kickoffGoLine(p, "Squats", false, 12))
                    add(CoachPersonaCatalog.halfwayMilestoneLine(p))
                    add(CoachPersonaCatalog.tenSecondsLeftLine(p))
                    add(CoachPersonaCatalog.finalRepsLine(p))
                    add(CoachPersonaCatalog.setCompletedLine(p, 1, "Next: Rows", 60))
                    add(CoachPersonaCatalog.restReminderLine(p, 30, "Rows"))
                    add(CoachPersonaCatalog.restReminderLine(p, 15, "Rows"))
                    add(CoachPersonaCatalog.restCompleteLine(p, "Rows"))
                    add(CoachPersonaCatalog.targetRepsCompleteLine(p))
                    add(CoachPersonaCatalog.prCelebrationLine(p, "Bench Press", "80 kg × 8", "Alex"))
                }
            }
        }

        allStrings.forEach { line ->
            val lower = line.lowercase()
            bannedFragments.forEach { banned ->
                assertFalse(
                    "Found banned AI/synthetic cliché '$banned' in: $line",
                    lower.contains(banned)
                )
            }
        }
    }

    @Test
    fun workoutCoachingMoments_rotateHumanVariantsWithoutBackToBackRepeats() {
        CoachPersonaCatalog.resetVariantCursorsForTest()
        CoachPersona.entries.forEach { persona ->
            val halfwaySamples = (1..5).map { CoachPersonaCatalog.halfwayMilestoneLine(persona) }
            assertTrue(
                "${persona.id} halfway lines should have at least 4 distinct variants",
                halfwaySamples.toSet().size >= 4
            )
            val setDoneSamples = (1..5).map {
                CoachPersonaCatalog.setCompletedLine(persona, 1, "Next: Rows", 60)
            }
            assertTrue(
                "${persona.id} set-completed lines should have at least 4 distinct variants",
                setDoneSamples.toSet().size >= 4
            )
            val finalRepSamples = (1..5).map { CoachPersonaCatalog.finalRepsLine(persona) }
            assertTrue(
                "${persona.id} final-rep lines should have at least 4 distinct variants",
                finalRepSamples.toSet().size >= 4
            )
        }
    }

    @Test
    fun neuralVoiceCatalog_mapsDistinctVoicesPerGenderAndEmotionalDirections() {
        val maleVoices = CoachPersona.entries.map {
            CoachPersonaCatalog.prebuiltGeminiVoiceName(it, CoachVoiceGender.MALE)
        }
        val femaleVoices = CoachPersona.entries.map {
            CoachPersonaCatalog.prebuiltGeminiVoiceName(it, CoachVoiceGender.FEMALE)
        }
        assertEquals("Each persona should map to a unique male Gemini voice", 5, maleVoices.toSet().size)
        assertEquals("Each persona should map to a unique female Gemini voice", 5, femaleVoices.toSet().size)
        assertTrue("Male and female voice pools must be distinct", maleVoices.intersect(femaleVoices.toSet()).isEmpty())

        CoachPersona.entries.forEach { persona ->
            assertEquals(
                "Displayed onboarding quote must match spoken preview audio word-for-word",
                CoachPersonaCatalog.onboardingPreviewLine(persona, "Alex"),
                ApexMonetizationEngine.onboardingPreviewQuote(persona, "Alex")
            )
            CoachEmotionalMoment.entries.forEach { moment ->
                val direction = CoachPersonaCatalog.voiceDirectionFor(persona, moment)
                assertTrue(direction.length >= 40)
                assertFalse(direction.contains("Delivery:"))
                assertFalse(direction.contains("Line:"))
            }
        }
    }

    @Test
    fun offlineFallbackTts_splitsMultiClauseScriptsIntoNaturalBreathPauses() {
        val sample = "Hey Alex — really glad you're here today. Take one slow breath in... drop your shoulders."
        val clauses = CoachPersonaAudioEngine.splitIntoNaturalClauses(sample)
        assertTrue("Expected at least 3 natural clauses, got ${clauses.size}", clauses.size >= 3)
        assertTrue("Expected real silent pause between clauses", clauses.dropLast(1).any { it.second >= 150L })
        assertEquals("Last clause should have 0 trailing pause", 0L, clauses.last().second)
    }

    @Test
    fun expressiveVoiceCache_keysAreDeterministicAndWrapRawPcmAsValidWav() {
        val keyA = ExpressiveCoachVoiceEngine.buildCacheKey(
            CoachPersona.KIND_COACH,
            CoachVoiceGender.FEMALE,
            CoachEmotionalMoment.PREVIEW,
            "Hey Alex — glad you're here."
        )
        val keyB = ExpressiveCoachVoiceEngine.buildCacheKey(
            CoachPersona.KIND_COACH,
            CoachVoiceGender.FEMALE,
            CoachEmotionalMoment.PREVIEW,
            "  Hey Alex —   glad you're here.  "
        )
        val keyDifferentMoment = ExpressiveCoachVoiceEngine.buildCacheKey(
            CoachPersona.KIND_COACH,
            CoachVoiceGender.FEMALE,
            CoachEmotionalMoment.FINAL_PUSH,
            "Hey Alex — glad you're here."
        )
        assertEquals("Whitespace-normalized identical cues must share the same cache file", keyA, keyB)
        assertNotEquals("Different emotional moments must cache separately", keyA, keyDifferentMoment)

        val fakePcm = ByteArray(4800) { (it % 127).toByte() }
        val wav = ExpressiveCoachVoiceEngine.normalizeToStandardWav(fakePcm, "audio/L16;codec=pcm;rate=24000")
        assertNotNull(wav)
        assertEquals(44 + fakePcm.size, wav!!.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
    }

    @Test
    fun expressiveVoicePrompts_useDelimitedTranscriptAndSafeRepCountFormat() {
        val repPrompt = ExpressiveCoachVoiceEngine.buildTtsPrompt(
            CoachPersona.MILITARY_DRILL,
            CoachEmotionalMoment.REP_COUNT,
            "Three"
        )
        assertTrue(repPrompt.contains("#### TRANSCRIPT"))
        assertTrue(repPrompt.endsWith("Three"))
        assertFalse(repPrompt.startsWith("Say as a"))

        val coachPrompt = ExpressiveCoachVoiceEngine.buildTtsPrompt(
            CoachPersona.KIND_COACH,
            CoachEmotionalMoment.PREVIEW,
            "Hey Alex — glad you're here."
        )
        assertTrue(coachPrompt.contains("### DIRECTOR'S NOTES"))
        assertTrue(coachPrompt.contains("#### TRANSCRIPT"))
        assertTrue(coachPrompt.endsWith("Hey Alex — glad you're here."))
    }
}
