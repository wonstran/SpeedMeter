package com.speedmeter.app

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import java.io.File

/**
 * ViewModel for managing UI state in MainActivity.
 * Handles state management and communication between UI and data layer.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val csvWriter = CsvWriter(application)
    private val speedRecorder = SpeedRecorder(application)

    private val _recordingState = MutableLiveData<SpeedRecorder.RecorderState>()
    val recordingState: LiveData<SpeedRecorder.RecorderState> = _recordingState

    private val _currentSpeed = MutableLiveData<Double>()
    val currentSpeed: LiveData<Double> = _currentSpeed

    private val _maxSpeed = MutableLiveData<Double>()
    val maxSpeed: LiveData<Double> = _maxSpeed

    private val _avgSpeed = MutableLiveData<Double>()
    val avgSpeed: LiveData<Double> = _avgSpeed

    private val _elapsedTime = MutableLiveData<Long>()
    val elapsedTime: LiveData<Long> = _elapsedTime

    private val _currentFile = MutableLiveData<File?>()
    val currentFile: LiveData<File?> = _currentFile

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _timerText = MutableLiveData<String>()
    val timerText: LiveData<String> = _timerText

    private val handler = Handler(Looper.getMainLooper())
    private var timerRunnable: Runnable? = null

    init {
        speedRecorder.setCsvWriter(csvWriter)
    }

    /**
     * Gets the SpeedRecorder instance.
     */
    fun getSpeedRecorder(): SpeedRecorder = speedRecorder

    /**
     * Gets the CsvWriter instance.
     */
    fun getCsvWriter(): CsvWriter = csvWriter

    /**
     * Starts recording with the given filename.
     * @param filename The name for the CSV file
     * @return True if recording started successfully
     */
    suspend fun startRecording(filename: String): Boolean {
        val file = csvWriter.openFile(filename)
        if (file == null) {
            _errorMessage.value = "Failed to create file"
            return false
        }

        _currentFile.value = file

        val success = speedRecorder.startRecording()
        if (success) {
            _recordingState.value = SpeedRecorder.RecorderState.RECORDING
            startTimer()
        } else {
            _errorMessage.value = "Failed to start GPS recording"
        }

        return success
    }

    /**
     * Pauses the current recording.
     */
    suspend fun pauseRecording() {
        speedRecorder.pauseRecording()
        _recordingState.value = SpeedRecorder.RecorderState.PAUSED
        stopTimer()
    }

    /**
     * Resumes a paused recording.
     * @return True if recording resumed successfully
     */
    fun resumeRecording(): Boolean {
        val success = speedRecorder.resumeRecording()
        if (success) {
            _recordingState.value = SpeedRecorder.RecorderState.RECORDING
            startTimer()
        }
        return success
    }

    /**
     * Stops the current recording.
     */
    suspend fun stopRecording() {
        speedRecorder.stopRecording()
        _recordingState.value = SpeedRecorder.RecorderState.STOPPED
        stopTimer()
    }

    /**
     * Resets the recorder to idle state.
     */
    fun reset() {
        speedRecorder.reset()
        _recordingState.value = SpeedRecorder.RecorderState.IDLE
        _currentFile.value = null
        _currentSpeed.value = 0.0
        _maxSpeed.value = 0.0
        _avgSpeed.value = 0.0
        _elapsedTime.value = 0L
        stopTimer()
    }

    /**
     * Clears the error message.
     */
    fun clearError() {
        _errorMessage.value = null
    }

    /**
     * Updates the UI with current speed data.
     */
    fun updateSpeedData() {
        _currentSpeed.value = speedRecorder.currentSpeed.value
        _maxSpeed.value = speedRecorder.maxSpeed.value
        _avgSpeed.value = speedRecorder.avgSpeed.value
    }

    /**
     * Starts the recording timer.
     */
    private fun startTimer() {
        timerRunnable = object : Runnable {
            override fun run() {
                speedRecorder.updateElapsedTime()
                _elapsedTime.value = speedRecorder.elapsedTime.value
                updateSpeedData()
                updateTimerText()
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(timerRunnable!!)
    }

    /**
     * Stops the recording timer.
     */
    private fun stopTimer() {
        timerRunnable?.let {
            handler.removeCallbacks(it)
        }
        timerRunnable = null
    }

    /**
     * Updates the timer display text.
     */
    private fun updateTimerText() {
        val elapsed = _elapsedTime.value ?: 0
        val seconds = (elapsed / 1000) % 60
        val minutes = (elapsed / 1000) / 60
        _timerText.value = String.format("%02d:%02d", minutes, seconds)
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }
}
