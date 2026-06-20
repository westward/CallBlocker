package ua.cv.westward.blocker.model.stats;

/** A single entry in the "Top offenders" list on the Stats screen. */
public class TopOffender {
    public final String phoneNumber;
    public final long   blockedCount;

    public TopOffender( String phoneNumber, long blockedCount ) {
        this.phoneNumber  = phoneNumber;
        this.blockedCount = blockedCount;
    }
}

