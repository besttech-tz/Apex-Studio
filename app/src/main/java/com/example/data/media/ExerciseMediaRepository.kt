package com.example.data.media

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Looper
import com.example.data.local.TrainingEnvironment
import com.example.domain.ExerciseAnimationType
import com.example.system.GifImageLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

data class ExerciseCatalogItem(
    val id: String,
    val name: String,
    val normalizedName: String,
    val primaryMuscle: String,
    val bodyPart: String,
    val equipment: String,
    val gifUrl: String,
    val tokens: List<String> = emptyList()
)

typealias RemoteExerciseEntry = ExerciseCatalogItem

data class ExerciseGifSpec(
    val id: String,
    val gifUrl: String,
    val primaryMuscle: String,
    val equipmentCategory: String
)

typealias ResolvedExerciseMedia = ExerciseGifSpec

/**
 * Single swappable Exercise Media Repository for the entire app:
 * - Loads and parses `exercisegymgifsdb_v1_1_0_en.json` strictly on `Dispatchers.IO` once into memory
 *   (guarded by `AtomicBoolean` + `Mutex`).
 * - Memoizes every resolved exercise in an O(1) thread-safe `resolvedMediaCache` (`ConcurrentHashMap`)
 *   keyed by `"${normalizedName}_${environment.name}"`.
 * - Never reads files, parses JSON, or runs 1,300-item fuzzy-matching loops on the Main Thread.
 */
object ExerciseMediaRepository {

    const val BASE_URL = "https://cdn.jsdelivr.net/gh/JahelCuadrado/ExerciseGymGifsDB@v1.1.0"
    const val FALLBACK_RAW_BASE_URL = "https://raw.githubusercontent.com/JahelCuadrado/ExerciseGymGifsDB/v1.1.0"
    const val CATALOG_ENDPOINT = "/api/en/exercises.json"
    const val CATALOG_URL = "$BASE_URL$CATALOG_ENDPOINT"
    const val FALLBACK_CATALOG_URL = "$FALLBACK_RAW_BASE_URL$CATALOG_ENDPOINT"

    /**
     * Derives an alternate CDN mirror URL (GitHub Raw) when jsDelivr is blocked, throttled,
     * or slow on the user's network. Returns null if the URL is blank or already non-mirrorable.
     */
    fun resolveFallbackMirrorUrl(primaryUrl: String): String? {
        val trimmed = primaryUrl.trim()
        if (trimmed.isEmpty()) return null
        return when {
            trimmed.startsWith(BASE_URL) ->
                FALLBACK_RAW_BASE_URL + trimmed.removePrefix(BASE_URL)
            trimmed.startsWith(FALLBACK_RAW_BASE_URL) ->
                BASE_URL + trimmed.removePrefix(FALLBACK_RAW_BASE_URL)
            else -> null
        }
    }

    private const val LOCAL_CATALOG_FILENAME = "exercisegymgifsdb_v1_1_0_en.json"
    private const val CATALOG_REFRESH_INTERVAL_MS = 7L * 24L * 60L * 60L * 1000L
    private val NON_ALPHANUM_REGEX = Regex("[^a-z0-9]+")

    private val catalogMutex = Mutex()
    private val catalogLoadStarted = AtomicBoolean(false)
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var cachedCatalog: List<RemoteExerciseEntry> = emptyList()

    private val _catalogLoadedVersion = MutableStateFlow(0)
    val catalogLoadedVersion: StateFlow<Int> = _catalogLoadedVersion.asStateFlow()

    // O(1) thread-safe lookup cache keyed by "${normalizedName}_${environment.name}"
    private val resolvedMediaCache = ConcurrentHashMap<String, ResolvedExerciseMedia>()
    private val pendingBackgroundKeys = ConcurrentHashMap.newKeySet<String>()

    // Maps canonical baseline slot id -> refined catalog GIF URL (guaranteed unique across slots)
    private val refinedSlotUrls = ConcurrentHashMap<String, String>()

    private fun gifSpec(
        relativeFileNoExt: String,
        primaryMuscle: String,
        equipmentCategory: String
    ): ExerciseGifSpec = ExerciseGifSpec(
        id = relativeFileNoExt,
        gifUrl = "$BASE_URL/$relativeFileNoExt.gif",
        primaryMuscle = primaryMuscle,
        equipmentCategory = equipmentCategory
    )

    private fun unavailableSpec(
        slug: String,
        primaryMuscle: String,
        equipmentCategory: String = "body weight"
    ): ExerciseGifSpec = ExerciseGifSpec(
        id = "unavailable/${normalizeText(slug).replace(' ', '-').ifBlank { "exercise" }}",
        gifUrl = "",
        primaryMuscle = primaryMuscle.ifBlank { "posture" },
        equipmentCategory = equipmentCategory
    )

    private val QUERY_NOISE_WORDS = setOf(
        "the", "and", "with", "for", "from", "into", "over", "under",
        "easy", "guided", "controlled", "strict", "clean", "tempo", "slow",
        "padded", "supported", "standard", "basic", "finisher", "hold", "holds",
        "rep", "reps", "set", "sets", "sec", "seconds", "minute", "minutes",
        "left", "right", "side", "both", "two", "single"
    )

    private val GYM_HARDWARE_EQUIP_TOKENS = listOf(
        "barbell", "dumbbell", "cable", "machine", "lever", "smith",
        "ez barbell", "ez-bar", "kettlebell", "sled", "weighted", "trap bar"
    )

    private val VISIBLE_LIMB_MOVEMENT_TOKENS = listOf(
        "bridge", "squat", "lunge", "plank", "crunch", "deadlift",
        "thrust", "press", "row", "stretch", "cobra", "kickback",
        "abduction", "dead-bug", "deadbug", "leg raise", "knee raise"
    )

    private fun isNonVisualInternalDrill(lower: String): Boolean {
        if (VISIBLE_LIMB_MOVEMENT_TOKENS.any { it in lower }) return false
        return "tongue" in lower ||
            "mewing" in lower ||
            "hyoid" in lower ||
            "submental" in lower ||
            "sibilant" in lower ||
            "hiss" in lower ||
            "humming" in lower ||
            "resonance" in lower ||
            "kegel" in lower ||
            "pelvic squeeze" in lower ||
            "pelvic floor" in lower
    }

