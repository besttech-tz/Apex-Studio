package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ExerciseAnimationType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val StagePureWhite = Color(0xFFFFFFFF)
private val StageElectricBlue = Color(0xFF1D63ED)

/**
 * Biomechanical live personal-coach specification & natural trainer voice lines for all 17 exercises.
 */
data class LiveCoachMovementGuide(
    @DrawableRes val photoRes: Int,
    val cropBiasY: Float = -0.15f,
    val startsAtTop: Boolean = true,
    val isHoldMove: Boolean = false,
    val topTrackLabel: String = "TOP",
    val bottomTrackLabel: String = "BOTTOM",
    val phaseOneCommand: String,
    val phaseOneCue: String,
    val phaseOneCoachDialogue: String,
    val phaseTwoCommand: String,
    val phaseTwoCue: String,
    val phaseTwoCoachDialogue: String,
    val setupRule: String,
    val shortDriveVoiceCue: String,
    val spokenFormBreathingTip: String,
    val phaseOneBreath: String = "INHALE",
    val phaseTwoBreath: String = "EXHALE"
)

fun resolveLiveCoachGuide(
    type: ExerciseAnimationType,
    exerciseName: String = ""
): LiveCoachMovementGuide {
    val lower = exerciseName.trim().lowercase()
    if (lower.isNotEmpty()) {
        resolveNameSpecificCoachGuide(lower)?.let { return it }
    }
    return resolveDefaultEnumCoachGuide(type)
}

