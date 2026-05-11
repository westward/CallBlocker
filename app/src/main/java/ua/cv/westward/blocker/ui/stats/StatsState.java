package ua.cv.westward.blocker.ui.stats;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import ua.cv.westward.blocker.model.stats.StatsData;
import ua.cv.westward.blocker.model.stats.StatsPeriod;
import ua.cv.westward.blocker.ui.base.ViewModelState;

/**
 * Immutable UI state for the Stats screen.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
public class StatsState extends ViewModelState {

    public final StatsPeriod period;
    @Nullable
    public final StatsData   statsData;
    public final boolean     isLoading;
    public final boolean     blockCalls;
    public final boolean     blockSms;
    public final boolean     blockUnknown;

    protected StatsState( @NonNull Builder builder ) {
        super( builder );
        this.period      = builder.period;
        this.statsData   = builder.statsData;
        this.isLoading   = builder.isLoading;
        this.blockCalls  = builder.blockCalls;
        this.blockSms    = builder.blockSms;
        this.blockUnknown = builder.blockUnknown;
    }

    @Override
    public Builder newBuilder() {
        return new Builder( this );
    }

    /* Builder */

    public static class Builder extends ViewModelState.Builder<Builder, StatsState> {

        private StatsPeriod period      = StatsPeriod.TODAY;
        private StatsData   statsData   = null;
        private boolean     isLoading   = false;
        private boolean     blockCalls  = true;
        private boolean     blockSms    = true;
        private boolean     blockUnknown = false;

        public Builder() {}

        private Builder( @NonNull StatsState state ) {
            super( state );
            this.period      = state.period;
            this.statsData   = state.statsData;
            this.isLoading   = state.isLoading;
            this.blockCalls  = state.blockCalls;
            this.blockSms    = state.blockSms;
            this.blockUnknown = state.blockUnknown;
        }

        @NonNull
        @Override
        public StatsState build() {
            return new StatsState( this );
        }

        public Builder period( StatsPeriod period ) {
            this.period = period;
            return this;
        }

        public Builder statsData( @Nullable StatsData statsData ) {
            this.statsData = statsData;
            return this;
        }

        public Builder isLoading( boolean isLoading ) {
            this.isLoading = isLoading;
            return this;
        }

        public Builder blockCalls( boolean blockCalls ) {
            this.blockCalls = blockCalls;
            return this;
        }

        public Builder blockSms( boolean blockSms ) {
            this.blockSms = blockSms;
            return this;
        }

        public Builder blockUnknown( boolean blockUnknown ) {
            this.blockUnknown = blockUnknown;
            return this;
        }
    }
}

