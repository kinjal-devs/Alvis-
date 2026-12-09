package com.alvis.assistant.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.net.URLDecoder

class ALVISLinksTest {
    private val device = ALVISLinks.Device("Google", "Pixel 8", "14", 34, "0.1.0", "65fcf92")

    @Test
    fun fieldsPrefillVersionModelAndSystem() {
        val f = ALVISLinks.issueFields(device)
        assertEquals("0.1.0 (65fcf92)", f["alvis-version"])
        assertEquals("Google Pixel 8", f["model"])
        assertEquals("14 (SDK 34)", f["system"])
    }

    /** 型号里已经带厂商名时不重复写。 */
    @Test
    fun modelNotDoubled() {
        val f = ALVISLinks.issueFields(device.copy(manufacturer = "samsung", model = "SAMSUNG SM-S9180"))
        assertEquals("SAMSUNG SM-S9180", f["model"])
    }

    @Test
    fun issueUrlOpensBugTemplateEncoded() {
        val url = ALVISLinks.issueUrl(device)
        assertTrue(url.startsWith("https://github.com/wangzan101/ALVIS/issues/new?template=bug_report.yml&"))
        val query = url.substringAfter('?')
        assertFalse("no raw spaces or newlines", query.any { it == ' ' || it == '\n' || it == '+' })
        URI(url)
        val params = query.split('&').associate { it.substringBefore('=') to URLDecoder.decode(it.substringAfter('='), "UTF-8") }
        assertEquals(ALVISLinks.issueFields(device), params - "template")
    }
}
