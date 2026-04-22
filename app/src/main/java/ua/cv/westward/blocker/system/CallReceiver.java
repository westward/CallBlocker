package ua.cv.westward.blocker.system;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.TelephonyManager;

import androidx.annotation.NonNull;

import dagger.hilt.android.EntryPointAccessors;
import timber.log.Timber;
import ua.cv.westward.blocker.di.ReceiverEntryPoint;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.persistence.repository.CallLogRepository;
import ua.cv.westward.blocker.utils.RxUtils;

public class CallReceiver extends BroadcastReceiver {

    private static final String TAG = "CallReceiver";

    // Simple state machine kept in static fields (process-level, sufficient for call tracking)
    private static String sLastState    = TelephonyManager.EXTRA_STATE_IDLE;
    private static long   sCallStart    = 0;
    private static String sIncomingNumber = null;

    @Override
    public void onReceive( Context context, @NonNull Intent intent ) {
        if( !TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals( intent.getAction() )) return;

        final String state = intent.getStringExtra( TelephonyManager.EXTRA_STATE );
        final String number = intent.getStringExtra( TelephonyManager.EXTRA_INCOMING_NUMBER );
        if( number != null ) sIncomingNumber = number;

        // Incoming call, ringing stage
        if( TelephonyManager.EXTRA_STATE_RINGING.equals( state )
            && !TelephonyManager.EXTRA_STATE_RINGING.equals( sLastState )) {
            Timber.tag( TAG ).i( "Incoming call from: %s", sIncomingNumber );
        }
        // Incoming call, answered stage
        else if( TelephonyManager.EXTRA_STATE_OFFHOOK.equals( state )
            && TelephonyManager.EXTRA_STATE_RINGING.equals( sLastState )) {
            sCallStart = System.currentTimeMillis();
            Timber.tag( TAG ).i( "Call answered" );
        }
        // Call ended (either answered or missed)
        else if( TelephonyManager.EXTRA_STATE_IDLE.equals( state )) {
            if( TelephonyManager.EXTRA_STATE_RINGING.equals( sLastState )) {
                // Missed call
                if( sIncomingNumber != null ) {
                    logCall( context, sIncomingNumber, CallLogEntity.TYPE_MISSED, 0 );
                }
            } else if( TelephonyManager.EXTRA_STATE_OFFHOOK.equals( sLastState )) {
                // Call ended
                final int duration = (int) ((System.currentTimeMillis() - sCallStart) / 1000);
                if( sIncomingNumber != null ) {
                    logCall( context, sIncomingNumber, CallLogEntity.TYPE_INCOMING, duration );
                }
            }
            sIncomingNumber = null;
        }
        sLastState = state;
    }

    private void logCall( @NonNull Context context, String number, int type, int duration ) {
        final ReceiverEntryPoint ep = EntryPointAccessors
            .fromApplication( context.getApplicationContext(), ReceiverEntryPoint.class );
        final BlacklistRepository blacklistRepository = ep.getBlacklistRepository();
        final CallLogRepository callLogRepository = ep.getCallLogRepository();

        blacklistRepository.isNumberBlocked( number )
            .flatMapCompletable( entry -> {
                final boolean blocked = entry != null && entry.blockCalls;
                final int callType = blocked ? CallLogEntity.TYPE_BLOCKED : type;
                Timber.tag( TAG ).i( "Logged call from: %s, type: %d, duration: %ds, blocked: %b", number, callType, duration, blocked );
                return callLogRepository.insertCall( new CallLogEntity.Builder()
                    .phoneNumber( number )
                    .callType( callType )
                    .isBlocked( blocked )
                    .duration( duration )
                    .build() )
                    .compose( RxUtils.applyCompletableSchedulers() );
            })
            .onErrorComplete(ex -> {
                Timber.tag( TAG ).e( ex, "Failed to log call from: %s", number );
                return true;
            })
            .subscribe();
    }
}
