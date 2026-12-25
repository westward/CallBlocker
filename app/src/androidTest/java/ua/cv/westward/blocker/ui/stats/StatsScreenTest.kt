package ua.cv.westward.blocker.ui.stats

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.stats.BarChartEntry
import ua.cv.westward.blocker.model.stats.StatsData
import ua.cv.westward.blocker.model.stats.StatsPeriod
import ua.cv.westward.blocker.model.stats.TopOffender
import ua.cv.westward.blocker.ui.compose.AppTheme

class StatsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val actions = mutableListOf<StatsAction>()

    @Test
    fun selectSevenDaysPeriod() {
        compose.setContent { AppTheme {
            StatsScreen(
                state = StatsUiState(PERIOD_WEEK, DATA_WEEK),
                onAction = { actions += it }
            )
        }}
        compose.onNodeWithText(context.getString(R.string.stats_period_7days)).performClick()
        assertEquals(listOf(StatsAction.SelectPeriod(StatsPeriod.WEEK)), actions)
    }

    @Test
    fun unblockOffender() {
        compose.setContent { AppTheme {
            StatsScreen(
                state = StatsUiState(PERIOD_WEEK, DATA_WEEK.copy(topOffenders = listOf(OFFENDER1))),
                onAction = { actions += it }
            )
        }}
        compose.onNodeWithContentDescription(context.getString(R.string.sms_detail_fab_unblock_number))
            .performScrollTo()
            .performClick()
        assertEquals(listOf(StatsAction.UnblockNumber(OFFENDER1.phoneNumber!!)), actions)
    }

    @Test
    fun unblockHiddenOffender() {
        compose.setContent { AppTheme {
            StatsScreen(
                state = StatsUiState(PERIOD_WEEK, DATA_WEEK.copy(topOffenders = listOf(OFFENDER2))),
                onAction = { actions += it }
            )
        }}
        compose.onNodeWithContentDescription(context.getString(R.string.sms_detail_fab_unblock_number))
            .performScrollTo()
            .assertIsNotEnabled()
    }

    companion object {
        private val PERIOD_WEEK = StatsPeriod.TODAY
        private val OFFENDER1 = TopOffender("+380501234567", "1234567", 12)
        private val OFFENDER2 = TopOffender(null, "Hidden", 12)
        private val DATA_WEEK = StatsData(
            PERIOD_WEEK,
            42, 118,     // blockedTotal, passedTotal
            30, 12,      // blockedSms, blockedCalls
            95, 23,      // passedSms, passedCalls
            17,          // blacklistSize
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                .mapIndexed { i, day -> BarChartEntry(day, (i * 3) % 10, 10 + i * 2) },
            listOf(
                OFFENDER1,
                OFFENDER2
            )
        )
    }
}
