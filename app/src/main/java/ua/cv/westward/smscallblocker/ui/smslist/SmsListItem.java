package ua.cv.westward.smscallblocker.ui.smslist;

import androidx.annotation.NonNull;

import com.google.android.material.listitem.ListItemLayout;

import ua.cv.westward.smscallblocker.model.entity.SmsEntity;

/**
 * Created by Vladimir Kuts on 04.04.2026.
 */
public class SmsListItem {

    @NonNull
    public final SmsEntity entity;

    @ListItemLayout.Position
    public final int position;

    public SmsListItem( @NonNull SmsEntity entity, @ListItemLayout.Position int position ) {
        this.entity = entity;
        this.position = position;
    }
}
