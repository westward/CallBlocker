package ua.cv.westward.blocker.system;

import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_ALPHA_SENDERS;
import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_BLACKLIST_SMS;
import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_UNKNOWN_SENDERS;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.provider.Telephony;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import androidx.annotation.NonNull;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;
import io.reactivex.schedulers.Schedulers;
import timber.log.Timber;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.persistence.repository.RuleRepository;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.utils.ContactsUtils;
import ua.cv.westward.blocker.utils.Utils;

@AndroidEntryPoint
public class NotificationListener extends NotificationListenerService {

    private static final String TAG = "NotificationListener";

    private static final Set<String> SMS_PACKAGES = new HashSet<>(Arrays.asList(
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.messaging",
        "com.android.mms",                      // Xiaomi, Huawei, Oppo, etc.
        "com.oneplus.mms",                      // OnePlus
        "com.huawei.message",                   // Huawei specific
        "com.oppo.mms",                         // Oppo specific
        "com.vivo.mms",                         // Vivo
        "com.sonyericsson.conversations",       // Sony
        "com.sonymobile.android.messaging"
    ));

    @Inject RuleRepository ruleRepository;
    @Inject Settings settings;
    private String defaultSmsPackage;
    private boolean isConnected;

    private final BroadcastReceiver defaultSmsReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            defaultSmsPackage = Telephony.Sms.getDefaultSmsPackage(context);
            Timber.tag( TAG ).d( "Default SMS package changed to: %s", defaultSmsPackage );
        }
    };

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        isConnected = true;
        defaultSmsPackage = Telephony.Sms.getDefaultSmsPackage( this );
        Timber.tag( TAG ).d( "Notification listener connected. Default SMS app: %s", defaultSmsPackage );
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        isConnected = false;
        Timber.tag( TAG ).d( "Notification listener disconnected" );
    }

    @Override
    public void onCreate() {
        super.onCreate();
        registerReceiver( defaultSmsReceiver,
            new IntentFilter(Telephony.Sms.Intents.ACTION_DEFAULT_SMS_PACKAGE_CHANGED));
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver( defaultSmsReceiver );
        } catch (Exception ignored) {}
    }

    @Override
    public void onNotificationPosted( @NonNull StatusBarNotification sbn ) {
        if (!isConnected) return;

        final String packageName = sbn.getPackageName();

        // Target common SMS apps and the current default handler
        if( !packageName.equals( defaultSmsPackage ) && !SMS_PACKAGES.contains( packageName )) {
            return;
        }

        // Extract sender from the notification title
        final String sender = sbn.getNotification().extras.getString("android.title");
        //Timber.tag( TAG ).d( "package: %s, sender:%s, info:%s", packageName, sender, sbn.toString() );

        if (sender == null || sender.isEmpty()) return;

        Timber.tag( TAG ).d( "Processing notification from package: %s, sender: %s", packageName, sender );

        ruleRepository.findRule(sender)
            .subscribeOn( Schedulers.io() )
            .doOnSuccess( rule -> {
                if (shouldDismiss(sender, rule)) {
                    cancelNotification(sbn.getKey());
                    Timber.tag(TAG).i("Dismissed SMS notification from: %s", sender);
                }
            })
            .ignoreElement()
            .onErrorComplete( ex -> {
                Utils.logError( TAG, "Error checking rules for notification", ex );
                return true;
            })
            .subscribe();
    }

    private boolean shouldDismiss( String sender, @NonNull RuleEntity rule ) {
        // Whitelist always allows
        if (rule.type == RuleEntity.TYPE_WHITELIST) return false;

        // Use the same logic as SmsReceiver
        if (rule.type == RuleEntity.TYPE_BLACKLIST && settings.getBoolean(BLOCK_BLACKLIST_SMS) && rule.blockSms) return true;

        // If it's a known contact (by number or by name), do not dismiss
        if (ContactsUtils.isKnownContact(this, sender)) return false;

        // "Block unknown senders"
        if (settings.getBoolean(BLOCK_UNKNOWN_SENDERS)) return true;

        // "Block alphanumeric senders"
        return settings.getBoolean(BLOCK_ALPHA_SENDERS) && isAlphaSender(sender);
    }

    private static boolean isAlphaSender( String number ) {
        return number != null && !number.isEmpty() && number.chars().anyMatch(Character::isLetter);
    }
}
