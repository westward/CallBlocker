package ua.cv.westward.blocker.ui.base;

import androidx.annotation.NonNull;

import java.util.List;

/**
 * One list emission together with the reason it may be empty.
 * <p>
 * The two flags travel as a single value on purpose: a separate {@code LiveData<Boolean>}
 * written beside the list can describe a different emission once an {@code observeOn} buffers
 * between the producer and the delivery, which shows up as the wrong empty-view text.
 *
 * @param <T> The type of the list items.
 */
public class FilteredList<T> {

    /** The items to display, already filtered. */
    @NonNull public final List<T> items;
    /** True when the unfiltered list had entries but none of them survived the filter. */
    public final boolean emptyDueToFilter;

    public FilteredList( @NonNull List<T> items, boolean emptyDueToFilter ) {
        this.items = items;
        this.emptyDueToFilter = emptyDueToFilter;
    }

    /** An empty list that is empty for some reason other than the filter. */
    @NonNull
    public static <T> FilteredList<T> empty() {
        return new FilteredList<>( List.of(), false );
    }
}
