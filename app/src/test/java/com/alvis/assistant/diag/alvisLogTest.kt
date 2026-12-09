package com.alvis.assistant.diag

import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ALVISLogTest {
    private val files = Files.createTempDirectory("files").toFile()
    private val forwarded = mutableListOf<String>()

    @Before fun setUp() {
        ALVISLog.clearForTest()
        ALVISLog.logcat = { level, tag, msg, _ -> forwarded += "$level/$tag: $msg" }
    }

    @After fun tearDown() = ALVISLog.clearForTest()

    /** 照常转给 logcat,同时留在环里;满了丢最旧的。 */
    @Test fun keepsTheNewestEntriesAndStillForwards() {
        repeat(ALVISLog.CAPACITY + 10) { ALVISLog.w("T", "#$it") }
        ALVISLog.e("T", "bad", IllegalStateException("boom"))
        val recent = ALVISLog.recent()
        assertEquals(ALVISLog.CAPACITY, recent.size)
        assertTrue(recent.first(), recent.first().endsWith("W/T: #11"))
        assertTrue(recent.last(), recent.last().contains("E/T: bad | java.lang.IllegalStateException: boom"))
        assertEquals("E/T: bad", forwarded.last())
    }

    /** 落到 files/logs/recent.log;下个进程起来时上次的那份改名成 previous.log。 */
    @Test fun flushWritesRecentAndInitKeepsThePreviousRun() {
        ALVISLog.init(files)
        ALVISLog.w("T", "before crash")
        ALVISLog.flush()
        val logs = File(files, ALVISLog.DIR)
        assertTrue(File(logs, ALVISLog.RECENT).readText().contains("before crash"))
        ALVISLog.init(files)
        assertTrue(File(logs, ALVISLog.PREVIOUS).readText().contains("before crash"))
        assertTrue(ALVISLog.files().any { it.name == ALVISLog.PREVIOUS })
    }
}
