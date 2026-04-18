package ua.cv.westward.smscallblocker.ui.base;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.jakewharton.rxrelay2.PublishRelay;

import dagger.hilt.android.EntryPointAccessors;
import io.reactivex.Observable;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;
import timber.log.Timber;
import ua.cv.westward.smscallblocker.BlockerApplication;
import ua.cv.westward.smscallblocker.di.BaseViewModelEntryPoint;
import ua.cv.westward.smscallblocker.model.ui.UIEvent;

/**
 * A base view model, containing a business logic that is common to all view-models.
 * The class is responsive to manage the RxJava subscriptions created by this ViewModel.
 * <p>
 * Created by Vladimir Kuts on 21.03.2026.
 */
public abstract class BaseViewModel<S extends ViewModelState, B extends ViewModelState.Builder> extends ViewModel {

    private static final String UIEVENT = "UIEvent";

    private final MutableLiveData<S> uiState = new MutableLiveData<>();
    private final PublishRelay<UIEvent> uiEventsRelay = PublishRelay.create();
    private final CompositeDisposable compositeDisposable = new CompositeDisposable();
    private final ContextHelper contextHelper = EntryPointAccessors
        .fromApplication( BlockerApplication.getInstance(), BaseViewModelEntryPoint.class )
        .contextHelper();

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
     * Creates the initial UI state for this ViewModel.
     * This method is called when the UI state is accessed for the first time and is not initialized yet.
     * @return The builder for the initial UI state.
     */
    protected abstract B makeInitialState();

    /**
     * Returns the current UI state that can be observed by the UI layer.
     * If the state is not initialized yet, it will be created using the {@link #makeInitialState()} method.
     * @return The LiveData of the UI state.
     */
    @NonNull
    public LiveData<S> getUIState() {
        if( uiState.getValue() == null ) {
            //noinspection unchecked
            uiState.setValue( (S) makeInitialState().build() );
        }
        return uiState;
    }

    /**
     * Returns a flow of UI events that can be observed by the UI layer.
     * Each emitted event is automatically logged via Timber before reaching the subscriber.
     * @return The RxJava flow of UI events.
     */
    @NonNull
    protected Observable<UIEvent> getUIEvents() {
        return uiEventsRelay.doOnNext( event -> {
            final String action = contextHelper.getResourceName( event.getId() );
            event.getPayloadUnchecked().ifPresentOrElse(
                o -> Timber.tag( UIEVENT ).d( "%s %s", action, o ),
                () -> Timber.tag( UIEVENT ).d( "%s", action )
            );
        });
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
     * If the state is not initialized yet, it will be created using the {@link #makeInitialState()} method.
     * @return The builder for the current UI state.
     */
    protected B stateBuilder() {
        final S state = uiState.getValue();
        //noinspection unchecked
        return state == null ? makeInitialState() : (B) state.newBuilder();
    }
}
