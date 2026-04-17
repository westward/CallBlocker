package ua.cv.westward.smscallblocker.ui.base;

import androidx.annotation.NonNull;
import androidx.lifecycle.MutableLiveData;

/**
 * Created by Vladimir Kuts on 18.04.2026.
 */
public abstract class VMState {

    public abstract Builder newBuilder( MutableLiveData<VMState> liveData );

    /* Builder */

    public static abstract class Builder {

        final MutableLiveData<VMState> liveData;

        protected Builder( MutableLiveData<VMState> liveData ) {
            this.liveData = liveData;
        }

        public abstract void apply();

        protected void apply( @NonNull VMState state ) {
            liveData.setValue( state );
        }
    }
}
