package ua.cv.westward.smscallblocker.ui.main;

import static ua.cv.westward.smscallblocker.ui.main.MainActivity.TAG;

import androidx.annotation.NonNull;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.model.ui.UIEvent;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;
import ua.cv.westward.smscallblocker.ui.base.BaseViewModel;
import ua.cv.westward.smscallblocker.utils.Utils;

@HiltViewModel
public class MainViewModel extends BaseViewModel<MainState, MainState.Builder> {

    @Inject
    public MainViewModel( @NonNull BlockerRepository repository ) {
        addSubscription( repository.getUnreadSmsCount()
            .observeOn( AndroidSchedulers.mainThread() )
            .doOnNext( count -> updateState( builder -> builder.unreadSmsCount( count )))
            .ignoreElements()
            .onErrorComplete( ex -> {
                Utils.logError( TAG, "Failed to handle unread SMS count", ex );
                return true;
            })
            .subscribe() );

        addSubscription( getUIEvents()
//            .throttleFirst( 100, TimeUnit.MILLISECONDS )
//            .observeOn( AndroidSchedulers.mainThread() )
            .concatMapCompletable( uiEvent -> handleUIEvent( uiEvent )
                .onErrorComplete( ex -> {
                    Utils.logError( MainActivity.TAG, "Failed to handle UIEvent", ex );
                    return true;
                })
            )
            .subscribe() );

    }

    @NonNull
    @Override
    protected MainState.Builder getInitialStateBuilder() {
        return new MainState.Builder();
    }

    /* Internal */

    private Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        if( id == R.id.action_selection_toggle ) {
            return Completable.fromAction( () -> updateState( builder -> {
                final boolean hasSelection = uiEvent.getPayload( Boolean.class );
                builder.selectionModeActive( hasSelection );
            }));
        }
        return Completable.complete();
    }
}

