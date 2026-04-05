package ua.cv.westward.smscallblocker.ui.main;

import static ua.cv.westward.smscallblocker.ui.main.MainActivity.TAG;

import androidx.annotation.NonNull;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.android.schedulers.AndroidSchedulers;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;
import ua.cv.westward.smscallblocker.ui.BaseViewModel;
import ua.cv.westward.smscallblocker.utils.Utils;

@HiltViewModel
public class MainViewModel extends BaseViewModel<MainState, MainState.Builder> {

    @Inject
    public MainViewModel( BlockerRepository repository ) {
        addSubscription( repository.getUnreadSmsCount()
            .observeOn( AndroidSchedulers.mainThread() )
            .doOnNext( count -> updateState( builder -> builder.unreadSmsCount( count )))
            .ignoreElements()
            .onErrorComplete( ex -> {
                Utils.logError( TAG, "Failed to handle unread SMS count", ex );
                return true;
            })
            .subscribe() );
    }

    @NonNull
    @Override
    protected MainState.Builder getInitialStateBuilder() {
        return new MainState.Builder();
    }
}

