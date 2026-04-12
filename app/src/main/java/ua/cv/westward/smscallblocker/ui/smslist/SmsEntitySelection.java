package ua.cv.westward.smscallblocker.ui.smslist;

import java.util.List;

import ua.cv.westward.smscallblocker.model.entity.SmsEntity;

/**
 * Created by Vladimir Kuts on 12.04.2026.
 */
public class SmsEntitySelection {
    public final List<SmsEntity> messages;

    public SmsEntitySelection( List<SmsEntity> selectedMessages ) {
        this.messages = selectedMessages;
    }
}
