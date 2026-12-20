package ua.cv.westward.blocker.system;

import static android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK;
import static android.content.Intent.FLAG_ACTIVITY_NEW_TASK;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;
import io.reactivex.schedulers.Schedulers;
import ua.cv.westward.blocker.AppConstants;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.BlockedSender;
import ua.cv.westward.blocker.persistence.repository.SmsRepository;
import ua.cv.westward.blocker.persistence.settings.Metadata;
import ua.cv.westward.blocker.persistence.settings.Settings;
import ua.cv.westward.blocker.ui.main.AppScreenInfo;
import ua.cv.westward.blocker.ui.main.MainActivity;
import ua.cv.westward.blocker.utils.ContactsUtils;
import ua.cv.westward.blocker.utils.Utils;

/**
 * Centralised notification manager for the two app-level notification types:
 * <ul>
 *   <li>New (unblocked) incoming SMS  — controlled by {@link Metadata#NOTIFY_NEW_SMS}</li>
 *   <li>Blocked incoming call          — controlled by {@link Metadata#NOTIFY_BLOCKED_CALL}</li>
 * </ul>
 *
 * <p>Each type uses its own {@link NotificationChannel} and an {@link NotificationCompat.InboxStyle}
 * summary notification so multiple events accumulate in a single notification that is updated
 * in-place rather than spawning one notification per event.</p>
 *
 * <p>Call {@link #createChannels()} once at application startup (idempotent).</p>
 */
@Singleton
public class AppNotificationManager {

    private static final String TAG = "Notifications";
    
    // ── Channel IDs ──────────────────────────────────────────────────────────────────────
    public static final String CHANNEL_NEW_SMS      = "channel_new_sms";
    public static final String CHANNEL_BLOCKED_CALL = "channel_blocked_call";
    public static final String CHANNEL_BLOCKED_SMS  = "channel_blocked_sms";

    // ── Notification IDs (fixed so we update instead of stacking) ────────────────────────
    private static final int NOTIF_ID_SMS         = 1;
    private static final int NOTIF_ID_CALL        = 2;
    private static final int NOTIF_ID_BLOCKED_SMS = 3;

    /** Maximum number of inbox lines retained in the summary. */
    private static final int MAX_LINES = 5;

    // ── State ─────────────────────────────────────────────────────────────────────────────
    private final Context context;
    private final Settings settings;
    private final SmsRepository smsRepository;

    /** Recent lines shown in the SMS InboxStyle notification. Lives for the process lifetime. */
    private final Deque<String> smsLines  = new ArrayDeque<>();
    /** Recent lines shown in the blocked call InboxStyle notification. */
    private final Deque<String> callLines = new ArrayDeque<>();

    /**
     * Total blocked calls this process has seen, independent of {@link #callLines}'s
     * {@code MAX_LINES} cap, so the summary and badge keep counting past the displayed lines.
     */
    private int blockedCallCount = 0;
    /**
     * Total new SMS this process has seen, independent of {@link #smsLines}'s
     * {@code MAX_LINES} cap, so the summary and badge keep counting past the displayed lines.
     */
    private int newSmsCount = 0;

    // ── Constructor ───────────────────────────────────────────────────────────────────────

    @Inject
    public AppNotificationManager( @ApplicationContext @NonNull Context context,
                                   @NonNull Settings settings,
                                   @NonNull SmsRepository smsRepository ) {
        this.context  = context;
        this.settings = settings;
        this.smsRepository = smsRepository;

        observeBlockedSenders();
    }

    private void observeBlockedSenders() {
        smsRepository.getUnreadBlockedSenders()
            // Stay on IO: resolving contacts builds the ContactsIndex snapshot with a full
            // Contacts-provider query, and NotificationManagerCompat.notify() is thread-safe.
            .subscribeOn( Schedulers.io() )
            .observeOn( Schedulers.io() )
            // The sms table is written on every allowed message and every read-marking, not
            // just when the blocked set changes; skip re-posting a notification the user may
            // have already dismissed when the emission is identical to the last one.
            .distinctUntilChanged()
            .doOnNext( this::notifyBlockedSms )
            .ignoreElements()
            .onErrorComplete( ex -> {
                Utils.logError( TAG, "Error observing blocked SMS senders", ex );
                return true;
            })
            .subscribe();
    }

