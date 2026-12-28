package com.camprobe.diagnostic

import com.camprobe.diagnostic.scanner.HttpProbe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpProbeTest {
    @Test fun parsesStatusServerTitleAndAuth() {
        val raw = "HTTP/1.1 401 Unauthorized\r\nServer: CameraWeb/2.1\r\nWWW-Authenticate: Digest realm=\"cam\", nonce=\"abc\"\r\nContent-Type: text/html\r\n\r\n<html><head><title>Cam &amp; Web</title></head><body>Login</body></html>"
        val r = HttpProbe.parse(raw)
        assertTrue(r.responded)
        assertEquals(401, r.statusCode)
        assertEquals("CameraWeb/2.1", r.server)
        assertEquals("Cam & Web", r.title)
        assertTrue(r.authRequired)
        assertEquals("Digest", r.authScheme)
    }

    @Test fun rtspResponseOnHttpProbeIsNotHttp() {
        val r = HttpProbe.parse("RTSP/1.0 200 OK\r\nCSeq: 1\r\n\r\n")
        assertFalse(r.responded)
        assertTrue(r.error?.contains("RTSP") == true)
    }

    @Test fun emptyOrGarbageIsNotConfirmed() {
        assertFalse(HttpProbe.parse("").responded)
        assertFalse(HttpProbe.parse("not http at all").responded)
    }
}
