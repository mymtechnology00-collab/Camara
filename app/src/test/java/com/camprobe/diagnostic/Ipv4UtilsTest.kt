package com.camprobe.diagnostic

import com.camprobe.diagnostic.util.Ipv4Utils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Ipv4UtilsTest {
    @Test fun parseAndFormatRoundTrip() {
        assertEquals("192.168.1.42", Ipv4Utils.format(Ipv4Utils.parse("192.168.1.42")!!))
        assertNull(Ipv4Utils.parse("192.168.1.256"))
        assertNull(Ipv4Utils.parse("not-an-ip"))
        assertNull(Ipv4Utils.parse("192.168.1.050"))
        assertNull(Ipv4Utils.parse("192.168.1.+1"))
    }

    @Test fun networkAndBroadcastForSlash24() {
        assertEquals("192.168.1.0", Ipv4Utils.networkAddress("192.168.1.42", 24))
        assertEquals("192.168.1.255", Ipv4Utils.broadcastAddress("192.168.1.42", 24))
        assertEquals("192.168.1.1" to "192.168.1.254", Ipv4Utils.hostRange("192.168.1.42", 24))
    }

    @Test fun largerNetworkIsLimitedToPhoneSlash24() {
        val hosts = Ipv4Utils.hostsInRange("10.20.30.40", 16)
        assertEquals(254, hosts.size)
        assertEquals("10.20.30.1", hosts.first())
        assertEquals("10.20.30.254", hosts.last())
        assertFalse(hosts.contains("10.20.31.1"))
    }

    @Test fun smallerNetworkStaysWithinActualPrefix() {
        assertEquals("192.168.1.129" to "192.168.1.254", Ipv4Utils.hostRange("192.168.1.130", 25))
        assertEquals("192.168.1.1" to "192.168.1.126", Ipv4Utils.hostRange("192.168.1.40", 25))
    }

    @Test fun subnetAndScopeChecks() {
        assertTrue(Ipv4Utils.isSameSubnet("192.168.1.10", "192.168.1.99", 24))
        assertFalse(Ipv4Utils.isSameSubnet("192.168.1.10", "192.168.2.99", 24))
        assertTrue(Ipv4Utils.isPrivate("192.168.1.10"))
        assertTrue(Ipv4Utils.isPrivate("10.0.0.5"))
        assertTrue(Ipv4Utils.isPrivate("172.16.0.5"))
        assertFalse(Ipv4Utils.isPrivate("8.8.8.8"))
        assertFalse(Ipv4Utils.isUsableUnicast("127.0.0.1"))
        assertFalse(Ipv4Utils.isUsableUnicast("169.254.1.2"))
        assertTrue(Ipv4Utils.isUsableUnicast("192.168.0.5"))
    }
}
