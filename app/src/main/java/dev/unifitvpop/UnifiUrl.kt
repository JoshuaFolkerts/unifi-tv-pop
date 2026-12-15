package dev.unifitvpop

import java.net.URI
import java.net.URISyntaxException

object UnifiUrl {
    // UniFi Protect shares rtsps://host:7441/<token>?enableSrtp; the same stream is served as plain RTSP on 7447,
    // which ExoPlayer plays reliably (SRTP is not supported by ExoPlayer).
    fun fix(url: String): String {
        val u = try {
            URI(url.trim())
        } catch (e: URISyntaxException) {
            return url
        }
        if (!u.scheme.equals("rtsps", ignoreCase = true) || u.port != 7441) {
            return url
        }
        val query = u.rawQuery
            ?.split('&')
            ?.filterNot { it.substringBefore('=').equals("enableSrtp", ignoreCase = true) }
            ?.joinToString("&")
            ?.ifEmpty { null }
        val user = u.rawUserInfo?.let { "$it@" } ?: ""
        return "rtsp://$user${u.host}:7447${u.rawPath ?: ""}" + (query?.let { "?$it" } ?: "")
    }
}
