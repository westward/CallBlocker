package ua.cv.westward.smscallblocker.system;

import android.telecom.Call;
import android.telecom.CallScreeningService;

import androidx.annotation.NonNull;

import org.apache.commons.lang3.StringUtils;

import dagger.hilt.android.EntryPointAccessors;
import timber.log.Timber;
import ua.cv.westward.smscallblocker.di.ReceiverEntryPoint;
import ua.cv.westward.smscallblocker.model.entity.CallLogEntity;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;

public class BlockerCallScreeningService extends CallScreeningService {

    private static final String TAG = "CallScreening";

    @Override
    public void onScreenCall( @NonNull Call.Details callDetails ) {
        Timber.tag( TAG ).i( "Call.Details: %s", callDetails.toString() );
        final String number = callDetails.getHandle() != null
            ? callDetails.getHandle().getSchemeSpecificPart()
            : StringUtils.EMPTY;

        // CallScreeningService is not a Hilt component — use EntryPoint accessor
        final BlockerRepository repository = EntryPointAccessors
            .fromApplication( getApplicationContext(), ReceiverEntryPoint.class )
            .getBlockerRepository();

        repository.isNumberBlocked( number, entry -> {
            final CallResponse.Builder response = new CallResponse.Builder();

            if( entry != null && entry.isBlockCalls() ) {
                Timber.tag( TAG ).i( "Blocking call from: %s", number );
                response.setDisallowCall( true )
                    .setRejectCall( true )
                    .setSkipNotification( true )
                    .setSkipCallLog( false );
                // Record blocked call in our own log
                repository.insertCall( new CallLogEntity( number, CallLogEntity.TYPE_BLOCKED, true, 0 ));
            } else {
                response.setDisallowCall( false );
            }

            respondToCall( callDetails, response.build() );
        } );
    }
}
