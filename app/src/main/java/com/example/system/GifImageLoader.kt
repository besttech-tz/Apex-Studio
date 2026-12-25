package com.example.system

import android.content.Context
import android.os.Build
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Singleton Coil GIF ImageLoader configured for resilient online/offline gym execution:
 * - Uses native hardware-assisted ImageDecoderDecoder on Android API 28+ and GifDecoder on older APIs.
 * - Uses a tuned OkHttpClient with strict connect/read/call timeouts (8s/10s/12s) and automatic
 *   connection retries so stalled CDN sockets fail fast and trigger mirror/offline fallback instead
 *   of hanging indefinitely.
 * - Maintains a strict 50 MB LRU DiskCache in `cacheDir/exercise_gifs` plus a 15% MemoryCache.
 * - Caps decoded GIF resolution at 360x360 px so budget Android devices never allocate oversized frame bitmaps.
 * - Disables cache-header expiration (`respectCacheHeaders(false)`) so once an exercise GIF loads,
 *   it plays instantly offline in basement gyms or airplane mode.
 */
object GifImageLoader {

    const val DISK_CACHE_FOLDER = "exercise_gifs"
    const val DISK_CACHE_MAX_BYTES: Long = 50L * 1024L * 1024L // 50 MB strict LRU cap
    const val GIF_TARGET_SIZE_PX: Int = 360

    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        instance?.let { return it }
        return synchronized(this) {
            instance ?: buildImageLoader(context.applicationContext).also { created ->
                instance = created
            }
        }
    }

    private fun buildOkHttpClient(): OkHttpClient {
        val dispatcher = Dispatcher().apply {
            maxRequests = 24
            maxRequestsPerHost = 8
        }
        return OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "ApexCoachAndroid/1.0")
                    .header("Accept", "image/gif,image/webp,image/*,*/*;q=0.8")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    private fun buildImageLoader(appContext: Context): ImageLoader {
        return ImageLoader.Builder(appContext)
            .okHttpClient { buildOkHttpClient() }
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(appContext.cacheDir.resolve(DISK_CACHE_FOLDER))
                    .maxSizeBytes(DISK_CACHE_MAX_BYTES)
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()
    }

    fun isGifCachedOnDisk(context: Context, gifUrl: String): Boolean {
        if (gifUrl.isBlank()) return false
        return runCatching {
            val diskCache = get(context).diskCache ?: return false
            diskCache.openSnapshot(gifUrl)?.use { true } ?: false
        }.getOrDefault(false)
    }

    fun prefetchGif(context: Context, gifUrl: String) {
        if (gifUrl.isBlank()) return
        val appContext = context.applicationContext
        val request = ImageRequest.Builder(appContext)
            .data(gifUrl)
            .size(GIF_TARGET_SIZE_PX, GIF_TARGET_SIZE_PX)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
        get(appContext).enqueue(request)
    }

    fun getDiskCacheSizeBytes(context: Context): Long {
        return runCatching {
            val cacheFolder = context.applicationContext.cacheDir.resolve(DISK_CACHE_FOLDER)
            if (!cacheFolder.exists()) return 0L
            cacheFolder.walkTopDown()
                .filter { it.isFile }
                .sumOf { it.length() }
        }.getOrDefault(0L)
    }

    fun formatCacheSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "0 KB"
            safe < 1024L * 1024L -> "${(safe / 1024L).coerceAtLeast(1L)} KB"
            else -> String.format(java.util.Locale.US, "%.1f MB", safe.toDouble() / (1024.0 * 1024.0))
        }
    }

    fun clearExerciseCache(context: Context): Long {
        val freed = getDiskCacheSizeBytes(context)
        runCatching {
            val loader = get(context)
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }
        runCatching {
            val folder = context.applicationContext.cacheDir.resolve(DISK_CACHE_FOLDER)
            if (folder.exists()) {
                folder.listFiles()?.forEach { it.deleteRecursively() }
            }
        }
        return freed
    }
}
