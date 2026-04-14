package ua.cv.westward.smscallblocker.ui.log;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;

import ua.cv.westward.smscallblocker.R;
import ua.cv.westward.smscallblocker.databinding.LogItemBinding;
import ua.cv.westward.smscallblocker.model.entity.LogEntity;
import ua.cv.westward.smscallblocker.model.entity.LogLevel;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class LogAdapter extends ListAdapter<LogEntity, LogAdapter.LogViewHolder> {

    // ================================================================
    // region ViewHolder

    static class LogViewHolder extends RecyclerView.ViewHolder {
        final LogItemBinding binding;

        LogViewHolder( @NonNull LogItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }
    }

    // endregion

    // ================================================================
    // region DiffUtil

    private static final DiffUtil.ItemCallback<LogEntity> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull LogEntity a, @NonNull LogEntity b ) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame( @NonNull LogEntity a, @NonNull LogEntity b ) {
            return a.id == b.id
                && a.timestamp == b.timestamp
                && a.level == b.level
                && Objects.equals( a.tag, b.tag )
                && Objects.equals( a.message, b.message );
        }
    };

    // endregion

    // ================================================================
    // region Adapter

    private final int colorDebug;
    private final int colorInfo;
    private final int colorWarn;
    private final int colorError;
    private final int colorPanic;

    public LogAdapter( @NonNull Context context ) {
        super( DIFF_CALLBACK );
        colorDebug = ContextCompat.getColor( context, R.color.log_level_debug );
        colorInfo  = ContextCompat.getColor( context, R.color.log_level_info );
        colorWarn  = ContextCompat.getColor( context, R.color.log_level_warn );
        colorError = ContextCompat.getColor( context, R.color.log_level_error );
        colorPanic = ContextCompat.getColor( context, R.color.log_level_panic );
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        return new LogViewHolder(
            LogItemBinding.inflate( LayoutInflater.from( parent.getContext() ), parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull LogViewHolder holder, int position ) {
        final LogEntity entry = getItem( position );
        final LogItemBinding b = holder.binding;

        b.logTimestamp.setText( DateUtils.formatDateTime( entry.timestamp ) );
        b.logTag.setText( entry.tag != null ? entry.tag : "" );
        b.logMessage.setText( entry.message != null ? entry.message : "" );

        final int color = resolveColor( entry.level );
        b.logLevelIndicator.setBackgroundColor( color );
        b.logTimestamp.setTextColor( color );
        b.logTag.setTextColor( color );

        // Bold text for warnings and above
        final boolean bold = entry.level == LogLevel.WARN
            || entry.level == LogLevel.ERROR
            || entry.level == LogLevel.PANIC;
        b.logMessage.setTypeface( null, bold ? Typeface.BOLD : Typeface.NORMAL );
        b.logMessage.setTextColor( color );
    }

    private int resolveColor( LogLevel level ) {
        if( level == null ) return colorInfo;
        switch( level ) {
            case DEBUG: return colorDebug;
            case WARN:  return colorWarn;
            case ERROR: return colorError;
            case PANIC: return colorPanic;
            case INFO:
            default:    return colorInfo;
        }
    }

    // endregion
}

