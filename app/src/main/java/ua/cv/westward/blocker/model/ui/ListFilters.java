package ua.cv.westward.blocker.model.ui;

/**
 * Predicates deciding whether one list entry survives a {@link ListFilter}.
 * <p>
 * Takes primitives rather than entities on purpose: {@code CallLogEntity} and
 * {@code SmsEntity} both implement {@code Parcelable}, and naming either of them here — even
 * only in a signature — would drag Android classes into the JVM unit test that covers this
 * class. The per-list loops live with their callers in the ViewModels.
 */
public final class ListFilters {

    private ListFilters() {}

    /**
     * @param isBlockedCall Whether this call was blocked. The caller derives it, normally as
     *                      {@code entity.callType == CallLogEntity.TYPE_BLOCKED} — not from the
     *                      entity's {@code isBlocked} column, which blocked calls never set.
     */
    public static boolean matchesCall( boolean isBlockedCall, ListFilter filter ) {
        switch( filter ) {
            case BLOCKED: return isBlockedCall;
            case ALLOWED: return !isBlockedCall;
            default:      return true;
        }
    }

    /**
     * Decides whether one SMS sender's row survives the filter. A sender with both blocked and
     * allowed messages matches BOTH {@link ListFilter#ALLOWED} and {@link ListFilter#BLOCKED} —
     * the row represents the sender, not a single message.
     *
     * @param totalCount   All messages from this sender.
     * @param blockedCount How many of them were blocked.
     */
    public static boolean matchesSender( int totalCount, int blockedCount, ListFilter filter ) {
        switch( filter ) {
            case BLOCKED: return blockedCount > 0;
            case ALLOWED: return totalCount - blockedCount > 0;
            default:      return true;
        }
    }
}
