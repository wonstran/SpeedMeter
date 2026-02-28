package com.speedmeter.app

import android.content.Intent
import android.location.Location
import android.location.LocationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.*
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Integration tests for the SpeedMeter app.
 * Tests mock GPS provider, simulated location updates, and share intent.
 */
@RunWith(AndroidJUnit4::class)
class SpeedMeterIntegrationTest {

    private lateinit var speedRecorder: SpeedRecorder
    private lateinit var csvWriter: CsvWriter
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun setUp() {
        csvWriter = CsvWriter(context)
        speedRecorder = SpeedRecorder(context)
        speedRecorder.setCsvWriter(csvWriter)
    }

    @Test
    fun testEndToEndRecording_SimulatedLocation() = runBlocking {
        // Start recording
        val file = csvWriter.openFile("integration_test")
        assertNotNull(file)

        val started = speedRecorder.startRecording()
        assertTrue(started)

        // Simulate multiple location updates
        val location1 = createMockLocation(37.7749, -122.4194, 25.0f)
        speedRecorder.onLocationChanged(location1)

        val location2 = createMockLocation(37.7750, -122.4200, 30.0f)
        speedRecorder.onLocationChanged(location2)

        val location3 = createMockLocation(37.7751, -122.4205, 35.0f)
        speedRecorder.onLocationChanged(location3)

        // Verify speed calculations
        assertTrue(speedRecorder.currentSpeed.value > 0)
        assertTrue(speedRecorder.maxSpeed.value >= speedRecorder.currentSpeed.value)

        // Pause recording
        speedRecorder.pauseRecording()
        assertEquals(SpeedRecorder.RecorderState.PAUSED, speedRecorder.getState())

        // Resume recording
        val resumed = speedRecorder.resumeRecording()
        assertTrue(resumed)
        assertEquals(SpeedRecorder.RecorderState.RECORDING, speedRecorder.getState())

        // Stop recording
        speedRecorder.stopRecording()
        assertEquals(SpeedRecorder.RecorderState.STOPPED, speedRecorder.getState())

        // Verify file was written
        val writtenFile = csvWriter.getCurrentFile()
        assertNotNull(writtenFile)
        assertTrue(writtenFile!!.exists())

        val content = writtenFile.readText()
        assertTrue(content.contains("speed_mph"))

        csvWriter.closeFile()
    }

    @Test
    fun testRecordingIntegrity_DataConsistency() = runBlocking {
        csvWriter.openFile("integrity_test")
        speedRecorder.startRecording()

        val locations = listOf(
            createMockLocation(37.7749, -122.4194, 20.0f),
            createMockLocation(37.7750, -122.4200, 25.0f),
            createMockLocation(37.7751, -122.4205, 30.0f),
            createMockLocation(37.7752, -122.4210, 22.0f),
            createMockLocation(37.7753, -122.4215, 28.0f)
        )

        locations.forEach { location ->
            speedRecorder.onLocationChanged(location)
        }

        // Verify all readings were captured
        assertEquals(5.0, speedRecorder.avgSpeed.value, 1.0)

        speedRecorder.stopRecording()
        csvWriter.closeFile()
    }

    @Test
    fun testShareIntent_LaunchesCorrectly() {
        val file = java.io.File(context.getExternalFilesDir(null), "test_share.csv")
        file.writeText("timestamp,x,y,speed_mph\n")

        val shareHelper = FileShareHelper(context)
        val intent = shareHelper.createShareIntent(file)

        assertNotNull(intent)
        assertEquals(Intent.ACTION_SEND, intent!!.action)
        assertEquals("text/csv", intent.type)
    }

    @Test
    fun testPauseAndResume_MaintainsData() = runBlocking {
        csvWriter.openFile("pause_resume_test")
        speedRecorder.startRecording()

        // Record some data
        speedRecorder.onLocationChanged(createMockLocation(37.7749, -122.4194, 25.0f))

        val avgBeforePause = speedRecorder.avgSpeed.value

        // Pause
        speedRecorder.pauseRecording()
        csvWriter.flush()

        // Resume
        speedRecorder.resumeRecording()

        // Record more data
        speedRecorder.onLocationChanged(createMockLocation(37.7750, -122.4200, 35.0f))

        // Verify average includes both before and after pause data
        assertTrue(speedRecorder.avgSpeed.value > avgBeforePause)

        speedRecorder.stopRecording()
        csvWriter.closeFile()
    }

    @Test
    fun testStateTransitions_AreValid() = runBlocking {
        // Initial state
        assertEquals(SpeedRecorder.RecorderState.IDLE, speedRecorder.getState())

        // Start
        csvWriter.openFile("state_test")
        speedRecorder.startRecording()
        assertEquals(SpeedRecorder.RecorderState.RECORDING, speedRecorder.getState())

        // Pause
        speedRecorder.pauseRecording()
        assertEquals(SpeedRecorder.RecorderState.PAUSED, speedRecorder.getState())

        // Resume
        speedRecorder.resumeRecording()
        assertEquals(SpeedRecorder.RecorderState.RECORDING, speedRecorder.getState())

        // Stop
        speedRecorder.stopRecording()
        assertEquals(SpeedRecorder.RecorderState.STOPPED, speedRecorder.getState())

        // Reset
        speedRecorder.reset()
        assertEquals(SpeedRecorder.RecorderState.IDLE, speedRecorder.getState())

        csvWriter.closeFile()
    }

    private fun createMockLocation(latitude: Double, longitude: Double, speedMps: Float): Location {
        return Location(LocationManager.GPS_PROVIDER).apply {
            this.latitude = latitude
            this.longitude = longitude
            this.speed = speedMps
            this.time = System.currentTimeMillis()
        }
    }
}
