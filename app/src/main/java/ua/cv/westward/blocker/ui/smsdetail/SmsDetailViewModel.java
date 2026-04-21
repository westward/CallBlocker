package ua.cv.westward.blocker.ui.smsdetail;

import static com.google.android.material.listitem.ListItemLayout.POSITION_FIRST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_LAST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_MIDDLE;
import static com.google.android.material.listitem.ListItemLayout.POSITION_SINGLE;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.persistence.repository.BlockerRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.ui.smslist.SmsListItem;

@HiltViewModel
public class SmsDetailViewModel extends BaseViewModel<SmsDetailState, SmsDetailState.Builder> {

    static final String TAG = "SmsDetailScreen";

    /** Navigation argument key — must match the argument name in nav_graph.xml. */
    static final String ARG_SENDER = "sender";

    private final LiveData<List<SmsListItem>> smsLiveData;

    @Inject
    public SmsDetailViewModel( @NonNull BlockerRepository repository,
                               @NonNull SavedStateHandle savedStateHandle ) {
        final String sender = savedStateHandle.get( ARG_SENDER );
        smsLiveData = Transformations.map(
            repository.getSmsBySenderLive( sender != null ? sender : "" ),
            SmsDetailViewModel::transformToListItems
        );
    }

    @NonNull
    @Override
    protected SmsDetailState.Builder buildInitialState() {
        return new SmsDetailState.Builder();
    }

    @NonNull
    @Override
    protected String getTag() {
        return TAG;
    }

    @NonNull
    public LiveData<List<SmsListItem>> getSmsLiveData() {
        return smsLiveData;
    }

    // ================================================================
    // region Mapper

    @NonNull
    private static List<SmsListItem> transformToListItems( @NonNull List<SmsEntity> messages ) {
        final int size = messages.size();
        final List<SmsListItem> result = new ArrayList<>( size );
        for( int i = 0; i < size; i++ ) {
            final int position;
            if( size == 1 )          position = POSITION_SINGLE;
            else if( i == 0 )        position = POSITION_FIRST;
            else if( i == size - 1 ) position = POSITION_LAST;
            else                     position = POSITION_MIDDLE;
            result.add( new SmsListItem( messages.get( i ), position ));
        }
        return result;
    }

    // endregion
}

