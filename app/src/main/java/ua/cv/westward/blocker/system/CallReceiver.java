package ua.cv.westward.blocker.system;

import static android.telephony.TelephonyManager.EXTRA_STATE_IDLE;
import static android.telephony.TelephonyManager.EXTRA_STATE_OFFHOOK;
import static android.telephony.TelephonyManager.EXTRA_STATE_RINGING;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.TelephonyManager;

import androidx.annotation.NonNull;

import dagger.hilt.android.EntryPointAccessors;
import timber.log.Timber;
import ua.cv.westward.blocker.di.ReceiverEntryPoint;
import ua.cv.westward.blocker.model.entity.CallLogEntity;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.persistence.repository.CallLogRepository;
import ua.cv.westward.blocker.persistence.repository.RuleRepository;
import ua.cv.westward.blocker.utils.RxUtils;
import ua.cv.westward.blocker.utils.Utils;

/**
 * Incoming (answered): IDLE → RINGING → OFFHOOK → IDLE
 * Incoming (missed):   IDLE → RINGING → IDLE
 * Outgoing:            IDLE → OFFHOOK → IDLE ← no RINGING!
 */
public class CallReceiver extends BroadcastReceiver {

    private static final String TAG = "CallReceiver";

    // Simple state machine kept in static fields (process-level, sufficient for call tracking)
    private static String  sLastState   = EXTRA_STATE_IDLE;
    private static long    sCallStart   = 0;
    private static String  sPhoneNumber = null;
    private static boolean sIsOutgoing  = false;

    @Override
    public void onReceive( Context context, @NonNull Intent intent ) {
        final String action = intent.getAction();
        if( !TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals( action )) return;

        final String state  = intent.getStringExtra( TelephonyManager.EXTRA_STATE );
        final String number = intent.getStringExtra( TelephonyManager.EXTRA_INCOMING_NUMBER );
        if( number != null ) sPhoneNumber = number;

        // ── Incoming call: ringing stage ──────────────────────────────────────────────────
        if( EXTRA_STATE_RINGING.equals( state ) && !EXTRA_STATE_RINGING.equals( sLastState )) {
            handleRingingState();
        }
        // ── OFFHOOK: either an incoming call was answered, or an outgoing call was dialed ─
        else if( EXTRA_STATE_OFFHOOK.equals( state ) && !EXTRA_STATE_OFFHOOK.equals( sLastState )) {
            handleOffHookState();
        }
        // ── IDLE: call ended for any reason ──────────────────────────────────────────────
        else if( EXTRA_STATE_IDLE.equals( state )) {
            handleIdleState( context );
        }
        sLastState = state;
    }

    private void handleRingingState() {
        sIsOutgoing = false;   // ringing always means incoming
        Timber.tag( TAG ).d( "New incoming call" );
    }

    private void handleOffHookState() {
        sCallStart = System.currentTimeMillis();
        if( EXTRA_STATE_RINGING.equals( sLastState )) {
            // Incoming call answered
            sIsOutgoing = false;
            Timber.tag( TAG ).d( "Incoming call answered" );
        } else {
            // No RINGING state before OFFHOOK → outgoing call started
            // (sIsOutgoing / sOutgoingNumber were already set by ACTION_NEW_OUTGOING_CALL,
            //  but we set the flag here as a fallback for API 29+ where that broadcast
            //  may not carry the number.)
            sIsOutgoing = true;
            Timber.tag( TAG ).d( "New outgoing call started" );
        }
    }

    private void handleIdleState( Context context ) {
        if( EXTRA_STATE_RINGING.equals( sLastState )) {
            // Missed incoming call (RINGING → IDLE without going to OFFHOOK)
            if( sPhoneNumber != null ) {
                logCall( context, sPhoneNumber, CallLogEntity.TYPE_MISSED, 0 );
            }
        }
        else if( EXTRA_STATE_OFFHOOK.equals( sLastState )) {
            final int duration = (int) ((System.currentTimeMillis() - sCallStart) / 1000);
            if( sIsOutgoing ) {
                // Outgoing call ended
                if( sPhoneNumber != null ) {
                    logCall( context, sPhoneNumber, CallLogEntity.TYPE_OUTGOING, duration );
                }
            } else {
                // Incoming call ended
                if( sPhoneNumber != null ) {
                    logCall( context, sPhoneNumber, CallLogEntity.TYPE_INCOMING, duration );
                }
            }
        }
        // Reset all state
        sPhoneNumber = null;
        sIsOutgoing  = false;
    }

    private void logCall( @NonNull Context context, String number, int type, int duration ) {
        final ReceiverEntryPoint ep = EntryPointAccessors.fromApplication( context.getApplicationContext(), ReceiverEntryPoint.class );
        final RuleRepository ruleRepository = ep.getRuleRepository();
        final CallLogRepository callLogRepository = ep.getCallLogRepository();

        ruleRepository.findRule( number )
            .flatMapCompletable( rule -> {
                final boolean blocked = rule != null && rule.type == RuleEntity.TYPE_BLACKLIST && rule.blockCalls;
                final int callType = blocked ? CallLogEntity.TYPE_BLOCKED : type;
                Timber.tag( TAG ).i( "Logged call: %s, type: %s, duration: %ds, blocked: %b", number, mapCallType(callType), duration, blocked );
                return callLogRepository.insertCall( new CallLogEntity.Builder()
                    .phoneNumber( number )
                    .callType( callType )
                    .isBlocked( blocked )
                    .duration( duration )
                    .build() );
            })
            .compose( RxUtils.applyCompletableSchedulers() )
            .onErrorComplete(ex -> {
                Utils.logError( TAG, "Failed to log call for number: %s", ex, number );
                return true;
            })
            .subscribe();
    }

    @NonNull
    private static String mapCallType( int type ) {
        switch( type ) {
            case CallLogEntity.TYPE_INCOMING: return "INCOMING";
            case CallLogEntity.TYPE_OUTGOING: return "OUTGOING";
            case CallLogEntity.TYPE_MISSED:   return "MISSED";
            case CallLogEntity.TYPE_BLOCKED:  return "BLOCKED";
            default: return "UNKNOWN";
        }
    }
}
