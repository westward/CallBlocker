package ua.cv.westward.smscallblocker.model.ui;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class PopupMessage {

    @NonNull
    public static PopupMessage create( @NonNull String text ) {
        return new Builder().text( text ).build();
    }

    @NonNull
    public static PopupMessage create( @NonNull String text, @ColorRes int backgroundColor ) {
        return new Builder().text( text ).backgroundColor( backgroundColor ).build();
    }

    private final String text;
    private final int backgroundColor;
    private final int actionId;
    private final String actionText;
    private final Object payload;
    private final Class<?> payloadType;

    private PopupMessage( @NonNull Builder builder ) {
        this.text = builder.text;
        this.backgroundColor = builder.backgroundColor;
        this.actionId = builder.actionId;
        this.actionText = builder.actionText;
        this.payload = builder.payload;
        this.payloadType = builder.payloadType;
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
        if( payloadType != null && !type.equals( payloadType )) {
            throw new ClassCastException( "Payload is not of type " + type.getName() );
        }
        return type.cast( payload );
    }

    public <T> T getPayloadUnchecked() {
        //noinspection unchecked
        return (T) payload;
    }

    /* Builder */

    public static class Builder {
        private String text;
        private int backgroundColor;
        private int actionId;
        private String actionText;
        private Object payload;
        private Class<?> payloadType;

        public PopupMessage build() {
            return new PopupMessage( this );
        }

        public Builder text( @NonNull String text ) {
            this.text = text;
            return this;
        }

        public Builder backgroundColor( @ColorRes int colorId ) {
            this.backgroundColor = colorId;
            return this;
        }

        public Builder action( int actionId, @NonNull String actionText ) {
            this.actionId = actionId;
            this.actionText = actionText;
            return this;
        }

        public <T> Builder payload( @NonNull T payload ) {
            this.payload = payload;
            this.payloadType = payload.getClass();
            return this;
        }
    }
}