private fun resolveNameSpecificCoachGuide(lower: String): LiveCoachMovementGuide? = when {
    // 1. Stretches, Mobility Openers & Calm Breathwork (NEVER shout lunge/row/pike strength cues!)
    "hip flexor" in lower || "hip lunge stretch" in lower || "hip & calf stretch" in lower ||
        ("runner" in lower && ("stretch" in lower || "hold" in lower)) -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_posture_stretch_1794570082806,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "INHALE",
        bottomTrackLabel = "RELEASE",
        phaseOneCommand = "SINK HIPS GENTLY",
        phaseOneCue = "Tuck tailbone • keep chest tall",
        phaseOneCoachDialogue = "Inhale tall and gently sink your hips forward...",
        phaseTwoCommand = "EXHALE & RELEASE",
        phaseTwoCue = "Soften hip flexors • slow breath",
        phaseTwoCoachDialogue = "Exhale slowly and let front-hip tension melt away...",
        setupRule = "Half-kneeling lunge, tuck tailbone slightly — hold gentle front-hip stretch and breathe.",
        shortDriveVoiceCue = "Keep your chest tall and breathe slowly into the stretch",
        spokenFormBreathingTip = "Tuck your tailbone gently, relax your shoulders, and take slow five-second exhales."
    )

    ("lat" in lower || "side-waist" in lower || "intercostal" in lower) &&
        ("stretch" in lower || "lengthening" in lower || "decompression" in lower || "release" in lower) -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_posture_stretch_1794570082806,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "REACH",
        bottomTrackLabel = "EXHALE",
        phaseOneCommand = "REACH ARMS LONG",
        phaseOneCue = "Sink hips back • lengthen spine",
        phaseOneCoachDialogue = "Inhale into your upper back as arms reach forward...",
        phaseTwoCommand = "EXHALE & SOFTEN",
        phaseTwoCue = "Melt chest gently toward mat",
        phaseTwoCoachDialogue = "Exhale slowly and lengthen your lats...",
        setupRule = "Kneel on mat, sit hips toward heels, reach arms long — breathe deeply into side ribs.",
        shortDriveVoiceCue = "Sink your hips back and let your lats lengthen calmly",
        spokenFormBreathingTip = "Inhale into your back ribs, and exhale as your chest softens toward the mat."
    )

    ("overhead" in lower || "tricep" in lower || "trapezius" in lower || "wrist" in lower) &&
        ("stretch" in lower || "release" in lower) -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_posture_stretch_1794570082806,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "TALL",
        bottomTrackLabel = "RELAX",
        phaseOneCommand = "LENGTHEN TALL",
        phaseOneCue = "Keep ribs tucked • gentle tension",
        phaseOneCoachDialogue = "Inhale tall without arching your lower back...",
        phaseTwoCommand = "EXHALE & SOFTEN",
        phaseTwoCue = "Drop shoulders away from ears",
        phaseTwoCoachDialogue = "Exhale slowly and release shoulder tension...",
        setupRule = "Stand or sit tall, ribs tucked — hold gentle pain-free stretch with calm nasal breaths.",
        shortDriveVoiceCue = "Keep your ribs down and breathe out shoulder tension",
        spokenFormBreathingTip = "Hold gentle pain-free tension, keep your neck relaxed, and exhale slowly."
    )

    "hamstring" in lower && "stretch" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_posture_stretch_1794570082806,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "HINGE",
        bottomTrackLabel = "LENGTHEN",
        phaseOneCommand = "HINGE GENTLY",
        phaseOneCue = "Soft knees • neutral spine",
        phaseOneCoachDialogue = "Inhale with a long spine and soft knees...",
        phaseTwoCommand = "EXHALE & LENGTHEN",
        phaseTwoCue = "Relax back of thighs • no bouncing",
        phaseTwoCoachDialogue = "Exhale slowly into a calm hamstring stretch...",
        setupRule = "Keep knees slightly soft and hinge from the hips until a mild, comfortable stretch.",
        shortDriveVoiceCue = "Never bounce — breathe slowly into the back of your thighs",
        spokenFormBreathingTip = "Keep a slight bend in your knees and lengthen smoothly on each exhale."
    )

    ("chest" in lower && ("opener" in lower || "stretch" in lower)) ||
        "posture opener" in lower || "scapular" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_posture_stretch_1794570082806,
        startsAtTop = false,
        isHoldMove = false,
        topTrackLabel = "OPEN",
        bottomTrackLabel = "RESET",
        phaseOneCommand = "OPEN CHEST WIDE",
        phaseOneCue = "Draw shoulder blades down & back",
        phaseOneCoachDialogue = "Inhale opening your chest and collarbones wide...",
        phaseTwoCommand = "GLIDE SMOOTH",
        phaseTwoCue = "Keep traps relaxed away from ears",
        phaseTwoCoachDialogue = "Exhale smoothly keeping shoulders low...",
        setupRule = "Stand tall with ribs stacked — sweep arms open smoothly and pinch shoulder blades gently.",
        shortDriveVoiceCue = "Open your collarbones wide while keeping shoulders away from ears",
        spokenFormBreathingTip = "Inhale as your chest opens wide, and exhale smoothly with relaxed shoulders."
    )

    "squat opener" in lower || ("dynamic" in lower && "squat" in lower) -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_home_wakeup_1794570079145,
        startsAtTop = true,
        isHoldMove = false,
        topTrackLabel = "TALL",
        bottomTrackLabel = "OPEN HIPS",
        phaseOneCommand = "EASE INTO SQUAT",
        phaseOneCue = "Warm hips, knees & ankles smoothly",
        phaseOneCoachDialogue = "Inhale easing smoothly into squat depth...",
        phaseTwoCommand = "RISE SMOOTH",
        phaseTwoCue = "Heels planted • steady warm-up pace",
        phaseTwoCoachDialogue = "Exhale standing tall at an easy warm-up rhythm...",
        setupRule = "Feet shoulder-width — sink smoothly to comfortable warm-up depth to lubricate joints.",
        shortDriveVoiceCue = "Move at a calm warm-up pace and keep heels grounded",
        spokenFormBreathingTip = "Inhale as you ease down to open your hips, and exhale rising smoothly."
    )

    "cat-cow" in lower || "cobra" in lower || "thoracic" in lower || "ribcage" in lower ||
        "diaphragmatic" in lower || "box-breath" in lower || "mewing" in lower || "humming" in lower ||
        ("spine" in lower && ("stretch" in lower || "decompress" in lower)) -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_posture_stretch_1794570082806,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "INHALE",
        bottomTrackLabel = "EXHALE",
        phaseOneCommand = "BREATHE DEEP",
        phaseOneCue = "Lengthen spine • shoulders low",
        phaseOneCoachDialogue = "Inhale deeply through your nose, expanding smoothly...",
        phaseTwoCommand = "EXHALE & RELAX",
        phaseTwoCue = "Release neck & lower-back tension",
        phaseTwoCoachDialogue = "Exhale slowly and let tight muscles soften...",
        setupRule = "Move gently without forcing end-range — pair every motion with calm nasal breathing.",
        shortDriveVoiceCue = "Keep your shoulders down and take slow, controlled breaths",
        spokenFormBreathingTip = "Inhale smoothly through your nose, and exhale slowly to release tension."
    )

    // 2. Lower-Body Biomechanical Specifics (RDL, Leg Press, Hip Thrust, Leg Ext, Leg Curl, Calf, Abduction)
    "romanian deadlift" in lower || "rdl" in lower || "stiff-leg" in lower || "pull-through" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_leg_day_power_1794761630544,
        startsAtTop = true,
        topTrackLabel = "LOCKOUT",
        bottomTrackLabel = "HIP HINGE",
        phaseOneCommand = "HINGE HIPS BACK",
        phaseOneCue = "Flat spine • weights skim shins",
        phaseOneCoachDialogue = "Inhale pushing hips straight back with a flat spine...",
        phaseTwoCommand = "DRIVE HIPS TALL!",
        phaseTwoCue = "Squeeze glutes • stand tall",
        phaseTwoCoachDialogue = "Exhale driving hips forward and squeezing glutes!",
        setupRule = "Soft knee bend, lats braced — push hips straight back until hamstring stretch, then stand tall.",
        shortDriveVoiceCue = "Keep your spine flat and push your hips straight back",
        spokenFormBreathingTip = "Inhale as your hips hinge back, and exhale squeezing your glutes to stand tall."
    )

    "leg press" in lower || "hack squat" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_leg_day_power_1794761630544,
        startsAtTop = true,
        topTrackLabel = "PRESS TOP",
        bottomTrackLabel = "90° SLED",
        phaseOneCommand = "LOWER TO 90°",
        phaseOneCue = "Lower back glued to pad • controlled",
        phaseOneCoachDialogue = "Inhale lowering the sled smoothly to ninety degrees...",
        phaseTwoCommand = "PRESS SLED UP!",
        phaseTwoCue = "Drive through heels • keep knees soft at top",
        phaseTwoCoachDialogue = "Exhale driving smoothly through your heels!",
        setupRule = "Anchor hips and lower back firmly into seat pad — lower to 90° and press without locking knees.",
        shortDriveVoiceCue = "Keep your lower back glued to the pad and drive through heels",
        spokenFormBreathingTip = "Inhale as you lower the sled with control, and exhale pressing up smoothly."
    )

    "hip thrust" in lower || "glute bridge" in lower || "frog-pump" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_leg_day_power_1794761630544,
        startsAtTop = false,
        topTrackLabel = "SQUEEZE",
        bottomTrackLabel = "LOWER",
        phaseOneCommand = "THRUST HIPS UP!",
        phaseOneCue = "Push through heels • chin tucked",
        phaseOneCoachDialogue = "Exhale driving hips up and squeezing glutes hard!",
        phaseTwoCommand = "LOWER WITH CONTROL",
        phaseTwoCue = "Keep ribs down • 2s smooth return",
        phaseTwoCoachDialogue = "Inhale lowering your hips under control...",
        setupRule = "Plant heels so shins hit vertical at top — tuck chin, drive hips level, and hold 1–2s squeeze.",
        shortDriveVoiceCue = "Drive through your heels and squeeze glutes at the top",
        spokenFormBreathingTip = "Exhale as you bridge your hips up, pause squeezing glutes, and inhale lowering down."
    )

    "leg extension" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_leg_day_power_1794761630544,
        startsAtTop = false,
        topTrackLabel = "LOCKOUT",
        bottomTrackLabel = "90° BEND",
        phaseOneCommand = "EXTEND KNEES UP!",
        phaseOneCue = "Pause 1s squeezing front quads",
        phaseOneCoachDialogue = "Exhale extending legs up and squeezing quads!",
        phaseTwoCommand = "LOWER 2 SECONDS",
        phaseTwoCue = "Control pad down • hips stay seated",
        phaseTwoCoachDialogue = "Inhale lowering the pad smoothly...",
        setupRule = "Align knees with machine pivot, grip side handles — extend smoothly and hold 1s at top.",
        shortDriveVoiceCue = "Pause one full second at the top to squeeze your quads",
        spokenFormBreathingTip = "Exhale as you extend your knees up, hold one second, and inhale lowering slowly."
    )

    "leg curl" in lower || "hamstring curl" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_leg_day_power_1794761630544,
        startsAtTop = false,
        topTrackLabel = "CURL IN",
        bottomTrackLabel = "STRETCH",
        phaseOneCommand = "CURL HEELS BACK!",
        phaseOneCue = "Pull pad under seat • squeeze hamstrings",
        phaseOneCoachDialogue = "Exhale curling heels back and squeezing hamstrings!",
        phaseTwoCommand = "RELEASE SLOW",
        phaseTwoCue = "3-second controlled return",
        phaseTwoCoachDialogue = "Inhale guiding the pad smoothly forward...",
        setupRule = "Lock thigh pad snug, dorsiflex ankles — curl heels smoothly underneath and resist the return.",
        shortDriveVoiceCue = "Pull heels all the way back and control the return",
        spokenFormBreathingTip = "Exhale curling your heels back, and inhale releasing slowly for three seconds."
    )

    "calf" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_leg_day_power_1794761630544,
        startsAtTop = false,
        topTrackLabel = "TIPTOE",
        bottomTrackLabel = "STRETCH",
        phaseOneCommand = "RISE ON TOES!",
        phaseOneCue = "Pause 1s high on balls of feet",
        phaseOneCoachDialogue = "Exhale rising tall onto the balls of your feet!",
        phaseTwoCommand = "FULL HEEL STRETCH",
        phaseTwoCue = "Lower heels smoothly • zero bounce",
        phaseTwoCoachDialogue = "Inhale lowering into a full calf stretch...",
        setupRule = "Knees straight but unlocked — pause 1s at full tiptoe squeeze and 1s in bottom stretch.",
        shortDriveVoiceCue = "Zero bouncing — pause high on the balls of your feet",
        spokenFormBreathingTip = "Exhale pressing tall onto your toes, and inhale lowering into a deep heel stretch."
    )

    "abductor" in lower || "hip abduction" in lower || "clamshell" in lower ||
        (("kickback" in lower || "donkey kick" in lower) && "tricep" !in lower) -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_leg_day_power_1794761630544,
        startsAtTop = false,
        topTrackLabel = "SQUEEZE",
        bottomTrackLabel = "CONTROL",
        phaseOneCommand = "DRIVE & SQUEEZE!",
        phaseOneCue = "Core braced • isolate outer/upper glute",
        phaseOneCoachDialogue = "Exhale driving out and holding a one-second glute squeeze!",
        phaseTwoCommand = "RETURN SMOOTH",
        phaseTwoCue = "Square hips • zero lower-back arch",
        phaseTwoCoachDialogue = "Inhale returning smoothly under tension...",
        setupRule = "Keep abs braced and pelvis square — isolate glutes cleanly without swinging your torso.",
        shortDriveVoiceCue = "Keep your lower back still and squeeze your glutes at peak",
        spokenFormBreathingTip = "Exhale as your glute contracts to peak, and inhale returning smoothly."
    )

    "wall sit" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_leg_day_power_1794761630544,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "INHALE",
        bottomTrackLabel = "BRACE",
        phaseOneCommand = "BACK FLAT TO WALL",
        phaseOneCue = "Thighs parallel • shins vertical",
        phaseOneCoachDialogue = "Inhale steady keeping your back flat against the wall...",
        phaseTwoCommand = "DRIVE HEELS DOWN",
        phaseTwoCue = "Hands off thighs • steady breathing",
        phaseTwoCoachDialogue = "Exhale steady and hold strong through your quads!",
        setupRule = "Slide back down wall until thighs near parallel, ankles under knees — breathe steadily.",
        shortDriveVoiceCue = "Keep hands off your thighs and press heels into the floor",
        spokenFormBreathingTip = "Press your lower back into the wall and breathe steadily without holding your breath."
    )

    // 3. Upper-Body Pressing, Flys, Shoulders, Arms & Pulling Specifics
    "shoulder press" in lower || "arnold press" in lower || "overhead press" in lower ||
        "military press" in lower || "landmine press" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_gym_program_1794570078368,
        startsAtTop = false,
        topTrackLabel = "OVERHEAD",
        bottomTrackLabel = "SHOULDERS",
        phaseOneCommand = "PRESS UP TALL!",
        phaseOneCue = "Forearms vertical • ribs braced down",
        phaseOneCoachDialogue = "Exhale pressing weights smoothly overhead!",
        phaseTwoCommand = "LOWER TO EARS",
        phaseTwoCue = "Control down • elbows slightly forward",
        phaseTwoCoachDialogue = "Inhale lowering smoothly to shoulder height...",
        setupRule = "Brace core and keep elbows 30° forward of shoulders — press overhead without arching back.",
        shortDriveVoiceCue = "Keep your ribs tucked and press cleanly overhead",
        spokenFormBreathingTip = "Exhale pressing the weights overhead, and inhale lowering smoothly to ear level."
    )

    "face pull" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_back_shoulders_1794761630996,
        startsAtTop = false,
        topTrackLabel = "ROTATE",
        bottomTrackLabel = "REACH",
        phaseOneCommand = "PULL TO FOREHEAD!",
        phaseOneCue = "Elbows high • thumbs rotate back",
        phaseOneCoachDialogue = "Exhale pulling rope to eye level with thumbs back!",
        phaseTwoCommand = "EXTEND SMOOTH",
        phaseTwoCue = "Stand tall • controlled return",
        phaseTwoCoachDialogue = "Inhale extending arms smoothly forward...",
        setupRule = "Set pulley at upper-chest height — pull rope apart toward forehead with external rotation.",
        shortDriveVoiceCue = "Keep elbows high and rotate thumbs backward at peak",
        spokenFormBreathingTip = "Exhale pulling the rope toward your forehead, and inhale extending smoothly."
    )

    "rear-delt" in lower || "rear delt" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_back_shoulders_1794761630996,
        startsAtTop = false,
        topTrackLabel = "SWEEP",
        bottomTrackLabel = "CONTROL",
        phaseOneCommand = "SWEEP REAR DELTS!",
        phaseOneCue = "Wide arc • isolate back of shoulders",
        phaseOneCoachDialogue = "Exhale sweeping elbows wide to fire rear delts!",
        phaseTwoCommand = "LOWER SMOOTH",
        phaseTwoCue = "2-second controlled lowering",
        phaseTwoCoachDialogue = "Inhale lowering weights smoothly under control...",
        setupRule = "Hinge torso or brace chest on incline bench — sweep arms wide without shrugging traps.",
        shortDriveVoiceCue = "Sweep wide with soft elbows to isolate rear shoulders",
        spokenFormBreathingTip = "Exhale sweeping your arms wide, and inhale lowering slowly."
    )

    "pec deck" in lower || "chest fly" in lower || "inner-chest fly" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_raw_strength_1794572460981,
        startsAtTop = false,
        topTrackLabel = "SQUEEZE",
        bottomTrackLabel = "STRETCH",
        phaseOneCommand = "HUG & SQUEEZE!",
        phaseOneCue = "Soft elbows • 1s inner-chest pinch",
        phaseOneCoachDialogue = "Exhale bringing handles together and squeezing chest!",
        phaseTwoCommand = "OPEN STRETCH",
        phaseTwoCue = "Chest proud • controlled pec stretch",
        phaseTwoCoachDialogue = "Inhale opening arms smoothly to chest stretch...",
        setupRule = "Keep shoulder blades tucked into pad and a fixed soft bend in elbows — hug arcs together.",
        shortDriveVoiceCue = "Hold a one-second inner-chest squeeze at the front",
        spokenFormBreathingTip = "Exhale squeezing your chest together, and inhale opening smoothly."
    )

    "pushdown" in lower || "pressdown" in lower || "skull crusher" in lower ||
        ("overhead" in lower && "tricep" in lower) || ("tricep" in lower && ("extension" in lower || "kickback" in lower)) -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_raw_strength_1794572460981,
        startsAtTop = false,
        topTrackLabel = "LOCKOUT",
        bottomTrackLabel = "STRETCH",
        phaseOneCommand = "EXTEND & LOCK!",
        phaseOneCue = "Elbows pinned • squeeze triceps hard",
        phaseOneCoachDialogue = "Exhale extending arms to a full tricep lockout!",
        phaseTwoCommand = "BEND CONTROLLED",
        phaseTwoCue = "Upper arms still • hinge forearms only",
        phaseTwoCoachDialogue = "Inhale bending elbows smoothly into stretch...",
        setupRule = "Freeze upper arms in place so only your forearms move — lock triceps cleanly every rep.",
        shortDriveVoiceCue = "Keep your upper arms frozen and squeeze triceps at lockout",
        spokenFormBreathingTip = "Exhale extending to full tricep lockout, and inhale bending smoothly."
    )

    "dead hang" in lower || "bar hang" in lower || ("feet-supported" in lower && "hold" in lower) -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_back_shoulders_1794761630996,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "ACTIVE HANG",
        bottomTrackLabel = "BREATHE",
        phaseOneCommand = "PACK SHOULDERS",
        phaseOneCue = "Thumbs wrapped • shoulders away from ears",
        phaseOneCoachDialogue = "Inhale steady while gripping firmly with active shoulders...",
        phaseTwoCommand = "EXHALE & LENGTHEN",
        phaseTwoCue = "Relax ribs • decompress spine",
        phaseTwoCoachDialogue = "Exhale slowly while maintaining a solid grip...",
        setupRule = "Wrap thumbs around bar, pull shoulders slightly down from ears, and breathe calmly.",
        shortDriveVoiceCue = "Crush the bar firmly and keep shoulders packed slightly down",
        spokenFormBreathingTip = "Keep your grip firm, shoulders active, and take slow steady breaths."
    )

    "pull-up" in lower || "chin-up" in lower || "muscle-up" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_back_shoulders_1794761630996,
        startsAtTop = false,
        topTrackLabel = "CHIN OVER",
        bottomTrackLabel = "FULL HANG",
        phaseOneCommand = "PULL CHEST TO BAR!",
        phaseOneCue = "Depress shoulders • drive elbows down",
        phaseOneCoachDialogue = "Exhale pulling chest tall toward the bar!",
        phaseTwoCommand = "LOWER CONTROLLED",
        phaseTwoCue = "Zero swing • smooth full-hang stretch",
        phaseTwoCoachDialogue = "Inhale lowering smoothly to an active hang...",
        setupRule = "Start from active hang with core hollow — pull elbows to ribs until chin clears bar.",
        shortDriveVoiceCue = "Drive elbows down to your ribs with zero leg kicking",
        spokenFormBreathingTip = "Exhale pulling your chest up to the bar, and inhale lowering under control."
    )

    ("one-arm" in lower && "row" in lower) || "dumbbell row" in lower ||
        "chest-supported" in lower || ("machine" in lower && "row" in lower) -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_back_shoulders_1794761630996,
        startsAtTop = false,
        topTrackLabel = "SQUEEZE",
        bottomTrackLabel = "STRETCH",
        phaseOneCommand = "ROW TO HIP!",
        phaseOneCue = "Spine neutral • drive elbow back",
        phaseOneCoachDialogue = "Exhale rowing weight cleanly back toward your hip!",
        phaseTwoCommand = "STRETCH LAT",
        phaseTwoCue = "Control weight down without twisting",
        phaseTwoCoachDialogue = "Inhale extending down into a clean lat stretch...",
        setupRule = "Brace torso square — arc elbow back toward hip pocket rather than shrugging up to neck.",
        shortDriveVoiceCue = "Pull with your elbow toward your hip and squeeze your lat",
        spokenFormBreathingTip = "Exhale rowing back toward your hip, and inhale lowering smoothly."
    )

    ("inverted" in lower || "table" in lower || "smith" in lower) && "row" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_back_shoulders_1794761630996,
        startsAtTop = false,
        topTrackLabel = "CHEST TO BAR",
        bottomTrackLabel = "STRAIGHT",
        phaseOneCommand = "PULL CHEST UP!",
        phaseOneCue = "Rigid body line • pinch shoulder blades",
        phaseOneCoachDialogue = "Exhale pulling your sternum cleanly up to the edge!",
        phaseTwoCommand = "LOWER STRAIGHT",
        phaseTwoCue = "Glutes tight • extend arms smoothly",
        phaseTwoCoachDialogue = "Inhale lowering your body in one straight line...",
        setupRule = "Squeeze glutes so body stays straight head-to-heels — pull chest to bar/edge and lower.",
        shortDriveVoiceCue = "Keep hips up in a straight plank as you pull your chest up",
        spokenFormBreathingTip = "Exhale pulling your chest up, and inhale lowering with a straight body."
    )

    // 4. Core, Lower-Ab Raises, Pelvic Kegel & Shoulder-Tap Conditioning
    "kegel" in lower || ("pelvic" in lower && ("hold" in lower || "squeeze" in lower || "lift" in lower)) -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_core_vitality_1794572439738,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "LIFT 5S",
        bottomTrackLabel = "RELAX 5S",
        phaseOneCommand = "EXHALE & LIFT",
        phaseOneCue = "Gentle internal pelvic lift • jaw relaxed",
        phaseOneCoachDialogue = "Exhale gently lifting your pelvic floor inward and up...",
        phaseTwoCommand = "INHALE & RELAX",
        phaseTwoCue = "Release 100% of tension completely",
        phaseTwoCoachDialogue = "Inhale deeply and let the pelvic floor relax completely...",
        setupRule = "Keep glutes, thighs, and stomach soft — isolate internal pelvic lift on exhale, then fully relax.",
        shortDriveVoiceCue = "Full relaxation between lifts is just as important as the squeeze",
        spokenFormBreathingTip = "Exhale gently as you lift inward, and inhale letting go of all tension."
    )

    "hanging" in lower || "knee raise" in lower || "toes-to-bar" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_abs_core_1794570081800,
        startsAtTop = false,
        topTrackLabel = "CURL UP",
        bottomTrackLabel = "CONTROL",
        phaseOneCommand = "CURL PELVIS UP!",
        phaseOneCue = "Lift knees toward chest • zero swing",
        phaseOneCoachDialogue = "Exhale curling knees and pelvis smoothly upward!",
        phaseTwoCommand = "LOWER SLOW",
        phaseTwoCue = "2-second eccentric • stop momentum",
        phaseTwoCoachDialogue = "Inhale lowering legs slowly with zero swinging...",
        setupRule = "Pack shoulders on bar/pads — curl tailbone upward so lower abs work instead of hip swing.",
        shortDriveVoiceCue = "Curl your pelvis up and control the lowering with zero swing",
        spokenFormBreathingTip = "Exhale curling your knees toward your chest, and inhale lowering slowly."
    )

    "leg raise" in lower || "reverse crunch" in lower || "dead-bug" in lower ||
        "deadbug" in lower || "dragon-flag" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_abs_core_1794570081800,
        startsAtTop = false,
        topTrackLabel = "LIFT ABS",
        bottomTrackLabel = "BRACE MAT",
        phaseOneCommand = "CURL LOWER ABS!",
        phaseOneCue = "Lower back glued flat to mat",
        phaseOneCoachDialogue = "Exhale lifting and curling lower abs smoothly!",
        phaseTwoCommand = "LOWER 3 SECONDS",
        phaseTwoCue = "Never let lower back arch off floor",
        phaseTwoCoachDialogue = "Inhale lowering legs slowly while pressing spine flat...",
        setupRule = "Press lower back firmly into mat — only lower legs as far as your spine stays flat.",
        shortDriveVoiceCue = "Keep your lower back glued flat to the mat throughout",
        spokenFormBreathingTip = "Exhale engaging your lower abs, and inhale lowering slowly without arching."
    )

    "shoulder tap" in lower || "mountain-climber" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_abs_core_1794570081800,
        startsAtTop = true,
        isHoldMove = false,
        topTrackLabel = "BRACE",
        bottomTrackLabel = "TAP",
        phaseOneCommand = "LOCK HIPS STILL",
        phaseOneCue = "Feet slightly wide • glutes squeezed",
        phaseOneCoachDialogue = "Keep hips rock-steady as you alternate taps...",
        phaseTwoCommand = "CRISP TAP & BREATHE!",
        phaseTwoCue = "Zero hip sway • steady rhythmic breath",
        phaseTwoCoachDialogue = "Exhale steadily — zero hip twist on each tap!",
        setupRule = "High plank with feet shoulder-width — tap opposite shoulders crisply without rocking hips.",
        shortDriveVoiceCue = "Freeze your hips level and breathe steadily as you tap",
        spokenFormBreathingTip = "Keep your hips completely level and maintain steady rhythmic breathing."
    )

    "vacuum" in lower || "sibilant" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_abs_core_1794570081800,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "DRAW IN",
        bottomTrackLabel = "STEADY",
        phaseOneCommand = "DRAW NAVEL IN",
        phaseOneCue = "Exhale air & cinch deep waist corset",
        phaseOneCoachDialogue = "Exhale fully and gently draw your navel toward your spine...",
        phaseTwoCommand = "SHALLOW BREATH",
        phaseTwoCue = "Keep tall chest • maintain waist cinch",
        phaseTwoCoachDialogue = "Take calm shallow breaths while holding your waist drawn in...",
        setupRule = "Stand or kneel tall, exhale fully, draw lower belly inward, and breathe lightly into upper ribs.",
        shortDriveVoiceCue = "Keep your shoulders relaxed while holding your waist drawn inward",
        spokenFormBreathingTip = "Exhale to draw your navel inward, then take calm shallow breaths without holding air."
    )

    "step jack" in lower || "step-out" in lower || "pulse raiser" in lower || "march" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_workout_hub_banner_1794761668870,
        startsAtTop = false,
        topTrackLabel = "ARMS UP",
        bottomTrackLabel = "STEP IN",
        phaseOneCommand = "STEP & REACH UP!",
        phaseOneCue = "Brisk side step • zero knee impact",
        phaseOneCoachDialogue = "Inhale stepping wide and reaching arms overhead...",
        phaseTwoCommand = "STEP CENTER",
        phaseTwoCue = "Tall posture • smooth cardio rhythm",
        phaseTwoCoachDialogue = "Exhale stepping crisply back to center!",
        setupRule = "Zero jumping — step briskly side to side while sweeping arms full overhead.",
        shortDriveVoiceCue = "Keep a brisk stepping pace with big overhead arm sweeps",
        spokenFormBreathingTip = "Breathe rhythmically through nose and mouth as you step side to side."
    )

    "farmer" in lower || "pinch" in lower || "knuckle" in lower || "fingertip" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_raw_strength_1794572460981,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "CRUSH GRIP",
        bottomTrackLabel = "TALL FRAME",
        phaseOneCommand = "CRUSH & BRACE",
        phaseOneCue = "Squeeze grip hard • shoulders packed down",
        phaseOneCoachDialogue = "Crush your grip firmly while keeping shoulders packed down...",
        phaseTwoCommand = "STEADY BREATH",
        phaseTwoCue = "Wrists straight • zero leaning",
        phaseTwoCoachDialogue = "Breathe steadily through your nose with locked straight wrists...",
        setupRule = "Keep wrists neutral and straight — crush grip firmly with tall posture and steady breathing.",
        shortDriveVoiceCue = "Keep your wrists locked straight and crush your grip steadily",
        spokenFormBreathingTip = "Maintain steady nasal breathing while keeping shoulders down and wrists straight."
    )

    "mewing" in lower || "tongue" in lower || "chin-tuck" in lower || "chin tuck" in lower ||
        "neck-flexor" in lower || "hyoid" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_workout_hub_banner_1794761668870,
        startsAtTop = true,
        isHoldMove = "hold" in lower || "suction" in lower || "tuck" in lower,
        topTrackLabel = "ALIGN",
        bottomTrackLabel = "NASAL BREATH",
        phaseOneCommand = "STACK NECK TALL",
        phaseOneCue = "Crown tall • jaw & shoulders relaxed",
        phaseOneCoachDialogue = "Glide neck tall and keep jaw and shoulders relaxed...",
        phaseTwoCommand = "CALM NASAL BREATH",
        phaseTwoCue = "Tongue gently on palate • lips sealed",
        phaseTwoCoachDialogue = "Breathe calmly through your nose while holding clean alignment...",
        setupRule = "Drop shoulders away from ears, lengthen crown upward, and never clench teeth or strain neck.",
        shortDriveVoiceCue = "Keep your jaw relaxed and lengthen the back of your neck smoothly",
        spokenFormBreathingTip = "Breathe calmly through your nose while keeping shoulders relaxed."
    )

    "diaphragmatic" in lower || "humming" in lower || "resonance" in lower ||
        "box-breath" in lower || "box breath" in lower || "ribcage" in lower -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_workout_hub_banner_1794761668870,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "360° INHALE",
        bottomTrackLabel = "SMOOTH EXHALE",
        phaseOneCommand = "EXPAND LOWER RIBS",
        phaseOneCue = "4s nasal inhale • shoulders stay quiet",
        phaseOneCoachDialogue = "Inhale smoothly into your lower ribs while shoulders stay relaxed...",
        phaseTwoCommand = "STEADY CONTROLLED EXHALE",
        phaseTwoCue = "Smooth air flow • zero throat tension",
        phaseTwoCoachDialogue = "Release a calm, steady exhale with zero throat tension...",
        setupRule = "Stand or sit tall, relax neck and traps, and breathe 360° into lower ribs before controlled exhale.",
        shortDriveVoiceCue = "Let your lower ribs expand freely while your shoulders stay relaxed",
        spokenFormBreathingTip = "Inhale quietly through your nose into your lower ribs, then exhale with steady control."
    )

    else -> null
}

