package ua.cv.westward.blocker.system;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;

import androidx.annotation.NonNull;

import java.util.Date;
import java.util.Locale;

import dagger.hilt.android.EntryPointAccessors;
import timber.log.Timber;
import ua.cv.westward.blocker.di.ReceiverEntryPoint;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.persistence.repository.StatsRepository;
import ua.cv.westward.blocker.persistence.settings.Metadata;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.utils.ContactsUtils;
import ua.cv.westward.blocker.utils.RxUtils;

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

        for( int i = 0; i < pdus.length; i++ ) {
            final SmsMessage sms = SmsMessage.createFromPdu( (byte[]) pdus[i], format );
            if( sms == null ) continue;
            if( sender == null ) {
                sender = sms.getDisplayOriginatingAddress();
                timestamp = sms.getTimestampMillis();

                // --- Debug: dump all available SMS metadata ---
                Timber.tag( TAG ).d(
                    "=== Incoming SMS [part %d/%d] ===\n" +
                    "  PDU format          : %s\n" +
                    "  DisplayOriginAddr   : %s\n" +
                    "  OriginatingAddress  : %s\n" +
                    "  Timestamp           : %s\n" +
                    "  EmailFrom           : %s  |  isEmail: %b\n" +
                    "  isReplyPathPresent  : %b  |  MessageClass: %s\n" +
                    "  ProtocolIdentifier  : %d  |  Status: %d\n" +
                    "  StatusOnIcc         : %d  |  IndexOnIcc: %d\n" +
                    "  PseudoSubject       : %s\n" +
                    "  ServiceCenterAddress: %s\n" +
                    "  UserData (hex)      : %s\n" +
                    "  Body                : %s",
                    i + 1, pdus.length,
                    format,
                    sms.getDisplayOriginatingAddress(),
                    sms.getOriginatingAddress(),
                    new java.text.SimpleDateFormat( "yyyy-MM-dd HH:mm:ss", Locale.US )
                        .format( new Date( sms.getTimestampMillis() )),
                    sms.getEmailFrom(), sms.isEmail(),
                    sms.isReplyPathPresent(), sms.getMessageClass(),
                    sms.getProtocolIdentifier(), sms.getStatus(),
                    sms.getStatusOnIcc(), sms.getIndexOnIcc(),
                    sms.getPseudoSubject(),
                    sms.getServiceCenterAddress(),
                    bytesToHex( sms.getUserData() ),
                    sms.getDisplayMessageBody()
                );
            } else {
                Timber.tag( TAG ).d( "=== Incoming SMS [part %d/%d] body continuation ===", i + 1, pdus.length );
            }
            body.append( sms.getMessageBody() );
        }

        if( sender == null ) return;

        final String finalSender = sender;
        final String finalBody = body.toString();
        final long finalTimestamp = timestamp;

        // Obtain repositories via Hilt EntryPoint (BroadcastReceivers cannot use field injection directly)
        final ReceiverEntryPoint ep = EntryPointAccessors
            .fromApplication( context.getApplicationContext(), ReceiverEntryPoint.class );
        final BlacklistRepository blacklistRepository = ep.getBlacklistRepository();
        final SmsRepository smsRepository = ep.getSmsRepository();
        final StatsRepository statsRepository = ep.getStatsRepository();
        final Settings settings = ep.getSettings();
        final AppNotificationManager notificationManager = ep.getNotificationManager();

        // Global SMS-blocking toggle: if disabled, accept all without checking blacklist
        final boolean blockSmsEnabled = settings.getBoolean( Metadata.BLOCK_SMS );
        final boolean blockUnknown    = settings.getBoolean( Metadata.BLOCK_UNKNOWN_SENDERS );

        blacklistRepository.isNumberBlocked( finalSender )
            .map( entity -> {
                // Blacklist entry says to block SMS
                if( blockSmsEnabled && entity.blockSms ) return true;
                // "Block unknown senders" — number is not on the blacklist and not in contacts
                if( blockSmsEnabled && blockUnknown
                        && !ContactsUtils.isKnownContact( context, finalSender ) ) return true;
                return false;
            } )
            .flatMapCompletable( blocked -> smsRepository.insert( new SmsEntity.Builder()
                    .sender( finalSender )
                    .body( finalBody )
                    .timestamp( finalTimestamp )
                    .isBlocked( blocked )
                    .build() )
                .andThen( statsRepository.recordSmsEvent( finalSender, blocked ) )
                .doOnComplete(() -> {
                    if( blocked ) {
                        Timber.tag( TAG ).i( "SMS blocked from: %s", finalSender );
                        abortBroadcast();
                    } else {
                        Timber.tag( TAG ).i( "SMS received from: %s", finalSender );
                        notificationManager.notifyNewSms( finalSender, finalBody );
                    }
                }))
            .compose( RxUtils.applyCompletableSchedulers() )
            .onErrorComplete(ex -> {
                Timber.tag( TAG ).e( ex, "Failed to process incoming SMS from: %s", finalSender );
                return true;
            })
            .subscribe();
    }

    @NonNull
    private static String bytesToHex( byte[] bytes ) {
        if( bytes == null ) return "null";
        final StringBuilder sb = new StringBuilder( bytes.length * 2 );
        for( byte b : bytes ) sb.append( String.format( "%02X", b ) );
        return sb.toString();
    }
}
