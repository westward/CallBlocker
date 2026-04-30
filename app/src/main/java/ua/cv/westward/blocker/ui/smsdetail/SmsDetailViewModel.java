package ua.cv.westward.blocker.ui.smsdetail;

import static com.google.android.material.listitem.ListItemLayout.POSITION_FIRST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_LAST;
import static com.google.android.material.listitem.ListItemLayout.POSITION_MIDDLE;
import static com.google.android.material.listitem.ListItemLayout.POSITION_SINGLE;
import static ua.cv.westward.blocker.persistence.settings.Metadata.COMMON_COUNTRY_CODE;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.ui.smslist.DisplayItem;
import ua.cv.westward.blocker.utils.PhoneUtils;

@HiltViewModel
public class SmsDetailViewModel extends BaseViewModel<SmsDetailState, SmsDetailState.Builder> {

    static final String TAG = SmsDetailFragment.TAG;

    private final Settings settings;
    private final LiveData<List<DisplayItem.Sms>> smsLiveData;
    private final SmsEntity entity;

    @Inject
    public SmsDetailViewModel( @NonNull SmsRepository repository, @NonNull SavedStateHandle savedStateHandle, @NonNull Settings settings ) {
        this.settings = settings;
        this.entity = savedStateHandle.get(AppConstants.TAG_SMS_SENDER);
        if( this.entity == null ) {
            throw new IllegalArgumentException( "SmsEntity must be provided with key: " + AppConstants.TAG_SMS_SENDER );
        }
        this.smsLiveData = Transformations.map(
            repository.getBySenderLive( entity.sender ),
            SmsDetailViewModel::transformToListItems
        );
    }

    @NonNull
    @Override
    protected SmsDetailState.Builder buildInitialState() {
        final String defaultRegion = settings.getString( COMMON_COUNTRY_CODE );
        return new SmsDetailState.Builder()
            .entity( entity )
            .numberInfo( PhoneUtils.lookupNumberInfo( entity.sender, defaultRegion ));
    }

    @NonNull
    @Override
    protected String getTag() {
        return TAG;
    }

    @NonNull
    public LiveData<List<DisplayItem.Sms>> getSmsLiveData() {
        return smsLiveData;
    }

    // ================================================================
    // region Mapper

    @NonNull
    private static List<DisplayItem.Sms> transformToListItems( @NonNull List<SmsEntity> messages ) {
        final int size = messages.size();
        final List<DisplayItem.Sms> result = new ArrayList<>( size );
        for( int i = 0; i < size; i++ ) {
            final int position;
            if( size == 1 )          position = POSITION_SINGLE;
            else if( i == 0 )        position = POSITION_FIRST;
            else if( i == size - 1 ) position = POSITION_LAST;
            else                     position = POSITION_MIDDLE;
            result.add( new DisplayItem.Sms( messages.get( i ), position ));
        }
        return result;
    }

    // endregion
}

