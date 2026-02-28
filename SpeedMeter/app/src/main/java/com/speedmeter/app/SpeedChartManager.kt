package com.speedmeter.app

import android.graphics.Color
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet

/**
 * Manages the real-time speed chart using MPAndroidChart.
 * Handles data addition, auto-scrolling, and chart configuration.
 */
class SpeedChartManager(private val lineChart: com.github.mikephil.charting.charts.LineChart) {

    private val dataEntries = mutableListOf<Entry>()
    private var dataSet: LineDataSet? = null
    private var startTime: Long = 0
    private val maxEntries = 300

    companion object {
        private const val CHART_LINE_COLOR = 0xFF2196F3.toInt()
        private const val CHART_FILL_COLOR = 0x332196F3
        private const val TEXT_COLOR = Color.WHITE
        private const val GRID_COLOR = 0xFF333333.toInt()
    }

    /**
     * Initializes the chart with default configuration.
     */
    fun initializeChart() {
        lineChart.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setTouchEnabled(true)
            setDrawGridBackground(false)
            setBackgroundColor(Color.TRANSPARENT)
            setNoDataText("No speed data")
            setNoDataTextColor(TEXT_COLOR)

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                textColor = TEXT_COLOR
                setDrawGridLines(true)
                gridColor = GRID_COLOR
                labelCount = 5
                setDrawLabels(true)
            }

            axisLeft.apply {
                textColor = TEXT_COLOR
                setDrawGridLines(true)
                gridColor = GRID_COLOR
                axisMinimum = 0f
                setDrawLabels(true)
            }

            axisRight.isEnabled = false

            setScaleEnabled(true)
            setPinchZoom(true)

            animateX(300)
        }

        setupDataSet()
    }

    /**
     * Sets up the initial data set for the chart.
     */
    private fun setupDataSet() {
        dataSet = LineDataSet(null, "Speed").apply {
            color = CHART_LINE_COLOR
            setCircleColor(CHART_LINE_COLOR)
            lineWidth = 2f
            circleRadius = 0f
            setDrawCircleHole(false)
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = CHART_LINE_COLOR
            fillAlpha = 50
        }

        lineChart.data = LineData(dataSet)
    }

    /**
     * Adds a new data point to the chart.
     * @param elapsedTimeSeconds The elapsed time in seconds
     * @param speedMph The current speed in mph
     */
    fun addDataPoint(elapsedTimeSeconds: Float, speedMph: Float) {
        if (startTime == 0L) {
            startTime = elapsedTimeSeconds
        }

        val entry = Entry(elapsedTimeSeconds, speedMph)
        dataEntries.add(entry)

        // Limit the number of entries to prevent memory issues
        if (dataEntries.size > maxEntries) {
            dataEntries.removeAt(0)
        }

        updateChart()
    }

    /**
     * Updates the chart with current data.
     */
    private fun updateChart() {
        dataSet?.apply {
            values = dataEntries
            notifyDataChanged()
        }

        lineChart.apply {
            notifyDataSetChanged()
            invalidate()
        }

        // Auto-scroll to latest data point
        if (dataEntries.isNotEmpty()) {
            val lastEntry = dataEntries.last()
            lineChart.moveViewToX(lastEntry.x)
        }
    }

    /**
     * Clears all data from the chart.
     */
    fun clearData() {
        dataEntries.clear()
        startTime = 0
        dataSet?.clear()
        lineChart.clear()
        setupDataSet()
    }

    /**
     * Gets the current data entry count.
     * @return Number of entries in the chart
     */
    fun getEntryCount(): Int = dataEntries.size

    /**
     * Checks if the chart has data.
     * @return True if chart has entries
     */
    fun hasData(): Boolean = dataEntries.isNotEmpty()
}
