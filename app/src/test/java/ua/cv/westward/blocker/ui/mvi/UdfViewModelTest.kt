package ua.cv.westward.blocker.ui.mvi

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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
    fun throttleAllowDifferent() = runTest(dispatcher) {
        val vm = TestViewModel(lane = throttleLane(), keyByValue = true)

        vm.onAction("A")
        vm.onAction("B")
        advanceUntilIdle()

        assertEquals(listOf("A", "B"), vm.handled)
    }

    @Test
    fun throttleDropWithinWindow() = runTest(dispatcher) {
        val vm = TestViewModel(throttleLane())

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
    fun throttleDropSameWithinWindow() = runTest(dispatcher) {
        val vm = TestViewModel(lane = throttleLane(), keyByValue = true)

        vm.onAction("A")
        advanceTimeBy(50.milliseconds)
        vm.onAction("A")
        advanceUntilIdle()

        assertEquals(listOf("A"), vm.handled)
    }

    @Test
    fun throttleEachVMLaneHasOwnGate() = runTest(dispatcher) {
        val lane = throttleLane()
        val vm1 = TestViewModel(lane = lane, keyByValue = true)
        val vm2 = TestViewModel(lane = lane, keyByValue = true)

        vm1.onAction("A")
        vm2.onAction("A")
        advanceUntilIdle()

        assertEquals(listOf("A"), vm1.handled)
        assertEquals(listOf("A"), vm2.handled)
    }

    @Test
    fun launchGuardedLogsError() = runTest(dispatcher) {
        val vm = TestViewModel(Lane.Serial)
        vm.launchWithError()
        advanceUntilIdle()

        assertEquals(listOf("Buggy task"), vm.errors)
    }
}

private fun TestScope.throttleLane() = Lane.Throttle(300.milliseconds, testScheduler.timeSource)

private class TestViewModel(
    private val lane: Lane,
    private val keyByValue: Boolean = false
) : UdfViewModel<Int, String, Nothing>(0) {

    val handled = mutableListOf<String>()
    val errors = mutableListOf<String>()

    override fun laneFor(action: String) = lane

    override fun gateKey(action: String): Any {
        return if (keyByValue) action else super.gateKey(action)
    }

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
