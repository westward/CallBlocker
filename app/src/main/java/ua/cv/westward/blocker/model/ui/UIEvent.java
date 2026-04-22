package ua.cv.westward.blocker.model.ui;

import static java.lang.Math.abs;

import androidx.annotation.NonNull;

import java.util.Objects;
import java.util.Optional;

import io.reactivex.Single;

/**
 * A View to business logic event.
 * Provides view events like clicks, short and long taps, etc. to business logic handler.
 * The event may have an optional payload object <T>.
 * <p>
 * Created by Vladimir Kuts on 21.03.2026.
 */
public class UIEvent {

    private final int id;
    private final Object payload;
    private final Class<?> payloadType;
    private final long timestamp = System.currentTimeMillis();

    /**
     * Constructor, creates a new UI event.
     * @param id The action ID, typically it's an Android widget ID.
     */
    public UIEvent( int id ) {
        this( id, null );
    }

    /**
     * Constructor, creates a new UI event.
     * @param id The action ID, typically it's an Android widget ID.
     * @param payload The payload object attached to this event.
     */
    public <T> UIEvent( int id, T payload ) {
        this.id = id;
        this.payload = payload;
        this.payloadType = payload != null ? payload.getClass() : null;
    }

    /**
     * Returns the action ID of this event.
     * @return The action ID, typically it's an Android widget ID.
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the payload object of this event, if any.
     * @param type The expected class of the payload object, used for type-checking.
     * @return The payload object if it exists and is of the expected type, otherwise null.
     * @throws ClassCastException if the payload exists but is not of the expected type.
     */
    public <T> T getPayload( @NonNull Class<T> type ) {
        if( payload == null ) {
            return null;
        }
        if( type.isAssignableFrom( payloadType )) {
            return type.cast( payload );
        } else {
            throw new ClassCastException( "Payload is not of type " + type.getName() );
        }
    }

    @NonNull
    public <T> Single<T> getPayloadSingle( @NonNull Class<T> type ) {
        return Single.fromCallable( () -> getPayload( type ));
    }

    public <T> Optional<T> getPayloadUnchecked() {
        //noinspection unchecked
        return payload != null ? Optional.of( (T) payload ) : Optional.empty();
    }

    /* Support for distinctUntilChanged */

    @Override
    public boolean equals( Object o ) {
        if( o == null || getClass() != o.getClass() ) return false;
        UIEvent other = (UIEvent) o;
        return id == other.id
            && Objects.equals( payload, other.payload )
            // Consider events equal if they occur within 100ms of each other
            && abs(timestamp - other.timestamp ) < 100;
    }

    @Override
    public int hashCode() {
        return Objects.hash( id, payload );
    }
}
