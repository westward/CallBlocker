package ua.cv.westward.blocker.ui.sms.detail;

import static ua.cv.westward.blocker.persistence.settings.Metadata.COMMON_COUNTRY_CODE;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.Transformations;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.ui.sms.SmsItemsTransformer;
import ua.cv.westward.blocker.utils.PhoneUtils;

@HiltViewModel
public class SmsDetailViewModel extends BaseViewModel<SmsDetailState, SmsDetailState.Builder> {

    static final String TAG = SmsDetailFragment.TAG;

    private final Settings settings;
    private final SmsEntity entity;
    private final LiveData<List<SmsDisplayItem>> smsLiveData;

    @Inject
    public SmsDetailViewModel( @NonNull SmsRepository repository, @NonNull Settings settings,
                               @NonNull SavedStateHandle savedStateHandle ) {
        this.settings = settings;
        this.entity = savedStateHandle.get( AppConstants.TAG_SMS_SENDER );
        if( this.entity == null ) {
            throw new IllegalArgumentException( "SmsEntity must be provided with key: " + AppConstants.TAG_SMS_SENDER );
        }

        final SmsItemsTransformer transformer = getWithContext( SmsItemsTransformer::new );
        smsLiveData = Transformations.map( repository.getBySender( entity.sender ), transformer::fromSmsList );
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
    public LiveData<List<SmsDisplayItem>> getSmsLiveData() {
        return smsLiveData;
    }
}

