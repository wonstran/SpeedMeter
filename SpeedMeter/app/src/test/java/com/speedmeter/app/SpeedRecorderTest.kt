package com.speedmeter.app

import android.content.Context
import android.location.Location
import android.location.LocationManager
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.MockitoJUnitRunner

/**
 * Unit tests for SpeedRecorder class.
 * Tests state transitions and recording logic.
 */
@RunWith(MockitoJUnitRunner::class)
class SpeedRecorderTest {

    @Mock
    private lateinit var mockContext: Context

    @Mock
    private lateinit var mockLocationManager: LocationManager

    private lateinit var speedRecorder: SpeedRecorder

    @Before
    fun setUp() {
        `when`(mockContext.getSystemService(Context.LOCATION_SERVICE)).thenReturn(mockLocationManager)
        speedRecorder = SpeedRecorder(mockContext)
    }

    @Test
    fun testInitialState_IsIdle() {
        assertEquals(SpeedRecorder.RecorderState.IDLE, speedRecorder.getState())
    }

    @Test
    fun testStartRecording_ChangesStateToRecording() {
        val result = speedRecorder.startRecording()
        assertTrue(result)
        assertEquals(SpeedRecorder.RecorderState.RECORDING, speedRecorder.getState())
    }

    @Test
    fun testStartRecording_ResetsStats() {
        speedRecorder.startRecording()
        assertEquals(0.0, speedRecorder.maxSpeed.value)
        assertEquals(0.0, speedRecorder.avgSpeed.value)
    }

    @Test
    fun testPauseRecording_ChangesStateToPaused() {
        speedRecorder.startRecording()
        kotlinx.coroutines.runBlocking {
            speedRecorder.pauseRecording()
        }
        assertEquals(SpeedRecorder.RecorderState.PAUSED, speedRecorder.getState())
    }

    @Test
    fun testResumeRecording_ChangesStateBackToRecording() {
        speedRecorder.startRecording()
        kotlinx.coroutines.runBlocking {
            speedRecorder.pauseRecording()
            val result = speedRecorder.resumeRecording()
            assertTrue(result)
        }
        assertEquals(SpeedRecorder.RecorderState.RECORDING, speedRecorder.getState())
    }

    @Test
    fun testStopRecording_ChangesStateToStopped() {
        speedRecorder.startRecording()
        kotlinx.coroutines.runBlocking {
            speedRecorder.stopRecording()
        }
        assertEquals(SpeedRecorder.RecorderState.STOPPED, speedRecorder.getState())
    }

    @Test
    fun testReset_ReturnsToIdle() {
        speedRecorder.startRecording()
        kotlinx.coroutines.runBlocking {
            speedRecorder.stopRecording()
        }
        speedRecorder.reset()
        assertEquals(SpeedRecorder.RecorderState.IDLE, speedRecorder.getState())
    }

    @Test
    fun testCurrentSpeed_UpdatesOnLocationChange() {
        speedRecorder.startRecording()

        val location = mock(Location::class.java)
        `when`(location.speed).thenReturn(25.0f) // m/s
        speedRecorder.onLocationChanged(location)

        assertTrue(speedRecorder.currentSpeed.value > 0)
    }

    @Test
    fun testMaxSpeed_UpdatesCorrectly() {
        speedRecorder.startRecording()

        // First location
        val location1 = mock(Location::class.java)
        `when`(location1.speed).thenReturn(25.0f)
        `when`(location1.longitude).thenReturn(-122.4194)
        `when`(location1.latitude).thenEqualTo(37.7749)
        speedRecorder.onLocationChanged(location1)

        val firstMax = speedRecorder.maxSpeed.value

        // Second location with higher speed
        val location2 = mock(Location::class.java)
        `when`(location2.speed).thenReturn(35.0f)
        `when`(location2.longitude).thenReturn(-122.4200)
        `when`(location2.latitude).thenEqualTo(37.7750)
        speedRecorder.onLocationChanged(location2)

        assertTrue(speedRecorder.maxSpeed.value > firstMax)
    }

    @Test
    fun testAverageSpeed_CalculatesCorrectly() {
        speedRecorder.startRecording()

        val location1 = mock(Location::class.java)
        `when`(location1.speed).thenReturn(20.0f)
        speedRecorder.onLocationChanged(location1)

        val location2 = mock(Location::class.java)
        `when`(location2.speed).thenReturn(30.0f)
        speedRecorder.onLocationChanged(location2)

        val location3 = mock(Location::class.java)
        `when`(location3.speed).thenReturn(40.0f)
        speedRecorder.onLocationChanged(location3)

        assertEquals(30.0, speedRecorder.avgSpeed.value, 0.1)
    }

    @Test
    fun testOnLocationChanged_DoesNotRecordWhenPaused() {
        speedRecorder.startRecording()
        kotlinx.coroutines.runBlocking {
            speedRecorder.pauseRecording()
        }

        val initialMax = speedRecorder.maxSpeed.value

        val location = mock(Location::class.java)
        `when`(location.speed).thenReturn(50.0f)
        speedRecorder.onLocationChanged(location)

        // Max should not change when paused
        assertEquals(initialMax, speedRecorder.maxSpeed.value, 0.0)
    }

    @Test
    fun testStartRecording_FromPausedState_Fails() {
        speedRecorder.startRecording()
        kotlinx.coroutines.runBlocking {
            speedRecorder.pauseRecording()
        }

        val result = speedRecorder.startRecording()
        // Should fail because we can only resume, not start again
        assertFalse(result)
    }

    @Test
    fun testElapsedTime_Updates() {
        speedRecorder.startRecording()
        speedRecorder.updateElapsedTime()

        // Should have some elapsed time
        assertTrue(speedRecorder.elapsedTime.value >= 0)
    }

    @Test
    fun testGetState_ReturnsCurrentState() {
        assertEquals(SpeedRecorder.RecorderState.IDLE, speedRecorder.getState())

        speedRecorder.startRecording()
        assertEquals(SpeedRecorder.RecorderState.RECORDING, speedRecorder.getState())

        kotlinx.coroutines.runBlocking {
            speedRecorder.pauseRecording()
        }
        assertEquals(SpeedRecorder.RecorderState.PAUSED, speedRecorder.getState())
    }
}
