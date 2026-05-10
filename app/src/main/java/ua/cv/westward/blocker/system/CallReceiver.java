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
    private static String  sLastState       = TelephonyManager.EXTRA_STATE_IDLE;
    private static long    sCallStart       = 0;
    private static String  sIncomingNumber  = null;
    // Outgoing call tracking
    private static boolean sIsOutgoing      = false;
    private static String  sOutgoingNumber  = null;

    @Override
    public void onReceive( Context context, @NonNull Intent intent ) {
        final String action = intent.getAction();

        // ── Outgoing call: system announces the dialed number BEFORE the call is placed ──
        if( Intent.ACTION_NEW_OUTGOING_CALL.equals( action )) {
            sIsOutgoing     = true;
            sOutgoingNumber = intent.getStringExtra( Intent.EXTRA_PHONE_NUMBER );
            Timber.tag( TAG ).i( "Outgoing call to: %s", sOutgoingNumber );
            return;
        }

        if( !TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals( action )) return;

        final String state  = intent.getStringExtra( TelephonyManager.EXTRA_STATE );
        final String number = intent.getStringExtra( TelephonyManager.EXTRA_INCOMING_NUMBER );
        if( number != null ) sIncomingNumber = number;

        // ── Incoming call: ringing stage ──────────────────────────────────────────────────
        if( TelephonyManager.EXTRA_STATE_RINGING.equals( state )
                && !TelephonyManager.EXTRA_STATE_RINGING.equals( sLastState )) {
            sIsOutgoing = false;   // ringing always means incoming
            Timber.tag( TAG ).i( "Incoming call from: %s", sIncomingNumber );
        }
        // ── OFFHOOK: either an incoming call was answered, or an outgoing call was dialled ─
        else if( TelephonyManager.EXTRA_STATE_OFFHOOK.equals( state )
                && !TelephonyManager.EXTRA_STATE_OFFHOOK.equals( sLastState )) {
            sCallStart = System.currentTimeMillis();
            if( TelephonyManager.EXTRA_STATE_RINGING.equals( sLastState )) {
                // Incoming call answered
                sIsOutgoing = false;
                Timber.tag( TAG ).i( "Incoming call answered" );
            } else {
                // No RINGING state before OFFHOOK → outgoing call started
                // (sIsOutgoing / sOutgoingNumber were already set by ACTION_NEW_OUTGOING_CALL,
                //  but we set the flag here as a fallback for API 29+ where that broadcast
                //  may not carry the number.)
                sIsOutgoing = true;
                Timber.tag( TAG ).i( "Outgoing call started to: %s", sOutgoingNumber );
            }
        }
        // ── IDLE: call ended for any reason ──────────────────────────────────────────────
        else if( TelephonyManager.EXTRA_STATE_IDLE.equals( state )) {
            if( TelephonyManager.EXTRA_STATE_RINGING.equals( sLastState )) {
                // Missed incoming call (RINGING → IDLE without going to OFFHOOK)
                if( sIncomingNumber != null ) {
                    logCall( context, sIncomingNumber, CallLogEntity.TYPE_MISSED, 0 );
                }
            } else if( TelephonyManager.EXTRA_STATE_OFFHOOK.equals( sLastState )) {
                final int duration = (int) ((System.currentTimeMillis() - sCallStart) / 1000);
                if( sIsOutgoing ) {
                    // Outgoing call ended
                    if( sOutgoingNumber != null ) {
                        logCall( context, sOutgoingNumber, CallLogEntity.TYPE_OUTGOING, duration );
                    }
                } else {
                    // Incoming call ended
                    if( sIncomingNumber != null ) {
                        logCall( context, sIncomingNumber, CallLogEntity.TYPE_INCOMING, duration );
                    }
                }
            }
            // Reset all state
            sIncomingNumber = null;
            sOutgoingNumber = null;
            sIsOutgoing     = false;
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
                Timber.tag( TAG ).i( "Logged call: %s, type: %d, duration: %ds, blocked: %b", number, callType, duration, blocked );
                return callLogRepository.insertCall( new CallLogEntity.Builder()
                    .phoneNumber( number )
                    .callType( callType )
                    .isBlocked( blocked )
                    .duration( duration )
                    .build() );
            })
            .compose( RxUtils.applyCompletableSchedulers() )
            .onErrorComplete(ex -> {
                Timber.tag( TAG ).e( ex, "Failed to log call with: %s", number );
                return true;
            })
            .subscribe();
    }
}
