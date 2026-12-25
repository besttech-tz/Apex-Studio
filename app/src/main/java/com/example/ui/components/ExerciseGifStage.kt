package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.local.TrainingEnvironment
import com.example.data.media.ExerciseMediaRepository
import com.example.domain.ExerciseAnimationType
import com.example.system.GifImageLoader
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.IsApexDarkTheme
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.SoftSurfaceTint
import com.example.ui.theme.TextPrimarySlate
import com.example.ui.theme.TextSecondarySlate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val GifStageInk: Color get() = TextPrimarySlate
private val GifStageSlate: Color get() = TextSecondarySlate
private val GifStageSoftBadge: Color get() = SoftSurfaceTint
private const val PER_URL_LOAD_TIMEOUT_MS = 7000L

/**
 * Reusable pure-white (#FFFFFF) studio Exercise GIF Stage:
 * - Memoizes `resolveExerciseMedia(...)` via `remember(exerciseName, environment, catalogLoadedVersion)`
 *   so it never re-executes on animation frames, timer ticks, or scroll frames.
 * - Automatic primary -> GitHub Raw mirror failover with a strict 7-second per-URL watchdog so a
 *   stalled CDN never causes an infinite loading spinner after clearing app data.
 * - Falls back cleanly to bundled local 2D exercise poses (`ExerciseIllustrationAtlas`) with a
 *   one-tap retry button whenever both remote URLs fail or time out.
 */
