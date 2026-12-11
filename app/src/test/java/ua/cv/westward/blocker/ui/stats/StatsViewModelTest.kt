package ua.cv.westward.blocker.ui.stats

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.reactivex.Single
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import ua.cv.westward.blocker.model.stats.StatsData
import ua.cv.westward.blocker.model.stats.StatsPeriod
import ua.cv.westward.blocker.persistence.repository.RuleRepository
import ua.cv.westward.blocker.persistence.repository.StatsRepository
import ua.cv.westward.blocker.persistence.settings.Metadata
import ua.cv.westward.blocker.persistence.settings.Settings

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {

    private val statsRepository = mockk<StatsRepository>()
    private val ruleRepository = mockk<RuleRepository>()
    private val settings = mockk<Settings>(relaxed = true)
    private val dispatcher = StandardTestDispatcher()

    private lateinit var viewModel: StatsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)

        every { settings.getString(Metadata.STATS_PERIOD) } returns StatsPeriod.WEEK.name
        every { statsRepository.loadStats(any()) } answers { Single.just(data(firstArg())) }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadStatsOnInit() = runTest(dispatcher) {
        createViewModel()
        advanceUntilIdle()

        verify { settings.getString(Metadata.STATS_PERIOD) }
        verify { statsRepository.loadStats(StatsPeriod.WEEK) }
        verify(exactly = 0) { settings.setString(Metadata.STATS_PERIOD, any()) }
        assertEquals(data(StatsPeriod.WEEK), viewModel.uiState.value.statsData)
    }

    @Test
    fun selectMonthPeriod() = runTest(dispatcher) {
        createViewModel()
        viewModel.onAction(StatsAction.SelectPeriod(StatsPeriod.MONTH))
        advanceUntilIdle()

        verify { statsRepository.loadStats(StatsPeriod.MONTH) }
        verify { settings.setString(Metadata.STATS_PERIOD, StatsPeriod.MONTH.name) }
        assertEquals(data(StatsPeriod.MONTH), viewModel.uiState.value.statsData)
    }

    private fun data(period: StatsPeriod) = StatsData(period,
        3, 7,
        1, 2,
        4, 3,
        5, emptyList(), emptyList())

    private fun createViewModel(block: () -> Unit = {} ) {
        block()
        viewModel = StatsViewModel(statsRepository, ruleRepository, settings, dispatcher)
    }
}
