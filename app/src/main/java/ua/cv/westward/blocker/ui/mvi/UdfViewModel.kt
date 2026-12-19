package ua.cv.westward.blocker.ui.mvi

import androidx.annotation.CallSuper
import androidx.annotation.MainThread
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.onFailure
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import timber.log.Timber
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.ui.mvi.UiMessage.Kind
import ua.cv.westward.blocker.utils.brief
import ua.cv.westward.blocker.utils.suspendRunCatching

private class LaneSlot<A>(val channel: Channel<A>, val gate: ActionGate)

/**
 * Base ViewModel for Kotlin screens: unidirectional data flow, MVI-like
 * (no pure reducer: [handle] performs side effects and updates the state itself).
 *
 * Flows:
 * 1. State, VM -> View: [uiState], changed only through [updateState].
 * 2. Actions, View -> VM: [onAction] queues an action, [handle] processes it.
 *    Actions are handled according to the [Lane] strategies, defined per-action.
 * 3. Navigation, VM -> View: [navigation], one-off, sent by [navigate].
 * 4. Messages, VM -> View: [messages], one-off snackbars, sent by [showMessage].
 *
 * A failing action does not terminate the actions flow: the error goes to [onActionError]
 * (logs it and shows a generic error message by default) and the next action is handled.
 * Dropped actions, navigation and messages are logged.
 *
 * Terms/Vocabulary (lane, slot, gate, gate key): see [Lane].
 *
 * The lane is chosen per action by [laneFor] (default [Lane.Throttle]):
 *  - [Lane.Serial]: one by one, in order, nothing is lost;
 *  - [Lane.Latest]: a new action cancels the one in progress;
 *  - [Lane.Drop]: dropped while the handler is busy (double taps on slow actions);
 *  - [Lane.Throttle]: a repeat of the same gate key within the window is dropped at tap time (double taps).
 *
 * [Lane.Throttle] accepts 1st action and drops repeats. If last value matters (like search or slider),
 * use Lane.Latest or Lane.Serial using [laneFor]
 *
 * A screen can add its own [Lane]. Each lane has its own channel and collector,
 * created on the first action of that lane.
 *
 * Concurrency: everything runs on the main thread, so there are no thread races.
 * But coroutines interleave at every suspension point, and each lane runs on its own:
 * order is guaranteed only within one lane. E.g. a [Lane.Latest] search may update
 * the state between two steps of a [Lane.Serial] action. So:
 * - actions that write the same part of the state must go through the same lane;
 * - inside [updateState] write only the fields the action owns, and do not carry state
 *   values read before a suspension point across it (they may be stale by then).
 *
 * @param S screen state, normally an immutable data class.
 * @param A UI actions (events).
 * @param N navigation destinations, `Nothing` if the screen does not navigate.
 */
abstract class UdfViewModel<S: Any, A: Any, N: Any>(initialState: S) : ViewModel()  {

    protected open val logTag: String = javaClass.simpleName
    // Barrier to postpone actions handling and guarded coroutines launch,
    // to be sure that VM construction already completed.
    private val constructed = CompletableDeferred<Unit>()

    init {
        viewModelScope.launch {
            yield()
            constructed.complete(Unit)
        }
    }

    @CallSuper
    override fun onCleared() {
        // hands every still not collected command/message to the handler
        _navigation.cancel()
        _messages.cancel()
    }

    // 1. State: VM -> View
    private val  _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<S> = _uiState.asStateFlow()
    protected val currentState: S get() = _uiState.value
    protected fun updateState(reducer: S.() -> S) = _uiState.update { it.reducer() }

    // 2. Actions: View -> VM, through lanes
    private val slots = mutableMapOf<Lane, LaneSlot<A>>()

    /**
     * UI action to be handled by ViewModel.
     *
     * Should be called from main thread. Calls from other threads are safe too: the lane registry
     * is synchronized. Handling is always performed on main thread.
     *
     * Each action processing steps:
     * 1. Determine on which lane action will be handled.
     * 2. Get (or lazy create) a line slot.
     * 3. Ask the lane's gate, whether the action is allowed or declined.
     * 4. trySend into line's channel.
     * 5. Collect and handle action.
     */
    @MainThread
    fun onAction(action: A) {
        val lane = laneFor(action)
        val allowed = synchronized(slots) {                 // A6: safe from any thread; the gate's
            slots.getOrPut(lane) { createSlot(lane) }       // memory is guarded by the same lock
                .takeIf { it.gate.allows(gateKey(action)) }
        }
        if (allowed == null) {
            logWarn("$action action throttled")                   // the screen's logTag, not "Throttle"
            return
        }
        allowed.channel.trySend(action)
            .onFailure { cause -> logWarn("$action action dropped", cause) }
    }

