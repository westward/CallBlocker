package ua.cv.westward.smscallblocker.system;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;

import androidx.annotation.NonNull;

import dagger.hilt.android.EntryPointAccessors;
import timber.log.Timber;
import ua.cv.westward.smscallblocker.di.ReceiverEntryPoint;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.persistence.repository.BlockerRepository;

public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "SmsReceiver";
    private static final String SMS_RECEIVED = "android.provider.Telephony.SMS_RECEIVED";

    @Override
    public void onReceive( Context context, @NonNull Intent intent ) {
        if( !SMS_RECEIVED.equals( intent.getAction() )) return;

        final Bundle bundle = intent.getExtras();
        if( bundle == null ) return;

        final Object[] pdus = (Object[]) bundle.get( "pdus" );
        final String format = bundle.getString( "format" );
        if( pdus == null || pdus.length == 0 ) return;

        final StringBuilder body = new StringBuilder();
        String sender = null;
        long timestamp = System.currentTimeMillis();

        for( Object pdu : pdus ) {
            final SmsMessage sms = SmsMessage.createFromPdu( (byte[]) pdu, format );
            if( sms == null ) continue;
            if( sender == null ) {
                sender = sms.getDisplayOriginatingAddress();
                timestamp = sms.getTimestampMillis();
            }
            body.append( sms.getMessageBody() );
        }

        if( sender == null ) return;

        final String finalSender = sender;
        final String finalBody = body.toString();
        final long finalTimestamp = timestamp;

        // Obtain repository via Hilt EntryPoint (BroadcastReceivers cannot use field injection directly)
        final BlockerRepository repository = EntryPointAccessors
            .fromApplication( context.getApplicationContext(), ReceiverEntryPoint.class )
            .getBlockerRepository();

        repository.isNumberBlocked( finalSender )
            .flatMapCompletable( entry -> {
                final boolean blocked = entry != null && entry.blockSms;
                return repository.insertSms( new SmsMessageEntity.Builder()
                    .sender( finalSender )
                    .body( finalBody )
                    .timestamp( finalTimestamp )
                    .isBlocked( blocked )
                    .build() )
                    .doOnComplete(() -> {
                        if( blocked ) {
                            Timber.tag( TAG ).i( "SMS blocked from: %s", finalSender );
                            abortBroadcast();
                        } else {
                            Timber.tag( TAG ).i( "SMS received from: %s", finalSender );
                        }
                    });
            })
            .onErrorComplete(ex -> {
                Timber.tag( TAG ).e( ex, "Failed to process incoming SMS from: %s", finalSender );
                return true;
            })
            .subscribe();
    }
}
