package ua.cv.westward.blocker.ui.base;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.PluralsRes;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.jakewharton.rxrelay2.PublishRelay;

import java.util.Set;
import java.util.function.Function;

import dagger.hilt.android.EntryPointAccessors;
import io.reactivex.Completable;
import io.reactivex.Observable;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;
import timber.log.Timber;
import ua.cv.westward.blocker.BlockerApplication;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.di.BaseViewModelEntryPoint;
import ua.cv.westward.blocker.model.ui.PopupMessage;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.utils.Utils;

/**
 * A base view model, containing a business logic that is common to all view-models.
 * The class is responsive to manage the RxJava subscriptions created by this ViewModel.
 * <p>
 * Created by Vladimir Kuts on 21.03.2026.
 */
public abstract class BaseViewModel<S extends ViewModelState, B extends ViewModelState.Builder<B, S>> extends ViewModel {

    private final MutableLiveData<S> uiState = new MutableLiveData<>();
    private final PublishRelay<UIEvent> uiEventsRelay = PublishRelay.create();
    private final CompositeDisposable compositeDisposable = new CompositeDisposable();
    private final ContextHelper contextHelper = EntryPointAccessors
        .fromApplication( BlockerApplication.getInstance(), BaseViewModelEntryPoint.class )
        .contextHelper();
    private final Set<Integer> suppressedUIEvents = contextHelper.getSuppressedUIEvents();
    private final Set<Integer> repeatableUIEvents = contextHelper.getRepeatableUIEvents();

    public BaseViewModel() {
        addSubscription( getUIEvents()
            // Drop an event identical to the previous one, unless its action is repeatable.
            .distinctUntilChanged( ( previous, current ) ->
                previous.equals( current ) && !repeatableUIEvents.contains( current.getId() ))
            .concatMapCompletable( uiEvent -> handleUIEvent( uiEvent )
                .onErrorComplete( ex -> handleUIError( uiEvent, ex )))
            .subscribe() );
    }

    @Override
    protected void onCleared() {
        compositeDisposable.clear();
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
            uiState.setValue( buildInitialState().build() );
        }
        return uiState;
    }

    @NonNull
    public S getUIStateValue() {
        final S value = uiState.getValue();
        return value != null ? value : buildInitialState().build();
    }

    @NonNull
    protected <T> T getWithContext( @NonNull Function<Context, T> provider ) {
        return contextHelper.getWithContext( provider );
    }

    protected abstract Completable handleUIEvent( @NonNull UIEvent uiEvent );

    private boolean handleUIError( @NonNull UIEvent event, @NonNull Throwable ex ) {
        Utils.logError( getTag(), "Failed to handle %s", ex, getActionName( event.getId() ));
        setState( stateBuilder()
            .popupMessage( makePopupMessage( R.string.ui_event_failed ))
            .build() );
        return true;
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
     * Creates a PopupMessage from a plurals resource, selecting the form for {@code quantity}.
     * @param msgId The plurals resource ID for the message text.
     * @param quantity The count used to pick the plural form.
     * @param formatArgs The arguments to format the resolved string with.
     * @return The created PopupMessage with default styling.
     */
    @NonNull
    protected PopupMessage makePluralMessage( @PluralsRes int msgId, int quantity, Object... formatArgs ) {
        return new PopupMessage( contextHelper.getQuantityString( msgId, quantity, formatArgs ));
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
     * Returns the current UI state value.
     * If the state is not set yet, an IllegalStateException is thrown.
     */
    @NonNull
    protected S requireState() {
        final S state = getUIState().getValue();
        if( state == null ) {
            throw new IllegalStateException( "State is not set yet" );
        }
        return state;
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
