package ua.cv.westward.blocker.ui.smslist;

import androidx.annotation.NonNull;

import com.google.android.material.listitem.ListItemLayout;

import ua.cv.westward.blocker.model.entity.SmsEntity;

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