    // =========================================================================
    // 82 VERIFIED UNIQUE ExerciseGymGifsDB MOVEMENT SLOTS (name + muscle + equipment)
    // =========================================================================
    private val SPEC_JACK_JUMP = gifSpec("cardio/jack-jump", "cardio", "body weight")
    private val SPEC_STAR_JUMP = gifSpec("cardio/star-jump-male", "cardio", "body weight")
    private val SPEC_PUSH_UP = gifSpec("chest/push-up", "chest", "body weight")
    private val SPEC_INCLINE_PUSH_UP = gifSpec("chest/incline-push-up", "chest", "body weight")
    private val SPEC_BOX_INCLINE_PUSH_UP = gifSpec("chest/incline-push-up-on-box", "chest", "body weight")
    private val SPEC_WALL_PUSH_UP = gifSpec("chest/push-up-wall", "chest", "body weight")
    private val SPEC_KNEELING_PUSH_UP = gifSpec("chest/kneeling-push-up", "chest", "body weight")
    private val SPEC_CLOSE_GRIP_PUSH_UP = gifSpec("triceps/close-grip-push-up", "triceps", "body weight")
    private val SPEC_DECLINE_PUSH_UP = gifSpec("chest/decline-push-up", "chest", "body weight")
    private val SPEC_PIKE_PUSH_UP = gifSpec("shoulders/pike-push-up", "shoulders", "body weight")
    private val SPEC_PIKE_COBRA_FLOW = gifSpec("stretching/pike-to-cobra-push-up", "back", "body weight")
    private val SPEC_BENCH_DIP = gifSpec("triceps/bench-dip-knees-bent", "triceps", "body weight")
    private val SPEC_CHEST_PARALLEL_DIP = gifSpec("chest/chest-dip", "chest", "lever")
    private val SPEC_FLOOR_TRICEP_DIP = gifSpec("triceps/bench-dip-on-floor", "triceps", "body weight")
    private val SPEC_INVERTED_ROW = gifSpec("back/inverted-row", "back", "body weight")
    private val SPEC_BENT_KNEE_ROW = gifSpec("back/inverted-row-bent-knees", "back", "body weight")
    private val SPEC_ONE_ARM_DB_ROW = gifSpec("back/dumbbell-bent-over-row", "back", "dumbbell")
    private val SPEC_BENCH_INVERTED_ROW = gifSpec("back/inverted-row-on-bench", "back", "body weight")
    private val SPEC_BODYWEIGHT_SQUAT = gifSpec("quadriceps/bodyweight-squat", "quadriceps", "body weight")
    private val SPEC_BARBELL_BACK_SQUAT = gifSpec("quadriceps/barbell-full-squat", "quadriceps", "barbell")
    private val SPEC_SEMI_SQUAT_WARMUP = gifSpec("quadriceps/semi-squat-jump", "quadriceps", "body weight")
    private val SPEC_GOBLET_SQUAT = gifSpec("quadriceps/dumbbell-goblet-squat", "quadriceps", "dumbbell")
    private val SPEC_DUMBBELL_SUMO_SQUAT = gifSpec("glutes/dumbbell-sumo-squat", "glutes", "dumbbell")
    private val SPEC_SPLIT_SQUAT = gifSpec("quadriceps/split-squats", "quadriceps", "body weight")
    private val SPEC_WALKING_LUNGE = gifSpec("quadriceps/walking-lunge", "quadriceps", "body weight")
    private val SPEC_FORWARD_LUNGE = gifSpec("quadriceps/lunge", "quadriceps", "body weight")
    private val SPEC_DUMBBELL_LUNGE = gifSpec("quadriceps/dumbbell-lunge", "quadriceps", "dumbbell")
    private val SPEC_SLED_LEG_PRESS = gifSpec("quadriceps/sled-45-leg-press", "quadriceps", "machine")
    private val SPEC_HACK_SQUAT = gifSpec("quadriceps/sled-hack-squat", "quadriceps", "machine")
    private val SPEC_MACHINE_LEG_EXT = gifSpec("quadriceps/lever-leg-extension", "quadriceps", "lever")
    private val SPEC_MACHINE_LEG_CURL = gifSpec("hamstrings/lever-seated-leg-curl", "hamstrings", "lever")
    private val SPEC_DB_ROMANIAN_DL = gifSpec("hamstrings/dumbbell-romanian-deadlift", "hamstrings", "dumbbell")
    private val SPEC_CALF_RAISE = gifSpec("calves/standing-calf-raise", "calves", "machine")
    private val SPEC_BENCH_HIP_THRUST = gifSpec("glutes/barbell-glute-bridge", "glutes", "barbell")
    private val SPEC_FLOOR_GLUTE_BRIDGE = gifSpec("glutes/low-glute-bridge-on-floor", "glutes", "body weight")
    private val SPEC_HIP_ABDUCTION = gifSpec("abductors/lever-seated-hip-abduction", "abductors", "lever")
    private val SPEC_GLUTE_KICKBACK = gifSpec("glutes/cable-standing-hip-extension", "glutes", "cable")
    private val SPEC_DB_INCLINE_PRESS = gifSpec("chest/dumbbell-incline-bench-press", "chest", "dumbbell")
    private val SPEC_DB_BENCH_PRESS = gifSpec("chest/dumbbell-bench-press", "chest", "dumbbell")
    private val SPEC_CLOSE_GRIP_BENCH = gifSpec("triceps/barbell-close-grip-bench-press", "triceps", "barbell")
    private val SPEC_MACHINE_CHEST_PRESS = gifSpec("chest/lever-chest-press", "chest", "lever")
    private val SPEC_MACHINE_INCLINE_PRESS = gifSpec("chest/lever-incline-chest-press", "chest", "lever")
    private val SPEC_INNER_CHEST_FLY = gifSpec("chest/lever-pec-deck-fly", "chest", "lever")
    private val SPEC_CABLE_PUSHDOWN = gifSpec("triceps/cable-pushdown", "triceps", "cable")
    private val SPEC_VBAR_TRICEP_EXT = gifSpec("triceps/cable-triceps-pushdown-v-bar", "triceps", "cable")
    private val SPEC_SKULL_CRUSHER = gifSpec("triceps/ez-barbell-lying-triceps-extension-skull-crusher", "triceps", "ez-bar")
    private val SPEC_WIDE_LAT_PULLDOWN = gifSpec("back/cable-bar-lateral-pulldown", "back", "cable")
    private val SPEC_CLOSE_LAT_PULLDOWN = gifSpec("back/cable-close-grip-front-lat-pulldown", "back", "cable")
    private val SPEC_MACHINE_PULLDOWN = gifSpec("back/lever-front-pulldown", "back", "lever")
    private val SPEC_STRAIGHT_ARM_PULLDOWN = gifSpec("back/cable-straight-arm-pulldown", "back", "cable")
    private val SPEC_MACHINE_SEATED_ROW = gifSpec("back/lever-seated-row", "back", "lever")
    private val SPEC_CABLE_SEATED_ROW = gifSpec("back/cable-seated-row", "back", "cable")
    private val SPEC_ROPE_FACE_PULL = gifSpec("shoulders/cable-rear-delt-row-with-rope", "shoulders", "cable")
    private val SPEC_REAR_DELT_FLY = gifSpec("shoulders/dumbbell-rear-delt-raise", "shoulders", "dumbbell")
    private val SPEC_DB_INCLINE_CURL = gifSpec("biceps/dumbbell-incline-biceps-curl", "biceps", "dumbbell")
    private val SPEC_DB_STANDING_CURL = gifSpec("biceps/dumbbell-biceps-curl", "biceps", "dumbbell")
    private val SPEC_DB_HAMMER_CURL = gifSpec("biceps/dumbbell-hammer-curl", "biceps", "dumbbell")
    private val SPEC_BARBELL_EZ_CURL = gifSpec("biceps/ez-barbell-curl", "biceps", "ez-bar")
    private val SPEC_PREACHER_CURL = gifSpec("biceps/ez-barbell-preacher-curl", "biceps", "ez-bar")
    private val SPEC_REVERSE_GRIP_CURL = gifSpec("forearms/dumbbell-reverse-curl", "forearms", "dumbbell")
    private val SPEC_MACHINE_SHOULDER_PRESS = gifSpec("shoulders/lever-shoulder-press", "shoulders", "lever")
    private val SPEC_DB_CABLE_SHOULDER_PRESS = gifSpec("shoulders/dumbbell-seated-shoulder-press", "shoulders", "dumbbell")
    private val SPEC_DB_LATERAL_RAISE = gifSpec("shoulders/dumbbell-lateral-raise", "shoulders", "dumbbell")
    private val SPEC_CABLE_LATERAL_RAISE = gifSpec("shoulders/cable-one-arm-lateral-raise", "shoulders", "cable")
    private val SPEC_MACHINE_LATERAL_RAISE = gifSpec("shoulders/lever-lateral-raise", "shoulders", "lever")
    private val SPEC_FLOOR_CRUNCH = gifSpec("abdominals/crunch-floor", "abdominals", "body weight")
    private val SPEC_TUCK_CABLE_CRUNCH = gifSpec("abdominals/cable-kneeling-crunch", "abdominals", "cable")
    private val SPEC_REVERSE_CRUNCH = gifSpec("abdominals/reverse-crunch", "abdominals", "body weight")
    private val SPEC_HANGING_KNEE_RAISE = gifSpec("abdominals/hanging-leg-raise", "abdominals", "body weight")
    private val SPEC_LYING_LEG_RAISE = gifSpec("abdominals/lying-leg-raise", "abdominals", "body weight")
    private val SPEC_FRONT_PLANK = gifSpec("abdominals/front-plank", "abdominals", "body weight")
    private val SPEC_POWER_PLANK = gifSpec("abdominals/weighted-front-plank", "abdominals", "body weight")
    private val SPEC_SHOULDER_TAP_PLANK = gifSpec("abdominals/plank-shoulder-tap", "abdominals", "body weight")
    private val SPEC_WIDE_PULL_UP = gifSpec("back/pull-up", "back", "body weight")
    private val SPEC_DEAD_HANG = gifSpec("back/dead-hang-stretch", "back", "body weight")
    private val SPEC_SUPERMAN_EXT = gifSpec("lower-back/superman", "lower-back", "body weight")
    private val SPEC_UPPER_BACK_OPENER = gifSpec("stretching/upper-back-stretch", "back", "body weight")
    private val SPEC_DYNAMIC_CHEST_STRETCH = gifSpec("stretching/dynamic-chest-stretch", "chest", "body weight")
    private val SPEC_KNEELING_LAT_STRETCH = gifSpec("stretching/kneeling-lat-stretch", "back", "body weight")
    private val SPEC_RUNNERS_HIP_STRETCH = gifSpec("stretching/runners-stretch", "hip-flexors", "body weight")
    private val SPEC_TRICEP_SHOULDER_STRETCH = gifSpec("stretching/overhead-triceps-stretch", "triceps", "body weight")
    private val SPEC_SPINE_COBRA_STRETCH = gifSpec("stretching/abdominal-stretch", "abdominals", "body weight")

