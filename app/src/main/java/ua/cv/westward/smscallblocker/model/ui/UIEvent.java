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
     * @param payloadType The class of the payload object, used for type-checking when retrieving the payload.
     */
    public <T> UIEvent( int id, T payload, Class<T> payloadType ) {
        this.id = id;
        this.payload = payload;
        this.payloadType = payloadType;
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
