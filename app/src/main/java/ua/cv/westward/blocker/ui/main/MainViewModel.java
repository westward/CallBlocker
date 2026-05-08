package ua.cv.westward.blocker.ui.main;

import androidx.annotation.NonNull;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.Utils;

@HiltViewModel
public class MainViewModel extends BaseViewModel<MainState, MainState.Builder> {

    private static final String TAG = MainActivity.TAG;

    @Inject
    public MainViewModel( @NonNull SmsRepository repository ) {
        addSubscription( handleUnreadSmsCount( repository ).subscribe() );
    }

    @NonNull
    @Override
    protected MainState.Builder buildInitialState() {
        return new MainState.Builder();
    }

    @NonNull
    @Override
    protected String getTag() {
        return TAG;
    }

    /* Internal */

    @Override
    protected Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        if( id == R.id.action_selection_started ) {
            return Completable.fromAction( () -> setState( stateBuilder()
                .selectionModeActive( true )
                .build() ) );
        }
        else if( id == R.id.action_selection_done ) {
            return Completable.fromAction( () -> setState( stateBuilder()
                .selectionModeActive( false )
                .build() ) );
        }
        return Completable.complete();
    }

    private Completable handleUnreadSmsCount( @NonNull SmsRepository repository ) {
        return repository.getUnreadCount()
            .observeOn( AndroidSchedulers.mainThread() )
            .filter( count -> requireState().unreadSmsCount != count )
            .doOnNext( count -> setState( stateBuilder()
                .unreadSmsCount( count )
                .build() ) )
            .ignoreElements()
            .onErrorComplete( ex -> {
                Utils.logError( TAG, "Failed to handle unread SMS count", ex );
                return true;
            });
    }
}

