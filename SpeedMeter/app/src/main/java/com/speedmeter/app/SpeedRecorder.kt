package com.speedmeter.app

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages GPS location tracking and speed recording.
 * Handles state transitions between idle, recording, paused, and stopped.
 */
class SpeedRecorder(private val context: Context) : LocationListener {

    enum class RecorderState {
        IDLE,
        RECORDING,
        PAUSED,
        STOPPED
    }

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var csvWriter: CsvWriter? = null

    private val _state = MutableStateFlow(RecorderState.IDLE)
    val state: StateFlow<RecorderState> = _state.asStateFlow()

    private val _currentSpeed = MutableStateFlow(0.0)
    val currentSpeed: StateFlow<Double> = _currentSpeed.asStateFlow()

    private val _maxSpeed = MutableStateFlow(0.0)
    val maxSpeed: StateFlow<Double> = _maxSpeed.asStateFlow()

    private val _avgSpeed = MutableStateFlow(0.0)
    val avgSpeed: StateFlow<Double> = _avgSpeed.asStateFlow()

    private val _elapsedTime = MutableStateFlow(0L)
    val elapsedTime: StateFlow<Long> = _elapsedTime.asStateFlow()

    private val speedReadings = mutableListOf<Double>()
    private var recordingStartTime: Long = 0
    private var pausedDuration: Long = 0
    private var pauseStartTime: Long = 0
    private var lastLocation: Location? = null

    /**
     * Initializes the CSV writer for recording.
     * @param csvWriter The CsvWriter instance to use
     */
    fun setCsvWriter(csvWriter: CsvWriter) {
        this.csvWriter = csvWriter
    }

    /**
     * Starts GPS recording.
     * @return True if recording started successfully
     */
    @SuppressLint("MissingPermission")
    fun startRecording(): Boolean {
        if (_state.value != RecorderState.IDLE) {
            return false
        }

        try {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000L,
                0f,
                this,
                Looper.getMainLooper()
            )

            _state.value = RecorderState.RECORDING
            recordingStartTime = System.currentTimeMillis()
            pausedDuration = 0
            speedReadings.clear()
            _maxSpeed.value = 0.0
            _avgSpeed.value = 0.0

            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    /**
     * Pauses GPS recording while keeping the file open.
     */
    suspend fun pauseRecording() {
        if (_state.value != RecorderState.RECORDING) {
            return
        }

        try {
            locationManager.removeUpdates(this)
            csvWriter?.flush()

            pauseStartTime = System.currentTimeMillis()
            _state.value = RecorderState.PAUSED
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Resumes GPS recording after pause.
     * @return True if recording resumed successfully
     */
    @SuppressLint("MissingPermission")
    fun resumeRecording(): Boolean {
        if (_state.value != RecorderState.PAUSED) {
            return false
        }

        try {
            pausedDuration += System.currentTimeMillis() - pauseStartTime

            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000L,
                0f,
                this,
                Looper.getMainLooper()
            )

            _state.value = RecorderState.RECORDING
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    /**
     * Stops GPS recording and closes the CSV file.
     */
    suspend fun stopRecording() {
        if (_state.value != RecorderState.RECORDING && _state.value != RecorderState.PAUSED) {
            return
        }

        try {
            locationManager.removeUpdates(this)
            csvWriter?.flush()
            csvWriter?.closeFile()

            _state.value = RecorderState.STOPPED
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Resets the recorder to idle state.
     */
    fun reset() {
        _state.value = RecorderState.IDLE
        _currentSpeed.value = 0.0
        _maxSpeed.value = 0.0
        _avgSpeed.value = 0.0
        _elapsedTime.value = 0L
        speedReadings.clear()
        lastLocation = null
    }

    /**
     * Updates elapsed time based on recording duration.
     */
    fun updateElapsedTime() {
        if (_state.value == RecorderState.RECORDING) {
            _elapsedTime.value = System.currentTimeMillis() - recordingStartTime - pausedDuration
        } else if (_state.value == RecorderState.PAUSED) {
            _elapsedTime.value = pauseStartTime - recordingStartTime - pausedDuration
        }
    }

    /**
     * Gets the current state of the recorder.
     */
    fun getState(): RecorderState = _state.value

    override fun onLocationChanged(location: Location) {
        if (_state.value != RecorderState.RECORDING) {
            return
        }

        val speedMps = location.speed
        val speedMph = speedMps * 2.23694

        _currentSpeed.value = speedMph

        if (speedMph > _maxSpeed.value) {
            _maxSpeed.value = speedMph
        }

        speedReadings.add(speedMph)
        if (speedReadings.isNotEmpty()) {
            _avgSpeed.value = speedReadings.average()
        }

        // Write to CSV
        val timestamp = System.currentTimeMillis()
        csvWriter?.writeRow(
            timestamp = timestamp,
            longitude = location.longitude,
            latitude = location.latitude,
            speedMph = speedMph
        )

        lastLocation = location
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
    }

    override fun onProviderEnabled(provider: String) {}

    override fun onProviderDisabled(provider: String) {}
}