@Composable
fun ExerciseGifStage(
    exerciseName: String,
    animationType: ExerciseAnimationType = ExerciseAnimationType.BODYWEIGHT_SQUATS,
    primaryMuscle: String = "",
    equipmentHint: String = "",
    environment: TrainingEnvironment? = null,
    cornerRadius: Dp = 16.dp,
    innerPadding: Dp = 6.dp,
    isOnlineOverride: Boolean? = null,
    simulateLoadingInTest: Boolean = false,
    onMediaReady: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { GifImageLoader.get(context) }
    val catalogLoadedVersion by ExerciseMediaRepository.catalogLoadedVersion.collectAsState()
    val currentOnMediaReady by androidx.compose.runtime.rememberUpdatedState(onMediaReady)

    LaunchedEffect(Unit) {
        ExerciseMediaRepository.triggerCatalogLoadAsync(context)
    }

    val resolvedEnvironment = remember(exerciseName, equipmentHint, environment) {
        environment ?: ExerciseMediaRepository.inferEnvironment(exerciseName, equipmentHint)
    }

    val mediaSpec = remember(exerciseName, resolvedEnvironment, catalogLoadedVersion) {
        ExerciseMediaRepository.resolveExerciseMedia(
            exerciseName = exerciseName,
            fallbackType = animationType,
            primaryMuscle = primaryMuscle,
            equipmentHint = equipmentHint,
            environment = resolvedEnvironment
        )
    }

    val candidateUrls = remember(mediaSpec.gifUrl) {
        buildList {
            if (mediaSpec.gifUrl.isNotBlank()) {
                add(mediaSpec.gifUrl)
                ExerciseMediaRepository.resolveFallbackMirrorUrl(mediaSpec.gifUrl)?.let { mirror ->
                    if (mirror != mediaSpec.gifUrl) add(mirror)
                }
            }
        }
    }

    val isTestRuntime = remember { ExerciseMediaRepository.isRobolectricRuntime() }
    val descText = remember(exerciseName, primaryMuscle, animationType) {
        val base = exerciseName.ifBlank { primaryMuscle.ifBlank { animationType.name } }
        "$base animated exercise demonstration"
    }

    val hasValidUrl = candidateUrls.isNotEmpty()
    var activeUrlIndex by remember(mediaSpec.gifUrl) { mutableIntStateOf(0) }
    var retryNonce by remember(mediaSpec.gifUrl) { mutableIntStateOf(0) }
    var loadSucceeded by remember(mediaSpec.gifUrl, activeUrlIndex, retryNonce) { mutableStateOf(false) }
    var loadExhausted by remember(mediaSpec.gifUrl, retryNonce) { mutableStateOf(false) }
    var isDeviceOnlineOnError by remember(mediaSpec.gifUrl) { mutableStateOf(true) }

    val activeUrl = candidateUrls.getOrNull(activeUrlIndex).orEmpty()

    LaunchedEffect(mediaSpec.gifUrl, hasValidUrl, isTestRuntime, simulateLoadingInTest) {
        if (simulateLoadingInTest) {
            currentOnMediaReady(false)
        } else if (!hasValidUrl || isTestRuntime) {
            currentOnMediaReady(true)
        }
    }

    // Strict per-URL watchdog: if a CDN socket hangs after wiping data, automatically advance
    // to the mirror URL after 7 seconds, and if all URLs stall, show the local pose fallback.
    LaunchedEffect(activeUrl, activeUrlIndex, retryNonce, hasValidUrl, isTestRuntime, simulateLoadingInTest, loadSucceeded, loadExhausted) {
        if (simulateLoadingInTest || isTestRuntime || !hasValidUrl || loadSucceeded || loadExhausted) {
            return@LaunchedEffect
        }
        delay(PER_URL_LOAD_TIMEOUT_MS)
        if (!loadSucceeded) {
            val nextIdx = activeUrlIndex + 1
            if (nextIdx < candidateUrls.size) {
                activeUrlIndex = nextIdx
            } else {
                isDeviceOnlineOnError = isOnlineOverride ?: ExerciseMediaRepository.isDeviceOnline(context)
                loadExhausted = true
                currentOnMediaReady(true)
            }
        }
    }

    val imageRequest = remember(context, activeUrl, retryNonce, isOnlineOverride) {
        if (activeUrl.isBlank()) {
            null
        } else {
            ImageRequest.Builder(context)
                .data(activeUrl)
                .size(GifImageLoader.GIF_TARGET_SIZE_PX, GifImageLoader.GIF_TARGET_SIZE_PX)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .crossfade(false)
                .listener(
                    onSuccess = { _, _ ->
                        loadSucceeded = true
                        currentOnMediaReady(true)
                    },
                    onError = { _, _ ->
                        val nextIdx = activeUrlIndex + 1
                        if (nextIdx < candidateUrls.size) {
                            activeUrlIndex = nextIdx
                        } else {
                            // Check ConnectivityManager ONLY once after all mirrors fail
                            isDeviceOnlineOnError = isOnlineOverride ?: ExerciseMediaRepository.isDeviceOnline(context)
                            loadExhausted = true
                            currentOnMediaReady(true)
                        }
                    }
                )
                .build()
        }
    }

    val triggerManualRetry: () -> Unit = {
        activeUrlIndex = 0
        loadSucceeded = false
        loadExhausted = false
        retryNonce += 1
    }

    val isDark = IsApexDarkTheme
    val stagePlateBg = when {
        isDark && loadSucceeded -> Color(0xFFE4E8F0)
        isDark -> SoftSurfaceTint
        else -> Color.White
    }
    val darkGifSoftenFilter = remember(isDark) {
        if (!isDark) null else ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.90f, 0f, 0f, 0f, 0f,
                    0f, 0.91f, 0f, 0f, 0f,
                    0f, 0f, 0.94f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = stagePlateBg,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = modifier.semantics { contentDescription = descText }
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(stagePlateBg)
                .padding(innerPadding)
        ) {
            val isCompactThumb = maxWidth < 96.dp || maxHeight < 96.dp
            val resolvedMuscle = primaryMuscle.ifBlank { mediaSpec.primaryMuscle }

            if (simulateLoadingInTest) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.testTag("gif_stage_loading")
                ) {
                    CircularProgressIndicator(
                        strokeWidth = if (isCompactThumb) 2.dp else 2.5.dp,
                        color = GifStageSlate.copy(alpha = 0.55f),
                        modifier = Modifier.size(if (isCompactThumb) 18.dp else 28.dp)
                    )
                }
            } else if (!hasValidUrl) {
                StudioFallbackContent(
                    exerciseName = exerciseName,
                    primaryMuscle = resolvedMuscle,
                    isCompact = isCompactThumb,
                    isDeviceOnline = true
                )
            } else if (isTestRuntime) {
                StudioFallbackContent(
                    exerciseName = exerciseName,
                    primaryMuscle = resolvedMuscle,
                    isCompact = isCompactThumb,
                    isDeviceOnline = isOnlineOverride ?: false
                )
            } else if (loadExhausted) {
                BundledOfflinePoseFallback(
                    exerciseName = exerciseName,
                    animationType = animationType,
                    primaryMuscle = resolvedMuscle,
                    isCompact = isCompactThumb,
                    isDeviceOnline = isOnlineOverride ?: isDeviceOnlineOnError,
                    onRetry = triggerManualRetry
                )
            } else {
                SubcomposeAsyncImage(
                    model = imageRequest,
                    imageLoader = imageLoader,
                    contentDescription = descText,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                    colorFilter = darkGifSoftenFilter,
                    modifier = Modifier.fillMaxSize(),
                    onSuccess = {
                        loadSucceeded = true
                        currentOnMediaReady(true)
                    },
                    onError = {
                        // Mirror advancement & exhaustion handled by ImageRequest listener above
                    },
                    loading = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.testTag("gif_stage_loading")
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = if (isCompactThumb) 2.dp else 2.5.dp,
                                color = GifStageSlate.copy(alpha = 0.55f),
                                modifier = Modifier.size(if (isCompactThumb) 18.dp else 28.dp)
                            )
                        }
                    },
                    error = {
                        if (activeUrlIndex + 1 < candidateUrls.size) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.testTag("gif_stage_loading")
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = if (isCompactThumb) 2.dp else 2.5.dp,
                                    color = GifStageSlate.copy(alpha = 0.55f),
                                    modifier = Modifier.size(if (isCompactThumb) 18.dp else 28.dp)
                                )
                            }
                        } else {
                            BundledOfflinePoseFallback(
                                exerciseName = exerciseName,
                                animationType = animationType,
                                primaryMuscle = resolvedMuscle,
                                isCompact = isCompactThumb,
                                isDeviceOnline = isOnlineOverride ?: isDeviceOnlineOnError,
                                onRetry = triggerManualRetry
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun BundledOfflinePoseFallback(
    exerciseName: String,
    animationType: ExerciseAnimationType,
    primaryMuscle: String,
    isCompact: Boolean,
    isDeviceOnline: Boolean,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    val posePair by produceState<Pair<ImageBitmap, ImageBitmap>?>(initialValue = null, animationType) {
        value = withContext(Dispatchers.Default) {
            runCatching { ExerciseIllustrationAtlas.getPoseBitmaps(context, animationType) }.getOrNull()
        }
    }

    var showPeakPose by remember(animationType) { mutableStateOf(false) }
    LaunchedEffect(posePair) {
        if (posePair == null) return@LaunchedEffect
        while (true) {
            delay(1150L)
            showPeakPose = !showPeakPose
        }
    }

    val activePose = posePair?.let { (start, peak) -> if (showPeakPose) peak else start }
    if (activePose != null) {
        val isDark = IsApexDarkTheme
        val posePlateBg = if (isDark) Color(0xFFE4E8F0) else Color.White
        val poseSoftenFilter = remember(isDark) {
            if (!isDark) null else ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.90f, 0f, 0f, 0f, 0f,
                        0f, 0.91f, 0f, 0f, 0f,
                        0f, 0f, 0.94f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(posePlateBg)
                .clickable(onClick = onRetry)
                .testTag(if (isDeviceOnline) "gif_stage_preview_unavailable" else "gif_stage_offline_fallback")
        ) {
            Image(
                bitmap = activePose,
                contentDescription = "$exerciseName offline exercise guide",
                contentScale = ContentScale.Fit,
                colorFilter = poseSoftenFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (isCompact) 0.dp else 28.dp)
            )
            if (!isCompact) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GifStageSoftBadge.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                        .testTag("btn_retry_exercise_gif")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Retry HD GIF",
                            tint = GifStageInk,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isDeviceOnline) "Offline guide • Tap to retry GIF" else "Offline guide • Tap when online",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = GifStageInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    } else {
        StudioFallbackContent(
            exerciseName = exerciseName,
            primaryMuscle = primaryMuscle,
            isCompact = isCompact,
            isDeviceOnline = isDeviceOnline,
            onRetry = onRetry
        )
    }
}

@Composable
private fun StudioFallbackContent(
    exerciseName: String,
    primaryMuscle: String,
    isCompact: Boolean,
    isDeviceOnline: Boolean,
    onRetry: (() -> Unit)? = null
) {
    val cleanMuscleBadge = primaryMuscle
        .replace('-', ' ')
        .trim()
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    val statusSubtitle = if (!isDeviceOnline) {
        if (cleanMuscleBadge.isNotBlank()) {
            "$cleanMuscleBadge • Connect once to cache GIF"
        } else {
            "Connect once to cache GIF"
        }
    } else {
        if (cleanMuscleBadge.isNotBlank()) {
            "$cleanMuscleBadge • Preview unavailable"
        } else {
            "Preview unavailable"
        }
    }

    if (isCompact) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .then(if (onRetry != null) Modifier.minimumInteractiveComponentSize() else Modifier)
                .size(30.dp)
                .background(GifStageSoftBadge, CircleShape)
                .then(if (onRetry != null) Modifier.clickable(onClick = onRetry) else Modifier)
                .testTag(if (isDeviceOnline) "gif_stage_preview_unavailable" else "gif_stage_offline_fallback")
        ) {
            Icon(
                imageVector = Icons.Default.FitnessCenter,
                contentDescription = null,
                tint = GifStageSlate,
                modifier = Modifier.size(16.dp)
            )
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .then(if (onRetry != null) Modifier.clickable(onClick = onRetry) else Modifier)
                .testTag(if (isDeviceOnline) "gif_stage_preview_unavailable" else "gif_stage_offline_fallback")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(GifStageSoftBadge, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = GifStageInk,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (cleanMuscleBadge.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GifStageSoftBadge,
                    border = BorderStroke(1.dp, CardBorderLight)
                ) {
                    Text(
                        text = cleanMuscleBadge,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GifStageSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (exerciseName.isNotBlank()) {
                Text(
                    text = exerciseName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GifStageInk,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = statusSubtitle,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = GifStageSlate,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
