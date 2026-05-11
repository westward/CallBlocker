package ua.cv.westward.blocker.model.stats;

/** Raw DB projection returned by bar-chart bucket queries in BlockEventDao. */
public class BucketRow {
    public long bucket;    // e.g. hours-since-epoch / days-since-epoch / year*12+month
    public int  blocked;
    public int  passed;
}

