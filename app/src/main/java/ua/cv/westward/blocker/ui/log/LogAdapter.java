package ua.cv.westward.blocker.ui.log;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import org.apache.commons.lang3.StringUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.LogItemBinding;
import ua.cv.westward.blocker.model.entity.LogEntity;

public class LogAdapter extends ListAdapter<LogEntity, LogAdapter.LogViewHolder> {

    // ================================================================
    // region SmsViewHolder

    public static class LogViewHolder extends RecyclerView.ViewHolder {
        final LogItemBinding binding;

        LogViewHolder( @NonNull LogItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull LogEntity entry, int color, String formattedDate ) {
            binding.logLevelIndicator.setBackgroundColor( color );
            binding.logTimestamp.setText( formattedDate );
            binding.logTag.setText( StringUtils.defaultString( entry.tag ));
            binding.logMessage.setText( StringUtils.defaultString( entry.message ));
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
            // Since LogEntity is immutable, if the IDs are the same, the contents are also the same.
            return a.id == b.id;
        }
    };

    // endregion

    // ================================================================
    // region Adapter

    private final LayoutInflater inflater;
    private final SimpleDateFormat dateFormatter;
    private final Date date = new Date();
    private final int colorDebug;
    private final int colorInfo;
    private final int colorWarn;
    private final int colorError;
    private final int colorPanic;

    public LogAdapter( @NonNull Context context ) {
        super( DIFF_CALLBACK );
        inflater = LayoutInflater.from( context );
        dateFormatter = new SimpleDateFormat( "yyyy-MM-dd HH:mm:ss.SSS", Locale.US );
        colorDebug = ContextCompat.getColor( context, R.color.log_level_debug );
        colorInfo  = ContextCompat.getColor( context, R.color.log_level_info );
        colorWarn  = ContextCompat.getColor( context, R.color.log_level_warn );
        colorError = ContextCompat.getColor( context, R.color.log_level_error );
        colorPanic = ContextCompat.getColor( context, R.color.log_level_panic );
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        return new LogViewHolder( LogItemBinding.inflate( inflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull LogViewHolder holder, int position ) {
        final LogEntity entry = getItem( position );
        holder.bind( entry, resolveColor( entry.priority ), formatDate( entry.timestamp ));
    }

    @Nullable
    private String formatDate( long timestamp ) {
        if( timestamp > 0 ) {
            date.setTime( timestamp );
            return dateFormatter.format( date );
        } else {
            return null;
        }
    }

    private int resolveColor( int priority ) {
        switch( priority ) {
            case android.util.Log.DEBUG:    return colorDebug;
            case android.util.Log.WARN:     return colorWarn;
            case android.util.Log.ERROR:    return colorError;
            case android.util.Log.ASSERT:   return colorPanic;
            case android.util.Log.INFO:
            default:                        return colorInfo;
        }
    }

    // endregion
}

