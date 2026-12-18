package ua.cv.westward.blocker.ui.mvi

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class UdfViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun latestCancelsPrevious() = runTest(dispatcher) {
        val vm = TestViewModel(Lane.Latest)

        vm.onAction("A")
        vm.onAction("B")
        advanceUntilIdle()

        assertEquals(listOf("B"), vm.handled)
    }

    @Test
    fun dropIgnoresWhileBusy() = runTest(dispatcher) {
        val vm = TestViewModel(Lane.Drop)

        vm.onAction("A")
        vm.onAction("B")
        advanceUntilIdle()
        vm.onAction("C")
        advanceUntilIdle()

        assertEquals(listOf("A","C"), vm.handled)
    }

    @Test
    fun throttleDropsWithinWindow() = runTest(dispatcher) {
        val vm = TestViewModel(Lane.Throttle(300.milliseconds, testScheduler.timeSource))

        vm.onAction("A")
        testScheduler.advanceTimeBy(100.milliseconds)
        advanceUntilIdle()

        vm.onAction("B")
        testScheduler.advanceTimeBy(300.milliseconds)
        advanceUntilIdle()

        vm.onAction("C")
        advanceUntilIdle()

        assertEquals(listOf("A","C"), vm.handled)
    }

    @Test
    fun launchGuardedLogsError() = runTest(dispatcher) {
        val vm = TestViewModel(Lane.Serial)
        vm.launchWithError()
        advanceUntilIdle()

        assertEquals(listOf("Buggy task"), vm.errors)
    }
}

private class TestViewModel(private val lane: Lane) : UdfViewModel<Int, String, Nothing>(0) {
    val handled = mutableListOf<String>()
    val errors = mutableListOf<String>()

    override fun laneFor(action: String) = lane

    override suspend fun handle(action: String) {
        delay(100.milliseconds)
        handled += action
    }

    override fun onPipelineError(source: String, error: Throwable) {
        errors += source
    }

    fun launchWithError() {
        launchGuarded("Buggy task") {
            error("Oops, but it's intended")
        }
    }
}
