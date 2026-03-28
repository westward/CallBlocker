package ua.cv.westward.smscallblocker.model.ui;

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

    /**
     * Constructor, creates a new UI event.
     * @param id The action ID, typically it's an Android widget ID.
     */
    public UIEvent( int id ) {
        this( id, null, null );
    }

    /**
     * Constructor, creates a new UI event.
     * @param id The action ID, typically it's an Android widget ID.
     * @param payload The payload object attached to this event.
     */
    public <T> UIEvent( int id, T payload, Class<T> payloadType ) {
        this.id = id;
        this.payload = payload;
        this.payloadType = payloadType;
    }

    public int getId() {
        return id;
    }

    public <T> T getPayload( Class<T> type ) {
        if( payload == null ) {
            return null;
        }
        if( payloadType != null && !type.equals( payloadType )) {
            throw new ClassCastException( "Payload is not of type " + type.getName() );
        }
        return type.cast( payload );
    }
}
