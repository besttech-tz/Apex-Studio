package com.example.system

import android.content.Context
import coil.ImageLoader
import com.example.data.media.ExerciseMediaRepository
import com.example.domain.ExerciseAnimationType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

sealed interface ResolvedExerciseMedia {
    data class HybridHdMedia(
        val gifId: String,
        val animatedGifUrl: String,
        val fallbackGifUrl: String,
        val hdVideoUrl: String? = null
    ) : ResolvedExerciseMedia {
        val startPoseUrl: String get() = animatedGifUrl
        val has720pVideo: Boolean get() = !hdVideoUrl.isNullOrBlank()
    }

    data object OfflineFallback : ResolvedExerciseMedia
}

/**
 * Thin facade delegating 100% of exercise media resolution, catalog caching, and Coil GIF disk
 * prefetching to `ExerciseMediaRepository` and `GifImageLoader`.
 * Zero external media URLs are hardcoded here — all media URLs live in `ExerciseMediaRepository`.
 */
object ExerciseAnimationMediaResolver {

    val HD_ANATOMICAL_GIF_BASE: String
        get() = "${ExerciseMediaRepository.BASE_URL}/"

    const val HD_POSE_RENDER_PX = 540

    private val memoryResolvedCache = ConcurrentHashMap<String, ResolvedExerciseMedia>()
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private data class ExerciseSearchProfile(
        val searchQueries: List<String>,
        val preferredNameKeywords: List<String>,
        val preferredEquipments: List<String>,
        val bannedNameKeywords: List<String> = emptyList()
    )

    fun isRobolectricRuntime(): Boolean = ExerciseMediaRepository.isRobolectricRuntime()

    fun imageLoader(context: Context): ImageLoader = GifImageLoader.get(context)

    /**
     * Enqueues ONLY the unique exercises of the active workout session (never the 1,300+ catalog)
     * into Coil's 50 MB LRU `exercise_gifs` DiskCache so movements play smoothly without wasting mobile data.
     */
    fun prefetchWorkoutExercises(
        context: Context,
        exercises: List<Pair<String, ExerciseAnimationType>>
    ) {
        if (exercises.isEmpty() || isRobolectricRuntime()) return
        val appContext = context.applicationContext
        val uniqueMoves = exercises.distinct().take(12)
        backgroundScope.launch {
            ExerciseMediaRepository.ensureCatalogLoaded(appContext)
            uniqueMoves.forEach { (name, animType) ->
                val spec = ExerciseMediaRepository.resolveExerciseMedia(
                    exerciseName = name.trim(),
                    fallbackType = animType
                )
                GifImageLoader.prefetchGif(appContext, spec.gifUrl)
            }
        }
    }

    /**
     * Prefetches a single upcoming exercise GIF (e.g., during RESTING before the next movement begins).
     */
    fun prefetchSingleExercise(
        context: Context,
        exerciseName: String,
        fallbackType: ExerciseAnimationType,
        equipmentHint: String = ""
    ) {
        if (exerciseName.isBlank() || isRobolectricRuntime()) return
        val appContext = context.applicationContext
        backgroundScope.launch {
            ExerciseMediaRepository.ensureCatalogLoaded(appContext)
            val spec = ExerciseMediaRepository.resolveExerciseMedia(
                exerciseName = exerciseName.trim(),
                fallbackType = fallbackType,
                equipmentHint = equipmentHint
            )
            GifImageLoader.prefetchGif(appContext, spec.gifUrl)
        }
    }

    fun resolveStaticGifUrl(
        exerciseName: String,
        fallbackType: ExerciseAnimationType
    ): String = ExerciseMediaRepository.resolveGifUrl(
        exerciseName = exerciseName,
        fallbackType = fallbackType
    )

    fun resolveHybridSpec(
        exerciseName: String,
        fallbackType: ExerciseAnimationType
    ): ResolvedExerciseMedia.HybridHdMedia {
        val spec = ExerciseMediaRepository.resolveExerciseMedia(
            exerciseName = exerciseName,
            fallbackType = fallbackType
        )
        return ResolvedExerciseMedia.HybridHdMedia(
            gifId = spec.id,
            animatedGifUrl = spec.gifUrl,
            fallbackGifUrl = spec.gifUrl,
            hdVideoUrl = null
        )
    }