    private val ALL_BASELINE_SPECS = listOf(
        SPEC_JACK_JUMP, SPEC_STAR_JUMP, SPEC_PUSH_UP, SPEC_INCLINE_PUSH_UP, SPEC_BOX_INCLINE_PUSH_UP,
        SPEC_WALL_PUSH_UP, SPEC_KNEELING_PUSH_UP, SPEC_CLOSE_GRIP_PUSH_UP, SPEC_DECLINE_PUSH_UP,
        SPEC_PIKE_PUSH_UP, SPEC_PIKE_COBRA_FLOW, SPEC_BENCH_DIP, SPEC_CHEST_PARALLEL_DIP,
        SPEC_FLOOR_TRICEP_DIP, SPEC_INVERTED_ROW, SPEC_BENT_KNEE_ROW, SPEC_ONE_ARM_DB_ROW,
        SPEC_BENCH_INVERTED_ROW, SPEC_BODYWEIGHT_SQUAT, SPEC_BARBELL_BACK_SQUAT, SPEC_SEMI_SQUAT_WARMUP,
        SPEC_GOBLET_SQUAT, SPEC_DUMBBELL_SUMO_SQUAT, SPEC_SPLIT_SQUAT, SPEC_WALKING_LUNGE,
        SPEC_FORWARD_LUNGE, SPEC_DUMBBELL_LUNGE, SPEC_SLED_LEG_PRESS, SPEC_HACK_SQUAT,
        SPEC_MACHINE_LEG_EXT, SPEC_MACHINE_LEG_CURL, SPEC_DB_ROMANIAN_DL, SPEC_CALF_RAISE,
        SPEC_BENCH_HIP_THRUST, SPEC_FLOOR_GLUTE_BRIDGE, SPEC_HIP_ABDUCTION, SPEC_GLUTE_KICKBACK,
        SPEC_DB_INCLINE_PRESS, SPEC_DB_BENCH_PRESS, SPEC_CLOSE_GRIP_BENCH, SPEC_MACHINE_CHEST_PRESS,
        SPEC_MACHINE_INCLINE_PRESS, SPEC_INNER_CHEST_FLY, SPEC_CABLE_PUSHDOWN, SPEC_VBAR_TRICEP_EXT,
        SPEC_SKULL_CRUSHER, SPEC_WIDE_LAT_PULLDOWN, SPEC_CLOSE_LAT_PULLDOWN, SPEC_MACHINE_PULLDOWN,
        SPEC_STRAIGHT_ARM_PULLDOWN, SPEC_MACHINE_SEATED_ROW, SPEC_CABLE_SEATED_ROW, SPEC_ROPE_FACE_PULL,
        SPEC_REAR_DELT_FLY, SPEC_DB_INCLINE_CURL, SPEC_DB_STANDING_CURL, SPEC_DB_HAMMER_CURL,
        SPEC_BARBELL_EZ_CURL, SPEC_PREACHER_CURL, SPEC_REVERSE_GRIP_CURL, SPEC_MACHINE_SHOULDER_PRESS,
        SPEC_DB_CABLE_SHOULDER_PRESS, SPEC_DB_LATERAL_RAISE, SPEC_CABLE_LATERAL_RAISE,
        SPEC_MACHINE_LATERAL_RAISE, SPEC_FLOOR_CRUNCH, SPEC_TUCK_CABLE_CRUNCH, SPEC_REVERSE_CRUNCH,
        SPEC_HANGING_KNEE_RAISE, SPEC_LYING_LEG_RAISE, SPEC_FRONT_PLANK, SPEC_POWER_PLANK,
        SPEC_SHOULDER_TAP_PLANK, SPEC_WIDE_PULL_UP, SPEC_DEAD_HANG, SPEC_SUPERMAN_EXT,
        SPEC_UPPER_BACK_OPENER, SPEC_DYNAMIC_CHEST_STRETCH, SPEC_KNEELING_LAT_STRETCH,
        SPEC_RUNNERS_HIP_STRETCH, SPEC_TRICEP_SHOULDER_STRETCH, SPEC_SPINE_COBRA_STRETCH
    )

    fun isRobolectricRuntime(): Boolean =
        Build.FINGERPRINT != null && Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    private fun isMainThread(): Boolean {
        val mainLooper = runCatching { Looper.getMainLooper() }.getOrNull() ?: return false
        return mainLooper.thread === Thread.currentThread()
    }

    fun normalizeText(raw: String): String =
        raw.lowercase()
            .replace(NON_ALPHANUM_REGEX, " ")
            .trim()

    fun inferEnvironment(
        exerciseName: String,
        equipmentHint: String
    ): TrainingEnvironment {
        val rawLower = exerciseName.trim().lowercase()
        val eqLower = equipmentHint.trim().lowercase()
        val isHome = "home" in eqLower ||
            "body" in eqLower ||
            "none" in eqLower ||
            "zero" in eqLower ||
            "floor" in eqLower ||
            "living" in eqLower ||
            "calisthenics" in eqLower ||
            "doorframe" in eqLower ||
            "backpack" in eqLower ||
            "bodyweight" in rawLower ||
            "push-up" in rawLower ||
            "pushup" in rawLower ||
            "doorframe" in rawLower ||
            "backpack" in rawLower ||
            "towel" in rawLower ||
            "countertop" in rawLower ||
            ("table" in rawLower && "row" in rawLower)
        return if (isHome) TrainingEnvironment.HOME else TrainingEnvironment.GYM
    }

    fun localCatalogFile(context: Context): File =
        File(context.applicationContext.filesDir, LOCAL_CATALOG_FILENAME)

    fun isDeviceOnline(context: Context): Boolean {
        if (isRobolectricRuntime()) return false
        return runCatching {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    /**
     * Non-blocking startup / on-demand warm-up: guarded by `AtomicBoolean` so even if dozens of
     * composables mount at once, file I/O and JSON parsing execute ONCE on `Dispatchers.IO`.
     */
    fun triggerCatalogLoadAsync(context: Context) {
        val appContext = context.applicationContext
        appContextRef = appContext
        if (isRobolectricRuntime() || cachedCatalog.isNotEmpty()) return
        if (!catalogLoadStarted.compareAndSet(false, true)) return
        backgroundScope.launch(Dispatchers.IO) {
            GifImageLoader.get(appContext)
            ensureCatalogLoaded(appContext)
        }
    }

    fun warmUpCatalogAsync(context: Context) {
        triggerCatalogLoadAsync(context)
    }

    suspend fun ensureCatalogLoaded(context: Context): List<RemoteExerciseEntry> {
        val appContext = context.applicationContext
        appContextRef = appContext
        cachedCatalog.takeIf { it.isNotEmpty() }?.let { return it }
        if (isRobolectricRuntime()) return emptyList()

        return withContext(Dispatchers.IO) {
            catalogMutex.withLock {
                cachedCatalog.takeIf { it.isNotEmpty() }?.let { return@withLock it }
                val cacheFile = localCatalogFile(appContext)
                if (cacheFile.exists() && cacheFile.length() > 128L) {
                    val parsedLocal = runCatching { parseCatalogJson(cacheFile.readText()) }.getOrDefault(emptyList())
                    if (parsedLocal.isNotEmpty()) {
                        cachedCatalog = parsedLocal
                        indexCatalogAgainstSlots(parsedLocal)
                        _catalogLoadedVersion.update { it + 1 }
                        val ageMs = System.currentTimeMillis() - cacheFile.lastModified()
                        if (ageMs > CATALOG_REFRESH_INTERVAL_MS && isDeviceOnline(appContext)) {
                            backgroundScope.launch(Dispatchers.IO) { fetchAndPersistCatalog(appContext) }
                        }
                        return@withLock parsedLocal
                    }
                }
                if (isDeviceOnline(appContext)) {
                    fetchAndPersistCatalog(appContext)
                } else {
                    catalogLoadStarted.set(false)
                    emptyList()
                }
            }
        }
    }

    private fun fetchCatalogJsonFromUrl(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 10000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "ApexCoachAndroid/1.0")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchAndPersistCatalog(context: Context): List<RemoteExerciseEntry> {
        val cacheFile = localCatalogFile(context)
        val tempFile = File(cacheFile.parentFile, "$LOCAL_CATALOG_FILENAME.tmp")
        return try {
            val jsonText = fetchCatalogJsonFromUrl(CATALOG_URL)
                ?: fetchCatalogJsonFromUrl(FALLBACK_CATALOG_URL)
            if (!jsonText.isNullOrBlank()) {
                val parsed = parseCatalogJson(jsonText)
                if (parsed.isNotEmpty()) {
                    FileOutputStream(tempFile).use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                    }
                    if (cacheFile.exists()) cacheFile.delete()
                    tempFile.renameTo(cacheFile)
                    cachedCatalog = parsed
                    indexCatalogAgainstSlots(parsed)
                    resolvedMediaCache.clear()
                    _catalogLoadedVersion.update { it + 1 }
                    return parsed
                }
            }
            catalogLoadStarted.set(cachedCatalog.isNotEmpty())
            runCatching { tempFile.delete() }
            emptyList()
        } catch (_: Throwable) {
            catalogLoadStarted.set(cachedCatalog.isNotEmpty())
            runCatching { tempFile.delete() }
            emptyList()
        }
    }

    /**
     * Pure-Kotlin zero-dependency JSON parser for ExerciseGymGifsDB `/api/en/exercises.json`
     * (supports top-level `[...]` array or `{ "exercises": [...] }` / `{ "data": [...] }` wrapper).
     * Runs identically on Android runtime and plain JVM unit tests without `org.json` stubs.
     */
    internal fun parseRawJsonObjects(jsonText: String): List<Map<String, Any?>> {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val root = MinimalJsonReader(trimmed).readValue()
            val listAny: List<*> = when (root) {
                is List<*> -> root
                is Map<*, *> -> (root["exercises"] as? List<*>) ?: (root["data"] as? List<*>) ?: emptyList<Any?>()
                else -> emptyList<Any?>()
            }
            val objects = ArrayList<Map<String, Any?>>(listAny.size)
            for (entry in listAny) {
                if (entry is Map<*, *>) {
                    @Suppress("UNCHECKED_CAST")
                    objects.add(entry as Map<String, Any?>)
                }
            }
            objects
        }.getOrDefault(emptyList())
    }

