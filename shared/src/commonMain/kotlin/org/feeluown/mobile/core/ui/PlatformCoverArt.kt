package org.feeluown.mobile

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.withLock
import kotlin.math.roundToInt

enum class CoverPlaceholder {
    Song,
    Album,
    Artist,
    Playlist,
    DailyRecommendation,
}

@Composable
expect fun PlatformCoverArt(
    title: String,
    imageUrl: String?,
    modifier: Modifier,
    placeholder: CoverPlaceholder,
)

@Composable
internal expect fun rememberPlatformCoverImage(
    imageUrl: String?,
    maxSizePx: Int = DEFAULT_COVER_IMAGE_TARGET_SIZE_PX,
): ImageBitmap?

internal const val DEFAULT_COVER_IMAGE_TARGET_SIZE_PX = 256
private const val MAX_COVER_IMAGE_TARGET_SIZE_PX = 768
private const val PLATFORM_COVER_IMAGE_CACHE_MAX_BYTES = 32L * 1024L * 1024L
private const val PLATFORM_COVER_IMAGE_LOAD_PERMITS = 4

internal fun normalizedCoverImageTargetSizePx(sizePx: Int): Int =
    sizePx.coerceIn(1, MAX_COVER_IMAGE_TARGET_SIZE_PX)

internal fun coverTargetSizePx(maxWidth: Dp, maxHeight: Dp, density: Density): Int {
    val finiteWidth = maxWidth.value.takeIf { it.isFinite() && it > 0f }
    val finiteHeight = maxHeight.value.takeIf { it.isFinite() && it > 0f }
    val targetDp = maxOf(finiteWidth ?: 0f, finiteHeight ?: 0f)
    val targetPx = if (targetDp > 0f) {
        (targetDp * density.density).roundToInt()
    } else {
        DEFAULT_COVER_IMAGE_TARGET_SIZE_PX
    }
    return normalizedCoverImageTargetSizePx(targetPx)
}

private val qqCoverSizePattern = Regex("(?i)R\\d+x\\d+")
private val neteaseCoverSizePattern = Regex("(?i)([?&])param=\\d+y\\d+")
private val youtubeCoverVariantPattern = Regex(
    "(?i)(/vi/[^/]+/)(?:maxresdefault|hqdefault|mqdefault|sddefault|default)\\.jpg",
)
private val googleThumbnailSizePattern = Regex("(?i)=w\\d+-h\\d+")

/**
 * Canonical identity of a cover image, independent of the provider-specific
 * size parameters [preferredCoverImageUrl] injects. Caches key on this so the
 * same artwork requested at different UI sizes shares one memory entry and one
 * disk file instead of being refetched for every size.
 */
internal fun coverImageSourceKey(imageUrl: String): String {
    if (!imageUrl.startsWith("http://", ignoreCase = true) &&
        !imageUrl.startsWith("https://", ignoreCase = true)
    ) {
        return imageUrl
    }
    return when {
        imageUrl.contains("y.qq.com/", ignoreCase = true) ||
            imageUrl.contains("y.gtimg.cn/", ignoreCase = true) ->
            qqCoverSizePattern.replace(imageUrl, "")
        imageUrl.contains("music.126.net/", ignoreCase = true) ->
            stripNeteaseCoverSizeParam(imageUrl)
        imageUrl.contains("i.ytimg.com/vi/", ignoreCase = true) ->
            youtubeCoverVariantPattern.replace(imageUrl) { match ->
                "${match.groupValues[1]}default.jpg"
            }
        imageUrl.contains("googleusercontent.com/", ignoreCase = true) ->
            googleThumbnailSizePattern.replace(imageUrl, "=w0-h0")
        else -> imageUrl
    }
}

