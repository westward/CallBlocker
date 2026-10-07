package ua.cv.westward.blocker.ui.sms.detail;

import static ua.cv.westward.blocker.persistence.settings.Metadata.COMMON_COUNTRY_CODE;
import static ua.cv.westward.blocker.ui.sms.detail.SmsDetailState.Navigation.COPY_SMS;
import static ua.cv.westward.blocker.ui.sms.detail.SmsDetailState.Navigation.OPEN_LINK;
import static ua.cv.westward.blocker.ui.sms.detail.SmsDetailState.Navigation.SHARE_SMS;

import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import io.reactivex.Single;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.RuleRepository;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.ui.sms.SmsDisplayItem;
import ua.cv.westward.blocker.ui.sms.SmsFormatter;
import ua.cv.westward.blocker.utils.ContactInfo;
import ua.cv.westward.blocker.utils.PhoneUtils;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

@HiltViewModel
public class SmsDetailViewModel extends BaseViewModel<SmsDetailState, SmsDetailState.Builder> {

    static final String TAG = SmsDetailFragment.TAG;

    // ================================================================
    // region ViewModel

    private final SmsRepository smsRepository;
    private final RuleRepository ruleRepository;
    private final MutableLiveData<List<SmsDisplayItem>> smsLiveData = new MutableLiveData<>();

    @Inject
    public SmsDetailViewModel( @NonNull SmsRepository smsRepository, @NonNull RuleRepository ruleRepository,
                               @NonNull SavedStateHandle savedStateHandle, @NonNull Settings settings ) {
        this.smsRepository = smsRepository;
        this.ruleRepository = ruleRepository;

        // Set initial data: SMS entity, phone number info
        final SmsEntity entity = savedStateHandle.get( AppConstants.TAG_SMS_ENTITY );
        final ContactInfo contactInfo = savedStateHandle.get( AppConstants.TAG_CONTACT_INFO );
        if( entity == null ) {
            throw new IllegalArgumentException( "SmsEntity must be provided with key: " + AppConstants.TAG_SMS_ENTITY );
        }

        final String defaultRegion = settings.getString( COMMON_COUNTRY_CODE );
        setState( stateBuilder()
            .entity( entity )
            .contactInfo( contactInfo )
            .numberInfo( PhoneUtils.lookupNumberInfo( entity.sender, defaultRegion ))
            .build() );

        addSubscription( smsMessagesFlow( smsRepository, entity ).subscribe() );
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
    public LiveData<List<SmsDisplayItem>> getSmsLiveData() {
        return smsLiveData;
    }

    // endregion

    // ================================================================
    // region UI Events

    @Override
    protected Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        // Mark all messages from this sender as read
        if( id == R.id.action_mark_read_sms ) {
            return markAsRead();
        }
        // Copy SMS text
        else if( id == R.id.action_copy_sms ) {
            return copy( uiEvent );
        }
        // Share SMS text
        else if( id == R.id.action_share_sms ) {
            return share( uiEvent );
        }
        // Open a web link found in the SMS body
        else if( id == R.id.action_open_link ) {
            return openLink( uiEvent );
        }
        // Delete SMS
        else if( id == R.id.action_delete_sms ) {
            return delete( uiEvent );
        }
        // Undelete SMS (from undo snackbar action)
        else if( id == R.id.action_undelete_sms ) {
            return undelete( uiEvent );
        }
        // Block sender/number
        else if( id == R.id.action_block_number ) {
            return block();
        }
        // Find phone number with browser
        else if( id == R.id.action_find_number ) {
            return findWithBrowser();
        }
        // Unblock sender/number
        else if( id == R.id.action_unblock_number ) {
            return unblock();
        }
        return Completable.complete();
    }

    // endregion

    // ================================================================
    // region Business logic

    private Completable smsMessagesFlow( @NonNull SmsRepository smsRepository, @NonNull SmsEntity entity ) {
        final SmsDetailTransformer transformer = getWithContext( SmsDetailTransformer::new );
        return smsRepository.getBySender( entity.sender )
            .map( transformer::fromSmsList )
            .compose( RxUtils.applySchedulers() )
            .doOnNext( smsLiveData::postValue )
            .ignoreElements()
            .onErrorComplete( ex -> {
                Utils.logError( getTag(), "Error loading SMS messages for sender: " + entity.sender, ex );
                setState( stateBuilder()
                    .popupMessage( makeErrorMessage( R.string.sms_load_error ) )
                    .build() );
                return true;
            });
    }