    private fun cacheKey(exerciseName: String, type: ExerciseAnimationType): String {
        val normalized = exerciseName.trim().lowercase()
        return if (normalized.isNotEmpty()) "${type.name}::$normalized" else type.name
    }

    fun getCachedMediaInstant(
        context: Context,
        type: ExerciseAnimationType,
        exerciseName: String = ""
    ): ResolvedExerciseMedia {
        ExerciseMediaRepository.warmUpCatalogAsync(context)
        val key = cacheKey(exerciseName, type)
        memoryResolvedCache[key]?.let { return it }
        return resolveHybridSpec(exerciseName = exerciseName, fallbackType = type).also {
            memoryResolvedCache[key] = it
        }
    }

    fun prefetchAllExercises(context: Context) {
        ExerciseMediaRepository.warmUpCatalogAsync(context)
    }

    suspend fun resolveMedia(
        context: Context,
        type: ExerciseAnimationType,
        exerciseName: String = ""
    ): ResolvedExerciseMedia {
        ExerciseMediaRepository.ensureCatalogLoaded(context)
        return resolveHybridSpec(exerciseName = exerciseName, fallbackType = type)
    }

    // Retained for ExerciseDB catalog-ranking unit test contract
    internal fun pickBestExerciseDbGifForTest(
        jsonText: String,
        type: ExerciseAnimationType
    ): String? = pickBestExerciseDbGif(jsonText, profileFor(type))

    private fun pickBestExerciseDbGif(jsonText: String, profile: ExerciseSearchProfile): String? {
        val rawObjects = ExerciseMediaRepository.parseRawJsonObjects(jsonText)
        if (rawObjects.isEmpty()) return null

        var bestUrl: String? = null
        var bestScore = 39

        for (obj in rawObjects) {
            val gifUrl = (obj["gifUrl"] as? String).orEmpty().trim()
            if (!gifUrl.startsWith("http")) continue

            val name = (obj["name"] as? String).orEmpty().lowercase()
            val equipments = buildString {
                val eqList = obj["equipments"] as? List<*>
                if (eqList != null) {
                    for (eq in eqList) {
                        append((eq as? String).orEmpty().lowercase()).append(' ')
                    }
                }
                append((obj["equipment"] as? String).orEmpty().lowercase())
            }

            var score = 0
            var matchedNameKeyword = false
            profile.preferredNameKeywords.forEachIndexed { idx, kw ->
                if (name == kw) {
                    score += 120 - idx * 8
                    matchedNameKeyword = true
                } else if (name.contains(kw)) {
                    score += 55 - idx * 5
                    matchedNameKeyword = true
                }
            }
            if (!matchedNameKeyword) continue

            profile.preferredEquipments.forEach { eq ->
                if (equipments.contains(eq)) score += 35
            }
            profile.bannedNameKeywords.forEach { bad ->
                if (name.contains(bad)) score -= 85
            }
            score -= (name.length / 8)

            if (score > bestScore) {
                bestScore = score
                bestUrl = gifUrl
            }
        }
        return bestUrl
    }

