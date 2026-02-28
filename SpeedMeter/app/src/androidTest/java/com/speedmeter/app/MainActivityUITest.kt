package com.speedmeter.app

import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.textfield.TextInputEditText
import org.hamcrest.Matcher
import org.hamcrest.Matchers
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for SpeedMeter app using Espresso.
 * Tests button states, filename validation, and chart rendering.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityUITest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        // Grant permissions if needed
    }

    @Test
    fun testButtonStates_InitiallyCorrect() {
        // REC button should be enabled
        onView(withId(R.id.btnRec))
            .check(matches(isEnabled()))

        // PAUSE and STOP should be disabled
        onView(withId(R.id.btnPause))
            .check(matches(not(isEnabled())))
        onView(withId(R.id.btnStop))
            .check(matches(not(isEnabled())))

        // SHARE should be disabled
        onView(withId(R.id.btnShare))
            .check(matches(not(isEnabled())))
    }

    @Test
    fun testFilenameInput_IsEnabledInitially() {
        onView(withId(R.id.filenameInput))
            .check(matches(isEnabled()))
    }

    @Test
    fun testFilenameInput_AcceptsText() {
        onView(withId(R.id.filenameInput))
            .perform(typeText("test_filename"))

        onView(withId(R.id.filenameInput))
            .check(matches(withText("test_filename")))
    }

    @Test
    fun testSpeedDisplay_ShowsNoDataInitially() {
        onView(withId(R.id.tvCurrentSpeed))
            .check(matches(withText(context.getString(R.string.no_data))))
    }

    @Test
    fun testMaxSpeed_ShowsNoDataInitially() {
        onView(withId(R.id.tvMaxSpeed))
            .check(matches(withText(context.getString(R.string.no_data))))
    }

    @Test
    fun testAvgSpeed_ShowsNoDataInitially() {
        onView(withId(R.id.tvAvgSpeed))
            .check(matches(withText(context.getString(R.string.no_data))))
    }

    @Test
    fun testChart_RendersInitially() {
        onView(withId(R.id.speedChart))
            .check(matches(isDisplayed()))
    }

    @Test
    fun testTitle_IsDisplayed() {
        onView(withId(R.id.tvTitle))
            .check(matches(isDisplayed()))
            .check(matches(withText(context.getString(R.string.app_name))))
    }

    @Test
    fun testRecordingDuration_IsHiddenInitially() {
        onView(withId(R.id.tvRecordingDuration))
            .check(matches(withEffectiveVisibility(Visibility.GONE)))
    }

    @Test
    fun fun testFilenameValidation_EmptyShowsToast() {
        // Clear the filename input
        onView(withId(R.id.filenameInput))
            .perform(clearText())

        // Try to click REC
        onView(withId(R.id.btnRec))
            .perform(click())

        // Check that REC is still enabled (should not start recording)
        onView(withId(R.id.btnRec))
            .check(matches(isEnabled()))
    }

    @Test
    fun testButtonLayout_AllButtonsPresent() {
        onView(withId(R.id.btnRec))
            .check(matches(isDisplayed()))

        onView(withId(R.id.btnPause))
            .check(matches(isDisplayed()))

        onView(withId(R.id.btnStop))
            .check(matches(isDisplayed()))

        onView(withId(R.id.btnShare))
            .check(matches(isDisplayed()))
    }

    @Test
    fun testStatLabels_AreDisplayed() {
        onView(withText(R.string.max_speed))
            .check(matches(isDisplayed()))

        onView(withText(R.string.avg_speed))
            .check(matches(isDisplayed()))
    }

    @Test
    fun testSpeedUnit_IsDisplayed() {
        onView(withId(R.id.tvSpeedUnit))
            .check(matches(isDisplayed()))
            .check(matches(withText(context.getString(R.string.mph))))
    }

    @Test
    fun testRecButton_HasCorrectText() {
        onView(withId(R.id.btnRec))
            .check(matches(withText(context.getString(R.string.rec))))
    }

    @Test
    fun testPauseButton_HasCorrectText() {
        onView(withId(R.id.btnPause))
            .check(matches(withText(context.getString(R.string.pause))))
    }

    @Test
    fun testStopButton_HasCorrectText() {
        onView(withId(R.id.btnStop))
            .check(matches(withText(context.getString(R.string.stop))))
    }

    @Test
    fun testShareButton_HasCorrectText() {
        onView(withId(R.id.btnShare))
            .check(matches(withText(context.getString(R.string.share))))
    }

    @Test
    fun testFilenameInputLayout_HasHint() {
        onView(withId(R.id.filenameInputLayout))
            .check(matches(hasHint(context.getString(R.string.filename_hint))))
    }

    @Test
    fun testButtonsContainer_Exists() {
        onView(withId(R.id.buttonsContainer))
            .check(matches(isDisplayed()))
    }

    @Test
    fun testStatsContainer_Exists() {
        onView(withId(R.id.statsContainer))
            .check(matches(isDisplayed()))
    }
}
