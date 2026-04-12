package ua.cv.westward.smscallblocker.ui.base;

import androidx.annotation.NonNull;

import java.util.Optional;

/**
 * A navigation trigger which can be set, and always drops when taken.
 * <p>
 * Created by Vladimir Kuts on 16.12.2025.
 */
public class NavTrigger<T extends Enum<T>> {

    private T where;
    private Object payload;

    /**
     * Creates an empty NavTrigger.
     */
    public NavTrigger() {
        // no-op
    }

    /**
     * Copy constructor.
     * @param other The NavTrigger to copy from.
     */
    public NavTrigger( @NonNull NavTrigger<T> other ) {
        where = other.where;
        payload = other.payload;
    }

    /**
     * Gets the current navigation target. If a target is present, it is returned and cleared.
     * @return An Optional containing the Target if present, otherwise empty.
     */
    @NonNull
    public Optional<NavTarget<T>> getTarget() {
        if( where != null ) {
            final NavTarget<T> v = new NavTarget<>( where, payload );
            where = null;
            payload = null;
            return Optional.of( v );
        }
        return Optional.empty();
    }

    /**
     * Sets the navigation target to the specified value.
     * @param where The target to set.
     */
    public void setTarget( @NonNull T where ) {
        this.where = where;
        this.payload = null;
    }

    public void setTarget( @NonNull T where, @NonNull Object payload ) {
        this.where = where;
        this.payload = payload;
    }
}