    private fun profileFor(type: ExerciseAnimationType): ExerciseSearchProfile = when (type) {
        ExerciseAnimationType.BODYWEIGHT_SQUATS -> ExerciseSearchProfile(
            searchQueries = listOf("air squat", "squat"),
            preferredNameKeywords = listOf("air squat", "bodyweight squat", "squat"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("barbell", "smith", "band", "kettlebell", "dumbbell", "single leg", "pistol")
        )
        ExerciseAnimationType.FORWARD_LUNGES -> ExerciseSearchProfile(
            searchQueries = listOf("walking lunge", "forward lunge"),
            preferredNameKeywords = listOf("walking lunge", "forward lunge", "lunge"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("barbell", "smith", "dumbbell", "kettlebell", "side", "lateral")
        )
        ExerciseAnimationType.STANDARD_PUSH_UPS -> ExerciseSearchProfile(
            searchQueries = listOf("push-up"),
            preferredNameKeywords = listOf("push-up", "push-ups", "pushup"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("incline", "decline", "pike", "clap", "single", "medicine", "bosu", "kneeling")
        )
        ExerciseAnimationType.INCLINE_PUSH_UPS -> ExerciseSearchProfile(
            searchQueries = listOf("incline push-up"),
            preferredNameKeywords = listOf("incline push-up", "incline push-ups"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("decline", "clap", "bosu", "depth")
        )
        ExerciseAnimationType.KNEE_PUSH_UPS -> ExerciseSearchProfile(
            searchQueries = listOf("kneeling push-up"),
            preferredNameKeywords = listOf("kneeling push-up", "knee push-up"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("decline", "clap", "single")
        )
        ExerciseAnimationType.INCLINE_DB_PRESS -> ExerciseSearchProfile(
            searchQueries = listOf("dumbbell incline bench press"),
            preferredNameKeywords = listOf("dumbbell incline bench press", "incline dumbbell press"),
            preferredEquipments = listOf("dumbbell"),
            bannedNameKeywords = listOf("hammer", "one arm", "single", "fly")
        )
        ExerciseAnimationType.LAT_PULLDOWN -> ExerciseSearchProfile(
            searchQueries = listOf("cable pulldown"),
            preferredNameKeywords = listOf("cable pulldown", "lat pulldown"),
            preferredEquipments = listOf("cable"),
            bannedNameKeywords = listOf("one arm", "underhand", "straight arm")
        )
        ExerciseAnimationType.SEATED_CABLE_ROW -> ExerciseSearchProfile(
            searchQueries = listOf("cable seated row"),
            preferredNameKeywords = listOf("cable seated row", "seated row"),
            preferredEquipments = listOf("cable"),
            bannedNameKeywords = listOf("one arm", "neck")
        )
        ExerciseAnimationType.CABLE_LATERAL_RAISE -> ExerciseSearchProfile(
            searchQueries = listOf("dumbbell lateral raise"),
            preferredNameKeywords = listOf("dumbbell lateral raise", "cable lateral raise"),
            preferredEquipments = listOf("dumbbell", "cable"),
            bannedNameKeywords = listOf("lying", "seated", "bent")
        )
        ExerciseAnimationType.INCLINE_DB_CURL -> ExerciseSearchProfile(
            searchQueries = listOf("dumbbell incline biceps curl"),
            preferredNameKeywords = listOf("dumbbell incline biceps curl", "dumbbell biceps curl"),
            preferredEquipments = listOf("dumbbell"),
            bannedNameKeywords = listOf("preacher", "reverse")
        )
        ExerciseAnimationType.TRICEP_DIPS -> ExerciseSearchProfile(
            searchQueries = listOf("bench dip"),
            preferredNameKeywords = listOf("bench dip", "triceps dip"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("weighted", "ring", "machine")
        )
        ExerciseAnimationType.DOORFRAME_ROW -> ExerciseSearchProfile(
            searchQueries = listOf("inverted row"),
            preferredNameKeywords = listOf("inverted row"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("barbell", "dumbbell")
        )
        ExerciseAnimationType.PIKE_SHOULDER_PRESS -> ExerciseSearchProfile(
            searchQueries = listOf("pike push-up"),
            preferredNameKeywords = listOf("pike push-up", "modified hindu push-up"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("barbell", "machine")
        )
        ExerciseAnimationType.ABDOMINAL_CRUNCHES -> ExerciseSearchProfile(
            searchQueries = listOf("crunch floor"),
            preferredNameKeywords = listOf("crunch floor", "crunch"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("cable", "machine", "band")
        )
        ExerciseAnimationType.PLANK_HOLD -> ExerciseSearchProfile(
            searchQueries = listOf("front plank"),
            preferredNameKeywords = listOf("front plank", "plank"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("side", "reverse", "ball")
        )
        ExerciseAnimationType.COBRA_STRETCH -> ExerciseSearchProfile(
            searchQueries = listOf("abdominal stretch", "cobra"),
            preferredNameKeywords = listOf("abdominal stretch", "cobra"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("cable", "machine")
        )
        ExerciseAnimationType.JUMPING_JACKS -> ExerciseSearchProfile(
            searchQueries = listOf("jack jump", "jumping jack"),
            preferredNameKeywords = listOf("jack jump", "jumping jack"),
            preferredEquipments = listOf("body weight", "bodyweight"),
            bannedNameKeywords = listOf("dumbbell", "band")
        )
    }
}
