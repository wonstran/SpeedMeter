package com.speedmeter.app

import android.content.Context
import android.content.Intent
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.MockitoJUnitRunner
import java.io.File

@RunWith(MockitoJUnitRunner::class)
class FileShareHelperTest {

    @Mock
    private lateinit var mockContext: Context

    private lateinit var fileShareHelper: FileShareHelper
    private lateinit var testFile: File

    @Before
    fun setUp() {
        fileShareHelper = FileShareHelper(mockContext)
        
        testFile = File(System.getProperty("java.io.tmpdir"), "test_speed_${System.currentTimeMillis()}.csv")
        testFile.createNewFile()
    }

    @Test
    fun testCreateShareIntent_WithValidFile() {
        val intent = fileShareHelper.createShareIntent(testFile)

        assertNotNull(intent)
        assertEquals(Intent.ACTION_SEND, intent!!.action)
        assertEquals("text/csv", intent.type)
    }

    @Test
    fun testCreateShareIntent_WithNonExistentFile() {
        val nonExistentFile = File("/non/existent/path.csv")

        val intent = fileShareHelper.createShareIntent(nonExistentFile)

        assertNull(intent)
    }

    @Test
    fun testCanShare_WithValidFile() {
        val canShare = fileShareHelper.canShare(testFile)

        assertTrue(canShare)
    }

    @Test
    fun testCanShare_WithNullFile() {
        val canShare = fileShareHelper.canShare(null)

        assertFalse(canShare)
    }

    @Test
    fun testCanShare_WithNonExistentFile() {
        val nonExistentFile = File("/non/existent/path.csv")

        val canShare = fileShareHelper.canShare(nonExistentFile)

        assertFalse(canShare)
    }

    @Test
    fun testCreateShareIntent_HasCorrectSubject() {
        val intent = fileShareHelper.createShareIntent(testFile)

        assertNotNull(intent)
        assertEquals("Speed Log Data", intent!!.getStringExtra(Intent.EXTRA_SUBJECT))
    }

    @Test
    fun testCreateShareIntent_HasExtraStream() {
        val intent = fileShareHelper.createShareIntent(testFile)

        assertNotNull(intent)
        assertNotNull(intent!!.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM))
    }
}
