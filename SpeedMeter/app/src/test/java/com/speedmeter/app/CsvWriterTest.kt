package com.speedmeter.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.MockitoJUnitRunner
import java.io.File

/**
 * Unit tests for CsvWriter class.
 * Tests file creation, field writing, flush on pause, and close on stop.
 */
@RunWith(MockitoJUnitRunner::class)
class CsvWriterTest {

    @Mock
    private lateinit var mockContext: Context

    private lateinit var csvWriter: CsvWriter
    private lateinit var testDirectory: File

    @Before
    fun setUp() {
        testDirectory = File(System.getProperty("java.io.tmpdir"), "csv_test_${System.currentTimeMillis()}")
        testDirectory.mkdirs()

        `when`(mockContext.getExternalFilesDir(null)).thenReturn(testDirectory)

        csvWriter = CsvWriter(mockContext)
    }

    @Test
    fun testOpenFile_CreatesNewFile() = runBlocking {
        val file = csvWriter.openFile("test_speedlog")

        assertNotNull(file)
        assertTrue(file!!.exists())
        assertTrue(file.name.endsWith(".csv"))
    }

    @Test
    fun testOpenFile_WithCsvExtension() = runBlocking {
        val file = csvWriter.openFile("test_speedlog.csv")

        assertNotNull(file)
        assertEquals("test_speedlog.csv", file!!.name)
    }

    @Test
    fun testOpenFile_SanitizesInvalidCharacters() = runBlocking {
        val file = csvWriter.openFile("test@file#name!")

        assertNotNull(file)
        assertFalse(file!!.name.contains("@"))
        assertFalse(file.name.contains("#"))
        assertFalse(file.name.contains("!"))
    }

    @Test
    fun testWriteRow_WritesCorrectData() = runBlocking {
        csvWriter.openFile("test_speedlog")

        csvWriter.writeRow(
            timestamp = 1700000000000L,
            longitude = -122.4194,
            latitude = 37.7749,
            speedMph = 55.5
        )

        csvWriter.flush()

        val file = csvWriter.getCurrentFile()
        assertNotNull(file)

        val content = file!!.readText()
        assertTrue(content.contains("timestamp,x,y,speed_mph"))
        assertTrue(content.contains("-122.4194"))
        assertTrue(content.contains("37.7749"))
        assertTrue(content.contains("55.5"))
    }

    @Test
    fun testWriteRow_MultipleRows() = runBlocking {
        csvWriter.openFile("test_speedlog")

        csvWriter.writeRow(1700000000000L, -122.4194, 37.7749, 55.5)
        csvWriter.writeRow(1700000001000L, -122.4200, 37.7750, 60.0)
        csvWriter.writeRow(1700000002000L, -122.4205, 37.7755, 65.5)

        csvWriter.flush()

        val file = csvWriter.getCurrentFile()
        val content = file!!.readText()
        val lines = content.split("\n").filter { it.isNotEmpty() }

        assertEquals(4, lines.size) // header + 3 data rows
    }

    @Test
    fun testFlush_FlushesBuffer() = runBlocking {
        csvWriter.openFile("test_speedlog")

        csvWriter.writeRow(1700000000000L, -122.4194, 37.7749, 55.5)
        csvWriter.flush()

        // File should have data after flush
        val file = csvWriter.getCurrentFile()
        assertTrue(file!!.length() > 0)
    }

    @Test
    fun testCloseFile_ClosesFileWriter() = runBlocking {
        csvWriter.openFile("test_speedlog")

        csvWriter.writeRow(1700000000000L, -122.4194, 37.7749, 55.5)
        csvWriter.closeFile()

        // File should be closed (attempting to write after close would fail)
        assertFalse(csvWriter.isFileOpen())
    }

    @Test
    fun testIsFileOpen_ReturnsCorrectState() = runBlocking {
        assertFalse(csvWriter.isFileOpen())

        csvWriter.openFile("test_speedlog")
        assertTrue(csvWriter.isFileOpen())

        csvWriter.closeFile()
        assertFalse(csvWriter.isFileOpen())
    }

    @Test
    fun testGetCurrentFile_ReturnsCorrectFile() = runBlocking {
        csvWriter.openFile("test_speedlog")

        val file = csvWriter.getCurrentFile()
        assertNotNull(file)
        assertEquals("test_speedlog.csv", file!!.name)
    }

    @Test
    fun testTimestampFormat() = runBlocking {
        csvWriter.openFile("test_speedlog")

        val testTimestamp = 1700000000000L
        csvWriter.writeRow(testTimestamp, -122.4194, 37.7749, 55.5)
        csvWriter.flush()

        val file = csvWriter.getCurrentFile()
        val content = file!!.readText()

        // Check timestamp format: yyyy-MM-dd HH:mm:ss.SSS
        assertTrue(content.contains(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3}")))
    }

    @Test
    fun testCsvHeader() = runBlocking {
        csvWriter.openFile("test_speedlog")
        csvWriter.flush()

        val file = csvWriter.getCurrentFile()
        val firstLine = file!!.bufferedReader().readLine()

        assertEquals("timestamp,x,y,speed_mph", firstLine)
    }
}
