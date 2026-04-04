package ua.cv.westward.smscallblocker.ui.smslist;

import androidx.annotation.NonNull;

import com.google.android.material.listitem.ListItemLayout;

import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;

/**
 * Created by Vladimir Kuts on 04.04.2026.
 */
public class SmsListItem {

    @NonNull
    public final SmsMessageEntity entity;

    @ListItemLayout.Position
    public final int position;

    public SmsListItem( @NonNull SmsMessageEntity entity, @ListItemLayout.Position int position ) {
        this.entity = entity;
        this.position = position;
    }
}
