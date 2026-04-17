package ua.cv.westward.smscallblocker.ui.base;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.jakewharton.rxrelay2.PublishRelay;

import java.util.function.Consumer;

import io.reactivex.Completable;
import io.reactivex.Observable;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;
import ua.cv.westward.smscallblocker.model.ui.UIEvent;

/**
 * A base view model, containing a business logic that is common to all view-models.
 * The class is responsive to manage the RxJava subscriptions created by this ViewModel.
 * <p>
 * Created by Vladimir Kuts on 21.03.2026.
 */
public abstract class BaseViewModel<S extends ScreenState<B>, B extends ScreenState.Builder<B>> extends ViewModel {

    private final MutableLiveData<S> uiState = new MutableLiveData<>();
    private final PublishRelay<UIEvent> uiEventsRelay = PublishRelay.create();
    private final CompositeDisposable compositeDisposable = new CompositeDisposable();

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
    protected void addSubscriptions( @NonNull Disposable... disposables ) {
        compositeDisposable.addAll( disposables );
    }

    /**
     * Makes a fresh new builder for the screen UI state.
     * @return The initial state builder.
     */
    @NonNull
    protected abstract B getInitialStateBuilder();

    /**
     * Returns the current UI state, or a new initial state if the current state is null.
     * @return The current UI state.
     */
    protected S getCurrentState() {
        S state = uiState.getValue();
        if( state == null ) {
            //noinspection unchecked
            state = (S) getInitialStateBuilder().build();
            uiState.setValue( state );
        }
        return state;
    }

    /**
     * Returns the current UI state that can be observed by the UI layer.
     * @return The LiveData of the UI state.
     */
    @NonNull
    public LiveData<S> getUIState() {
        if( uiState.getValue() == null ) {
            //noinspection unchecked
            uiState.setValue( (S) getInitialStateBuilder().build() );
        }
        return uiState;
    }

    /**
     * Returns a flow of UI events that can be observed by the UI layer.
     * @return The RxJava flow of UI events.
     */
    @NonNull
    protected Observable<UIEvent> getUIEvents() {
        return uiEventsRelay;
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
     * Sets the new state by applying the given consumer to the current state builder.
     * @param consumer A consumer that modifies the state builder.
     */
    @SuppressWarnings("unchecked")
    @MainThread
    protected void updateState( @NonNull Consumer<B> consumer ) {
        final S state = uiState.getValue();
        final B builder = state == null ? getInitialStateBuilder() : state.newBuilder();
        consumer.accept( builder );
        uiState.setValue( (S) builder.build() );
    }

    @MainThread
    protected Completable rxUpdateState( @NonNull Consumer<B> consumer ) {
        return Completable.fromAction( () -> updateState( consumer ));
    }
}
