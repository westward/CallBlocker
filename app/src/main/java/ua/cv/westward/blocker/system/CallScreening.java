package ua.cv.westward.blocker.system;

import static android.telecom.Call.Details.DIRECTION_INCOMING;
import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_BLACKLIST_CALLS;
import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_CALL_ACTION;
import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_HIDDEN_NUMBERS;
import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_UNKNOWN_CALLERS;

import android.net.Uri;
import android.telecom.Call;
import android.telecom.CallScreeningService;

import androidx.annotation.NonNull;

import org.apache.commons.lang3.StringUtils;

import dagger.hilt.android.EntryPointAccessors;
import io.reactivex.Completable;
import io.reactivex.Single;
import timber.log.Timber;
import ua.cv.westward.blocker.di.ReceiverEntryPoint;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.persistence.repository.CallLogRepository;
import ua.cv.westward.blocker.persistence.repository.RuleRepository;
import ua.cv.westward.blocker.persistence.repository.StatsRepository;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.utils.ContactsUtils;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

public class CallScreening extends CallScreeningService {

    private static final String TAG = "CallScreening";

    /* Decision */

    private static class Decision {
        final boolean isBlocked;
        final String reason;

        public Decision( boolean isBlocked, String reason ) {
            this.isBlocked = isBlocked;
            this.reason = reason;
        }
    }

    /* CallScreening service */

    private RuleRepository ruleRepository;
    private CallLogRepository callLogRepository;
    private StatsRepository statsRepository;
    private Settings settings;
    private AppNotificationManager notificationManager;

    @Override
    public void onScreenCall( @NonNull Call.Details callDetails ) {
        if( callDetails.getCallDirection() == DIRECTION_INCOMING ) {
            // CallScreeningService is not a Hilt component — use EntryPoint accessor
            final ReceiverEntryPoint ep = EntryPointAccessors.fromApplication( getApplicationContext(), ReceiverEntryPoint.class );
            ruleRepository        = ep.getRuleRepository();
            callLogRepository     = ep.getCallLogRepository();
            statsRepository       = ep.getStatsRepository();
            settings              = ep.getSettings();
            notificationManager   = ep.getNotificationManager();

            Single.fromCallable( () -> getPhoneNumber( callDetails ))
                .flatMapCompletable( number -> ruleRepository.findRule( number )
                    .flatMap( rule -> acceptOrBlockCall( rule, number ))
                    .compose( RxUtils.applySingleSchedulers() )
                    .doOnSuccess( allowCall -> respond( callDetails, allowCall ))
                    .ignoreElement()
                    .onErrorComplete(ex -> handleError( callDetails, number, ex )))
                .subscribe();
        } else {
            // Non-incoming calls are allowed
            respond( callDetails, true );
        }
    }

    private Single<Boolean> acceptOrBlockCall( @NonNull RuleEntity rule, @NonNull String number ) {
        final Decision decision = makeDecision( rule, number );
        if( decision.isBlocked ) {
            Timber.tag( TAG ).i( "Blocking call from %s: %s", number, decision.reason );
            return recordBlockedCall( number )
                .andThen( statsRepository.recordCallEvent( number, true ))
                .doOnComplete( () -> notificationManager.notifyBlockedCall( number ))
                .toSingle( () -> false );
        } else {
            return statsRepository.recordCallEvent( number, false )
                .toSingle( () -> true );
        }
    }

    @NonNull
    private Decision makeDecision( @NonNull RuleEntity rule, @NonNull String number ) {
        // Whitelist always allows
        if( rule.type == RuleEntity.TYPE_WHITELIST ) {
            return new Decision( false, "whitelisted" );
        }

        if( rule.type == RuleEntity.TYPE_BLACKLIST && settings.getBoolean( BLOCK_BLACKLIST_CALLS ) && rule.blockCalls ) {
            return new Decision( true, "blacklisted number" );
        }
        if( settings.getBoolean( BLOCK_UNKNOWN_CALLERS ) && !ContactsUtils.isKnownContact( getApplicationContext(), number )) {
            return new Decision( true, "not a contact" );
        }
        else if( settings.getBoolean( BLOCK_HIDDEN_NUMBERS ) && StringUtils.isEmpty( number )) {
            return new Decision( true, "hidden number" );
        }
        return new Decision( false, "allowed" );
    }

    @NonNull
    private static String getPhoneNumber( @NonNull Call.Details callDetails ) {
        final Uri uri = callDetails.getHandle();
        if( uri == null ) return StringUtils.EMPTY;
        return StringUtils.defaultString( uri.getSchemeSpecificPart() );
    }

    private boolean handleError( @NonNull Call.Details callDetails, @NonNull String number, @NonNull Throwable ex ) {
        Utils.logError( TAG, "Failed to check blacklist for number: %s", ex, number );
        // In case of error, allow the call (fail-open)
        respond( callDetails, true );
        return true;
    }

    /**
     * Record blocked call in our DB
     */
    private Completable recordBlockedCall( @NonNull String number ) {
        return callLogRepository.insertCall( new CallLogEntity.Builder()
            .phoneNumber( number )
            .callType( CallLogEntity.TYPE_BLOCKED )
            .duration( 0 )
            .build() );
    }

    private void respond( @NonNull Call.Details callDetails, boolean allowCall ) {
        if( allowCall ) {
            respondToCall( callDetails, new CallResponse.Builder()
                .setDisallowCall( false )
                .build() );
        } else if( settings.getString( BLOCK_CALL_ACTION ).equals( "ignore" )) {
            // "Ignore" — device stays completely silent; call still rings on carrier side
            // and drops to voicemail after the normal timeout. Caller hears ringing.
            respondToCall( callDetails, new CallResponse.Builder()
                .setDisallowCall( true )
                .setRejectCall( false )
                .setSilenceCall( true )
                .setSkipNotification( true )
                .setSkipCallLog( true )
                .build() );
        } else {
            // "Reject" — call is terminated immediately; caller goes to voicemail / busy.
            respondToCall( callDetails, new CallResponse.Builder()
                .setDisallowCall( true )
                .setRejectCall( true )
                .setSkipNotification( true )
                .setSkipCallLog( true )
                .build() );
        }
    }
}
