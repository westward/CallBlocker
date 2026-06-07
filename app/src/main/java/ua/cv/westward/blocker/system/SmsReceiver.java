package ua.cv.westward.blocker.system;

import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_ALPHA_SENDERS;
import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_BLACKLIST_SMS;
import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_UNKNOWN_SENDERS;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import dagger.hilt.android.EntryPointAccessors;
import io.reactivex.Completable;
import io.reactivex.schedulers.Schedulers;
import timber.log.Timber;
import ua.cv.westward.blocker.di.ReceiverEntryPoint;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.persistence.repository.BlacklistRepository;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.persistence.repository.StatsRepository;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.utils.ContactsUtils;

public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "SmsReceiver";
    private static final String SMS_RECEIVED = "android.provider.Telephony.SMS_RECEIVED";

    /* SmsInfo */

    private static class SmsInfo {
        final String sender;
        final String body;
        final long timestamp;
        boolean blockIt;
        boolean deleteIt;

        public SmsInfo( String sender, String body, long timestamp ) {
            this.sender = sender;
            this.body = body;
            this.timestamp = timestamp;
        }
    }

    /* SmsReceiver */

    @Override
    public void onReceive( Context context, @NonNull Intent intent ) {
        if( !SMS_RECEIVED.equals( intent.getAction() )) {
            Timber.tag( TAG ).w( "Received non-SMS intent: %s", intent.toString() );
            return;
        }

        final SmsInfo smsInfo = parseFromIntent( intent );
        if( smsInfo == null ) {
            Timber.tag( TAG ).d( "Received intent with no SMS data: %s", intent.toString() );
            return;
        }

        // Obtain repositories via Hilt EntryPoint (BroadcastReceivers cannot use field injection directly)
        final ReceiverEntryPoint ep = EntryPointAccessors.fromApplication( context.getApplicationContext(), ReceiverEntryPoint.class );
        final BlacklistRepository blacklistRepository = ep.getBlacklistRepository();
        final SmsRepository smsRepository = ep.getSmsRepository();
        final StatsRepository statsRepository = ep.getStatsRepository();
        final AppNotificationManager notificationManager = ep.getNotificationManager();
        final Settings settings = ep.getSettings();

        // goAsync() keeps the broadcast result open so abortBroadcast() can be called
        // from a background thread.  Without this, onReceive() returns before the Rx
        // chain completes and abortBroadcast() becomes a no-op.
        final PendingResult pendingResult = goAsync();

        blacklistRepository.isNumberBlocked( smsInfo.sender )
            .map( entity -> {
                smsInfo.blockIt = shouldBlockSms( context, settings, entity );
                smsInfo.deleteIt = entity.autoDelete;
                return smsInfo;
            })
            .flatMap( info -> processSms( smsRepository, smsInfo )
            .andThen( statsRepository.recordSmsEvent( info.sender, info.blockIt ))
            .toSingle( () -> info ) )
            // Run entirely on the IO thread — no observeOn(mainThread).
            // abortBroadcast() must be called before pendingResult.finish(),
            // not after posting to the main looper (which would be too late).
            .subscribeOn( Schedulers.io() )
            .doOnSuccess( info -> {
                if( info.deleteIt ) {
                    Timber.tag( TAG ).i( "SMS from: %s auto deleted", smsInfo.sender );
                    pendingResult.abortBroadcast();   // abort BEFORE finish()
                } else if( info.blockIt ) {
                    Timber.tag( TAG ).i( "SMS from: %s blocked", smsInfo.sender );
                    pendingResult.abortBroadcast();   // abort BEFORE finish()
                } else {
                    Timber.tag( TAG ).i( "SMS from: %s received", smsInfo.sender );
                    notificationManager.notifyNewSms( smsInfo.sender, smsInfo.body );
                }
            })
            .ignoreElement()
            .onErrorComplete( ex -> {
                Timber.tag( TAG ).e( ex, "Failed to process incoming SMS from: %s", smsInfo.sender );
                return true;
            })
            .doFinally( pendingResult::finish )   // always release the broadcast record
            .subscribe();
    }

    private static boolean isAlphaSender( String number ) {
        return number != null
            && !number.isEmpty()
            && number.chars().anyMatch(Character::isLetter);
    }

    private void logDebugInfo( @NonNull SmsMessage sms, String format ) {
        Timber.tag( TAG ).d(
            "=== Incoming SMS ===\n" +
                "  PDU format          : %s\n" +
                "  DisplayOriginAddr   : %s\n" +
                "  OriginatingAddress  : %s\n" +
                "  Timestamp           : %s\n" +
                "  isReplyPathPresent  : %b  |  MessageClass: %s\n" +
                "  ProtocolIdentifier  : %d  |  Status: %d\n" +
                "  StatusOnIcc         : %d  |  IndexOnIcc: %d\n" +
                "  PseudoSubject       : %s\n" +
                "  ServiceCenterAddress: %s\n" +
                "  Body                : %s",
            format,
            sms.getDisplayOriginatingAddress(),
            sms.getOriginatingAddress(),
            new SimpleDateFormat( "yyyy-MM-dd HH:mm:ss", Locale.US )
                .format( new Date( sms.getTimestampMillis() )),
            sms.isReplyPathPresent(), sms.getMessageClass(),
            sms.getProtocolIdentifier(), sms.getStatus(),
            sms.getStatusOnIcc(), sms.getIndexOnIcc(),
            sms.getPseudoSubject(),
            sms.getServiceCenterAddress(),
            sms.getDisplayMessageBody()
        );
    }

    @Nullable
    private SmsInfo parseFromIntent( @NonNull Intent intent ) {
        final Bundle bundle = intent.getExtras();
        if( bundle == null ) return null;

        final Object[] pdus = (Object[]) bundle.get( "pdus" );
        final String format = bundle.getString( "format" );
        if( pdus == null || pdus.length == 0 ) return null;

        String sender = null;
        final StringBuilder body = new StringBuilder();
        long timestamp = 0;

        for( Object item : pdus ) {
            final SmsMessage sms = SmsMessage.createFromPdu( (byte[]) item, format );
            if( sms == null ) continue;
            logDebugInfo( sms, format );

            if( sender == null ) {
                sender = sms.getDisplayOriginatingAddress();
                timestamp = sms.getTimestampMillis();
            }
            body.append( sms.getMessageBody() );
        }
        if( sender == null || body.length() == 0 ) return null;

        return new SmsInfo( sender, body.toString(), timestamp );
    }

    private static Completable processSms( @NonNull SmsRepository smsRepository, @NonNull SmsInfo smsInfo ) {
        if( smsInfo.deleteIt ) return Completable.complete();
        return smsRepository.insert( new SmsEntity.Builder()
            .sender( smsInfo.sender )
            .body( smsInfo.body )
            .timestamp( smsInfo.timestamp )
            .isBlocked( smsInfo.blockIt )
            .build() );
    }

    private static boolean shouldBlockSms( @NonNull Context context, @NonNull Settings settings, @NonNull BlacklistEntity entity ) {
        // Blacklist entry says to block SMS
        if( settings.getBoolean( BLOCK_BLACKLIST_SMS ) && entity.blockSms ) return true;
        // "Block unknown senders" — number is not on the blacklist and not in contacts
        if( settings.getBoolean( BLOCK_UNKNOWN_SENDERS ) && !ContactsUtils.isKnownContact( context, entity.phoneNumber )) return true;
        // "Block alphanumeric senders" — sender ID contains letters (e.g. "Amazon", "PayPal") instead of a phone number
        return settings.getBoolean( BLOCK_ALPHA_SENDERS ) && isAlphaSender( entity.phoneNumber );
    }
}
