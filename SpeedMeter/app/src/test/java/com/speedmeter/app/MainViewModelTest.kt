package com.speedmeter.app

import android.app.Application
import android.os.Handler
import android.os.Looper
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class MainViewModelTest {

    @Mock
    private lateinit var mockApplication: Application

    @Mock
    private lateinit var mockHandler: Handler

    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        `when`(mockApplication.getSystemService(android.content.Context.LOCATION_SERVICE))
            .thenReturn(mock(android.location.LocationManager::class.java))

        viewModel = MainViewModel(mockApplication)
    }

    @Test
    fun testInitialState_IsIdle() {
        assertEquals(SpeedRecorder.RecorderState.IDLE, viewModel.recordingState.value)
    }

    @Test
    fun testInitialSpeedValues_AreZero() {
        assertEquals(0.0, viewModel.currentSpeed.value)
        assertEquals(0.0, viewModel.maxSpeed.value)
        assertEquals(0.0, viewModel.avgSpeed.value)
    }

    @Test
    fun testInitialElapsedTime_IsZero() {
        assertEquals(0L, viewModel.elapsedTime.value)
    }

    @Test
    fun testInitialCurrentFile_IsNull() {
        assertNull(viewModel.currentFile.value)
    }

    @Test
    fun testInitialErrorMessage_IsNull() {
        assertNull(viewModel.errorMessage.value)
    }

    @Test
    fun testGetSpeedRecorder_ReturnsInstance() {
        assertNotNull(viewModel.getSpeedRecorder())
    }

    @Test
    fun testGetCsvWriter_ReturnsInstance() {
        assertNotNull(viewModel.getCsvWriter())
    }

    @Test
    fun testClearError_SetsErrorMessageToNull() {
        viewModel.clearError()
        assertNull(viewModel.errorMessage.value)
    }

    @Test
    fun testUpdateSpeedData_UpdatesLiveData() {
        val recorder = viewModel.getSpeedRecorder()
        recorder.startRecording()

        viewModel.updateSpeedData()

        assertNotNull(viewModel.currentSpeed.value)
    }
}
