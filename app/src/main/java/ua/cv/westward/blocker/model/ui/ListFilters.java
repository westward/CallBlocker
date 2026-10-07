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
     *                      entity's {@code isBlocked} column, which only one of the two writers
     *                      fills in: {@code CallReceiver.logCall()} sets it, while
     *                      {@code CallScreening.recordBlockedCall()} leaves it at its default
     *                      {@code false}. Both writers set {@code callType}, so that column is
     *                      the reliable one.
     */
    public static boolean matchesCall( boolean isBlockedCall, ListFilter filter ) {
        switch( filter ) {
            case BLOCKED: return isBlockedCall;
            case ALLOWED: return !isBlockedCall;
            default:      return true;
        }
    }

    /**
     * Decides whether one SMS sender's row survives the filter. {@link ListFilter#ALLOWED} and
     * {@link ListFilter#BLOCKED} are mutually exclusive, so every sender falls in exactly one.
     * <p>
     * The sender's current rule decides first, and only an unruled sender is judged on its
     * message history. That ordering matters: a sender whitelisted <em>after</em> some of its
     * messages were blocked is allowed now, and hiding it from ALLOWED because of that history
     * was the bug this replaced. A whitelist entry beats a blacklist entry, mirroring
     * {@code CallScreening.makeDecision}, where whitelisted callers always get through.
     *
     * @param isWhitelisted Sender has a whitelist rule.
     * @param isBlacklisted Sender has a blacklist rule.
     * @param blockedCount  How many of this sender's messages were blocked. Consulted only when
     *                      no rule applies.
     */
    public static boolean matchesSender( boolean isWhitelisted, boolean isBlacklisted,
                                         int blockedCount, ListFilter filter ) {
        if( filter == ListFilter.ALL ) return true;

        final boolean senderIsBlocked;
        if( isWhitelisted )      senderIsBlocked = false;
        else if( isBlacklisted ) senderIsBlocked = true;
        else                     senderIsBlocked = blockedCount > 0;

        return (filter == ListFilter.BLOCKED) == senderIsBlocked;
    }

}
