package ua.cv.westward.smscallblocker.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;

import dagger.hilt.android.EntryPointAccessors;
import ua.cv.westward.smscallblocker.di.ReceiverEntryPoint;
import ua.cv.westward.smscallblocker.model.BlacklistEntry;
import ua.cv.westward.smscallblocker.repository.BlockerRepository;

public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "SmsReceiver";
    private static final String SMS_RECEIVED = "android.provider.Telephony.SMS_RECEIVED";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!SMS_RECEIVED.equals(intent.getAction())) return;

        Bundle bundle = intent.getExtras();
        if (bundle == null) return;

        Object[] pdus = (Object[]) bundle.get("pdus");
        String format = bundle.getString("format");
        if (pdus == null || pdus.length == 0) return;

        StringBuilder body = new StringBuilder();
        String sender = null;
        long timestamp = System.currentTimeMillis();

        for (Object pdu : pdus) {
            SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu, format);
            if (sms == null) continue;
            if (sender == null) {
                sender = sms.getDisplayOriginatingAddress();
                timestamp = sms.getTimestampMillis();
            }
            body.append(sms.getMessageBody());
        }

        if (sender == null) return;

        final String finalSender    = sender;
        final String finalBody      = body.toString();
        final long   finalTimestamp = timestamp;

        // Obtain repository via Hilt EntryPoint (BroadcastReceivers cannot use field injection directly)
        BlockerRepository repository = EntryPointAccessors
                .fromApplication(context.getApplicationContext(), ReceiverEntryPoint.class)
                .getBlockerRepository();

        repository.isNumberBlocked(finalSender, entry -> {
            boolean blocked = entry != null && entry.isBlockSms();

            ua.cv.westward.smscallblocker.model.SmsMessage msg =
                    new ua.cv.westward.smscallblocker.model.SmsMessage(
                            finalSender, finalBody, finalTimestamp, blocked);
            repository.insertSms(msg);

            if (blocked) {
                Log.d(TAG, "SMS blocked from: " + finalSender);
                abortBroadcast();
            } else {
                Log.d(TAG, "SMS received from: " + finalSender);
            }
        });
    }
}
