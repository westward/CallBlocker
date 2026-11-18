package ua.cv.westward.blocker.ui.mvi

import androidx.annotation.StringRes

/**
 * Text a ViewModel can produce without holding a `Context`: either already-resolved text, or a
 * string resource to be resolved by the View.
 *
 * Resolve it with the module's `resolve()` extension — that half is platform-specific and is the one
 * piece of this type that differs between the two modules.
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
     * Reads at the call site like a constructor — `UiText("Sensor failure")` or
     * `UiText(R.string.connection_lost)` — without the caller naming which arm it means.
     */
    companion object {
        operator fun invoke(value: String): UiText = Raw(value)

        operator fun invoke(@StringRes resId: Int, vararg args: Any): UiText = Resource(resId, args.toList())
    }
}