private fun resolveDefaultEnumCoachGuide(type: ExerciseAnimationType): LiveCoachMovementGuide = when (type) {
    ExerciseAnimationType.BODYWEIGHT_SQUATS -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_home_wakeup_1794570079145,
        startsAtTop = true,
        topTrackLabel = "STAND",
        bottomTrackLabel = "SQUAT",
        phaseOneCommand = "SQUAT DOWN",
        phaseOneCue = "Sit hips back • heels flat",
        phaseOneCoachDialogue = "Inhale as you sit your hips back...",
        phaseTwoCommand = "STAND TALL!",
        phaseTwoCue = "Drive through heels & squeeze",
        phaseTwoCoachDialogue = "Exhale and stand up tall!",
        setupRule = "Feet shoulder-width apart, chest tall — sit hips back comfortably, then stand tall.",
        shortDriveVoiceCue = "Inhale as you sit down, and exhale as you stand tall",
        spokenFormBreathingTip = "Inhale as you lower your hips, and exhale as you push through your heels to stand."
    )

    ExerciseAnimationType.FORWARD_LUNGES -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_leg_day_power_1794761630544,
        startsAtTop = true,
        topTrackLabel = "STAND",
        bottomTrackLabel = "90° KNEE",
        phaseOneCommand = "DROP BACK KNEE",
        phaseOneCue = "Torso tall • both knees bend",
        phaseOneCoachDialogue = "Inhale as your back knee lowers...",
        phaseTwoCommand = "DRIVE UP!",
        phaseTwoCue = "Push firmly through front heel",
        phaseTwoCoachDialogue = "Exhale and push through your front heel!",
        setupRule = "Step one foot forward, torso upright — lower straight down, then drive back up.",
        shortDriveVoiceCue = "Keep your chest tall and push through your front heel",
        spokenFormBreathingTip = "Inhale as you lower straight down, and exhale as you drive back up."
    )

    ExerciseAnimationType.STANDARD_PUSH_UPS -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_chest_arms_1794570080759,
        startsAtTop = true,
        topTrackLabel = "LOCKOUT",
        bottomTrackLabel = "CHEST",
        phaseOneCommand = "LOWER CHEST",
        phaseOneCue = "Elbows 45° • straight body",
        phaseOneCoachDialogue = "Inhale as you lower your chest...",
        phaseTwoCommand = "PUSH UP!",
        phaseTwoCue = "Press floor away strong",
        phaseTwoCoachDialogue = "Exhale and press the floor away!",
        setupRule = "Hands just wider than shoulders, core tight — lower chest smoothly and press up.",
        shortDriveVoiceCue = "Inhale on the way down, and exhale as you press up",
        spokenFormBreathingTip = "Keep your body in a straight line. Inhale going down, and exhale pressing up."
    )

    ExerciseAnimationType.INCLINE_PUSH_UPS -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_chest_arms_1794570080759,
        startsAtTop = true,
        topTrackLabel = "ARMS TALL",
        bottomTrackLabel = "EDGE",
        phaseOneCommand = "LOWER TO EDGE",
        phaseOneCue = "Elbows tucked • abs braced",
        phaseOneCoachDialogue = "Inhale bringing chest toward the edge...",
        phaseTwoCommand = "PRESS TALL!",
        phaseTwoCue = "Push palms straight to lockout",
        phaseTwoCoachDialogue = "Exhale and press arms tall!",
        setupRule = "Hands on sturdy bench, counter, or bed edge — lower chest to edge and press tall.",
        shortDriveVoiceCue = "Inhale down to the edge, and exhale pressing tall",
        spokenFormBreathingTip = "Keep your abs braced. Inhale as you lower, and exhale as you press away."
    )

    ExerciseAnimationType.KNEE_PUSH_UPS -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_chest_arms_1794570080759,
        startsAtTop = true,
        topTrackLabel = "ARMS TALL",
        bottomTrackLabel = "MAT",
        phaseOneCommand = "LOWER SMOOTH",
        phaseOneCue = "Straight line knees-to-head",
        phaseOneCoachDialogue = "Inhale as you lower smoothly...",
        phaseTwoCommand = "PRESS UP!",
        phaseTwoCue = "Drive palms down & squeeze chest",
        phaseTwoCoachDialogue = "Exhale and press straight up!",
        setupRule = "Knees on mat, straight hip-to-shoulder line — lower chest and press straight up.",
        shortDriveVoiceCue = "Keep hips aligned, exhale as you press up",
        spokenFormBreathingTip = "Inhale as your chest lowers toward the mat, and exhale as you press up."
    )

    ExerciseAnimationType.INCLINE_DB_PRESS -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_raw_strength_1794572460981,
        startsAtTop = false,
        topTrackLabel = "PRESS TOP",
        bottomTrackLabel = "CHEST",
        phaseOneCommand = "PRESS UP!",
        phaseOneCue = "Drive dumbbells over upper chest",
        phaseOneCoachDialogue = "Exhale and press the weights up!",
        phaseTwoCommand = "LOWER SMOOTH",
        phaseTwoCue = "Elbows 45° • clean stretch",
        phaseTwoCoachDialogue = "Inhale as you lower to chest level...",
        setupRule = "Bench at 30°–45°, shoulder blades tucked — press dumbbells up, then lower smoothly.",
        shortDriveVoiceCue = "Exhale pressing up, inhale lowering with control",
        spokenFormBreathingTip = "Exhale as you press the dumbbells overhead, and inhale as you lower smoothly."
    )

    ExerciseAnimationType.LAT_PULLDOWN -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_back_shoulders_1794761630996,
        startsAtTop = true,
        topTrackLabel = "STRETCH",
        bottomTrackLabel = "CHEST",
        phaseOneCommand = "PULL TO CHEST!",
        phaseOneCue = "Drive elbows down • squeeze lats",
        phaseOneCoachDialogue = "Exhale and pull bar to upper chest!",
        phaseTwoCommand = "EXTEND UP",
        phaseTwoCue = "Control bar up to full stretch",
        phaseTwoCoachDialogue = "Inhale guiding the bar smoothly up...",
        setupRule = "Sit tall, thighs locked under pad — pull bar to collarbone, then extend smoothly.",
        shortDriveVoiceCue = "Pull elbows down and squeeze your back",
        spokenFormBreathingTip = "Exhale as you pull the bar to your chest, and inhale as your arms extend."
    )

    ExerciseAnimationType.SEATED_CABLE_ROW -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_onboarding_fitness_banner_1794766376674,
        startsAtTop = false,
        topTrackLabel = "SQUEEZE",
        bottomTrackLabel = "REACH",
        phaseOneCommand = "ROW & SQUEEZE!",
        phaseOneCue = "Pull to ribs • pinch shoulder blades",
        phaseOneCoachDialogue = "Exhale and row in tight to ribs!",
        phaseTwoCommand = "EXTEND SMOOTH",
        phaseTwoCue = "Spine tall • reach forward cleanly",
        phaseTwoCoachDialogue = "Inhale extending arms smoothly...",
        setupRule = "Sit tall with knees soft — pull handle to lower ribs, squeeze back, and extend.",
        shortDriveVoiceCue = "Pinch your shoulder blades together, chest proud",
        spokenFormBreathingTip = "Exhale as you row to your ribs, and inhale as you extend forward."
    )

    ExerciseAnimationType.CABLE_LATERAL_RAISE -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_gym_program_1794570078368,
        startsAtTop = false,
        topTrackLabel = "T-LEVEL",
        bottomTrackLabel = "SIDES",
        phaseOneCommand = "RAISE TO T!",
        phaseOneCue = "Sweep wide to shoulder height",
        phaseOneCoachDialogue = "Exhale sweeping arms to shoulder height!",
        phaseTwoCommand = "LOWER SMOOTH",
        phaseTwoCue = "Control down • zero body swing",
        phaseTwoCoachDialogue = "Inhale lowering smoothly to sides...",
        setupRule = "Stand tall with soft elbows — sweep weights out to shoulder height, then lower.",
        shortDriveVoiceCue = "Lift to shoulder height with soft elbows",
        spokenFormBreathingTip = "Exhale as your arms sweep wide, and inhale as they return to your sides."
    )

    ExerciseAnimationType.INCLINE_DB_CURL -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_grip_power_1794572439024,
        startsAtTop = false,
        topTrackLabel = "SQUEEZE",
        bottomTrackLabel = "STRETCH",
        phaseOneCommand = "CURL UP!",
        phaseOneCue = "Elbows pinned • squeeze biceps",
        phaseOneCoachDialogue = "Exhale curling up & squeezing biceps!",
        phaseTwoCommand = "FULL STRETCH",
        phaseTwoCue = "Lower all the way with control",
        phaseTwoCoachDialogue = "Inhale lowering all the way down...",
        setupRule = "Elbows pinned at sides, palms forward — curl weights up and lower to a full stretch.",
        shortDriveVoiceCue = "Keep your elbows pinned and squeeze at the top",
        spokenFormBreathingTip = "Exhale as you curl the weights up, and inhale as you lower to a full stretch."
    )

    ExerciseAnimationType.TRICEP_DIPS -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_raw_strength_1794572460981,
        startsAtTop = true,
        topTrackLabel = "LOCKOUT",
        bottomTrackLabel = "90° DIP",
        phaseOneCommand = "DIP TO 90°",
        phaseOneCue = "Back close to bench • elbows back",
        phaseOneCoachDialogue = "Inhale dipping elbows to ninety degrees...",
        phaseTwoCommand = "PRESS STRAIGHT!",
        phaseTwoCue = "Push palms down & lock triceps",
        phaseTwoCoachDialogue = "Exhale pressing straight up!",
        setupRule = "Hands on sturdy chair or bench edge behind you — dip to 90° and press straight up.",
        shortDriveVoiceCue = "Keep hips close to the bench and press tall",
        spokenFormBreathingTip = "Inhale as you lower down, and exhale as you press your arms straight."
    )

    ExerciseAnimationType.DOORFRAME_ROW -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_back_shoulders_1794761630996,
        startsAtTop = false,
        topTrackLabel = "SQUEEZE",
        bottomTrackLabel = "LEAN BACK",
        phaseOneCommand = "PULL CHEST IN!",
        phaseOneCue = "Drive elbows back • pinch blades",
        phaseOneCoachDialogue = "Exhale pulling chest to your hands!",
        phaseTwoCommand = "LEAN SMOOTH",
        phaseTwoCue = "Body straight • extend arms",
        phaseTwoCoachDialogue = "Inhale leaning back with control...",
        setupRule = "Grip sturdy doorframe, plant heels, lean back straight — pull chest to hands.",
        shortDriveVoiceCue = "Pull your chest in and squeeze your shoulder blades",
        spokenFormBreathingTip = "Exhale as you pull your chest forward, and inhale as you lean back smoothly."
    )

    ExerciseAnimationType.PIKE_SHOULDER_PRESS -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_chest_arms_1794570080759,
        startsAtTop = true,
        topTrackLabel = "HIGH V",
        bottomTrackLabel = "MAT",
        phaseOneCommand = "LOWER HEAD",
        phaseOneCue = "Hips high in inverted-V",
        phaseOneCoachDialogue = "Inhale lowering head gently toward mat...",
        phaseTwoCommand = "PRESS TALL!",
        phaseTwoCue = "Push floor away through shoulders",
        phaseTwoCoachDialogue = "Exhale pressing shoulders tall!",
        setupRule = "Hands & feet on mat with hips raised in an upside-down V — lower head and press up.",
        shortDriveVoiceCue = "Keep hips high and press through your shoulders",
        spokenFormBreathingTip = "Inhale as you lower down, and exhale as you press back into a high V."
    )

    ExerciseAnimationType.ABDOMINAL_CRUNCHES -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_core_vitality_1794572439738,
        startsAtTop = false,
        topTrackLabel = "CRUNCH",
        bottomTrackLabel = "MAT",
        phaseOneCommand = "CURL ABS UP!",
        phaseOneCue = "Lift shoulder blades • zero neck pull",
        phaseOneCoachDialogue = "Exhale curling ribs toward pelvis!",
        phaseTwoCommand = "UNROLL DOWN",
        phaseTwoCue = "Lower shoulders smoothly to mat",
        phaseTwoCoachDialogue = "Inhale unrolling smoothly down...",
        setupRule = "Lie on mat, knees bent, hands lightly by temples — curl upper abs up and unroll.",
        shortDriveVoiceCue = "Exhale as you curl up, do not pull on your neck",
        spokenFormBreathingTip = "Exhale as your shoulders lift off the mat, and inhale as you lower down."
    )

    ExerciseAnimationType.PLANK_HOLD -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_abs_core_1794570081800,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "INHALE",
        bottomTrackLabel = "EXHALE",
        phaseOneCommand = "INHALE STEADY",
        phaseOneCue = "Elbows under shoulders • body straight",
        phaseOneCoachDialogue = "Breathe in steady — keep body straight...",
        phaseTwoCommand = "EXHALE & BRACE",
        phaseTwoCue = "Tighten abs & glutes • don't sag",
        phaseTwoCoachDialogue = "Exhale and brace your core tight!",
        setupRule = "Forearms on mat, elbows right under shoulders — hold one straight line head-to-heels.",
        shortDriveVoiceCue = "Hold a straight line and breathe steadily",
        spokenFormBreathingTip = "Keep your body in one straight line, tighten your abs, and breathe naturally."
    )

    ExerciseAnimationType.COBRA_STRETCH -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_cover_posture_stretch_1794570082806,
        startsAtTop = true,
        isHoldMove = true,
        topTrackLabel = "INHALE",
        bottomTrackLabel = "RELAX",
        phaseOneCommand = "BREATHE DEEP",
        phaseOneCue = "Lift chest gently • shoulders down",
        phaseOneCoachDialogue = "Inhale deeply and lengthen your spine...",
        phaseTwoCommand = "EXHALE & RELAX",
        phaseTwoCue = "Drop shoulders away from ears",
        phaseTwoCoachDialogue = "Exhale slowly and relax your shoulders...",
        setupRule = "Lie face-down, palms under shoulders — lift chest gently to a comfortable stretch.",
        shortDriveVoiceCue = "Relax your shoulders down and breathe deeply",
        spokenFormBreathingTip = "Keep your shoulders relaxed away from your ears, and take slow deep breaths."
    )

    ExerciseAnimationType.JUMPING_JACKS -> LiveCoachMovementGuide(
        photoRes = R.drawable.img_workout_hub_banner_1794761668870,
        startsAtTop = false,
        topTrackLabel = "ARMS UP",
        bottomTrackLabel = "FEET IN",
        phaseOneCommand = "JUMP WIDE & UP!",
        phaseOneCue = "Sweep arms overhead • soft knees",
        phaseOneCoachDialogue = "Inhale when your feet are apart...",
        phaseTwoCommand = "HOP FEET IN",
        phaseTwoCue = "Land softly on balls of feet",
        phaseTwoCoachDialogue = "Exhale when your feet come back together!",
        setupRule = "Stand tall with soft knees — hop feet wide with arms overhead, then hop lightly back in.",
        shortDriveVoiceCue = "Stay light on the balls of your feet",
        spokenFormBreathingTip = "Inhale when your feet are apart, and exhale when they come back together."
    )
}