    protected open fun onActionError(action: A, error: Throwable) {
        logError("$action action failure", error)
        showMessage(Kind.ERROR, R.string.ui_event_failed)
    }

    /**
     * Key the lane's gate uses to recognise "the same action". Default: the action's class.
     * Override for per-value keys: return the action itself (a data class compares by value).
     */
    protected open fun gateKey(action: A): Any = action::class

    @Suppress("kotlin:S6313") // protected, called only by the base inside viewModelScope
    protected abstract suspend fun handle(action: A)

    /**
     * Chooses the lane for an action, [Lane.Throttle] by default. Custom, screen-specific example:
     * ```
     * private object Debounce : Lane {            // screen's own lane
     *     override val capacity = Channel.BUFFERED
     *     override suspend fun <A> consume(actions: Flow<A>, handle: suspend (A) -> Unit) =
     *         actions.debounce(300.milliseconds).collect { handle(it) }
     * }
     *
     * override fun laneFor(action: MyAction): Lane = when (action) {
     *     is MyAction.Search -> Debounce
     *     is MyAction.Open -> Lane.Throttle(500.milliseconds)
     *     else -> super.laneFor(action)
     * }
     * ```
     * Warning: A lane is a key of the lane registry: use an `object`, a `data class` or one stored
     * instance, not a new instance of a plain class on every call.
     */
    protected open fun laneFor(action: A): Lane = Lane.Throttle()

    // UNDISPATCHED runs the collector immediately, up to its first suspension (waiting on the channel).
    // Otherwise, a trySend right after createSlot() loses the very first action on a RENDEZVOUS channel.
    private fun createSlot(lane: Lane): LaneSlot<A>  {
        val channel = Channel<A>(lane.capacity)
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            lane.consume(channel.receiveAsFlow()) { action ->
                constructed.await()     // after construction: returns at once, no suspension
                suspendRunCatching { handle(action) }
                    .onFailure { error -> onActionError(action, error) }
            }
        }
        return LaneSlot(channel, lane.createGate())
    }

    // 3. Navigation: VM - > View
    private val _navigation = Channel<N>(
        Channel.BUFFERED,
        onUndeliveredElement = { dest -> logWarn("Navigation $dest was never collected") }
    )
    val navigation: Flow<N> = _navigation.receiveAsFlow()

    protected fun navigate(destination: N) {
        _navigation.trySend(destination)
            .onFailure { cause -> logWarn("Navigation to $destination dropped", cause) }
    }

    // 4. Messages: VM -> View
    private val _messages = Channel<UiMessage<A>>(
        Channel.BUFFERED,
        onUndeliveredElement = { msg -> logWarn("Message $msg was never collected") }
    )
    val messages: Flow<UiMessage<A>> = _messages.receiveAsFlow()

    protected fun showMessage(message: UiMessage<A>) {
        _messages.trySend(message)
            .onFailure { cause -> logWarn("Message $message dropped", cause) }
    }

    protected fun showMessage(kind: Kind, @StringRes resId: Int, vararg args: Any) =
        showMessage(UiMessage(kind, resId, *args))

    // 5. Utility
    private val pipelineErrors = CoroutineExceptionHandler { context, error ->
        onPipelineError(context[CoroutineName]?.name ?: "pipeline", error)
    }

    /**
     * Guarded launch of a coroutine that does not go through handle().
     * To prevent app's crash and have uniform point of log this kind of error.
     * Keep in mind, that catch an error is NOT equal to save the Flow. Catching an error outside,
     * like launchGuarded does, can't restart an already terminated Flow. It's a responsibility of
     * specific screen design, how to handle errors: restart, reload or whatever else.
     */
    protected fun launchGuarded(name: String, block: suspend CoroutineScope.() -> Unit): Job {
        return viewModelScope.launch(CoroutineName(name) + pipelineErrors) {
            constructed.await()     // after construction: returns at once, no suspension
            block()
        }
    }

    protected open fun onPipelineError(source: String, error: Throwable) {
        logError("$source failure", error)
    }

    protected fun logError(message: String, error: Throwable? = null) =
        Timber.tag(logTag).e(if (error == null) message else "$message, ${error.brief}")

    protected fun logWarn(message: String, error: Throwable? = null) =
        Timber.tag(logTag).w(if (error == null) message else "$message, ${error.brief}")
}
