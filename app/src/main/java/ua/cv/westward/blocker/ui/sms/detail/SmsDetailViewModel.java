package ua.cv.westward.blocker.ui.sms.detail;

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
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.utils.PhoneUtils;

@HiltViewModel
public class SmsDetailViewModel extends BaseViewModel<SmsDetailState, SmsDetailState.Builder> {

    static final String TAG = SmsDetailFragment.TAG;

    private final Settings settings;
    private final LiveData<List<SmsDisplayItem>> smsLiveData;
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
            this::transformToSectionedListItems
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
    public LiveData<List<SmsDisplayItem>> getSmsLiveData() {
        return smsLiveData;
    }

    // ================================================================
    // region Mapper

    // Section indices
    private static final int SECTION_TODAY = 0;
    private static final int SECTION_YESTERDAY = 1;
    private static final int SECTION_THIS_MONTH = 2;
    private static final int SECTION_THIS_YEAR = 3;
    private static final int SECTION_OLDER = 4;

    // Section header titles (should match strings in resources)
    private final String[] sectionTitles = new String[] {
        getString( R.string.sms_section_today ),
        getString( R.string.sms_section_yesterday ),
        getString( R.string.sms_section_this_month ),
        getString( R.string.sms_section_this_year ),
        getString( R.string.sms_section_older ),
    };

    @NonNull
    private List<SmsDisplayItem> transformToSectionedListItems( @NonNull List<SmsEntity> messages) {
        if (messages.isEmpty()) return new ArrayList<>();
        // Assume messages are sorted by timestamp descending
        List<SmsDisplayItem> result = new ArrayList<>();
        List<SmsEntity> accumulator = new ArrayList<>();
        int sectionIndex = -1;
        java.util.Calendar now = java.util.Calendar.getInstance();
        java.util.Calendar yesterday = (java.util.Calendar) now.clone();
        yesterday.add(java.util.Calendar.DAY_OF_YEAR, -1);
        for (SmsEntity item : messages) {
            int section = getSectionIndex(item.timestamp, now, yesterday);
            if (sectionIndex == -1) sectionIndex = section;
            if (section != sectionIndex) {
                appendSection(sectionIndex, accumulator, result);
                accumulator.clear();
                sectionIndex = section;
            }
            accumulator.add(item);
        }
        appendSection(sectionIndex, accumulator, result);
        return result;
    }

    private void appendSection( int sectionIndex, @NonNull List<SmsEntity> items, List<SmsDisplayItem> result ) {
        int size = items.size();
        if (size == 0) return;
        result.add(new SmsDisplayItem.Header(sectionTitles[sectionIndex]));
        for (int i = 0; i < size; i++) {
            int position;
            if (size == 1) position = POSITION_SINGLE;
            else if (i == 0) position = POSITION_FIRST;
            else if (i == size - 1) position = POSITION_LAST;
            else position = POSITION_MIDDLE;
            result.add(new SmsDisplayItem.Sms(items.get(i), position));
        }
    }

    private int getSectionIndex( long timestamp, @NonNull java.util.Calendar now, java.util.Calendar yesterday ) {
        java.util.Calendar ts = java.util.Calendar.getInstance();
        ts.setTimeInMillis( timestamp );
        int tsYear = ts.get( java.util.Calendar.YEAR );
        int nowYear = now.get( java.util.Calendar.YEAR );
        if( tsYear == nowYear && ts.get( java.util.Calendar.DAY_OF_YEAR ) == now.get( java.util.Calendar.DAY_OF_YEAR ) ) {
            return SECTION_TODAY;
        }
        if( tsYear == yesterday.get( java.util.Calendar.YEAR ) && ts.get( java.util.Calendar.DAY_OF_YEAR ) == yesterday.get( java.util.Calendar.DAY_OF_YEAR ) ) {
            return SECTION_YESTERDAY;
        }
        if( tsYear == nowYear && ts.get( java.util.Calendar.MONTH ) == now.get( java.util.Calendar.MONTH ) ) {
            return SECTION_THIS_MONTH;
        }
        if( tsYear == nowYear ) {
            return SECTION_THIS_YEAR;
        }
        return SECTION_OLDER;
    }
    // endregion

    // endregion
}