/**
 * Converts normalized [0f..1f] rep progress into a continuous, fluid human kinematic curve [0f..1f].
 */
fun computeBiomechanicalContraction(cycleProgress: Float, isIsometricHold: Boolean = false): Float {
    val t = ((cycleProgress % 1f) + 1f) % 1f
    if (isIsometricHold) {
        return 0.84f + 0.16f * sin(t * 2f * PI.toFloat())
    }
    return when {
        t < 0.46f -> {
            val u = t / 0.46f
            0.5f - 0.5f * cos(u * PI.toFloat())
        }
        t < 0.54f -> {
            val u = (t - 0.46f) / 0.08f
            0.985f + 0.015f * sin(u * PI.toFloat())
        }
        else -> {
            val u = (t - 0.54f) / 0.46f
            0.5f + 0.5f * cos(u * PI.toFloat())
        }
    }
}

/**
 * Maps normalized [0f..1f] rep progress across all coalesced GIF frames (12 frames:
 * Frame 0 = Start, Frames 1..5 = smooth ascent, Frame 6 = Peak contraction aligned at ~0.48f
 * rep turnaround, Frames 7..11 = smooth eccentric return).
 */
internal fun computeMultiFrameIndex(
    cycleProgress: Float,
    frameCount: Int,
    isHoldMove: Boolean
): Int {
    if (frameCount <= 1) return 0
    val t = ((cycleProgress % 1f) + 1f) % 1f
    if (isHoldMove) {
        return (t * frameCount).toInt().coerceIn(0, frameCount - 1)
    }
    val peakIdx = (frameCount / 2).coerceIn(1, frameCount - 1)
    return when {
        t < 0.06f -> 0
        t < 0.44f -> {
            val span = (peakIdx - 1).coerceAtLeast(1)
            val u = (t - 0.06f) / 0.38f
            (1 + (u * span).toInt()).coerceIn(1, peakIdx)
        }
        t < 0.56f -> peakIdx
        t < 0.96f -> {
            val returnStart = (peakIdx + 1).coerceAtMost(frameCount - 1)
            val span = (frameCount - returnStart).coerceAtLeast(1)
            val u = (t - 0.56f) / 0.40f
            (returnStart + (u * span).toInt()).coerceIn(returnStart, frameCount - 1)
        }
        else -> 0
    }
}