    private class MinimalJsonReader(private val src: String) {
        private var pos = 0
        private val len = src.length

        fun readValue(): Any? {
            skipWhitespace()
            if (pos >= len) return null
            return when (src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't', 'f' -> readBoolean()
                'n' -> readNull()
                else -> readNumberOrToken()
            }
        }

        private fun skipWhitespace() {
            while (pos < len && src[pos].isWhitespace()) pos++
        }

        private fun readObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            pos++ // '{'
            skipWhitespace()
            if (pos < len && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < len) {
                skipWhitespace()
                if (pos < len && src[pos] == '}') {
                    pos++
                    break
                }
                val key = if (src[pos] == '"') readString() else readNumberOrToken().toString()
                skipWhitespace()
                if (pos < len && src[pos] == ':') pos++
                val value = readValue()
                map[key] = value
                skipWhitespace()
                if (pos < len && src[pos] == ',') {
                    pos++
                } else if (pos < len && src[pos] == '}') {
                    pos++
                    break
                }
            }
            return map
        }

        private fun readArray(): List<Any?> {
            val list = ArrayList<Any?>()
            pos++ // '['
            skipWhitespace()
            if (pos < len && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < len) {
                val item = readValue()
                list.add(item)
                skipWhitespace()
                if (pos < len && src[pos] == ',') {
                    pos++
                } else if (pos < len && src[pos] == ']') {
                    pos++
                    break
                }
            }
            return list
        }