    // ── Public API ────────────────────────────────────────────────────────────────────────

    /**
     * Register notification channels. Safe to call multiple times (Android deduplicates).
     * Must be invoked before any notification is posted (i.e. in {@code Application.onCreate}).
     */
    public void createChannels() {
        final NotificationManager nm = context.getSystemService( NotificationManager.class );
        if( nm == null ) return;

        final NotificationChannel smsChannel = new NotificationChannel(
            CHANNEL_NEW_SMS,
            context.getString( R.string.notif_channel_sms_name ),
            NotificationManager.IMPORTANCE_DEFAULT
        );
        smsChannel.setDescription( context.getString( R.string.notif_channel_sms_desc ) );
        nm.createNotificationChannel( smsChannel );

        final NotificationChannel callChannel = new NotificationChannel(
            CHANNEL_BLOCKED_CALL,
            context.getString( R.string.notif_channel_calls_name ),
            NotificationManager.IMPORTANCE_DEFAULT
        );
        callChannel.setDescription( context.getString( R.string.notif_channel_calls_desc ) );
        nm.createNotificationChannel( callChannel );

        final NotificationChannel blockedSmsChannel = new NotificationChannel(
            CHANNEL_BLOCKED_SMS,
            context.getString( R.string.notif_channel_blocked_sms_name ),
            NotificationManager.IMPORTANCE_LOW
        );
        blockedSmsChannel.setDescription( context.getString( R.string.notif_channel_blocked_sms_desc ) );
        nm.createNotificationChannel( blockedSmsChannel );
    }

    /**
     * Post or update the "New SMS" InboxStyle notification.
     * <p>
     * No-op if {@link Metadata#NOTIFY_NEW_SMS} is {@code false} or
     * {@code POST_NOTIFICATIONS} permission is not granted (API 33+).
     *
     * @param sender Originating phone number / address; resolved to a contact name for display.
     * @param body   SMS body text.
     */
    public void notifyNewSms( @NonNull String sender, @NonNull String body ) {
        if( !settings.getBoolean( Metadata.NOTIFY_NEW_SMS ) ) return;
        if( lacksNotificationPermission() ) return;

        final String displayName = ContactsUtils.getDisplayName( context, sender );
        final String line = displayName + ": " + body;
        addLine( smsLines, line );
        newSmsCount++;

        final NotificationCompat.InboxStyle style = buildInboxStyle(
            smsLines, context.getResources().getQuantityString(
                R.plurals.notif_sms_summary, newSmsCount, newSmsCount ) );

        final Notification notif = new NotificationCompat.Builder( context, CHANNEL_NEW_SMS )
            .setSmallIcon( R.drawable.outline_sms_24 )
            .setContentTitle( context.getString( R.string.notif_new_sms_title ) )
            .setContentText( line )
            .setStyle( style )
            .setNumber( newSmsCount )
            .setContentIntent( buildTapIntent( AppScreenInfo.SMS_LIST ))
            .setAutoCancel( true )
            .build();

        postNotification( NOTIF_ID_SMS, notif );
    }

    /**
     * Post or update the "Blocked Call" InboxStyle notification.
     * <p>
     *  No-op if {@link Metadata#NOTIFY_BLOCKED_CALL} is {@code false} or
     * {@code POST_NOTIFICATIONS} permission is not granted (API 33+).
     *
     * @param number Phone number of the blocked caller; resolved to a contact name for display.
     */
    public void notifyBlockedCall( @NonNull String number ) {
        if( !settings.getBoolean( Metadata.NOTIFY_BLOCKED_CALL ) ) return;
        if( lacksNotificationPermission() ) return;

        final String displayName = ContactsUtils.getDisplayName( context, number );
        addLine( callLines, displayName );
        blockedCallCount++;

        final NotificationCompat.InboxStyle style = buildInboxStyle(
            callLines, context.getResources().getQuantityString(
                R.plurals.notif_calls_summary, blockedCallCount, blockedCallCount ) );

        final Notification notif = new NotificationCompat.Builder( context, CHANNEL_BLOCKED_CALL )
            .setSmallIcon( R.drawable.outline_block_24 )
            .setContentTitle( context.getString( R.string.notif_blocked_call_title ) )
            .setContentText( displayName )
            .setStyle( style )
            .setNumber( blockedCallCount )
            .setContentIntent( buildTapIntent( AppScreenInfo.CALL_LOG ))
            .setAutoCancel( true )
            .build();

        postNotification( NOTIF_ID_CALL, notif );
    }