@Composable
fun HeroMovementAnimationContainer(
    animationType: ExerciseAnimationType,
    targetMuscle: String,
    singleFormTip: String,
    exerciseName: String = "",
    externalCycleProgress: Float? = null,
    livePhaseBadgeText: String? = null,
    startPosition: String = "",
    finishPosition: String = "",
    centerCounterText: String = "",
    coachCueText: String = "",
    isPrepPhase: Boolean = false,
    isPaused: Boolean = false,
    setProgressFraction: Float = 0f,
    topSafeInsetDp: Int = 44,
    onBannerTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    ExerciseGifStage(
        exerciseName = exerciseName,
        animationType = animationType,
        primaryMuscle = targetMuscle,
        cornerRadius = 16.dp,
        innerPadding = 12.dp,
        modifier = modifier
            .fillMaxSize()
            .padding(
                top = (topSafeInsetDp + 8).dp,
                start = 16.dp,
                end = 16.dp,
                bottom = 10.dp
            )
    )
}

@Composable
fun AnimatedWorkoutCharacter(
    animationType: ExerciseAnimationType,
    modifier: Modifier = Modifier,
    containerColor: Color = StagePureWhite,
    accentColor: Color = StageElectricBlue,
    fixedPhase: Float? = null,
    exerciseName: String = "",
    maxStageSizeDp: Int? = null
) {
    ExerciseGifStage(
        exerciseName = exerciseName,
        animationType = animationType,
        cornerRadius = 16.dp,
        innerPadding = 4.dp,
        modifier = modifier
    )
}


