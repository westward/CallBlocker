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

    protected StatsState( @NonNull Builder builder ) {
        super( builder );
        this.period      = builder.period;
        this.statsData   = builder.statsData;
        this.isLoading   = builder.isLoading;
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

        public Builder() {}

        private Builder( @NonNull StatsState state ) {
            super( state );
            this.period      = state.period;
            this.statsData   = state.statsData;
            this.isLoading   = state.isLoading;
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
    }
}

