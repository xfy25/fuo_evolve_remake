package org.feeluown.mobile

import kotlin.test.Test
import kotlin.test.assertEquals

class PlatformCoverArtTest {
    @Test
    fun prefersKnownProviderThumbnailSizes() {
        assertEquals(
            "https://y.qq.com/music/photo_new/T001R128x128M000track.jpg",
            preferredCoverImageUrl(
                "https://y.qq.com/music/photo_new/T001R300x300M000track.jpg",
                128,
            ),
        )
        assertEquals(
            "https://p1.music.126.net/cover.jpg?param=128y128",
            preferredCoverImageUrl(
                "https://p1.music.126.net/cover.jpg?param=1000y1000",
                128,
            ),
        )
        assertEquals(
            "https://i.ytimg.com/vi/video/default.jpg",
            preferredCoverImageUrl(
                "https://i.ytimg.com/vi/video/hqdefault.jpg",
                128,
            ),
        )
        assertEquals(
            "https://lh3.googleusercontent.com/image=w128-h128-l90-rj",
            preferredCoverImageUrl(
                "https://lh3.googleusercontent.com/image=w544-h544-l90-rj",
                128,
            ),
        )
    }

    @Test
    fun leavesUnknownImageUrlsUntouched() {
        val url = "https://example.com/cover-original.jpg"

        assertEquals(url, preferredCoverImageUrl(url, 128))
    }

    @Test
    fun coverSourceKeyIgnoresProviderSizeVariants() {
        val qqUrl = "https://y.qq.com/music/photo_new/T001R300x300M000track.jpg"
        assertEquals(
            "https://y.qq.com/music/photo_new/T001M000track.jpg",
            coverImageSourceKey(qqUrl),
        )
        assertEquals(
            coverImageSourceKey(qqUrl),
            coverImageSourceKey(preferredCoverImageUrl(qqUrl, 128)),
        )

        assertEquals(
            "https://p1.music.126.net/cover.jpg",
            coverImageSourceKey("https://p1.music.126.net/cover.jpg?param=1000y1000"),
        )
        assertEquals(
            coverImageSourceKey("https://p1.music.126.net/cover.jpg"),
            coverImageSourceKey(preferredCoverImageUrl("https://p1.music.126.net/cover.jpg", 300)),
        )
        assertEquals(
            "https://p1.music.126.net/cover.jpg?a=1&b=2",
            coverImageSourceKey("https://p1.music.126.net/cover.jpg?a=1&param=300y300&b=2"),
        )

        assertEquals(
            "https://i.ytimg.com/vi/video/default.jpg",
            coverImageSourceKey("https://i.ytimg.com/vi/video/hqdefault.jpg"),
        )
        assertEquals(
            coverImageSourceKey("https://i.ytimg.com/vi/video/hqdefault.jpg"),
            coverImageSourceKey(preferredCoverImageUrl("https://i.ytimg.com/vi/video/hqdefault.jpg", 360)),
        )

        assertEquals(
            coverImageSourceKey("https://lh3.googleusercontent.com/image=w544-h544-l90-rj"),
            coverImageSourceKey(preferredCoverImageUrl("https://lh3.googleusercontent.com/image=w544-h544-l90-rj", 256)),
        )
    }

    @Test
    fun coverSourceKeyKeepsNonRemoteUrlsUntouched() {
        val localCover = "fuo-cover:?albumArt=file%3A%2F%2F%2Fmusic%2Fcover.jpg&audio=file%3A%2F%2F%2Fmusic%2Ftrack.flac"

        assertEquals(localCover, coverImageSourceKey(localCover))
        assertEquals("content://media/external/audio/1", coverImageSourceKey("content://media/external/audio/1"))
    }

    @Test
    fun coverDiskCacheKeySharesAdjacentRenderSizes() {
        val gridUrl = "https://p1.music.126.net/cover.jpg?param=300y300"
        val detailUrl = "https://p1.music.126.net/cover.jpg"

        assertEquals(256, coverImageSizeBucketPx(128))
        assertEquals(512, coverImageSizeBucketPx(330))
        assertEquals(768, coverImageSizeBucketPx(528))
        assertEquals(coverImageDiskCacheKey(gridUrl, 309), coverImageDiskCacheKey(detailUrl, 330))
    }
}
