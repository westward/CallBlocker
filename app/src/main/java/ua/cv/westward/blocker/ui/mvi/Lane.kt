package ua.cv.westward.blocker.ui.mvi

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Decides at tap time whether an action enters its lane. One instance per slot (see Lane). */
fun interface ActionGate {
    /** [key] is the action's gate key, see UdfViewModel.gateKey. */
    fun allows(key: Any): Boolean
}

/**
 * Vocabulary:
 * - Lane: Immutable rule/strategy of how the actions of one lane are passed to the handler.
 * - Slot: VM creates a slot for each lane, once. Slot contains a gate, channel and collector.
 * - Gate: A memory for decision to allow or decline an action to the lane. Checked at tap time, one per slot.
 * - Gate key: Which action to consider as 'same' or 'new'. By default, the action's class;
 *   a screen overrides [UdfViewModel.gateKey] for other keys (e.g. per item id).
 *
 * [capacity] configures the lane's channel, [consume] collects it.
 */
interface Lane {
    /**
     * A capacity of Lane's Channel.
     * Channel.RENDEZVOUS - no buffer, busy consumer drops new action.
     * Channel.BUFFERED - actions are queued.
     */
    val capacity: Int

    /** Creates this lane's memory for one ViewModel. Default: allow everything, no memory. */
    fun createGate(): ActionGate = ActionGate { true }

    /**
     * How consumer picks actions from the channel and puts into handle.
     * By default - as queued.
     * Launched once per lane in each ViewModel.
     * If actions are sent from non-main thread (not welcomed), the lane may start on that thread,
     * so before collecting consume shouldn't do any work, which requires main thread.
     */
    suspend fun <A> consume(actions: Flow<A>, handle: suspend (A) -> Unit) =
        actions.collect { handle(it) }

    /* Lane.Serial */

    /** One by one, in order, nothing is lost (like Rx concatMap). */
    object Serial : Lane {
        override val capacity = Channel.BUFFERED
    }

    /* Lane.Latest */

    /** A new action cancels the one in progress (like Rx switchMap). */
    object Latest : Lane {
        override val capacity = Channel.BUFFERED

        override suspend fun <A> consume(actions: Flow<A>, handle: suspend (A) -> Unit) =
            actions.collectLatest { handle(it) }
    }

    /* Lane.Drop */

    /** Handle only if idle, drop action otherwise (like exhaustMap). */
    object Drop : Lane {
        override val capacity = Channel.RENDEZVOUS
    }

    /* Lane.Throttle */

    /**
     * Handle throttled. A repeat of the same gate key within [window] is dropped at tap time;
     * other keys pass and are handled in order. Guards against double taps.
     */
    data class Throttle(
        val window: Duration = 200.milliseconds,
        val timeSource: TimeSource = TimeSource.Monotonic
    ) : Lane {
        override val capacity = Channel.BUFFERED

        override fun createGate(): ActionGate {
            val lastAllowed = mutableMapOf<Any, TimeMark>()                    // gate key → when
            return ActionGate { key ->
                lastAllowed.values.removeAll { it.elapsedNow() >= window }     // no unbounded growth
                lastAllowed.putIfAbsent(key, timeSource.markNow()) == null
            }
        }
    }
}
