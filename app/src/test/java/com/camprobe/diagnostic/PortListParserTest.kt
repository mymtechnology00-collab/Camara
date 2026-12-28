package com.camprobe.diagnostic

import com.camprobe.diagnostic.util.PortListParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortListParserTest {
    @Test fun defaultListContainsRequiredCameraPorts() {
        val parsed = PortListParser.parse(PortListParser.defaultCsv())
        assertNull(parsed.error)
        listOf(80, 443, 554, 8000, 8080, 8443, 8899, 34567, 37777, 5000, 5001).forEach {
            assertTrue("Falta puerto $it", parsed.ports.contains(it))
        }
    }

    @Test fun parsesMixedSeparatorsAndDeduplicatesPreservingOrder() {
        val parsed = PortListParser.parse("554, 80;8080  80\n554")
        assertNull(parsed.error)
        assertEquals(listOf(554, 80, 8080), parsed.ports)
    }

    @Test fun rejectsEmptyInvalidAndOutOfRange() {
        assertEquals("Indica al menos un puerto TCP.", PortListParser.parse("  ").error)
        assertNotNull(PortListParser.parse("80, abc").error)
        assertNotNull(PortListParser.parse("0").error)
        assertNotNull(PortListParser.parse("65536").error)
    }

    @Test fun enforcesMaximumPortCount() {
        val input = (1..65).joinToString(",")
        assertNotNull(PortListParser.parse(input).error)
        assertNull(PortListParser.parse((1..64).joinToString(",")).error)
    }
}
