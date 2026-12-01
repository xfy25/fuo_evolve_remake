package org.feeluown.mobile.provider.netease

import org.feeluown.mobile.provider.core.md5Hex

/**
 * EAPI body signature for NetEase endpoints that gate premium tiers.
 *
 * WeAPI and EAPI expose the same endpoints, but the Hi-Res entitlement is only
 * observed to be honoured through EAPI: asking WeAPI for `level=hires` on an
 * SVIP account answers with a lossless downgrade. The player therefore probes
 * EAPI first and keeps WeAPI as the fallback.
 *
 * The body is `<uri>-36cd479b6b5-<json>-36cd479b6b5-<md5>`, AES-ECB encrypted
 * with a fixed key and sent as the uppercase-hex `params` form field.
 */
internal object NeteaseEApi {
    const val BASE = "https://interface.music.163.com"
    private const val EAPI_KEY = "e82ckenh8dichen8"
    private const val SEPARATOR = "-36cd479b6b5-"

    fun encrypt(uri: String, json: String): String {
        val digest = md5Hex("nobody" + uri + "use" + json + "md5forencrypt")
        val payload = uri + SEPARATOR + json + SEPARATOR + digest
        return NeteaseWeApi.aesEcbEncryptHex(
            plainText = payload.encodeToByteArray(),
            key = EAPI_KEY.encodeToByteArray(),
        )
    }
}