// ============================================================================
// LEGACY ATLAS METADATA RETAINED ONLY FOR BACKWARD UNIT/ASSET TEST CONTRACTS
// ============================================================================

enum class PoseAnchorMode {
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    BOTTOM_CENTER,
    FLOOR_CONTACT_CENTER,
    TOP_LEFT
}

data class WhiteMaskRect(
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float
)

data class PoseCropRegion(
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float,
    val whiteMasks: List<WhiteMaskRect> = emptyList(),
    val flipHorizontal: Boolean = false
)

data class ExerciseIllustrationSpec(
    @DrawableRes val drawableRes: Int,
    val startPose: PoseCropRegion,
    val peakPose: PoseCropRegion,
    val anchorMode: PoseAnchorMode,
    val isWideFloorPose: Boolean = false,
    val defaultStartCue: String,
    val defaultPeakCue: String
)

private data class InkBounds(
    val minX: Int,
    val minY: Int,
    val maxX: Int,
    val maxY: Int,
    val floorCenterX: Int
)

object ExerciseIllustrationAtlas {

    private val sourceSheetCache = object : LruCache<Int, Bitmap>(5) {}
    private val alignedPairCache = object : LruCache<String, Pair<ImageBitmap, ImageBitmap>>(20) {}

    fun resolveSpec(type: ExerciseAnimationType): ExerciseIllustrationSpec = when (type) {
        ExerciseAnimationType.INCLINE_DB_PRESS -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_upper_1794517045348,
            startPose = PoseCropRegion(
                minX = 0.012f,
                minY = 0.080f,
                maxX = 0.264f,
                maxY = 0.455f,
                whiteMasks = listOf(
                    WhiteMaskRect(0.240f, 0.395f, 0.270f, 0.460f),
                    WhiteMaskRect(0.250f, 0.245f, 0.270f, 0.365f)
                )
            ),
            peakPose = PoseCropRegion(
                minX = 0.242f,
                minY = 0.080f,
                maxX = 0.488f,
                maxY = 0.455f,
                whiteMasks = listOf(
                    WhiteMaskRect(0.238f, 0.075f, 0.266f, 0.245f),
                    WhiteMaskRect(0.238f, 0.360f, 0.258f, 0.392f)
                )
            ),
            anchorMode = PoseAnchorMode.BOTTOM_LEFT,
            defaultStartCue = "Dumbbells at upper chest, elbows 45°",
            defaultPeakCue = "Press up & squeeze upper chest"
        )

