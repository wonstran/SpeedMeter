package com.speedmeter.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Helper class for sharing CSV files via Android share intents.
 */
class FileShareHelper(private val context: Context) {

    companion object {
        private const val FILE_PROVIDER_AUTHORITY = "com.speedmeter.app.fileprovider"
    }

    /**
     * Creates a share intent for the given CSV file.
     * @param file The CSV file to share
     * @return The share intent, or null if file is invalid
     */
    fun createShareIntent(file: File): Intent? {
        if (!file.exists() || !file.canRead()) {
            return null
        }

        val uri = getUriForFile(file) ?: return null

        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Speed Log Data")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Gets a content URI for the file using FileProvider.
     * @param file The file to get URI for
     * @return The content URI, or null if failed
     */
    private fun getUriForFile(file: File): Uri? {
        return try {
            FileProvider.getUriForFile(
                context,
                FILE_PROVIDER_AUTHORITY,
                file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Checks if a file can be shared.
     * @param file The file to check
     * @return True if file exists and is readable
     */
    fun canShare(file: File?): Boolean {
        return file != null && file.exists() && file.canRead()
    }
}
