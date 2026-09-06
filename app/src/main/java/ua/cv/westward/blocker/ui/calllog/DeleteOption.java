package ua.cv.westward.blocker.ui.calllog;

import androidx.annotation.NonNull;

/**
 * One selectable row of the call log delete dialog: a range, the exact cutoff that was
 * computed for it, and how many calls fall below that cutoff.
 * <p>
 * The cutoff is carried rather than recomputed so the count shown to the user and the
 * rows actually deleted describe the same set, even if the dialog is open across a
 * midnight or month boundary.
 */
public final class DeleteOption {

    @NonNull public final DeleteRange range;
    public final long cutoff;
    public final int count;

    public DeleteOption( @NonNull DeleteRange range, long cutoff, int count ) {
        this.range  = range;
        this.cutoff = cutoff;
        this.count  = count;
    }

    @NonNull
    @Override
    public String toString() {
        return range.name() + "(" + count + ")";
    }
}
