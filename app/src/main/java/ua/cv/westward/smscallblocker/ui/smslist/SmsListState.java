package ua.cv.westward.smscallblocker.ui.smslist;

import androidx.annotation.NonNull;

import ua.cv.westward.smscallblocker.ui.ScreenState;

/**
 * Created by Vladimir Kuts on 29.03.2026.
 */
public class SmsListState extends ScreenState<SmsListState.Builder> {

    @Override
    public Builder newBuilder() {
        return new Builder();
    }

    /* Builder */

    public static class Builder extends ScreenState.Builder<Builder> {

        @NonNull
        @Override
        protected SmsListState build() {
            return new SmsListState();
        }
    }
}
