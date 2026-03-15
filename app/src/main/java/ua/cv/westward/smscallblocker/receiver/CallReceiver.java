package ua.cv.westward.smscallblocker.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.TelephonyManager;
import android.util.Log;

import dagger.hilt.android.EntryPointAccessors;
import ua.cv.westward.smscallblocker.di.ReceiverEntryPoint;
import ua.cv.westward.smscallblocker.model.CallLogEntry;
import ua.cv.westward.smscallblocker.repository.BlockerRepository;

public class CallReceiver extends BroadcastReceiver {

    private static final String TAG = "CallReceiver";

    // Simple state machine kept in static fields (process-level, sufficient for call tracking)
    private static String sLastState    = TelephonyManager.EXTRA_STATE_IDLE;
    private static long   sCallStart    = 0;
    private static String sIncomingNumber = null;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) return;

        String state  = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        String number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
        if (number != null) sIncomingNumber = number;

        if (TelephonyManager.EXTRA_STATE_RINGING.equals(state)
                && !TelephonyManager.EXTRA_STATE_RINGING.equals(sLastState)) {
            Log.d(TAG, "Ringing from: " + sIncomingNumber);

        } else if (TelephonyManager.EXTRA_STATE_OFFHOOK.equals(state)
                && TelephonyManager.EXTRA_STATE_RINGING.equals(sLastState)) {
            sCallStart = System.currentTimeMillis();
            Log.d(TAG, "Call answered");

        } else if (TelephonyManager.EXTRA_STATE_IDLE.equals(state)) {
            if (TelephonyManager.EXTRA_STATE_RINGING.equals(sLastState)) {
                // Missed call
                if (sIncomingNumber != null) {
                    logCall(context, sIncomingNumber, CallLogEntry.TYPE_MISSED, 0);
                }
            } else if (TelephonyManager.EXTRA_STATE_OFFHOOK.equals(sLastState)) {
                // Call ended
                int duration = (int) ((System.currentTimeMillis() - sCallStart) / 1000);
                if (sIncomingNumber != null) {
                    logCall(context, sIncomingNumber, CallLogEntry.TYPE_INCOMING, duration);
                }
            }
            sIncomingNumber = null;
        }

        sLastState = state;
    }

    private void logCall(Context context, String number, int type, int duration) {
        BlockerRepository repository = EntryPointAccessors
                .fromApplication(context.getApplicationContext(), ReceiverEntryPoint.class)
                .getBlockerRepository();

        repository.isNumberBlocked(number, entry -> {
            boolean blocked  = entry != null && entry.isBlockCalls();
            int     callType = blocked ? CallLogEntry.TYPE_BLOCKED : type;
            CallLogEntry log = new CallLogEntry(
                    number, System.currentTimeMillis(), callType, blocked, duration);
            repository.insertCall(log);
        });
    }
}
