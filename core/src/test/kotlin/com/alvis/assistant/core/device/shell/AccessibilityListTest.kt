package com.alvis.assistant.core.device.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityListTest {
    private val alvis = PermissionCommands.accessibilityService("com.alvis.assistant")
    private val alvisLong = "com.alvis.assistant/com.alvis.assistant.a11y.ALVISAccessibilityService"
    private val other = "com.example.reader/.ReaderService"
    private val other2 = "org.sample.keys/org.sample.keys.KeyService"

    @Test
    fun emptyOrUnsetValues() {
        listOf(null, "", "   ", "null", "null\n", ":", " : ").forEach { raw ->
            assertEquals("raw=$raw", emptyList<String>(), AccessibilityList.entries(raw))
            assertFalse(AccessibilityList.contains(raw, alvis))
            assertEquals(alvis, AccessibilityList.with(raw, alvis))
            assertEquals("", AccessibilityList.without(raw, alvis))
        }
    }

    @Test
    fun appendKeepsOtherServicesInOrder() {
        assertEquals("$other:$alvis", AccessibilityList.with(other, alvis))
        assertEquals("$other:$other2:$alvis", AccessibilityList.with("$other:$other2\n", alvis))
    }

    @Test
    fun alreadyPresentIsNotDuplicated() {
        assertEquals("$other:$alvis", AccessibilityList.with("$other:$alvis", alvis))
        // 系统里存的是完整类名写法,也算已经有了
        assertEquals("$alvisLong:$other", AccessibilityList.with("$alvisLong:$other", alvis))
        assertTrue(AccessibilityList.contains(alvisLong, alvis))
    }

    @Test
    fun removeKeepsOthersAndHandlesBothSpellings() {
        assertEquals("$other:$other2", AccessibilityList.without("$other:$alvis:$other2", alvis))
        assertEquals(other, AccessibilityList.without("$alvisLong:$other", alvis))
        assertEquals(other, AccessibilityList.without(other, alvis))
        assertEquals("", AccessibilityList.without(alvis, alvis))
    }

    @Test
    fun strayColonsAndSpacesAreCleanedUp() {
        assertEquals("$other:$other2:$alvis", AccessibilityList.with(":$other:: $other2 :", alvis))
        assertEquals("$other:$other2", AccessibilityList.without("$other::$alvis:$other2:", alvis))
    }

    @Test
    fun differentServiceOfSamePackageIsNotConfused() {
        val sibling = "com.alvis.assistant/.a11y.OtherService"
        assertFalse(AccessibilityList.contains(sibling, alvis))
        assertEquals(sibling, AccessibilityList.without("$sibling:$alvis", alvis))
    }
}