private fun stripNeteaseCoverSizeParam(imageUrl: String): String {
    var result = imageUrl
    while (true) {
        val match = neteaseCoverSizePattern.find(result) ?: return result
        val before = result.substring(0, match.range.first)
        val after = result.substring(match.range.last + 1)
        result = when {
            after.isEmpty() -> before
            after.startsWith("&") ->
                if (before.contains('?')) before + after else before + "?" + after.drop(1)
            else -> before + after
        }
    }
}

private const val SMALL_COVER_IMAGE_DISK_BUCKET_PX = 256
private const val MEDIUM_COVER_IMAGE_DISK_BUCKET_PX = 512

/**
 * Rounds a requested render size up to the resolution stored on disk, so
 * neighbouring UI sizes (a grid card and a detail header) share one download
 * instead of each fetching the same artwork at a slightly different size.
 */
internal fun coverImageSizeBucketPx(maxSizePx: Int): Int =
    when (normalizedCoverImageTargetSizePx(maxSizePx)) {
        in 1..SMALL_COVER_IMAGE_DISK_BUCKET_PX -> SMALL_COVER_IMAGE_DISK_BUCKET_PX
        in (SMALL_COVER_IMAGE_DISK_BUCKET_PX + 1)..MEDIUM_COVER_IMAGE_DISK_BUCKET_PX ->
            MEDIUM_COVER_IMAGE_DISK_BUCKET_PX
        else -> MAX_COVER_IMAGE_TARGET_SIZE_PX
    }

internal fun coverImageDiskCacheKey(imageUrl: String, maxSizePx: Int): String =
    "${coverImageSourceKey(imageUrl)}|${coverImageSizeBucketPx(maxSizePx)}"

internal fun preferredCoverImageUrl(imageUrl: String, maxSizePx: Int): String {
    val sizePx = normalizedCoverImageTargetSizePx(maxSizePx).coerceAtLeast(64)
    return when {
        imageUrl.contains("y.qq.com/", ignoreCase = true) ||
            imageUrl.contains("y.gtimg.cn/", ignoreCase = true) -> {
            qqCoverSizePattern.replace(imageUrl) { "R${sizePx}x${sizePx}" }
        }
        imageUrl.contains("music.126.net/", ignoreCase = true) -> {
            if (neteaseCoverSizePattern.containsMatchIn(imageUrl)) {
                neteaseCoverSizePattern.replace(imageUrl) { match ->
                    "${match.groupValues[1]}param=${sizePx}y${sizePx}"
                }
            } else {
                // NetEase serves the original master when no `param` is given;
                // those are routinely 1.5-7 MB and time out on a busy link.
                // Asking the CDN for the rendered size keeps the download
                // small and gives the retry path something to work with.
                val separator = if (imageUrl.contains('?')) '&' else '?'
                "$imageUrl${separator}param=${sizePx}y${sizePx}"
            }
        }
        imageUrl.contains("i.ytimg.com/vi/", ignoreCase = true) -> {
            youtubeCoverVariantPattern.replace(imageUrl) { match ->
                "${match.groupValues[1]}${youtubeCoverVariant(sizePx)}.jpg"
            }
        }
        imageUrl.contains("googleusercontent.com/", ignoreCase = true) -> {
            googleThumbnailSizePattern.replace(imageUrl, "=w${sizePx}-h${sizePx}")
        }
        else -> imageUrl
    }
}

internal fun coverImageRequestUrls(imageUrl: String, maxSizePx: Int): List<String> {
    val preferredUrl = preferredCoverImageUrl(imageUrl, maxSizePx)
    return if (preferredUrl == imageUrl) listOf(imageUrl) else listOf(preferredUrl, imageUrl)
}

private fun youtubeCoverVariant(sizePx: Int): String = when {
    sizePx <= 160 -> "default"
    sizePx <= 360 -> "mqdefault"
    else -> "hqdefault"
}

internal object PlatformCoverImageCache {
    private data class LoadKey(val key: String, val minSizePx: Int)

