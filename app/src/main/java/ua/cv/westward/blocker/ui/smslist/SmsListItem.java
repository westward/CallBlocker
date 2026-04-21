package ua.cv.westward.blocker.ui.smslist;

import androidx.annotation.NonNull;

import com.google.android.material.listitem.ListItemLayout;

import ua.cv.westward.blocker.model.entity.SmsEntity;
import ua.cv.westward.blocker.model.entity.SmsGroupSummary;

/**
 * Created by Vladimir Kuts on 04.04.2026.
 */
public class SmsListItem {

    @NonNull
    public final SmsEntity entity;

    @ListItemLayout.Position
    public final int position;

    /** Total number of SMS messages from this sender stored in the database. */
    public final int totalCount;

    /** Number of unread SMS messages from this sender. */
    public final int unreadCount;

    public SmsListItem( @NonNull SmsEntity entity, @ListItemLayout.Position int position ) {
        this( entity, position, 1, 0 );
    }

    public SmsListItem( @NonNull SmsGroupSummary summary, @ListItemLayout.Position int position ) {
        this( summary.toSmsEntity(), position, summary.totalCount, summary.unreadCount );
    }

    public SmsListItem( @NonNull SmsEntity entity, @ListItemLayout.Position int position, int totalCount, int unreadCount ) {
        this.entity      = entity;
        this.position    = position;
        this.totalCount  = totalCount;
        this.unreadCount = unreadCount;
    }
}
