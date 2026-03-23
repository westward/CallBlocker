package ua.cv.westward.smscallblocker.model.ui;

import java.util.Objects;

/**
 * A View to business logic event.
 * Provides view events like clicks, short and long taps, etc. to business logic handler.
 * The event may have an optional payload object <T>.
 * <p>
 * Created by Vladimir Kuts on 21.03.2026.
 */
public class UIEvent {

    public static final int SHORT_TAP = 1;
    public static final int LONG_TAP  = 2;

    private final int id;
    private final int tap;
    private final Object payload;

    /**
     * Constructor, creates a new UI event.
     * @param id The action ID, typically it's an Android widget ID.
     */
    public UIEvent( int id ) {
        this( id, SHORT_TAP, null );
    }

    /**
     * Constructor, creates a new UI event.
     * @param id The action ID, typically it's an Android widget ID.
     * @param payload The payload object attached to this event.
     */
    public <T> UIEvent( int id, T payload ) {
        this( id, SHORT_TAP, payload );
    }

    /**
     * Constructor, creates a new UI event.
     * @param id The action ID, typically it's an Android widget ID.
     * @param tap A short or long tap info.
     * @param payload The payload object attached to this event.
     */
    public <T> UIEvent( int id, int tap, T payload ) {
        this.id = id;
        this.tap = tap;
        this.payload = payload;
    }

    public int getId() {
        return id;
    }

    public int getTap() {
        return tap;
    }

    public <T> T getPayload() {
        //noinspection unchecked
        return (T) payload;
    }

    @Override
    public boolean equals( Object o ) {
        if( o == null || getClass() != o.getClass() ) return false;
        UIEvent uiEvent = (UIEvent) o;
        return id == uiEvent.id
            && tap == uiEvent.tap
            && Objects.equals( payload, uiEvent.payload );
    }

    @Override
    public int hashCode() {
        return Objects.hash( id, tap, payload );
    }
}
