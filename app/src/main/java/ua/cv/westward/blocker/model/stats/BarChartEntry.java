package ua.cv.westward.blocker.model.stats;

/** One column group on the Stats bar chart — represents a single time bucket. */
public class BarChartEntry {
    public final String label;    // e.g. "14:00", "Mon", "15", "Jan"
    public final int    blocked;
    public final int    passed;

    public BarChartEntry( String label, int blocked, int passed ) {
        this.label   = label;
        this.blocked = blocked;
        this.passed  = passed;
    }
}

