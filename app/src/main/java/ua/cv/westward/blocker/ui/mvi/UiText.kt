package ua.cv.westward.blocker.ui.mvi

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/**
 * Text a ViewModel can produce without holding a `Context`: either already-resolved text, or a
 * string resource to be resolved by the View.
 */
sealed interface UiText {

    /** Text that is already resolved — e.g. an error string handed back by a third-party SDK. */
    data class Raw(val value: String): UiText

    /**
     * A localizable string resource with optional format arguments.
     *
     * `List<Any>` rather than `vararg`: arrays compare by identity, so a data class over a `vararg`
     * would still have the wrong equality. Correct equality matters because instances of this type
     * end up inside screen state, where `StateFlow` conflation and `distinctUntilChanged` would
     * otherwise treat two identical messages as a change.
     *
     * One hazard no type can catch: the wrong number of format arguments throws
     * `IllegalFormatException` at the View, not here. Unavoidable with `getString`.
     */
    data class Resource(@param:StringRes val resId: Int, val args: List<Any> = emptyList()): UiText

    /**
     * A plural string resource. [count] chooses the plural form; [args] fill the format.
     * Default args = just the count, the common "%d items" case.
     */
    data class Plural(@param:PluralsRes val resId: Int, val count: Int, val args: List<Any> = listOf(count)): UiText

    /**
     * Converts UiText into plain string.
     * [context] is required to resolve string by id from app resources.
     */
    fun asString(context: Context): String {
        return when (this) {
            is Raw -> value
            is Resource -> context.getString(resId, *args.toTypedArray())
            is Plural -> context.resources.getQuantityString(resId, count, *args.toTypedArray())
        }
    }

    /**
     * Reads at the call site like a constructor — `UiText("Sensor failure")` or
     * `UiText(R.string.connection_lost)` — without the caller naming which arm it means.
     */
    companion object {
        operator fun invoke(value: String): UiText = Raw(value)

        operator fun invoke(@StringRes resId: Int, vararg args: Any): UiText = Resource(resId, args.toList())
    }
}
