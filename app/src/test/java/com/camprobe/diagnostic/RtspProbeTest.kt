package com.camprobe.diagnostic

import com.camprobe.diagnostic.scanner.RtspProbe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RtspProbeTest {
    @Test fun parsesOptions200AndPublicMethods() {
        val raw = "RTSP/1.0 200 OK\r\nCSeq: 1\r\nPublic: OPTIONS, DESCRIBE, SETUP, PLAY, TEARDOWN\r\nServer: TestCam/1.0\r\n\r\n"
        val r = RtspProbe.parseResponse("OPTIONS", raw)
        assertTrue(r.responded)
        assertEquals(200, r.statusCode)
        assertEquals(listOf("OPTIONS", "DESCRIBE", "SETUP", "PLAY", "TEARDOWN"), r.publicMethods)
        assertFalse(r.authRequired)
        assertEquals("TestCam/1.0", r.server)
    }

    @Test fun detectsVideoMediaInDescribeSdp() {
        val raw = "RTSP/1.0 200 OK\r\nCSeq: 2\r\nContent-Type: application/sdp\r\n\r\nv=0\r\ns=Unknown\r\nm=video 0 RTP/AVP 96\r\na=rtpmap:96 H264/90000\r\n"
        val r = RtspProbe.parseResponse("DESCRIBE", raw)
        assertTrue(r.responded)
        assertTrue(r.hasVideoMedia)
        assertFalse(r.authRequired)
    }

    @Test fun detectsAuthenticationChallenge() {
        val raw = "RTSP/1.0 401 Unauthorized\r\nCSeq: 1\r\nWWW-Authenticate: Basic realm=\"camera\"\r\n\r\n"
        val r = RtspProbe.parseResponse("OPTIONS", raw)
        assertTrue(r.responded)
        assertEquals(401, r.statusCode)
        assertTrue(r.authRequired)
        assertEquals("Basic", r.authScheme)
    }

    @Test fun nonRtspResponseIsNotReportedAsSupported() {
        val r = RtspProbe.parseResponse("OPTIONS", "HTTP/1.1 200 OK\r\nServer: nginx\r\n\r\n")
        assertFalse(r.responded)
        assertTrue(r.error != null)
    }
}
