package ua.cv.westward.smscallblocker.ui.base;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Optional;

/**
 * Created by Vladimir Kuts on 12.04.2026.
 */
public class NavTarget<T extends Enum<T>> {

    private final T where;
    private final Object payload;

    public NavTarget( @NonNull T where, @Nullable Object payload ) {
        this.where = where;
        this.payload = payload;
    }

    @NonNull
    public T where() {
        return where;
    }

    @NonNull
    public <V> Optional<V> payload() {
        //noinspection unchecked
        return payload != null ? Optional.of( (V) payload ) : Optional.empty();
    }
}
