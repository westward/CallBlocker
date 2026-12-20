package ua.cv.westward.blocker.ui.mvi

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

/** Runs on a device: needs the real main looper, where Main.immediate runs coroutines inline. */
class UdfViewModelBarrierTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    /** Creates the ViewModel on the main thread, then lets the looper run the barrier's posted yield. */
    private fun <VM : Any> createOnMain(factory: () -> VM): VM {
        var vm: VM? = null
        instrumentation.runOnMainSync { vm = factory() }
        instrumentation.runOnMainSync { }   // queued after the barrier's yield, so it runs first
        return vm!!
    }

    @Test
    fun actionFromInitOfFinalClass() {
        val vm = createOnMain { InitSenderViewModel() }
        assertEquals(listOf("handled: init"), vm.handled)
    }

    @Test
    fun actionFromParentInit() {
        val vm = createOnMain { ChildViewModel("child: ") }
        assertEquals(listOf("child: init"), vm.handled)
    }

    @Test
    fun tapAfterConstructionIsHandledAtOnce() {
        val vm = createOnMain { InitSenderViewModel() }
        var handledRightAfterTap = emptyList<String>()
        instrumentation.runOnMainSync {
            vm.onAction("tap")
            handledRightAfterTap = vm.handled.toList()   // no looper turn in between
        }
        assertEquals(listOf("handled: init", "handled: tap"), handledRightAfterTap)
    }

    @Test
    fun launchGuardedFromParentInit() {
        val vm = createOnMain { ChildLauncherViewModel("child: ") }
        assertEquals(listOf("child: work"), vm.seen)
        assertEquals(emptyList<String>(), vm.errors)
    }
}

/** Case 1: a final class that sends from init, ABOVE the properties handle() reads. */
private class InitSenderViewModel : UdfViewModel<Int, String, Nothing>(0) {
    init { onAction("init") }

    private val prefix = "handled: "
    val handled = mutableListOf<String>()

    override fun laneFor(action: String): Lane = Lane.Serial

    override suspend fun handle(action: String) {
        handled += prefix + action
    }
}

/** Case 2: the parent sends from its init; the child's handle() reads the child's constructor parameter. */
private abstract class ParentSenderViewModel : UdfViewModel<Int, String, Nothing>(0) {
    val handled = mutableListOf<String>()

    init { onAction("init") }
}

private class ChildViewModel(private val prefix: String) : ParentSenderViewModel() {
    override suspend fun handle(action: String) {
        handled += prefix + action
    }
}

/** Case 4: the parent calls launchGuarded from its init; the block reads the child's constructor parameter. */
private abstract class ParentLauncherViewModel : UdfViewModel<Int, String, Nothing>(0) {
    val seen = mutableListOf<String>()
    val errors = mutableListOf<String>()

    init { launchGuarded("init work") { seen += label() } }

    protected abstract fun label(): String

    override suspend fun handle(action: String) = Unit

    override fun onPipelineError(source: String, error: Throwable) {
        errors += source
    }
}

private class ChildLauncherViewModel(private val prefix: String) : ParentLauncherViewModel() {
    override fun label() = prefix + "work"
}