    /**
     * Post or update the "Blocked SMS" notification: an InboxStyle list of the senders whose
     * messages were blocked and remain unread, with the total message count in the summary.
     * Cancels the notification when nothing is left unread.
     * <p>
     * No-op if {@code POST_NOTIFICATIONS} permission is not granted (API 33+).
     * Must not run on the main thread — it resolves contacts.
     *
     * @param senders Senders with unread, blocked messages, newest first.
     */
    public void notifyBlockedSms( @NonNull List<BlockedSender> senders ) {
        // This is invoked from a doOnNext in observeBlockedSenders(); an uncaught throw here
        // would terminate that Completable and, with no resubscription, silently end blocked-SMS
        // notifications for the rest of the process's life. Contain the failure to this one
        // update instead: log it and let the next emission try again.
        try {
            notifyBlockedSmsOrThrow( senders );
        } catch( RuntimeException ex ) {
            Utils.logError( TAG, "Error building blocked SMS notification", ex );
        }
    }

    private void notifyBlockedSmsOrThrow( @NonNull List<BlockedSender> senders ) {
        if( senders.isEmpty() ) {
            cancelNotification( NOTIF_ID_BLOCKED_SMS );
            return;
        }
        if( lacksNotificationPermission() ) return;

        final BlockedSmsLines content = BlockedSmsLines.build(
            senders, number -> ContactsUtils.getDisplayName( context, number ), MAX_LINES );

        final String summary = context.getResources().getQuantityString(
            R.plurals.notif_blocked_sms_summary, content.totalCount, content.totalCount );

        final NotificationCompat.InboxStyle style = buildInboxStyle( content.lines, summary );

        final Notification notif = new NotificationCompat.Builder( context, CHANNEL_BLOCKED_SMS )
            .setSmallIcon( R.drawable.outline_sms_24 )
            .setContentTitle( context.getString( R.string.notif_blocked_sms_title ) )
            .setContentText( content.collapsedText() )
            .setStyle( style )
            .setNumber( content.totalCount )
            .setContentIntent( buildTapIntent( AppScreenInfo.SMS_LIST ))
            .setAutoCancel( true )
            .build();

        postNotification( NOTIF_ID_BLOCKED_SMS, notif );
    }

    // ── Helpers ───────────────────────────────────────────────────────────────────────────

    @NonNull
    private static NotificationCompat.InboxStyle buildInboxStyle(
            @NonNull Collection<String> lines, @NonNull String summary ) {
        final NotificationCompat.InboxStyle style = new NotificationCompat.InboxStyle()
            .setSummaryText( summary );
        for( String line : lines ) style.addLine( line );
        return style;
    }

    @NonNull
    private PendingIntent buildTapIntent( @NonNull AppScreenInfo screen ) {
        final Intent intent = new Intent( context, MainActivity.class )
            .putExtra( AppConstants.TAG_TARGET_SCREEN, screen.name() )
            .addFlags( FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK );
        // Extras don't make PendingIntents different: one request code per screen,
        // otherwise FLAG_UPDATE_CURRENT would overwrite the other screen's extra
        return PendingIntent.getActivity( context, screen.ordinal(), intent,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT );
    }

    @SuppressLint("MissingPermission")
    private void postNotification( int id, @NonNull Notification notification ) {
        NotificationManagerCompat.from( context ).notify( id, notification );
    }

    @SuppressWarnings("SameParameterValue")
    private void cancelNotification( int id ) {
        NotificationManagerCompat.from( context ).cancel( id );
    }

    private boolean lacksNotificationPermission() {
        if( Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ) {
            return ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED;
        }
        return false;   // permission not required below API 33
    }

    private static void addLine( @NonNull Deque<String> deque, @NonNull String line ) {
        if( deque.size() >= MAX_LINES ) deque.pollFirst();
        deque.addLast( line );
    }
}