    private val mutex = Mutex()
    private val loadPermits = Semaphore(PLATFORM_COVER_IMAGE_LOAD_PERMITS)
    private val images = mutableMapOf<String, ImageBitmap>()
    private val imageOrder = mutableListOf<String>()
    private val inFlight = mutableMapOf<LoadKey, CompletableDeferred<ImageBitmap?>>()
    private val snapshots = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    private val maintenanceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var imageBytes = 0L
    private var cacheGeneration = 0L

    /**
     * Non-suspending lookup for the first composition frame. Lets a new screen
     * show a cached bitmap immediately instead of flashing the placeholder
     * while the coroutine loader starts.
     */
    fun peek(key: String, minSizePx: Int = 0): ImageBitmap? =
        snapshots.value[key]?.takeIf { it.covers(minSizePx) }

    suspend fun getOrLoad(
        key: String,
        minSizePx: Int = 0,
        loader: suspend () -> ImageBitmap?,
    ): ImageBitmap? {
        val loadKey = LoadKey(key, minSizePx)
        var cached: ImageBitmap? = null
        var pending: CompletableDeferred<ImageBitmap?>? = null
        var ownsLoad = false
        var generation = 0L
        mutex.withLock {
            generation = cacheGeneration
            cached = images[key]?.takeIf { it.covers(minSizePx) }
            if (cached == null) {
                pending = inFlight[loadKey]
                if (pending == null) {
                    pending = CompletableDeferred()
                    inFlight[loadKey] = requireNotNull(pending)
                    ownsLoad = true
                }
            }
        }
        cached?.let { image ->
            mutex.withLock {
                imageOrder.remove(key)
                imageOrder += key
            }
            return image
        }

        val deferred = requireNotNull(pending)
        if (ownsLoad) {
            try {
                val image = loadPermits.withPermit { loader() }
                var resolved = image
                mutex.withLock {
                    inFlight.remove(loadKey)
                    if (image != null && generation == cacheGeneration) {
                        val existing = images[key]
                        if (existing == null || image.maxDimension() >= existing.maxDimension()) {
                            removeLocked(key)
                            val weight = imageWeight(image)
                            if (weight <= PLATFORM_COVER_IMAGE_CACHE_MAX_BYTES) {
                                while (imageOrder.isNotEmpty() && imageBytes + weight > PLATFORM_COVER_IMAGE_CACHE_MAX_BYTES) {
                                    removeLocked(imageOrder.first())
                                }
                                images[key] = image
                                imageOrder += key
                                imageBytes += weight
                                publishSnapshotLocked()
                            }
                        } else {
                            resolved = existing
                        }
                    }
                }
                deferred.complete(resolved)
            } catch (throwable: Throwable) {
                mutex.withLock { inFlight.remove(loadKey) }
                deferred.completeExceptionally(throwable)
                throw throwable
            }
        }
        return deferred.await()
    }

    internal fun evictAsync(key: String) {
        maintenanceScope.launch {
            mutex.withLock {
                cacheGeneration += 1L
                removeLocked(key)
                publishSnapshotLocked()
            }
        }
    }

    internal fun clearAsync() {
        maintenanceScope.launch {
            mutex.withLock {
                cacheGeneration += 1L
                images.clear()
                imageOrder.clear()
                imageBytes = 0L
                publishSnapshotLocked()
            }
        }
    }

    private fun removeLocked(key: String) {
        images.remove(key)?.let { imageBytes -= imageWeight(it) }
        imageOrder.remove(key)
    }

    private fun publishSnapshotLocked() {
        snapshots.value = images.toMap()
    }

    private fun ImageBitmap.maxDimension(): Int = maxOf(width, height)

    private fun ImageBitmap.covers(sizePx: Int): Boolean = sizePx <= 0 || maxDimension() >= sizePx

    private fun imageWeight(image: ImageBitmap): Long =
        image.width.toLong().coerceAtLeast(0L) * image.height.toLong().coerceAtLeast(0L) * 4L
}
