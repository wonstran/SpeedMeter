package com.speedmeter.app

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.speedmeter.app.databinding.ActivityMainBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Main activity for the SpeedMeter app.
 * Handles UI interactions, permissions, and coordinates recording.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var chartManager: SpeedChartManager
    private lateinit var fileShareHelper: FileShareHelper

    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        when {
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true -> {
                onLocationPermissionGranted()
            }
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true -> {
                showPermissionExplanation()
            }
            else -> {
                showPermissionDeniedDialog()
            }
        }
    }

    private val notificationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            Toast.makeText(this, "Notification permission needed for background recording", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        chartManager = SpeedChartManager(binding.speedChart)
        fileShareHelper = FileShareHelper(this)

        initializeUI()
        observeViewModel()
        checkPermissions()
    }

    /**
     * Initializes UI components and sets up click listeners.
     */
    private fun initializeUI() {
        chartManager.initializeChart()
        setDefaultFilename()

        binding.btnRec.setOnClickListener {
            onRecClicked()
        }

        binding.btnPause.setOnClickListener {
            onPauseClicked()
        }

        binding.btnStop.setOnClickListener {
            onStopClicked()
        }

        binding.btnShare.setOnClickListener {
            onShareClicked()
        }
    }

    /**
     * Sets the default filename based on current time.
     */
    private fun setDefaultFilename() {
        val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        val defaultName = "speedlog_${dateFormat.format(Date())}"
        binding.filenameInput.setText(defaultName)
    }

    /**
     * Observes ViewModel LiveData for state changes.
     */
    private fun observeViewModel() {
        viewModel.recordingState.observe(this) { state ->
            updateButtonStates(state)
            updateTimerVisibility(state)
        }

        viewModel.currentSpeed.observe(this) { speed ->
            binding.tvCurrentSpeed.text = if (speed > 0) {
                String.format(Locale.US, "%.1f", speed)
            } else {
                getString(R.string.no_data)
            }
        }

        viewModel.maxSpeed.observe(this) { maxSpeed ->
            binding.tvMaxSpeed.text = if (maxSpeed > 0) {
                String.format(Locale.US, "%.1f", maxSpeed)
            } else {
                getString(R.string.no_data)
            }
        }

        viewModel.avgSpeed.observe(this) { avgSpeed ->
            binding.tvAvgSpeed.text = if (avgSpeed > 0) {
                String.format(Locale.US, "%.1f", avgSpeed)
            } else {
                getString(R.string.no_data)
            }
        }

        viewModel.timerText.observe(this) { text ->
            binding.tvRecordingDuration.text = getString(R.string.recording_duration, text)
        }

        viewModel.errorMessage.observe(this) { message ->
            message?.let {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }

        lifecycleScope.launch {
            viewModel.getSpeedRecorder().currentSpeed.collectLatest { speed ->
                if (viewModel.recordingState.value == SpeedRecorder.RecorderState.RECORDING) {
                    val elapsed = viewModel.elapsedTime.value ?: 0L
                    val elapsedSeconds = (elapsed / 1000).toFloat()
                    chartManager.addDataPoint(elapsedSeconds, speed.toFloat())
                }
            }
        }
    }

    /**
     * Updates button states based on recording state.
     */
    private fun updateButtonStates(state: SpeedRecorder.RecorderState) {
        when (state) {
            SpeedRecorder.RecorderState.IDLE -> {
                binding.btnRec.isEnabled = true
                binding.btnPause.isEnabled = false
                binding.btnStop.isEnabled = false
                binding.btnShare.isEnabled = false
                binding.filenameInput.isEnabled = true
            }
            SpeedRecorder.RecorderState.RECORDING -> {
                binding.btnRec.isEnabled = false
                binding.btnPause.isEnabled = true
                binding.btnStop.isEnabled = true
                binding.btnShare.isEnabled = false
                binding.filenameInput.isEnabled = false
            }
            SpeedRecorder.RecorderState.PAUSED -> {
                binding.btnRec.isEnabled = true
                binding.btnPause.isEnabled = true
                binding.btnPause.text = getString(R.string.resume)
                binding.btnStop.isEnabled = true
                binding.btnShare.isEnabled = false
            }
            SpeedRecorder.RecoderState.STOPPED -> {
                binding.btnRec.isEnabled = false
                binding.btnPause.isEnabled = false
                binding.btnPause.text = getString(R.string.pause)
                binding.btnStop.isEnabled = false
                binding.btnShare.isEnabled = true
            }
        }
    }

    /**
     * Updates timer visibility based on recording state.
     */
    private fun updateTimerVisibility(state: SpeedRecorder.RecorderState) {
        when (state) {
            SpeedRecorder.RecorderState.RECORDING,
            SpeedRecorder.RecorderState.PAUSED -> {
                binding.tvRecordingDuration.visibility = View.VISIBLE
            }
            else -> {
                binding.tvRecordingDuration.visibility = View.GONE
            }
        }
    }

    /**
     * Handles REC button click.
     */
    private fun onRecClicked() {
        val state = viewModel.recordingState.value

        if (state == SpeedRecorder.RecorderState.PAUSED) {
            // Resume recording
            lifecycleScope.launch {
                viewModel.resumeRecording()
            }
        } else if (state == SpeedRecorder.RecorderState.IDLE || state == SpeedRecorder.RecorderState.STOPPED) {
            // Start new recording
            if (state == SpeedRecorder.RecorderState.STOPPED) {
                viewModel.reset()
                chartManager.clearData()
            }

            val filename = binding.filenameInput.text.toString().trim()
            if (filename.isEmpty()) {
                Toast.makeText(this, getString(R.string.filename_empty), Toast.LENGTH_SHORT).show()
                return
            }

            lifecycleScope.launch {
                viewModel.startRecording(filename)
            }
        }
    }

    /**
     * Handles PAUSE button click.
     */
    private fun onPauseClicked() {
        val state = viewModel.recordingState.value

        lifecycleScope.launch {
            if (state == SpeedRecorder.RecorderState.RECORDING) {
                viewModel.pauseRecording()
            }
        }
    }

    /**
     * Handles STOP button click.
     */
    private fun onStopClicked() {
        lifecycleScope.launch {
            viewModel.stopRecording()
            Toast.makeText(this@MainActivity, getString(R.string.recording_stopped), Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Handles SHARE button click.
     */
    private fun onShareClicked() {
        val file = viewModel.currentFile.value
        if (fileShareHelper.canShare(file)) {
            val shareIntent = fileShareHelper.createShareIntent(file!!)
            if (shareIntent != null) {
                startActivity(Intent.createChooser(shareIntent, getString(R.string.share_file)))
            } else {
                Toast.makeText(this, "Failed to create share intent", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "No file to share", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Checks and requests necessary permissions.
     */
    private fun checkPermissions() {
        when {
            hasLocationPermission() -> {
                checkLocationEnabled()
            }
            shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) -> {
                showPermissionExplanation()
                requestLocationPermission()
            }
            else -> {
                requestLocationPermission()
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    /**
     * Checks if location permissions are granted.
     */
    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Requests location permissions.
     */
    private fun requestLocationPermission() {
        locationPermissionRequest.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    /**
     * Called when location permission is granted.
     */
    private fun onLocationPermissionGranted() {
        checkLocationEnabled()
    }

    /**
     * Checks if location services are enabled.
     */
    private fun checkLocationEnabled() {
        val locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            showLocationDisabledDialog()
        }
    }

    /**
     * Shows permission explanation dialog.
     */
    private fun showPermissionExplanation() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Location Permission Required")
            .setMessage(getString(R.string.permission_required))
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
                requestLocationPermission()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    /**
     * Shows permission denied dialog.
     */
    private fun showPermissionDeniedDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Permission Denied")
            .setMessage(getString(R.string.permission_denied))
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    /**
     * Shows location disabled dialog.
     */
    private fun showLocationDisabledDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Location Services")
            .setMessage(getString(R.string.location_disabled))
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }
}
