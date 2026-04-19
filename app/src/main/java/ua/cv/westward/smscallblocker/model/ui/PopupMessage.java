package ua.cv.westward.smscallblocker.model.ui;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class PopupMessage {

    private final String text;
    private int backgroundColor;
    private String actionText;
    private Runnable actionCallback;

    public PopupMessage( @NonNull String text ) {
        this.text = text;
    }

    /* Getters */

    @NonNull
    public String getText() {
        return text;
    }

    @ColorRes
    public int getColor() {
        return backgroundColor;
    }

    @Nullable
    public String getActionText() {
        return actionText;
    }

    @Nullable
    public Runnable getActionCallback() {
        return actionCallback;
    }

    /* Setters */

    @NonNull
    public PopupMessage setColor( @ColorRes int backgroundColor ) {
        this.backgroundColor = backgroundColor;
        return this;
    }

    @NonNull
    public PopupMessage setActionText( @Nullable String actionText ) {
        this.actionText = actionText;
        return this;
    }

    @NonNull
    public PopupMessage setActionCallback( @NonNull Runnable actionCallback ) {
        this.actionCallback = actionCallback;
        return this;
    }
}