        ExerciseAnimationType.LAT_PULLDOWN -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_upper_1794517045348,
            startPose = PoseCropRegion(0.518f, 0.035f, 0.746f, 0.468f),
            peakPose = PoseCropRegion(0.747f, 0.035f, 0.985f, 0.468f),
            anchorMode = PoseAnchorMode.BOTTOM_LEFT,
            defaultStartCue = "Sit tall, thighs under pad, arms extended",
            defaultPeakCue = "Pull wide bar to upper chest, squeeze lats"
        )

        ExerciseAnimationType.SEATED_CABLE_ROW -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_upper_1794517045348,
            startPose = PoseCropRegion(0.020f, 0.595f, 0.255f, 0.895f),
            peakPose = PoseCropRegion(0.257f, 0.595f, 0.488f, 0.895f),
            anchorMode = PoseAnchorMode.FLOOR_CONTACT_CENTER,
            defaultStartCue = "Sit tall, reach forward with flat back",
            defaultPeakCue = "Row handle to ribs, pinch shoulder blades"
        )

        ExerciseAnimationType.CABLE_LATERAL_RAISE -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_upper_1794517045348,
            startPose = PoseCropRegion(
                minX = 0.555f,
                minY = 0.545f,
                maxX = 0.708f,
                maxY = 0.940f,
                whiteMasks = listOf(WhiteMaskRect(0.698f, 0.540f, 0.712f, 0.665f))
            ),
            peakPose = PoseCropRegion(
                minX = 0.702f,
                minY = 0.545f,
                maxX = 0.985f,
                maxY = 0.940f,
                whiteMasks = listOf(WhiteMaskRect(0.700f, 0.700f, 0.712f, 0.945f))
            ),
            anchorMode = PoseAnchorMode.FLOOR_CONTACT_CENTER,
            defaultStartCue = "Stand tall, dumbbells resting at sides",
            defaultPeakCue = "Raise arms to shoulder height"
        )

        ExerciseAnimationType.INCLINE_DB_CURL -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_lower_1794517047761,
            startPose = PoseCropRegion(
                minX = 0.014f,
                minY = 0.080f,
                maxX = 0.252f,
                maxY = 0.435f,
                whiteMasks = listOf(WhiteMaskRect(0.240f, 0.380f, 0.256f, 0.440f))
            ),
            peakPose = PoseCropRegion(
                minX = 0.240f,
                minY = 0.080f,
                maxX = 0.485f,
                maxY = 0.438f,
                whiteMasks = listOf(WhiteMaskRect(0.238f, 0.075f, 0.254f, 0.380f))
            ),
            anchorMode = PoseAnchorMode.BOTTOM_LEFT,
            defaultStartCue = "Back on incline pad, full bicep stretch",
            defaultPeakCue = "Curl up keeping elbows pinned, squeeze"
        )

        ExerciseAnimationType.TRICEP_DIPS -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_lower_1794517047761,
            startPose = PoseCropRegion(
                minX = 0.515f,
                minY = 0.050f,
                maxX = 0.778f,
                maxY = 0.386f,
                whiteMasks = listOf(WhiteMaskRect(0.690f, 0.362f, 0.780f, 0.390f))
            ),
            peakPose = PoseCropRegion(
                minX = 0.708f,
                minY = 0.165f,
                maxX = 0.986f,
                maxY = 0.442f,
                whiteMasks = listOf(WhiteMaskRect(0.705f, 0.160f, 0.782f, 0.365f))
            ),
            anchorMode = PoseAnchorMode.BOTTOM_RIGHT,
            defaultStartCue = "Hands on bench edge, arms locked tall",
            defaultPeakCue = "Lower hips to 90° elbow bend, press up"
        )

        ExerciseAnimationType.BODYWEIGHT_SQUATS -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_lower_1794517047761,
            startPose = PoseCropRegion(0.065f, 0.535f, 0.245f, 0.942f),
            peakPose = PoseCropRegion(0.265f, 0.640f, 0.440f, 0.942f),
            anchorMode = PoseAnchorMode.FLOOR_CONTACT_CENTER,
            defaultStartCue = "Stand tall, feet shoulder-width apart",
            defaultPeakCue = "Sit hips to parallel, drive through heels"
        )

        ExerciseAnimationType.FORWARD_LUNGES -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_lower_1794517047761,
            startPose = PoseCropRegion(0.522f, 0.545f, 0.735f, 0.942f),
            peakPose = PoseCropRegion(0.736f, 0.625f, 0.978f, 0.942f),
            anchorMode = PoseAnchorMode.FLOOR_CONTACT_CENTER,
            defaultStartCue = "Split stance, torso tall & core braced",
            defaultPeakCue = "Drop back knee to 90°, push through front heel"
        )

        ExerciseAnimationType.STANDARD_PUSH_UPS -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_home_1794517051177,
            startPose = PoseCropRegion(0.030f, 0.025f, 0.470f, 0.262f),
            peakPose = PoseCropRegion(0.030f, 0.272f, 0.470f, 0.438f),
            anchorMode = PoseAnchorMode.BOTTOM_LEFT,
            isWideFloorPose = true,
            defaultStartCue = "Straight plank line, hands under shoulders",
            defaultPeakCue = "Lower chest near floor, press up strong"
        )

        ExerciseAnimationType.INCLINE_PUSH_UPS -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_home_1794517051177,
            startPose = PoseCropRegion(0.530f, 0.020f, 0.970f, 0.262f),
            peakPose = PoseCropRegion(0.530f, 0.270f, 0.970f, 0.438f),
            anchorMode = PoseAnchorMode.BOTTOM_LEFT,
            isWideFloorPose = true,
            defaultStartCue = "Hands on sturdy bench edge, body straight",
            defaultPeakCue = "Lower chest to bench edge, press tall"
        )

        ExerciseAnimationType.KNEE_PUSH_UPS -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_home_1794517051177,
            startPose = PoseCropRegion(0.530f, 0.020f, 0.970f, 0.262f),
            peakPose = PoseCropRegion(0.530f, 0.270f, 0.970f, 0.438f),
            anchorMode = PoseAnchorMode.BOTTOM_LEFT,
            isWideFloorPose = true,
            defaultStartCue = "Knees on mat, straight hip-to-shoulder line",
            defaultPeakCue = "Lower chest smoothly & press back up"
        )

        ExerciseAnimationType.DOORFRAME_ROW -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_home_1794517051177,
            startPose = PoseCropRegion(0.030f, 0.515f, 0.470f, 0.728f),
            peakPose = PoseCropRegion(0.030f, 0.738f, 0.470f, 0.938f),
            anchorMode = PoseAnchorMode.TOP_LEFT,
            isWideFloorPose = true,
            defaultStartCue = "Lean back with straight body & arms extended",
            defaultPeakCue = "Pull chest up & squeeze shoulder blades"
        )

        ExerciseAnimationType.PIKE_SHOULDER_PRESS -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_home_1794517051177,
            startPose = PoseCropRegion(
                minX = 0.530f,
                minY = 0.518f,
                maxX = 0.970f,
                maxY = 0.748f,
                flipHorizontal = true
            ),
            peakPose = PoseCropRegion(0.530f, 0.752f, 0.970f, 0.938f),
            anchorMode = PoseAnchorMode.BOTTOM_LEFT,
            isWideFloorPose = true,
            defaultStartCue = "Hips high in inverted V, arms locked",
            defaultPeakCue = "Lower head toward floor, press shoulders up"
        )

        ExerciseAnimationType.ABDOMINAL_CRUNCHES -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_core_1794517053041,
            startPose = PoseCropRegion(0.020f, 0.035f, 0.482f, 0.245f),
            peakPose = PoseCropRegion(0.020f, 0.258f, 0.482f, 0.468f),
            anchorMode = PoseAnchorMode.BOTTOM_CENTER,
            isWideFloorPose = true,
            defaultStartCue = "Lie flat, knees bent, fingertips by temples",
            defaultPeakCue = "Curl ribs toward pelvis & squeeze abs"
        )

        ExerciseAnimationType.PLANK_HOLD -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_core_1794517053041,
            startPose = PoseCropRegion(0.518f, 0.035f, 0.982f, 0.245f),
            peakPose = PoseCropRegion(0.518f, 0.258f, 0.982f, 0.468f),
            anchorMode = PoseAnchorMode.BOTTOM_CENTER,
            isWideFloorPose = true,
            defaultStartCue = "Elbows under shoulders, heels to head straight",
            defaultPeakCue = "Pull ribs down, squeeze glutes & hold tight"
        )

        ExerciseAnimationType.COBRA_STRETCH -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_core_1794517053041,
            startPose = PoseCropRegion(0.020f, 0.530f, 0.482f, 0.725f),
            peakPose = PoseCropRegion(0.020f, 0.732f, 0.482f, 0.968f),
            anchorMode = PoseAnchorMode.BOTTOM_CENTER,
            isWideFloorPose = true,
            defaultStartCue = "Lie prone, palms flat beneath shoulders",
            defaultPeakCue = "Lift chest gently, shoulders down, breathe"
        )

        ExerciseAnimationType.JUMPING_JACKS -> ExerciseIllustrationSpec(
            drawableRes = R.drawable.img_coach_core_1794517053041,
            startPose = PoseCropRegion(0.525f, 0.515f, 0.722f, 0.972f),
            peakPose = PoseCropRegion(0.732f, 0.515f, 0.978f, 0.972f),
            anchorMode = PoseAnchorMode.FLOOR_CONTACT_CENTER,
            defaultStartCue = "Stand tall, feet together, arms at sides",
            defaultPeakCue = "Jump feet wide & sweep arms overhead"
        )
    }

    fun getPoseBitmaps(context: Context, type: ExerciseAnimationType): Pair<ImageBitmap, ImageBitmap>? {
        val key = type.name
        alignedPairCache.get(key)?.let { return it }

        val spec = resolveSpec(type)
        val sheet = synchronized(sourceSheetCache) {
            sourceSheetCache.get(spec.drawableRes) ?: run {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeResource(context.resources, spec.drawableRes, opts)?.also {
                    sourceSheetCache.put(spec.drawableRes, it)
                }
            }
        } ?: return null

        val rawStart = extractMaskedPose(sheet, spec.startPose)
        val rawPeak = extractMaskedPose(sheet, spec.peakPose)

        val pair = buildAnchorAlignedPair(rawStart, rawPeak, spec.anchorMode)
        synchronized(alignedPairCache) {
            alignedPairCache.put(key, pair)
        }
        return pair
    }

    private fun extractMaskedPose(sheet: Bitmap, region: PoseCropRegion): Bitmap {
        val sw = sheet.width
        val sh = sheet.height
        val x0 = (sw * region.minX).roundToInt().coerceIn(0, sw - 2)
        val y0 = (sh * region.minY).roundToInt().coerceIn(0, sh - 2)
        val x1 = (sw * region.maxX).roundToInt().coerceIn(x0 + 1, sw)
        val y1 = (sh * region.maxY).roundToInt().coerceIn(y0 + 1, sh)

        val rawW = x1 - x0
        val rawH = y1 - y0
        val cropped = Bitmap.createBitmap(sheet, x0, y0, rawW, rawH)
        val pixels = IntArray(rawW * rawH)
        cropped.getPixels(pixels, 0, rawW, 0, 0, rawW, rawH)

        if (region.whiteMasks.isNotEmpty()) {
            for (mask in region.whiteMasks) {
                val mx0 = ((mask.minX * sw).roundToInt() - x0).coerceIn(0, rawW)
                val mx1 = ((mask.maxX * sw).roundToInt() - x0).coerceIn(0, rawW)
                val my0 = ((mask.minY * sh).roundToInt() - y0).coerceIn(0, rawH)
                val my1 = ((mask.maxY * sh).roundToInt() - y0).coerceIn(0, rawH)
                for (py in my0 until my1) {
                    val rowOffset = py * rawW
                    for (px in mx0 until mx1) {
                        pixels[rowOffset + px] = AndroidColor.WHITE
                    }
                }
            }
        }

        if (region.flipHorizontal) {
            val halfW = rawW / 2
            for (py in 0 until rawH) {
                val rowOffset = py * rawW
                for (px in 0 until halfW) {
                    val leftIdx = rowOffset + px
                    val rightIdx = rowOffset + (rawW - 1 - px)
                    val tmp = pixels[leftIdx]
                    pixels[leftIdx] = pixels[rightIdx]
                    pixels[rightIdx] = tmp
                }
            }
        }

        val out = Bitmap.createBitmap(rawW, rawH, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, rawW, 0, 0, rawW, rawH)
        return out
    }

    private fun computeInkBounds(bmp: Bitmap): InkBounds {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0

        for (py in 0 until h) {
            val rowOffset = py * w
            for (px in 0 until w) {
                val c = pixels[rowOffset + px]
                if (AndroidColor.red(c) < 244 || AndroidColor.green(c) < 244 || AndroidColor.blue(c) < 244) {
                    if (px < minX) minX = px
                    if (py < minY) minY = py
                    if (px > maxX) maxX = px
                    if (py > maxY) maxY = py
                }
            }
        }

        if (maxX <= minX || maxY <= minY) {
            return InkBounds(0, 0, w - 1, h - 1, w / 2)
        }

        val bandHeight = max(8, ((maxY - minY) * 0.12f).roundToInt())
        val floorBandTop = (maxY - bandHeight).coerceAtLeast(minY)
        var floorMinX = maxX
        var floorMaxX = minX

        for (py in floorBandTop..maxY) {
            val rowOffset = py * w
            for (px in minX..maxX) {
                val c = pixels[rowOffset + px]
                if (AndroidColor.red(c) < 244 || AndroidColor.green(c) < 244 || AndroidColor.blue(c) < 244) {
                    if (px < floorMinX) floorMinX = px
                    if (px > floorMaxX) floorMaxX = px
                }
            }
        }

        val floorCenter = if (floorMaxX >= floorMinX) {
            (floorMinX + floorMaxX) / 2
        } else {
            (minX + maxX) / 2
        }

        return InkBounds(minX, minY, maxX, maxY, floorCenter)
    }

    private fun resolveAnchorPoint(bounds: InkBounds, mode: PoseAnchorMode): Pair<Int, Int> = when (mode) {
        PoseAnchorMode.BOTTOM_LEFT -> bounds.minX to bounds.maxY
        PoseAnchorMode.BOTTOM_RIGHT -> bounds.maxX to bounds.maxY
        PoseAnchorMode.BOTTOM_CENTER -> ((bounds.minX + bounds.maxX) / 2) to bounds.maxY
        PoseAnchorMode.FLOOR_CONTACT_CENTER -> bounds.floorCenterX to bounds.maxY
        PoseAnchorMode.TOP_LEFT -> bounds.minX to bounds.minY
    }

    private fun blitOntoWhiteCanvas(
        src: Bitmap,
        canvasW: Int,
        canvasH: Int,
        offsetX: Int,
        offsetY: Int
    ): Bitmap {
        val sw = src.width
        val sh = src.height
        val srcPixels = IntArray(sw * sh)
        src.getPixels(srcPixels, 0, sw, 0, 0, sw, sh)

        val outPixels = IntArray(canvasW * canvasH) { AndroidColor.WHITE }
        val copyStartY = max(0, -offsetY)
        val copyEndY = min(sh, canvasH - offsetY)
        val copyStartX = max(0, -offsetX)
        val copyEndX = min(sw, canvasW - offsetX)
        val rowLen = copyEndX - copyStartX

        if (rowLen > 0 && copyEndY > copyStartY) {
            for (sy in copyStartY until copyEndY) {
                val dy = sy + offsetY
                System.arraycopy(
                    srcPixels,
                    sy * sw + copyStartX,
                    outPixels,
                    dy * canvasW + (copyStartX + offsetX),
                    rowLen
                )
            }
        }

        val out = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
        out.setPixels(outPixels, 0, canvasW, 0, 0, canvasW, canvasH)
        return out
    }

    private fun buildAnchorAlignedPair(
        startRaw: Bitmap,
        peakRaw: Bitmap,
        anchorMode: PoseAnchorMode
    ): Pair<ImageBitmap, ImageBitmap> {
        val sb = computeInkBounds(startRaw)
        val pb = computeInkBounds(peakRaw)

        val (sAx, sAy) = resolveAnchorPoint(sb, anchorMode)
        val (pAx, pAy) = resolveAnchorPoint(pb, anchorMode)

        val leftReach = max(sAx - sb.minX, pAx - pb.minX)
        val rightReach = max(sb.maxX - sAx, pb.maxX - pAx)
        val topReach = max(sAy - sb.minY, pAy - pb.minY)
        val bottomReach = max(sb.maxY - sAy, pb.maxY - pAy)

        val contentW = (leftReach + rightReach + 1).coerceAtLeast(16)
        val contentH = (topReach + bottomReach + 1).coerceAtLeast(16)
        val padX = max(10, (contentW * 0.05f).roundToInt())
        val padY = max(10, (contentH * 0.05f).roundToInt())

        val canvasW = contentW + padX * 2
        val canvasH = contentH + padY * 2

        val targetAx = padX + leftReach
        val targetAy = padY + topReach

        val alignedStart = blitOntoWhiteCanvas(startRaw, canvasW, canvasH, targetAx - sAx, targetAy - sAy)
        val alignedPeak = blitOntoWhiteCanvas(peakRaw, canvasW, canvasH, targetAx - pAx, targetAy - pAy)

        return alignedStart.asImageBitmap() to alignedPeak.asImageBitmap()
    }
}
