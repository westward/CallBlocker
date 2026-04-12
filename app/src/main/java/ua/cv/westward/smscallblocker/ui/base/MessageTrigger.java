package ua.cv.westward.smscallblocker.ui.base;

import androidx.annotation.NonNull;

import java.util.Optional;

import ua.cv.westward.smscallblocker.model.ui.PopupMessage;

/**
 * A text message trigger which can be set, and always drops when taken.
 * Even if the value is set, it's valid only during the specified expiration time.
 * <p>
 * Created by Vladimir Kuts on 16.12.2025.
 */
public class MessageTrigger {

    private static final long EXPIRATION_TIME = 1000;
    private long ts;
    private PopupMessage message;

    /**
     * Creates an empty MessageTrigger.
     */
    public MessageTrigger() {
        // no-op
    }

    /**
     * Copy constructor.
     * @param other The other MessageTrigger to copy from.
     */
    public MessageTrigger( @NonNull MessageTrigger other ) {
        ts = other.ts;
        message = other.message;
    }

    /**
     * Gets the current message if present and not expired. If a message is present, it is returned and cleared.
     * @return An Optional containing the TextMessage if present and valid, otherwise empty.
     */
    @NonNull
    public Optional<PopupMessage> getMessage() {
        final long now = System.currentTimeMillis();
        if( message != null && (now - ts) < EXPIRATION_TIME ) {
            final PopupMessage m = message;
            message = null;
            return Optional.of( m );
        }
        return Optional.empty();
    }

    /**
     * Sets the message.
     */
    public void setMessage( @NonNull PopupMessage message ) {
        ts = System.currentTimeMillis();
        this.message = message;
    }
}
