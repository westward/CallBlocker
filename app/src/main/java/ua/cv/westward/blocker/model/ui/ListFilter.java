package ua.cv.westward.blocker.model.ui;

/**
 * Which entries a list screen shows. Persisted per screen by {@link #name()}.
 * <p>
 * Deliberately free of Android imports so the filtering logic beside it stays unit testable.
 */
public enum ListFilter {

    ALL,
    ALLOWED,
    BLOCKED;

    /**
     * Resolves a stored setting value. Returns {@link #ALL} for null, empty, or any value this
     * version does not recognise, so a hand-edited preference or one written by a future
     * version degrades to "show everything" rather than throwing.
     */
    public static ListFilter fromName( String name ) {
        if( name != null ) {
            for( ListFilter filter : values() ) {
                if( filter.name().equals( name )) return filter;
            }
        }
        return ALL;
    }
}