    private Completable block() {
        return Single.fromCallable( this::requireSender )
            .flatMapCompletable( sender -> smsRepository.markAllBySenderAsBlocked( sender, true )
                .flatMapCompletable( count -> ruleRepository.addRule( new RuleEntity.Builder()
                    .type( RuleEntity.TYPE_BLACKLIST )
                    .phoneNumber( sender )
                    .blockSms( true )
                    .blockCalls( true )
                    .note( "Blocked from SMS list" )
                    .build() ) ))
            .compose( RxUtils.applyCompletableSchedulers() )
            .doOnComplete( () -> setState( stateBuilder()
                .blocked( true )
                .build() ));
    }

    private Completable copy( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( SmsEntity.class )
            .map( entity -> new SmsFormatter().asText( entity ))
            .compose( RxUtils.applyMaybeSchedulers() )
            .doOnSuccess( text -> setState( stateBuilder()
                .navigateTo( COPY_SMS, text )
                .build() ) )
            .ignoreElement();
    }

    private Completable delete( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( SmsEntity.class )
            .flatMapSingle( entity -> smsRepository.delete( entity )
                .toSingle( () -> entity ))
            .compose( RxUtils.applySingleSchedulers() )
            .doOnSuccess( entity -> setState( stateBuilder()
                .popupMessage( makePopupMessage( R.string.sms_deleted, 1 )
                    .setActionText( getString( R.string.undo ) )
                    .setActionCallback( () -> post( R.id.action_undelete_sms, entity )))
                .build() ) )
            .ignoreElement();
    }

    private Completable findWithBrowser() {
        return Completable.fromAction( () -> {
            final String number = requireSender();
            final Uri uri = Uri.parse( AppConstants.GOOGLE_SEARCH_URL + Uri.encode( number ));
            setState( stateBuilder()
                .navigateTo( SmsDetailState.Navigation.FIND_WITH_BROWSER, uri )
                .build() );
        } );
    }

    /**
     * Marks all messages from this sender as read.
     * Request is delayed by 2 seconds before executing the repository call.
     */
    private Completable markAsRead() {
        return Completable.timer( AppConstants.DEFAULT_MARK_SMS_AS_READ, TimeUnit.SECONDS )
            .andThen( smsRepository.markAllBySenderAsUnread( requireSender(), false ))
            .compose( RxUtils.applySingleSchedulers() )
            .ignoreElement();
    }

    private Completable openLink( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( String.class )
            .compose( RxUtils.applyMaybeSchedulers() )
            .doOnSuccess( url -> setState( stateBuilder()
                .navigateTo( OPEN_LINK, url )
                .build() ))
            .ignoreElement();
    }

    private Completable share( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( SmsEntity.class )
            .map( entity -> new SmsFormatter().asText( entity ))
            .compose( RxUtils.applyMaybeSchedulers() )
            .doOnSuccess( text -> setState( stateBuilder()
                .navigateTo( SHARE_SMS, text )
                .build() ))
            .ignoreElement();
    }

    private Completable unblock() {
        return Single.fromCallable( this::requireSender )
            .flatMapCompletable( sender -> smsRepository.markAllBySenderAsBlocked( sender, false )
                .flatMapCompletable( count -> ruleRepository.deleteRuleByNumber( sender )))
            .compose( RxUtils.applyCompletableSchedulers() )
            .doOnComplete( () -> setState( stateBuilder()
                .blocked( false )
                .build() ));
    }

    private Completable undelete( @NonNull UIEvent uiEvent ) {
        return uiEvent.getRxPayload( SmsEntity.class )
            .flatMapCompletable( smsRepository::insert )
            .compose( RxUtils.applyCompletableSchedulers() );
    }

    // endregion

    // region Helpers

    @NonNull
    private String requireSender() {
        return requireState().entity.sender;
    }

    // endregion
}

