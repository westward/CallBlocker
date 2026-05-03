package ua.cv.westward.blocker.ui.base;

import androidx.annotation.NonNull;

import ua.cv.westward.blocker.model.ui.PopupMessage;

/**
 * Abstract screen ViewModel state class, representing the current state of the UI.
 * Concrete implementations will define specific fields and logic for each screen.
 * The state is immutable and can only be created via the Builder.
 * Implementors must make all fields final.
 * <p>
 * Created by Vladimir Kuts on 21.03.2026.
 */
public abstract class ViewModelState {

    @NonNull public final MessageTrigger messageTrigger;

    protected ViewModelState( @NonNull Builder<?, ?> builder ) {
        messageTrigger = builder.messageTrigger;
    }

    public abstract Builder<?, ?> newBuilder();

    /* Builder */

    public abstract static class Builder<T extends Builder<T, S>, S extends ViewModelState> {

        private final MessageTrigger messageTrigger;

        public Builder() {
            messageTrigger = new MessageTrigger();
        }

        protected Builder( @NonNull ViewModelState state ) {
            messageTrigger = new MessageTrigger( state.messageTrigger );
        }

        @NonNull
        public abstract S build();

        @NonNull
        public T popupMessage( @NonNull PopupMessage message ) {
            messageTrigger.setMessage( message );
            //noinspection unchecked
            return (T) this;
        }
    }
}