        private fun readString(): String {
            pos++ // opening '"'
            val sb = StringBuilder()
            while (pos < len) {
                val ch = src[pos++]
                if (ch == '"') break
                if (ch == '\\' && pos < len) {
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= len) {
                                val hex = src.substring(pos, pos + 4)
                                hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                pos += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun readBoolean(): Boolean {
            return if (src.startsWith("true", pos)) {
                pos += 4
                true
            } else {
                pos = (pos + 5).coerceAtMost(len)
                false
            }
        }

        private fun readNull(): Any? {
            pos = (pos + 4).coerceAtMost(len)
            return null
        }

        private fun readNumberOrToken(): String {
            val start = pos
            while (pos < len && src[pos] !in ",}]" && !src[pos].isWhitespace()) {
                pos++
            }
            return src.substring(start, pos)
        }
    }

    private fun Map<String, Any?>.optStr(key: String, fallback: String = ""): String =
        (this[key] as? String) ?: fallback

    fun parseCatalogJson(jsonText: String): List<ExerciseCatalogItem> {
        val rawObjects = parseRawJsonObjects(jsonText)
        if (rawObjects.isEmpty()) return emptyList()

        val result = ArrayList<ExerciseCatalogItem>(rawObjects.size)
        for (obj in rawObjects) {
            val rawId = obj.optStr("id").trim()
            val rawName = obj.optStr("name").trim()
            val rawFile = obj.optStr("file", obj.optStr("gif")).trim().removePrefix("/")
            val directGifUrl = obj.optStr("gifUrl", obj.optStr("url")).trim()

            val resolvedGifUrl = when {
                directGifUrl.startsWith("http") -> directGifUrl
                directGifUrl.endsWith(".gif", ignoreCase = true) -> "$BASE_URL/${directGifUrl.removePrefix("/")}"
                rawFile.endsWith(".gif", ignoreCase = true) -> "$BASE_URL/$rawFile"
                rawId.isNotBlank() && rawId.contains("/") -> "$BASE_URL/$rawId.gif"
                else -> ""
            }
            if (resolvedGifUrl.isBlank()) continue

            val muscle = obj.optStr(
                "muscle",
                obj.optStr("target", rawFile.substringBefore('/', ""))
            ).lowercase().trim()
            val bodyPart = obj.optStr("bodyPart", muscle).lowercase().trim()
            val equipment = buildString {
                append(obj.optStr("equipment").lowercase())
                val eqList = obj["equipments"] as? List<*>
                if (eqList != null) {
                    for (eq in eqList) {
                        val s = (eq as? String)?.lowercase().orEmpty()
                        if (s.isNotBlank()) append(' ').append(s)
                    }
                }
            }.trim()

            val displayName = rawName.ifBlank {
                rawFile.substringAfterLast('/').removeSuffix(".gif").replace('-', ' ')
            }
            val normName = normalizeText(displayName)
            result.add(
                ExerciseCatalogItem(
                    id = rawId.ifBlank { rawFile.removeSuffix(".gif") },
                    name = displayName,
                    normalizedName = normName,
                    primaryMuscle = muscle,
                    bodyPart = bodyPart,
                    equipment = equipment,
                    gifUrl = resolvedGifUrl,
                    tokens = normName.split(' ').filter { it.isNotBlank() }
                )
            )
        }
        return result
    }

    internal fun injectCatalogForTest(items: List<RemoteExerciseEntry>) {
        cachedCatalog = items
        resolvedMediaCache.clear()
        refinedSlotUrls.clear()
        if (items.isNotEmpty()) {
            indexCatalogAgainstSlots(items)
        }
        _catalogLoadedVersion.update { it + 1 }
    }

    internal fun cacheCatalogJsonForTest(context: Context, jsonText: String): List<ExerciseCatalogItem> {
        val cacheFile = localCatalogFile(context)
        cacheFile.parentFile?.mkdirs()
        FileOutputStream(cacheFile).use { out ->
            out.write(jsonText.toByteArray(Charsets.UTF_8))
        }
        val parsed = parseCatalogJson(jsonText)
        if (parsed.isNotEmpty()) {
            injectCatalogForTest(parsed)
        }
        return parsed
    }

    internal fun clearCatalogCacheForTest() {
        cachedCatalog = emptyList()
        refinedSlotUrls.clear()
        resolvedMediaCache.clear()
        pendingBackgroundKeys.clear()
        catalogLoadStarted.set(false)
    }

    internal fun matchFromCatalog(
        catalog: List<ExerciseCatalogItem>,
        exerciseName: String,
        primaryMuscle: String = "",
        equipmentHint: String = ""
    ): ExerciseCatalogItem? {
        if (catalog.isEmpty()) return null
        val rawLower = exerciseName.trim().lowercase()
        if (rawLower.isEmpty() || isNonVisualInternalDrill(rawLower)) return null

        val normQuery = normalizeText(exerciseName)
        val rawTokens = normQuery.split(' ').filter { it.length >= 2 }
        val filteredTokens = rawTokens.filterNot { it in QUERY_NOISE_WORDS }.ifEmpty { rawTokens }
        val queryTokens = filteredTokens.flatMap { token ->
            when {
                token == "pushups" || token == "pushup" -> listOf("push", "up", "push up")
                token == "pullups" || token == "pullup" -> listOf("pull", "up", "pull up")
                token == "chinups" || token == "chinup" -> listOf("chin", "up", "chin up")
                token == "rdl" -> listOf("romanian", "deadlift")
                token == "db" -> listOf("dumbbell")
                token.length > 3 && token.endsWith("s") -> listOf(token, token.dropLast(1))
                else -> listOf(token)
            }
        }.distinct()

        val requiresNeckCategory = "chin-tuck" in rawLower || "chin tuck" in rawLower ||
            "neck-flexor" in rawLower || "neck flexor" in rawLower || "cervical" in rawLower

        val muscleLower = primaryMuscle.trim().lowercase()
        val muscleSynonyms = when {
            requiresNeckCategory || "neck" in muscleLower -> listOf("neck", "levator scapulae", "sternocleidomastoid")
            "chest" in muscleLower || "pec" in muscleLower -> listOf("chest", "pectoral", "pecs")
            "back" in muscleLower || "lat" in muscleLower -> listOf("back", "lat", "upper back", "spine", "traps")
            "shoulder" in muscleLower || "delt" in muscleLower -> listOf("shoulder", "delt")
            "glute" in muscleLower -> listOf("glute", "hip", "abductor")
            "hamstring" in muscleLower -> listOf("hamstring", "upper legs", "glute")
            "calf" in muscleLower || "calves" in muscleLower -> listOf("calves", "lower legs", "soleus")
            "leg" in muscleLower || "quad" in muscleLower -> listOf("quad", "upper legs", "leg", "glute", "hamstring", "calves")
            "bicep" in muscleLower -> listOf("bicep", "upper arms", "brachialis")
            "tricep" in muscleLower -> listOf("tricep", "upper arms")
            "forearm" in muscleLower || "grip" in muscleLower -> listOf("forearm", "lower arms", "wrist", "brachioradialis")
            "abs" in muscleLower || "core" in muscleLower || "waist" in muscleLower -> listOf("abs", "waist", "abdomin", "oblique")
            "cardio" in muscleLower -> listOf("cardio", "cardiovascular")
            "stretch" in muscleLower || "mobility" in muscleLower -> listOf("stretch", "mobility", "back", "chest", "hip")
            else -> if (muscleLower.isNotBlank()) listOf(muscleLower) else emptyList()
        }

        val eqLower = equipmentHint.trim().lowercase()
        val isHomeOrBodyweight = "home" in eqLower ||
            "body" in eqLower ||
            "none" in eqLower ||
            "zero" in eqLower ||
            "floor" in eqLower ||
            "living" in eqLower ||
            "calisthenics" in eqLower ||
            "doorframe" in eqLower ||
            "backpack" in eqLower ||
            "bodyweight" in rawLower ||
            "push-up" in rawLower ||
            "pushup" in rawLower ||
            "doorframe" in rawLower ||
            "backpack" in rawLower ||
            "towel" in rawLower ||
            "countertop" in rawLower ||
            ("table" in rawLower && "row" in rawLower)

        val combinedHardwareContext = "$rawLower $eqLower"
        val requestedSpecificGymTool: List<String> = when {
            isHomeOrBodyweight -> emptyList()
            "dumbbell" in combinedHardwareContext || " db " in " $combinedHardwareContext " -> listOf("dumbbell")
            "cable" in combinedHardwareContext || "rope" in combinedHardwareContext || "pulldown" in combinedHardwareContext || "pushdown" in combinedHardwareContext -> listOf("cable")
            "ez-bar" in combinedHardwareContext || "ez bar" in combinedHardwareContext || "skull crusher" in combinedHardwareContext -> listOf("ez barbell", "ez-bar", "barbell")
            "smith" in combinedHardwareContext -> listOf("smith", "lever", "machine")
            "machine" in combinedHardwareContext || "lever" in combinedHardwareContext || "pec-deck" in combinedHardwareContext || "pec deck" in combinedHardwareContext || "sled" in combinedHardwareContext || "leg press" in combinedHardwareContext || "hack squat" in combinedHardwareContext -> listOf("lever", "machine", "sled")
            "kettlebell" in combinedHardwareContext -> listOf("kettlebell", "dumbbell")
            "barbell" in combinedHardwareContext -> listOf("barbell")
            else -> emptyList()
        }
        val isGymWeighted = !isHomeOrBodyweight && (
            "gym" in eqLower ||
                "weighted" in eqLower ||
                requestedSpecificGymTool.isNotEmpty()
            )

        var bestItem: ExerciseCatalogItem? = null
        var bestScore = 0
        for (candidate in catalog) {
            val candEquip = candidate.equipment.lowercase()
            val candHasGymHardware = GYM_HARDWARE_EQUIP_TOKENS.any { it in candEquip }
            val candIsBodyweight = "body weight" in candEquip || "bodyweight" in candEquip || "assisted" in candEquip

            // Strict HOME vs GYM isolation: never resolve a Home/Bodyweight move to commercial gym hardware
            if (isHomeOrBodyweight && candHasGymHardware && !candIsBodyweight) {
                continue
            }
            if (requiresNeckCategory &&
                !candidate.primaryMuscle.contains("neck") &&
                !candidate.bodyPart.contains("neck") &&
                !candidate.normalizedName.contains("neck")
            ) {
                continue
            }

            val candTokens = candidate.tokens.ifEmpty {
                candidate.normalizedName.split(' ').filter { it.isNotBlank() }
            }
            var score = 0
            if (candidate.normalizedName == normQuery) {
                score += 140
            }

            val exactTokenHits = queryTokens.count { qt -> candTokens.any { ct -> ct == qt } }
            val prefixTokenHits = queryTokens.count { qt ->
                qt.length >= 4 && candTokens.any { ct -> ct != qt && (ct.startsWith(qt) || (ct.length >= 4 && qt.startsWith(ct))) }
            }
            val totalHits = exactTokenHits + prefixTokenHits
            if (totalHits == 0) continue

            score += exactTokenHits * 32 + prefixTokenHits * 16

            val muscleMatched = muscleSynonyms.isNotEmpty() && muscleSynonyms.any { syn ->
                candidate.primaryMuscle.contains(syn) || candidate.bodyPart.contains(syn)
            }
            if (muscleMatched) {
                score += 28
            } else if (muscleSynonyms.isNotEmpty() && (candidate.primaryMuscle.isNotBlank() || candidate.bodyPart.isNotBlank())) {
                score -= 18
            }

            when {
                isHomeOrBodyweight -> {
                    if (candIsBodyweight || candEquip.isBlank()) {
                        score += 42
                    } else if ("band" in candEquip) {
                        score += 14
                    }
                }
                isGymWeighted -> {
                    if (requestedSpecificGymTool.isNotEmpty()) {
                        if (requestedSpecificGymTool.any { it in candEquip }) {
                            score += 46
                        } else if (candIsBodyweight && !candHasGymHardware) {
                            score -= 36
                        } else {
                            score -= 20
                        }
                    } else if (candHasGymHardware) {
                        score += 26
                    } else if (candIsBodyweight) {
                        score -= 30
                    }
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestItem = candidate
            }
        }
        return if (bestScore >= 52) bestItem else null
    }

    private fun indexCatalogAgainstSlots(items: List<ExerciseCatalogItem>) {
        if (items.isEmpty()) return
        val byId = items.associateBy { it.id.lowercase().removeSuffix(".gif") }
        val claimedUrls = HashSet<String>()

        // Pass A: Exact ID / relative path verification in ExerciseGymGifsDB
        for (slot in ALL_BASELINE_SPECS) {
            val exact = byId[slot.id.lowercase()]
            if (exact != null && claimedUrls.add(exact.gifUrl)) {
                refinedSlotUrls[slot.id] = exact.gifUrl
            }
        }

        // Pass B: Score by normalized name + primary muscle + equipment for any slot whose slug differs slightly
        for (slot in ALL_BASELINE_SPECS) {
            if (refinedSlotUrls.containsKey(slot.id)) continue
            val targetWords = normalizeText(slot.id.substringAfterLast('/')).split(' ').filter { it.length >= 3 }
            var bestUrl: String? = null
            var bestScore = 35
            for (candidate in items) {
                if (candidate.gifUrl in claimedUrls) continue
                var score = 0
                val candWords = candidate.normalizedName.split(' ').toSet()
                val overlap = targetWords.count { it in candWords || candidate.normalizedName.contains(it) }
                if (overlap == 0) continue
                score += overlap * 28
                if (candidate.primaryMuscle.contains(slot.primaryMuscle) || candidate.bodyPart.contains(slot.primaryMuscle)) {
                    score += 24
                }
                if (candidate.equipment.contains(slot.equipmentCategory)) {
                    score += 20
                }
                if (score > bestScore) {
                    bestScore = score
                    bestUrl = candidate.gifUrl
                }
            }
            if (bestUrl != null && claimedUrls.add(bestUrl)) {
                refinedSlotUrls[slot.id] = bestUrl
            }
        }
    }

    private fun resolveLightweightFallback(
        lower: String,
        muscleLower: String,
        equipLower: String,
        primaryMuscle: String,
        fallbackType: ExerciseAnimationType
    ): ResolvedExerciseMedia {
        if ("chin-tuck" in lower || "chin tuck" in lower || "neck-flexor" in lower || "neck flexor" in lower) {
            return unavailableSpec(
                slug = lower,
                primaryMuscle = primaryMuscle.ifBlank { "Neck & Cervical Posture" }
            )
        }
        val baseSpec = if (lower.isNotEmpty()) {
            matchSpecByNameMuscleAndEquipment(
                lower = lower,
                muscleLower = muscleLower,
                equipLower = equipLower
            ) ?: defaultSpecForType(fallbackType)
        } else {
            defaultSpecForType(fallbackType)
        }
        val liveCatalogUrl = refinedSlotUrls[baseSpec.id]
        return if (liveCatalogUrl != null && liveCatalogUrl != baseSpec.gifUrl) {
            baseSpec.copy(gifUrl = liveCatalogUrl)
        } else {
            baseSpec
        }
    }

    private fun computeCatalogMatchSpec(
        catalog: List<RemoteExerciseEntry>,
        exerciseName: String,
        fallbackType: ExerciseAnimationType,
        primaryMuscle: String,
        equipmentHint: String
    ): ResolvedExerciseMedia {
        val lower = exerciseName.trim().lowercase()
        val muscleLower = primaryMuscle.trim().lowercase()
        val equipLower = equipmentHint.trim().lowercase()

        if (lower.isNotEmpty()) {
            val dynamicMatch = matchFromCatalog(
                catalog = catalog,
                exerciseName = exerciseName,
                primaryMuscle = primaryMuscle,
                equipmentHint = equipmentHint
            )
            if (dynamicMatch != null) {
                return ExerciseGifSpec(
                    id = dynamicMatch.id,
                    gifUrl = dynamicMatch.gifUrl,
                    primaryMuscle = dynamicMatch.primaryMuscle.ifBlank { primaryMuscle.ifBlank { "workout" } },
                    equipmentCategory = dynamicMatch.equipment.ifBlank { equipmentHint.ifBlank { "body weight" } }
                )
            }
        }
        return resolveLightweightFallback(
            lower = lower,
            muscleLower = muscleLower,
            equipLower = equipLower,
            primaryMuscle = primaryMuscle,
            fallbackType = fallbackType
        )
    }

    /**
     * Resolves any local exercise to its matching ExerciseGymGifsDB GIF spec in O(1) time on the Main Thread:
     * 1. Checks `resolvedMediaCache["${normalizedName}_${environment.name}"]` first -> instant O(1) return.
     * 2. If remote catalog is not yet loaded, returns lightweight static fallback immediately and triggers
     *    non-blocking `Dispatchers.IO` loading (never blocks Main Thread).
     * 3. Never runs the 1,300-item fuzzy-matching loop on the Main Thread: offloads cold misses to a
     *    deduplicated background worker, caches the result in `resolvedMediaCache`, and increments
     *    `catalogLoadedVersion` so subscribed stages update seamlessly.
     */
    fun resolveExerciseMedia(
        exerciseName: String,
        fallbackType: ExerciseAnimationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
        primaryMuscle: String = "",
        equipmentHint: String = "",
        environment: TrainingEnvironment? = null
    ): ResolvedExerciseMedia {
        val lower = exerciseName.trim().lowercase()
        val normalizedName = normalizeText(exerciseName)
        val resolvedEnv = environment ?: inferEnvironment(exerciseName, equipmentHint)
        val cacheKey = if (normalizedName.isNotEmpty()) {
            "${normalizedName}_${resolvedEnv.name}"
        } else {
            "fallback_${fallbackType.name}_${resolvedEnv.name}"
        }

        // 1. O(1) lookup cache hit
        resolvedMediaCache[cacheKey]?.let { return it }

        // 2. O(1) non-visual internal drill check (Mewing, Vocal Humming/Hiss, Hyoid, Kegel)
        if (lower.isNotEmpty() && isNonVisualInternalDrill(lower)) {
            val resolvedMuscle = when {
                "kegel" in lower || "pelvic" in lower -> "Pelvic Floor"
                "tongue" in lower || "mewing" in lower || "hyoid" in lower || "submental" in lower -> "Jawline & Posture"
                else -> primaryMuscle.ifBlank { "Diaphragm & Breath" }
            }
            return unavailableSpec(slug = lower, primaryMuscle = resolvedMuscle).also {
                resolvedMediaCache[cacheKey] = it
            }
        }

        val muscleLower = primaryMuscle.trim().lowercase()
        val equipLower = equipmentHint.trim().lowercase()
        val effectiveEquipHint = if (equipLower.isNotBlank()) {
            equipmentHint
        } else if (resolvedEnv == TrainingEnvironment.HOME) {
            "Home Bodyweight"
        } else {
            "Gym"
        }

        val liveCatalog = cachedCatalog
        if (liveCatalog.isEmpty()) {
            // Remote catalog not yet in memory: trigger async IO load & return lightweight fallback immediately
            appContextRef?.let { triggerCatalogLoadAsync(it) }
            return resolveLightweightFallback(
                lower = lower,
                muscleLower = muscleLower,
                equipLower = equipLower,
                primaryMuscle = primaryMuscle,
                fallbackType = fallbackType
            )
        }

        // Never run 1,300-item fuzzy scoring on the Android Main Thread!
        if (isMainThread()) {
            val fallbackSpec = resolveLightweightFallback(
                lower = lower,
                muscleLower = muscleLower,
                equipLower = equipLower,
                primaryMuscle = primaryMuscle,
                fallbackType = fallbackType
            )
            if (pendingBackgroundKeys.add(cacheKey)) {
                backgroundScope.launch(Dispatchers.Default) {
                    try {
                        val computed = computeCatalogMatchSpec(
                            catalog = liveCatalog,
                            exerciseName = exerciseName,
                            fallbackType = fallbackType,
                            primaryMuscle = primaryMuscle,
                            equipmentHint = effectiveEquipHint
                        )
                        resolvedMediaCache[cacheKey] = computed
                        // Only recompose stages if the refined catalog URL genuinely differs,
                        // preventing Coil from canceling and restarting identical in-flight GIF loads.
                        if (computed.gifUrl != fallbackSpec.gifUrl) {
                            _catalogLoadedVersion.update { it + 1 }
                        }
                    } finally {
                        pendingBackgroundKeys.remove(cacheKey)
                    }
                }
            }
            return fallbackSpec
        }

        // Already on a background thread (or JVM unit test): compute once & store in O(1) cache
        return computeCatalogMatchSpec(
            catalog = liveCatalog,
            exerciseName = exerciseName,
            fallbackType = fallbackType,
            primaryMuscle = primaryMuscle,
            equipmentHint = effectiveEquipHint
        ).also {
            resolvedMediaCache[cacheKey] = it
        }
    }

    fun resolveGifUrl(
        exerciseName: String,
        fallbackType: ExerciseAnimationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
        primaryMuscle: String = "",
        equipmentHint: String = "",
        environment: TrainingEnvironment? = null
    ): String = resolveExerciseMedia(
        exerciseName = exerciseName,
        fallbackType = fallbackType,
        primaryMuscle = primaryMuscle,
        equipmentHint = equipmentHint,
        environment = environment
    ).gifUrl

    private fun matchSpecByNameMuscleAndEquipment(
        lower: String,
        muscleLower: String,
        equipLower: String
    ): ExerciseGifSpec? = when {
        // 1. Warm-ups, Cardio & Stretches
        "star-jump" in lower || "star jump" in lower || "easy jumping jack" in lower || "step-out" in lower || "step jack" in lower ->
            SPEC_STAR_JUMP
        "jumping jack" in lower || "pulse raiser" in lower || "jack jump" in lower ->
            SPEC_JACK_JUMP
        "scapular" in lower || ("upper-back" in lower && ("opener" in lower || "activation" in lower || "mobility" in lower || "brace" in lower)) ->
            SPEC_UPPER_BACK_OPENER
        "thoracic" in lower || "cobra flow" in lower || "mobility flow" in lower ->
            SPEC_PIKE_COBRA_FLOW
        "squat opener" in lower || ("dynamic" in lower && "squat" in lower) ->
            SPEC_SEMI_SQUAT_WARMUP
        ("overhead" in lower && ("stretch" in lower || "opener" in lower)) || "tricep stretch" in lower || "wall spine traction" in lower ->
            SPEC_TRICEP_SHOULDER_STRETCH
        ("chest" in lower && ("opener" in lower || "stretch" in lower)) || "posture opener" in lower ->
            SPEC_DYNAMIC_CHEST_STRETCH
        ("lat" in lower && ("stretch" in lower || "lengthening" in lower || "decompression" in lower)) ->
            SPEC_KNEELING_LAT_STRETCH
        ("hip flexor" in lower || "hip lunge stretch" in lower || "runner" in lower) ->
            SPEC_RUNNERS_HIP_STRETCH
        "cobra" in lower || "spine stretch" in lower || "abdominal stretch" in lower ||
            "abdominal wall stretch" in lower || "belly breath" in lower || "decompress" in lower ->
            SPEC_SPINE_COBRA_STRETCH

        // 1A. Mobility & Breath Stretches (non-visual drills handled cleanly above via unavailableSpec)
        "trapezius" in lower ->
            SPEC_TRICEP_SHOULDER_STRETCH
        "ribcage" in lower ->
            SPEC_PIKE_COBRA_FLOW
        "diaphragmatic" in lower ->
            SPEC_SPINE_COBRA_STRETCH
        "box-breath" in lower || "box breath" in lower || "co2" in lower ->
            SPEC_FRONT_PLANK
        "intercostal" in lower ->
            SPEC_KNEELING_LAT_STRETCH

        // 1B. Calisthenics Skill Movements (100% bodyweight — zero cable machines)
        "shoulder tap" in lower ->
            SPEC_SHOULDER_TAP_PLANK
        "pseudo-planche" in lower || ("planche" in lower && ("push-up" in lower || "pushup" in lower)) ->
            SPEC_DECLINE_PUSH_UP
        "planche" in lower ->
            SPEC_POWER_PLANK
        "handstand" in lower ->
            SPEC_PIKE_PUSH_UP
        "front lever" in lower ->
            SPEC_BENCH_INVERTED_ROW
        "muscle-up" in lower ->
            if ("dip" in lower) SPEC_BENCH_DIP else SPEC_DEAD_HANG
        "human-flag" in lower || "human flag" in lower || "side-flag" in lower || "side lever" in lower ->
            SPEC_FRONT_PLANK
        "dragon-flag" in lower || "dragon flag" in lower ->
            SPEC_LYING_LEG_RAISE
        "l-sit" in lower ->
            if ("dip" in lower) SPEC_FLOOR_TRICEP_DIP else SPEC_LYING_LEG_RAISE
        "pistol" in lower || "shrimp" in lower ->
            SPEC_SPLIT_SQUAT
        "typewriter" in lower ->
            SPEC_WIDE_PULL_UP
        "chest-to-bar" in lower ->
            SPEC_BENCH_INVERTED_ROW
        "archer" in lower && ("push-up" in lower || "pushup" in lower) ->
            SPEC_DECLINE_PUSH_UP
        "toes-to-bar" in lower ->
            SPEC_HANGING_KNEE_RAISE

        // 2. Push-Ups & Bodyweight Pressing Variations
        "wall-slide" in lower || "wall wrist" in lower ||
            ("wall" in lower && ("push-up" in lower || "pushup" in lower || "plank" in lower || "tricep" in lower || "chest" in lower)) ->
            SPEC_WALL_PUSH_UP
        "dolphin" in lower ->
            SPEC_PIKE_COBRA_FLOW
        "sphinx" in lower ->
            SPEC_FRONT_PLANK
        "dive-bomber" in lower || "plyometric" in lower ->
            SPEC_DECLINE_PUSH_UP
        "asymmetric" in lower ->
            SPEC_CLOSE_GRIP_PUSH_UP
        "staggered" in lower ->
            SPEC_PUSH_UP
        "countertop" in lower ->
            SPEC_INCLINE_PUSH_UP
        "knee" in lower && ("push-up" in lower || "pushup" in lower) ->
            SPEC_KNEELING_PUSH_UP
        ("close-grip" in lower || "diamond" in lower || "tricep" in lower || "knuckle" in lower) &&
            ("push-up" in lower || "pushup" in lower) ->
            SPEC_CLOSE_GRIP_PUSH_UP
        "decline" in lower && ("push-up" in lower || "pushup" in lower) ->
            SPEC_DECLINE_PUSH_UP
        "pike" in lower ->
            SPEC_PIKE_PUSH_UP
        "box" in lower && ("push-up" in lower || "pushup" in lower) ->
            SPEC_BOX_INCLINE_PUSH_UP
        "incline" in lower && ("push-up" in lower || "pushup" in lower) ->
            SPEC_INCLINE_PUSH_UP
        "push-up" in lower || "pushup" in lower ->
            SPEC_PUSH_UP

        // 3. Gym Chest & Triceps
        "pec" in lower || "fly" in lower -> {
            if ("rear" in lower || "reverse" in lower || "delt" in muscleLower) SPEC_REAR_DELT_FLY else SPEC_INNER_CHEST_FLY
        }
        "close-grip" in lower && "bench" in lower ->
            SPEC_CLOSE_GRIP_BENCH
        "smith" in lower && "bench" in lower ->
            SPEC_MACHINE_CHEST_PRESS
        "decline" in lower && "bench" in lower ->
            SPEC_MACHINE_INCLINE_PRESS
        "squeeze" in lower && "press" in lower ->
            SPEC_DB_INCLINE_PRESS
        "floor" in lower && "press" in lower ->
            SPEC_DB_BENCH_PRESS
        ("machine" in lower || "lever" in equipLower) && "incline" in lower && "press" in lower ->
            SPEC_MACHINE_INCLINE_PRESS
        ("machine" in lower || "lever" in equipLower) && "chest" in lower && "press" in lower ->
            SPEC_MACHINE_CHEST_PRESS
        "flat" in lower && ("dumbbell" in lower || "bench" in lower || "chest" in lower) && "press" in lower ->
            SPEC_DB_BENCH_PRESS
        "incline" in lower && ("dumbbell" in lower || "db" in lower || "bench" in lower) && "press" in lower ->
            SPEC_DB_INCLINE_PRESS
        "tricep" in lower && "kickback" in lower ->
            SPEC_FLOOR_TRICEP_DIP
        "tricep floor extension" in lower ->
            SPEC_FLOOR_TRICEP_DIP
        "french press" in lower ->
            SPEC_TRICEP_SHOULDER_STRETCH
        "skull crusher" in lower ->
            SPEC_SKULL_CRUSHER
        "straight-arm" in lower && "pushdown" in lower ->
            SPEC_STRAIGHT_ARM_PULLDOWN
        "overhead" in lower && "tricep" in lower ->
            SPEC_VBAR_TRICEP_EXT
        "pressdown" in lower || "v-bar" in lower ->
            SPEC_VBAR_TRICEP_EXT
        "pushdown" in lower ->
            SPEC_CABLE_PUSHDOWN
        "floor" in lower && "dip" in lower ->
            SPEC_FLOOR_TRICEP_DIP
        "parallel-bar" in lower && "dip" in lower ->
            SPEC_CHEST_PARALLEL_DIP
        "dip" in lower ->
            SPEC_BENCH_DIP

        // 4. Gym & Home Back, Rear Delts, Pull-Ups & Grip
        "towel" in lower && "lat" in lower ->
            SPEC_KNEELING_LAT_STRETCH
        "snow-angel" in lower ->
            SPEC_SPINE_COBRA_STRETCH
        "superman" in lower ->
            SPEC_SUPERMAN_EXT
        "eccentric" in lower && "chin-up" in lower ->
            SPEC_BENCH_INVERTED_ROW
        "archer" in lower && "pull-up" in lower ->
            SPEC_WIDE_PULL_UP
        "commando" in lower ->
            SPEC_WIDE_PULL_UP
        "pullover" in lower ->
            SPEC_STRAIGHT_ARM_PULLDOWN
        "dead hang" in lower || "bar hang" in lower || "feet-supported bar" in lower || ("hang" in lower && "finisher" in lower) ->
            SPEC_DEAD_HANG
        "pull-up" in lower || "chin-up" in lower ->
            SPEC_WIDE_PULL_UP
        "face pull" in lower || ("cross-body" in lower && "rear" in lower) || "battle-rope" in lower ->
            SPEC_ROPE_FACE_PULL
        "rear-delt" in lower || "rear delt" in lower ->
            SPEC_REAR_DELT_FLY
        "single-arm" in lower && "pulldown" in lower ->
            SPEC_MACHINE_PULLDOWN
        ("close-grip" in lower || "neutral" in lower || "underhand" in lower) && "pulldown" in lower ->
            SPEC_CLOSE_LAT_PULLDOWN
        "machine" in lower && "pulldown" in lower ->
            SPEC_MACHINE_PULLDOWN
        "pulldown" in lower ->
            SPEC_WIDE_LAT_PULLDOWN
        "one-arm dumbbell row" in lower || ("one-arm" in lower && "dumbbell" in lower && "row" in lower) ->
            SPEC_ONE_ARM_DB_ROW
        "seal" in lower && "row" in lower ->
            SPEC_MACHINE_SEATED_ROW
        "t-bar" in lower || ("landmine" in lower && "row" in lower && "meadows" !in lower) ->
            SPEC_CABLE_SEATED_ROW
        "meadows" in lower ->
            SPEC_BENCH_INVERTED_ROW
        "pendlay" in lower || "door anchor" in lower || ("trx" in lower && "row" in lower) || ("ring" in lower && "row" in lower) ->
            SPEC_INVERTED_ROW
        "single-arm" in lower && "row" in lower ->
            SPEC_BENT_KNEE_ROW
        "upright row" in lower ->
            SPEC_CABLE_LATERAL_RAISE
        "chest-supported" in lower || ("machine" in lower && "row" in lower) ->
            SPEC_MACHINE_SEATED_ROW
        "seated" in lower && "row" in lower ->
            SPEC_CABLE_SEATED_ROW
        "bent-knee" in lower && "row" in lower ->
            SPEC_BENT_KNEE_ROW
        "mid-back" in lower && "row" in lower ->
            SPEC_BENT_KNEE_ROW
        "elevated" in lower && "row" in lower ->
            SPEC_BENCH_INVERTED_ROW
        "table" in lower && "row" in lower ->
            SPEC_BENCH_INVERTED_ROW
        "doorframe" in lower || "inverted row" in lower || "band row" in lower || "grip row" in lower ->
            SPEC_INVERTED_ROW

        // 5. Biceps & Forearms
        "spider" in lower && "curl" in lower ->
            SPEC_PREACHER_CURL
        "preacher" in lower || ("machine" in lower && "curl" in lower && "leg" !in lower) ->
            SPEC_PREACHER_CURL
        "zottman" in lower || "reverse-grip" in lower || "reverse curl" in lower ->
            SPEC_REVERSE_GRIP_CURL
        "straight-bar" in lower && "curl" in lower ->
            SPEC_BARBELL_EZ_CURL
        "ez-bar" in lower || "barbell curl" in lower ->
            SPEC_BARBELL_EZ_CURL
        "bayesian" in lower || ("incline" in lower && "curl" in lower) ->
            SPEC_DB_INCLINE_CURL
        "pinwheel" in lower || ("hammer" in lower && "curl" in lower) ->
            SPEC_DB_HAMMER_CURL
        "concentration" in lower || ("backpack" in lower && "hammer" !in lower) || ("towel" in lower && "curl" in lower) || ("standing" in lower && "curl" in lower) || ("wrist" in lower && "curl" in lower) ->
            SPEC_DB_STANDING_CURL
        "farmer" in lower ->
            SPEC_DB_STANDING_CURL
        "bicep" in lower || ("curl" in lower && "leg" !in lower && "hamstring" !in lower) ->
            SPEC_DB_HAMMER_CURL

        // 6. Shoulders
        "smith" in lower && "overhead" in lower ->
            SPEC_PIKE_PUSH_UP
        "military" in lower ->
            SPEC_DB_LATERAL_RAISE
        "arnold" in lower ->
            SPEC_DB_CABLE_SHOULDER_PRESS
        "landmine" in lower && "press" in lower ->
            SPEC_MACHINE_SHOULDER_PRESS
        "machine" in lower && "shoulder press" in lower ->
            SPEC_MACHINE_SHOULDER_PRESS
        "shoulder press" in lower ->
            SPEC_DB_CABLE_SHOULDER_PRESS
        "bent-elbow" in lower && "lateral" in lower ->
            SPEC_MACHINE_LATERAL_RAISE
        "machine" in lower && "lateral raise" in lower ->
            SPEC_MACHINE_LATERAL_RAISE
        "cable" in lower && "lateral raise" in lower ->
            SPEC_CABLE_LATERAL_RAISE
        "lateral raise" in lower ->
            SPEC_DB_LATERAL_RAISE

        // 7. Legs, Glutes & Calves
        "wall sit" in lower || "burpee" in lower ->
            SPEC_SEMI_SQUAT_WARMUP
        "high-knee" in lower ->
            SPEC_STAR_JUMP
        "shadow-boxing" in lower ->
            SPEC_JACK_JUMP
        "single-leg seated leg press" in lower ->
            SPEC_MACHINE_LEG_EXT
        "hack squat" in lower ->
            SPEC_HACK_SQUAT
        "leg press" in lower ->
            SPEC_SLED_LEG_PRESS
        "leg extension" in lower ->
            SPEC_MACHINE_LEG_EXT
        "stability-ball" in lower ->
            SPEC_FLOOR_GLUTE_BRIDGE
        "leg curl" in lower || "hamstring curl" in lower ->
            SPEC_MACHINE_LEG_CURL
        "glute-biased" in lower && "extension" in lower ->
            SPEC_BENCH_HIP_THRUST
        "romanian deadlift" in lower || "rdl" in lower || "back-extension" in lower || "back extension" in lower || "pull-through" in lower ->
            SPEC_DB_ROMANIAN_DL
        "stiff-legged" in lower ->
            SPEC_BENCH_HIP_THRUST
        "calf" in lower ->
            SPEC_CALF_RAISE
        "b-stance" in lower || "frog-pump" in lower ->
            SPEC_FLOOR_GLUTE_BRIDGE
        "single-leg" in lower && "glute bridge" in lower ->
            SPEC_GLUTE_KICKBACK
        ("bridge" in lower && "march" in lower) || "elevated heel-slide bridge" in lower || "hip thrust" in lower || ("barbell" in lower && "glute bridge" in lower) || ("elevated" in lower && "glute" in lower) || ("padded" in lower && "glute" in lower) ->
            SPEC_BENCH_HIP_THRUST
        "glute bridge" in lower ->
            SPEC_FLOOR_GLUTE_BRIDGE
        "clamshell" in lower || "abductor" in lower || "hip abduction" in lower ->
            SPEC_HIP_ABDUCTION
        "donkey kick" in lower ->
            SPEC_FORWARD_LUNGE
        "kickback" in lower ->
            SPEC_GLUTE_KICKBACK
        "pulse split" in lower ->
            SPEC_FORWARD_LUNGE
        "cossack" in lower || "split squat" in lower || "bulgarian" in lower ->
            SPEC_SPLIT_SQUAT
        "step-up" in lower || "sled march" in lower || "cross-body knee" in lower || "walking lunge" in lower || "supported step lunge" in lower ->
            SPEC_WALKING_LUNGE
        "curtsy" in lower && "dumbbell" in lower ->
            SPEC_DUMBBELL_LUNGE
        "curtsy" in lower ->
            SPEC_WALKING_LUNGE
        "stride lunge" in lower || ("dumbbell" in lower && "lunge" in lower) ->
            SPEC_DUMBBELL_LUNGE
        "single-leg bodyweight hip hinge" in lower || "forward lunge" in lower || "reverse lunge" in lower || "lunge" in lower ->
            SPEC_FORWARD_LUNGE
        "sumo squat" in lower ->
            SPEC_DUMBBELL_SUMO_SQUAT
        "goblet" in lower || "front squat" in lower || "swing" in lower || "kettlebell" in lower ->
            SPEC_GOBLET_SQUAT
        "barbell" in lower && "squat" in lower ->
            SPEC_BARBELL_BACK_SQUAT
        "squat" in lower ->
            SPEC_BODYWEIGHT_SQUAT

        // 8. Core & Abs
        "mountain-climber" in lower ->
            SPEC_SHOULDER_TAP_PLANK
        "captain" in lower || "knee raise" in lower ->
            SPEC_HANGING_KNEE_RAISE
        "dead-bug" in lower || "deadbug" in lower || "leg raise" in lower ->
            SPEC_LYING_LEG_RAISE
        "bicycle" in lower || "russian twist" in lower || "reverse crunch" in lower || "knee tuck" in lower ->
            SPEC_REVERSE_CRUNCH
        ("machine" in lower || "cable" in lower) && "crunch" in lower ->
            SPEC_TUCK_CABLE_CRUNCH
        "sit-up" in lower || "heel-tap" in lower || "crunch" in lower ->
            SPEC_FLOOR_CRUNCH
        "woodchopper" in lower || "hollow-body" in lower || "pallof" in lower || "weighted ab plank" in lower || "vacuum" in lower || "easy core plank" in lower || "core finisher" in lower ->
            SPEC_POWER_PLANK
        "rollout" in lower || "plank" in lower ->
            SPEC_FRONT_PLANK

        else -> null
    }

    fun defaultSpecForType(type: ExerciseAnimationType): ExerciseGifSpec = when (type) {
        ExerciseAnimationType.JUMPING_JACKS -> SPEC_JACK_JUMP
        ExerciseAnimationType.INCLINE_PUSH_UPS -> SPEC_INCLINE_PUSH_UP
        ExerciseAnimationType.KNEE_PUSH_UPS -> SPEC_KNEELING_PUSH_UP
        ExerciseAnimationType.STANDARD_PUSH_UPS -> SPEC_PUSH_UP
        ExerciseAnimationType.ABDOMINAL_CRUNCHES -> SPEC_FLOOR_CRUNCH
        ExerciseAnimationType.PLANK_HOLD -> SPEC_FRONT_PLANK
        ExerciseAnimationType.BODYWEIGHT_SQUATS -> SPEC_BODYWEIGHT_SQUAT
        ExerciseAnimationType.FORWARD_LUNGES -> SPEC_WALKING_LUNGE
        ExerciseAnimationType.TRICEP_DIPS -> SPEC_BENCH_DIP
        ExerciseAnimationType.PIKE_SHOULDER_PRESS -> SPEC_PIKE_PUSH_UP
        ExerciseAnimationType.COBRA_STRETCH -> SPEC_SPINE_COBRA_STRETCH
        ExerciseAnimationType.INCLINE_DB_PRESS -> SPEC_DB_INCLINE_PRESS
        ExerciseAnimationType.LAT_PULLDOWN -> SPEC_WIDE_LAT_PULLDOWN
        ExerciseAnimationType.SEATED_CABLE_ROW -> SPEC_CABLE_SEATED_ROW
        ExerciseAnimationType.CABLE_LATERAL_RAISE -> SPEC_DB_LATERAL_RAISE
        ExerciseAnimationType.INCLINE_DB_CURL -> SPEC_DB_INCLINE_CURL
        ExerciseAnimationType.DOORFRAME_ROW -> SPEC_INVERTED_ROW
    }
}
