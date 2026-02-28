package com.speedmeter.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Handles writing speed data to CSV files.
 * Manages file creation, field writing, flushing on pause, and closing on stop.
 */
class CsvWriter(private val context: Context) {

    private var fileWriter: FileWriter? = null
    private var currentFile: File? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    companion object {
        const val CSV_HEADER = "timestamp,x,y,speed_mph"
    }

    /**
     * Creates and opens a new CSV file with the given filename.
     * @param filename The name for the CSV file (without extension)
     * @return The created file, or null if creation failed
     */
    suspend fun openFile(filename: String): File? = withContext(Dispatchers.IO) {
        try {
            val sanitizedFilename = sanitizeFilename(filename)
            val actualFilename = if (sanitizedFilename.endsWith(".csv")) {
                sanitizedFilename
            } else {
                "$sanitizedFilename.csv"
            }

            val directory = context.getExternalFilesDir(null)
            if (directory == null) {
                return@withContext null
            }

            currentFile = File(directory, actualFilename)
            fileWriter = FileWriter(currentFile, true)
            fileWriter?.append(CSV_HEADER)
            fileWriter?.append("\n")
            fileWriter?.flush()

            currentFile
        } catch (e: Exception) {
            e.printStackTrace()
            closeFile()
            null
        }
    }

    /**
     * Writes a data row to the CSV file.
     * @param timestamp The timestamp of the reading
     * @param longitude The longitude (x coordinate)
     * @param latitude The latitude (y coordinate)
     * @param speedMph The speed in miles per hour
     */
    suspend fun writeRow(
        timestamp: Long,
        longitude: Double,
        latitude: Double,
        speedMph: Double
    ) = withContext(Dispatchers.IO) {
        try {
            val formattedTimestamp = dateFormat.format(Date(timestamp))
            val row = "$formattedTimestamp,$longitude,$latitude,$speedMph\n"
            fileWriter?.append(row)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Flushes the buffer to ensure all data is written to disk.
     * Called when pausing recording.
     */
    suspend fun flush() = withContext(Dispatchers.IO) {
        try {
            fileWriter?.flush()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Closes the file and releases resources.
     * Called when stopping recording.
     */
    suspend fun closeFile() = withContext(Dispatchers.IO) {
        try {
            fileWriter?.flush()
            fileWriter?.close()
            fileWriter = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Gets the current file being written to.
     * @return The current file, or null if no file is open
     */
    fun getCurrentFile(): File? = currentFile

    /**
     * Checks if a file is currently open.
     * @return True if a file is open for writing
     */
    fun isFileOpen(): Boolean = fileWriter != null

    /**
     * Sanitizes the filename to remove invalid characters.
     */
    private fun sanitizeFilename(filename: String): String {
        return filename.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    }
}
