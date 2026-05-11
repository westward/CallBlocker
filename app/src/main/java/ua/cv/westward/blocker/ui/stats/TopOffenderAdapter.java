package ua.cv.westward.blocker.ui.stats;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.stats.TopOffender;

/**
 * RecyclerView adapter for the Top Offenders list on the Stats screen.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
public class TopOffenderAdapter extends RecyclerView.Adapter<TopOffenderAdapter.ViewHolder> {

    public interface OnUnblockListener {
        void onUnblock( @NonNull String phoneNumber );
    }

    private final List<TopOffender>  items    = new ArrayList<>();
    private final OnUnblockListener  listener;

    public TopOffenderAdapter( @NonNull OnUnblockListener listener ) {
        this.listener = listener;
    }

    public void submitList( @NonNull List<TopOffender> newList ) {
        items.clear();
        items.addAll( newList );
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        final View view = LayoutInflater.from( parent.getContext() )
            .inflate( R.layout.item_top_offender, parent, false );
        return new ViewHolder( view );
    }

    @Override
    public void onBindViewHolder( @NonNull ViewHolder holder, int position ) {
        final TopOffender item = items.get( position );
        holder.rank.setText( String.valueOf( position + 1 ) );
        holder.phoneNumber.setText( item.phoneNumber );
        holder.blockedCount.setText( holder.itemView.getContext()
            .getString( R.string.stats_times_blocked, item.blockedCount ) );
        holder.unblockBtn.setOnClickListener( v -> listener.onUnblock( item.phoneNumber ) );
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView     rank;
        final TextView     phoneNumber;
        final TextView     blockedCount;
        final MaterialButton unblockBtn;

        ViewHolder( @NonNull View itemView ) {
            super( itemView );
            rank         = itemView.findViewById( R.id.offender_rank );
            phoneNumber  = itemView.findViewById( R.id.offender_number );
            blockedCount = itemView.findViewById( R.id.offender_count );
            unblockBtn   = itemView.findViewById( R.id.offender_unblock_btn );
        }
    }
}

