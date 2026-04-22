package ua.cv.westward.blocker.ui.base;

import android.net.Uri;
import android.os.ParcelFileDescriptor;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.jakewharton.rxrelay2.PublishRelay;

import java.io.FileNotFoundException;
import java.util.Set;

import dagger.hilt.android.EntryPointAccessors;
import io.reactivex.Observable;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;
import timber.log.Timber;
import ua.cv.westward.blocker.BlockerApplication;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.di.BaseViewModelEntryPoint;
import ua.cv.westward.blocker.model.ui.PopupMessage;
import ua.cv.westward.blocker.model.ui.UIEvent;

/**
 * A base view model, containing a business logic that is common to all view-models.
 * The class is responsive to manage the RxJava subscriptions created by this ViewModel.
 * <p>
 * Created by Vladimir Kuts on 21.03.2026.
 */
public abstract class BaseViewModel<S extends ViewModelState, B extends ViewModelState.Builder> extends ViewModel {

    private final MutableLiveData<S> uiState = new MutableLiveData<>();
    private final PublishRelay<UIEvent> uiEventsRelay = PublishRelay.create();
    private final CompositeDisposable compositeDisposable = new CompositeDisposable();
    private final ContextHelper contextHelper = EntryPointAccessors
        .fromApplication( BlockerApplication.getInstance(), BaseViewModelEntryPoint.class )
        .contextHelper();
    private final Set<Integer> suppressedUIEvents = contextHelper.getSuppressedUIEvents();

    @Override
    protected void onCleared() {
        compositeDisposable.clear();
        super.onCleared();
    }

    /**
     * Adds a RxJava subscription to be managed by this ViewModel.
     * @param disposable The disposable subscription to add.
     */
    protected void addSubscription( @NonNull Disposable disposable ) {
        compositeDisposable.add( disposable );
    }

    /**
     * Adds multiple RxJava subscriptions to be managed by this ViewModel.
     * @param disposables The disposable subscriptions to add.
     */
    @SuppressWarnings("unused")
    protected void addSubscriptions( @NonNull Disposable... disposables ) {
        compositeDisposable.addAll( disposables );
    }

    /**
     * Creates the initial UI state for this ViewModel.
     * This method is called when the UI state is accessed for the first time and is not initialized yet.
     * @return The builder for the initial UI state.
     */
    protected abstract B buildInitialState();

    /**
     * Returns the human-readable name of an action given its resource ID, used for logging purposes.
     * @param actionId The resource ID of the action to get the name for.
     */
    @NonNull
    protected String getActionName( int actionId ) {
        return contextHelper.getResourceName( actionId );
    }

    /**
     * Returns the log tag for this ViewModel, used in Timber logging.
     */
    @NonNull
    protected abstract String getTag();

    /**
     * Returns a string from the application's resources given its resource ID.
     * @param resId The resource ID of the string to retrieve.
     */
    @NonNull
    protected String getString( @StringRes int resId ) {
        return contextHelper.getString( resId );
    }

    /**
     * Returns a flow of UI events that can be observed by the UI layer.
     * Each emitted event is automatically logged via Timber before reaching the subscriber.
     * @return The RxJava flow of UI events.
     */
    @NonNull
    protected Observable<UIEvent> getUIEvents() {
        return uiEventsRelay
            .doOnNext( event -> {
                // Suppress logging for specific UI events.
                if( suppressedUIEvents.contains( event.getId() )) return;
                // Log the event ID and payload (if present).
                // The payload toString() method should be implemented to provide meaningful information for logging.
                final String action = getActionName( event.getId() );
                final Object payload = event.getRawPayload();
                if( payload == null ) {
                    Timber.tag( getTag() ).d( "%s", action );
                } else {
                    Timber.tag( getTag() ).d( "%s %s", action, payload );
                }
            });
    }

    /**
     * Returns the current UI state that can be observed by the UI layer.
     * If the state is not initialized yet, it will be created using the {@link #buildInitialState()} method.
     * @return The LiveData of the UI state.
     */
    @NonNull
    public LiveData<S> getUIState() {
        if( uiState.getValue() == null ) {
            //noinspection unchecked
            uiState.setValue( (S) buildInitialState().build() );
        }
        return uiState;
    }

    /**
     * Opens a file descriptor for the given URI using the ContextHelper.
     * @param uri The URI of the file to open.
     * @return The ParcelFileDescriptor for the opened file.
     */
    @NonNull
    protected ParcelFileDescriptor openFileDescriptor( @NonNull Uri uri ) throws FileNotFoundException {
        return contextHelper.openFileDescriptor( uri );
    }

    /**
     * Creates a PopupMessage with the text from the given string resource ID and the error background color.
     * @param msgId The string resource ID for the message text.
     * @return The created PopupMessage with error styling.
     */
    @NonNull
    protected PopupMessage makeErrorMessage( @StringRes int msgId ) {
        final PopupMessage message = new PopupMessage( contextHelper.getString( msgId ));
        message.setColor( R.color.snackbar_error );
        return message;
    }

    /**
     * Creates a PopupMessage with the text from the given string resource ID and default background color.
     * @param msgId The string resource ID for the message text.
     * @return The created PopupMessage with default styling.
     */
    @NonNull
    protected PopupMessage makePopupMessage( @StringRes int msgId ) {
        return new PopupMessage( contextHelper.getString( msgId ));
    }

    /**
     * Creates a PopupMessage with the text from the given string resource ID formatted with
     * the provided arguments and default background color.
     * @param msgId The string resource ID for the message text.
     * @param formatArgs The arguments to format the string resource with.
     * @return The created PopupMessage with default styling.
     */
    @NonNull
    protected PopupMessage makePopupMessage( @StringRes int msgId, Object... formatArgs ) {
        return new PopupMessage( contextHelper.getString( msgId, formatArgs ));
    }

    /**
     * Posts a UI event without payload.
     * @param eventId The event identifier.
     */
    public void post( int eventId ) {
        uiEventsRelay.accept( new UIEvent( eventId ));
    }

    /**
     * Posts a UI event with payload.
     * @param eventId The event identifier.
     * @param payload The event payload.
     * @param <T> The type of the event payload.
     */
    public <T> void post( int eventId, @NonNull T payload ) {
        uiEventsRelay.accept( new UIEvent( eventId, payload ));
    }

    /**
     * Updates the current UI state with a new state.
     * @param state The new UI state to set.
     */
    protected void setState( @NonNull S state ) {
        uiState.setValue( state );
    }

    /**
     * Creates a builder for the current UI state.
     * If the state is not initialized yet, it will be created using the {@link #buildInitialState()} method.
     * @return The builder for the current UI state.
     */
    protected B stateBuilder() {
        final S state = uiState.getValue();
        //noinspection unchecked
        return state == null ? buildInitialState() : (B) state.newBuilder();
    }
}
