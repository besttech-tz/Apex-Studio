package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.media.ExerciseMediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object FastDrawableImageLoader {

    @Volatile
    private var instance: ImageLoader? = null

    private val warmUpStarted = AtomicBoolean(false)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun get(context: Context): ImageLoader {
        instance?.let { return it }
        return synchronized(this) {
            instance ?: run {
                val appContext = context.applicationContext
                ImageLoader.Builder(appContext)
                    .allowRgb565(true)
                    .bitmapConfig(Bitmap.Config.RGB_565)
                    .crossfade(false)
                    .memoryCache {
                        MemoryCache.Builder(appContext)
                            .maxSizePercent(0.25)
                            .build()
                    }
                    .diskCachePolicy(CachePolicy.DISABLED)
                    .build()
                    .also { instance = it }
            }
        }
    }

    fun warmUpHeroBannersAsync(context: Context) {
        if (ExerciseMediaRepository.isRobolectricRuntime()) return
        if (!warmUpStarted.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        ioScope.launch {
            val loader = get(appContext)
            val heroIds = listOf(
                R.drawable.img_apex_emblem_unisex_1797800768497,
                R.drawable.img_cover_gym_program_1794570078368,
                R.drawable.img_cover_chest_arms_1794570080759,
                R.drawable.img_cover_back_shoulders_1794761630996,
                R.drawable.img_cover_leg_day_power_1794761630544,
                R.drawable.img_cover_home_wakeup_1794570079145,
                R.drawable.img_workout_hub_banner_1794761668870,
                R.drawable.img_nutrition_fuel_banner_1794761668466,
                R.drawable.img_settings_studio_banner_1794766376203,
                R.drawable.img_female_home_1795026870729,
                R.drawable.img_male_back_1795026866340,
                R.drawable.img_male_legs_1795026867840,
                R.drawable.img_male_abs_1795026870074,
                R.drawable.img_female_hero_studio_1797800769971
            )
            heroIds.forEach { resId ->
                val req = ImageRequest.Builder(appContext)
                    .data(resId)
                    .precision(Precision.INEXACT)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .build()
                loader.enqueue(req)
            }
        }
    }
}

/**
 * Zero-jank Drawable photo renderer:
 * - Decodes and target-downsamples local JPEG drawables strictly on `Dispatchers.IO` into an `RGB_565`
 *   in-memory cache so tab switches and "Start My Plan" NEVER block the Main UI Thread on `painterResource`.
 * - Falls back to synchronous `painterResource` only under Robolectric JVM unit tests.
 */
@Composable
fun FastDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Crop
) {
    val isTest = remember { ExerciseMediaRepository.isRobolectricRuntime() }
    if (isTest) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            alignment = alignment,
            contentScale = contentScale,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val loader = remember(context) { FastDrawableImageLoader.get(context) }
    val request = remember(context, resId) {
        ImageRequest.Builder(context)
            .data(resId)
            .precision(Precision.INEXACT)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .build()
    }

    AsyncImage(
        model = request,
        imageLoader = loader,
        contentDescription = contentDescription,
        alignment = alignment,
        contentScale = contentScale,
        modifier = modifier
    )
}
