package com.speedmeter.app

import com.github.mikephil.charting.charts.LineChart
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.MockitoJUnitRunner

/**
 * Unit tests for SpeedChartManager class.
 * Tests data addition and chart configuration.
 */
@RunWith(MockitoJUnitRunner::class)
class SpeedChartManagerTest {

    @Mock
    private lateinit var mockLineChart: LineChart

    private lateinit var chartManager: SpeedChartManager

    @Before
    fun setUp() {
        `when`(mockLineChart.description).thenReturn(mock(com.github.mikephil.charting.components.Description::class.java))
        `when`(mockLineChart.legend).thenReturn(mock(com.github.mikephil.charting.components.Legend::class.java))
        `when`(mockLineChart.xAxis).thenReturn(mock(com.github.mikephil.charting.components.XAxis::class.java))
        `when`(mockLineChart.axisLeft).thenReturn(mock(com.github.mikephil.charting.components.YAxis::class.java))
        `when`(mockLineChart.axisRight).thenReturn(mock(com.github.mikephil.charting.components.YAxis::class.java))

        chartManager = SpeedChartManager(mockLineChart)
    }

    @Test
    fun testInitializeChart_ConfiguresChart() {
        chartManager.initializeChart()

        verify(mockLineChart).setBackgroundColor(android.graphics.Color.TRANSPARENT)
        verify(mockLineChart).setDrawGridBackground(false)
    }

    @Test
    fun testAddDataPoint_AddsEntry() {
        chartManager.initializeChart()

        chartManager.addDataPoint(0f, 25.5f)
        chartManager.addDataPoint(1f, 30.0f)
        chartManager.addDataPoint(2f, 35.5f)

        assertEquals(3, chartManager.getEntryCount())
    }

    @Test
    fun testAddDataPoint_UpdatesChart() {
        chartManager.initializeChart()

        chartManager.addDataPoint(0f, 25.5f)

        verify(mockLineChart).invalidate()
    }

    @Test
    fun testHasData_ReturnsCorrectState() {
        chartManager.initializeChart()

        assertFalse(chartManager.hasData())

        chartManager.addDataPoint(0f, 25.5f)

        assertTrue(chartManager.hasData())
    }

    @Test
    fun testClearData_RemovesAllEntries() {
        chartManager.initializeChart()

        chartManager.addDataPoint(0f, 25.5f)
        chartManager.addDataPoint(1f, 30.0f)

        assertTrue(chartManager.hasData())

        chartManager.clearData()

        assertFalse(chartManager.hasData())
        assertEquals(0, chartManager.getEntryCount())
    }

    @Test
    fun testAddDataPoint_WithZeroSpeed() {
        chartManager.initializeChart()

        chartManager.addDataPoint(0f, 0f)
        chartManager.addDataPoint(1f, 0f)

        assertEquals(2, chartManager.getEntryCount())
    }

    @Test
    fun testAddDataPoint_WithHighSpeed() {
        chartManager.initializeChart()

        chartManager.addDataPoint(0f, 150.5f)

        assertEquals(1, chartManager.getEntryCount())
    }

    @Test
    fun testAddDataPoint_NegativeTime() {
        chartManager.initializeChart()

        chartManager.addDataPoint(-5f, 25.5f)

        assertEquals(1, chartManager.getEntryCount())
    }

    @Test
    fun testMultipleDataPoints_Sequential() {
        chartManager.initializeChart()

        for (i in 0 until 100) {
            chartManager.addDataPoint(i.toFloat(), (i * 0.5).toFloat())
        }

        assertEquals(100, chartManager.getEntryCount())
    }

    @Test
    fun testEntryCount_InitiallyZero() {
        chartManager.initializeChart()

        assertEquals(0, chartManager.getEntryCount())
    }
}
