package ua.cv.westward.smscallblocker.ui.base;

import androidx.annotation.NonNull;

/**
 * Abstract screen ViewModel state class, representing the current state of the UI.
 * Concrete implementations will define specific fields and logic for each screen.
 * The state is immutable and can only be created via the Builder.
 * Implementors must make all fields final.
 * <p>
 * Created by Vladimir Kuts on 21.03.2026.
 */
public abstract class ViewModelState {

    public abstract Builder newBuilder();

    /* Builder */

    public abstract static class Builder {

        @NonNull
        protected abstract ViewModelState build();
    }
}
