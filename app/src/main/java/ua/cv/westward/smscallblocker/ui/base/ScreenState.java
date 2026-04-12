package ua.cv.westward.smscallblocker.ui.base;

import androidx.annotation.NonNull;

/**
 * Abstract screen MVVM state class, representing the current state of the UI.
 * Concrete implementations will define specific fields and logic for each screen.
 * The state is immutable and can only be created via the Builder.
 * Implementors must make all fields final.
 * <p>
 * Created by Vladimir Kuts on 21.03.2026.
 */
public abstract class ScreenState<B extends ScreenState.Builder<B>> {

    public abstract B newBuilder();

    /* Builder */

    public abstract static class Builder<B extends Builder<B>> {

        @NonNull
        protected abstract ScreenState<B> build();
    }
}
