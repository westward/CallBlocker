package ua.cv.westward.blocker.system;

import android.telecom.Call;
import android.telecom.CallScreeningService;

import androidx.annotation.NonNull;

import org.apache.commons.lang3.StringUtils;

import dagger.hilt.android.EntryPointAccessors;
import io.reactivex.Completable;
import timber.log.Timber;
import ua.cv.westward.blocker.di.ReceiverEntryPoint;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.persistence.repository.CallLogRepository;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

public class BlockerCallScreeningService extends CallScreeningService {

    private static final String TAG = "CallScreening";

    @Override
    public void onScreenCall( @NonNull Call.Details callDetails ) {
        Timber.tag( TAG ).i( "Call.Details: %s", callDetails.toString() );
        final String number = callDetails.getHandle() != null
            ? callDetails.getHandle().getSchemeSpecificPart()
            : StringUtils.EMPTY;

        // CallScreeningService is not a Hilt component — use EntryPoint accessor
        final ReceiverEntryPoint ep = EntryPointAccessors
            .fromApplication( getApplicationContext(), ReceiverEntryPoint.class );
        final BlacklistRepository blacklistRepository = ep.getBlacklistRepository();
        final CallLogRepository callLogRepository = ep.getCallLogRepository();

        blacklistRepository.isNumberBlocked( number )
            .flatMapCompletable( entity -> entity.blockCalls
                // Call is blocked
                ? blockIncomingCall( callDetails, number )
                    .andThen( recordBlockedCall( callLogRepository, number ))
                // Call is allowed, respond accordingly
                : allowIncomingCall( callDetails ))
            .compose( RxUtils.applyCompletableSchedulers() )
            .onErrorComplete(ex -> handleError( callDetails, number, ex ))
            .subscribe();
    }

    private Completable allowIncomingCall( @NonNull Call.Details callDetails ) {
        return Completable.fromAction( () -> respondToCall( callDetails, new CallResponse.Builder()
            .setDisallowCall( false )
            .build() ) );
    }

    private Completable blockIncomingCall( @NonNull Call.Details callDetails, @NonNull String number ) {
        return Completable.fromAction( () -> {
            Timber.tag( TAG ).i( "Blocking call from: %s", number );
            respondToCall( callDetails, new CallResponse.Builder()
                .setDisallowCall( true )
                .setRejectCall( true )
                .setSkipNotification( true )
                .setSkipCallLog( false )
                .build() );
        });
    }

    private boolean handleError( @NonNull Call.Details callDetails, @NonNull String number, @NonNull Throwable ex ) {
        Utils.logError( TAG, "Failed to check blacklist for number: %s", ex, number );
        // In case of error, allow the call (fail-open)
        final CallResponse response = new CallResponse.Builder()
            .setDisallowCall( false )
            .build();
        respondToCall( callDetails, response );
        return true;
    }

    /**
     * Record blocked call in our DB
     */
    private Completable recordBlockedCall( @NonNull CallLogRepository callLogRepository, @NonNull String number ) {
        return callLogRepository.insertCall( new CallLogEntity.Builder()
            .phoneNumber( number )
            .callType( CallLogEntity.TYPE_BLOCKED )
            .duration( 0 )
            .build() );
    }
}
