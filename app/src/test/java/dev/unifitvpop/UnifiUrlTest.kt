package dev.unifitvpop

import org.junit.Assert.assertEquals
import org.junit.Test

class UnifiUrlTest {
    @Test
    fun convertsProtectRtspsToPlainRtsp() {
        assertEquals("rtsp://192.168.1.1:7447/AbC123", UnifiUrl.fix("rtsps://192.168.1.1:7441/AbC123?enableSrtp"))
    }

    @Test
    fun keepsOtherQueryParams() {
        assertEquals("rtsp://nvr:7447/x?a=1", UnifiUrl.fix("rtsps://nvr:7441/x?enableSrtp&a=1"))
    }

    @Test
    fun leavesOtherUrlsAlone() {
        assertEquals("rtsp://cam:554/stream", UnifiUrl.fix("rtsp://cam:554/stream"))
        assertEquals("http://ha:8123/api/hls/x.m3u8", UnifiUrl.fix("http://ha:8123/api/hls/x.m3u8"))
        assertEquals("not a url %%", UnifiUrl.fix("not a url %%"))
    }

    @Test
    fun keepsCredentialsAndIsCaseInsensitive() {
        assertEquals("rtsp://user:pw@nvr:7447/x", UnifiUrl.fix("RTSPS://user:pw@nvr:7441/x?EnableSrtp"))
    }

    @Test
    fun leavesRtspsOnOtherPortsAlone() {
        assertEquals("rtsps://cam:322/stream", UnifiUrl.fix("rtsps://cam:322/stream"))
    }

    @Test
    fun trimsWhitespace() {
        assertEquals("rtsp://nvr:7447/x", UnifiUrl.fix("  rtsps://nvr:7441/x?enableSrtp\n"))
    }
}
