package ua.cv.westward.smscallblocker.model.ui;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class PopupMessage {

    private final String text;
    private int backgroundColor;
    private int actionId;
    private String actionText;
    private Object payload;
    private Class<?> payloadType;

    public PopupMessage( @NonNull String text ) {
        this.text = text;
    }

    @NonNull
    public String getText() {
        return text;
    }

    @ColorRes
    public int getBackgroundColor() {
        return backgroundColor;
    }

    public int getActionId() {
        return actionId;
    }

    @Nullable
    public String getActionText() {
        return actionText;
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
        if( payloadType != null && !type.equals( payloadType ) ) {
            throw new ClassCastException( "Payload is not of type " + type.getName() );
        }
        return type.cast( payload );
    }

    public <T> T getPayloadUnchecked() {
        //noinspection unchecked
        return (T) payload;
    }

    public void setBackgroundColor( @ColorRes int backgroundColor ) {
        this.backgroundColor = backgroundColor;
    }

    @NonNull
    public PopupMessage setActionId( int actionId ) {
        this.actionId = actionId;
        return this;
    }

    @NonNull
    public PopupMessage setActionText( @Nullable String actionText ) {
        this.actionText = actionText;
        return this;
    }

    @NonNull
    public <T> PopupMessage setPayload( @NonNull T payload ) {
        this.payload = payload;
        this.payloadType = payload.getClass();
        return this;
    }
}
