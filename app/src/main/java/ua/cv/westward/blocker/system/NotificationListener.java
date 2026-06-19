package ua.cv.westward.blocker.system;

import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_ALPHA_SENDERS;
import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_BLACKLIST_SMS;
import static ua.cv.westward.blocker.persistence.settings.Metadata.BLOCK_UNKNOWN_SENDERS;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import androidx.annotation.NonNull;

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

    @Inject RuleRepository ruleRepository;
    @Inject Settings settings;

    @Override
    public void onNotificationPosted( @NonNull StatusBarNotification sbn ) {
        final String packageName = sbn.getPackageName();

        // Target common SMS apps
        if (!"com.samsung.android.messaging".equals(packageName) &&
            !"com.google.android.apps.messaging".equals(packageName) &&
            !"com.android.messaging".equals(packageName)) {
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
        if (settings.getBoolean(BLOCK_UNKNOWN_SENDERS) && !ContactsUtils.isKnownContact(this, sender)) return true;
        return settings.getBoolean(BLOCK_ALPHA_SENDERS) && isAlphaSender(sender);
    }

    private static boolean isAlphaSender( String number ) {
        return number != null && !number.isEmpty() && number.chars().anyMatch(Character::isLetter);
    }
}
