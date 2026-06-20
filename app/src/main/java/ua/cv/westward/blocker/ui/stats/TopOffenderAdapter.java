package ua.cv.westward.blocker.ui.stats;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.TopOffenderItemBinding;
import ua.cv.westward.blocker.model.stats.TopOffender;
import ua.cv.westward.blocker.utils.ContactInfo;
import ua.cv.westward.blocker.utils.ContactsUtils;

/**
 * RecyclerView adapter for the Top Offenders list on the Stats screen.
 * <p>
 * Created by Vladimir Kuts on 11.05.2026.
 */
public class TopOffenderAdapter extends RecyclerView.Adapter<TopOffenderAdapter.ViewHolder> {

    /* OnUnblockListener */

    public interface OnUnblockListener {
        void onUnblock( @NonNull String phoneNumber );
    }

    /* ViewHolder */

    public class ViewHolder extends RecyclerView.ViewHolder {
        private final TopOffenderItemBinding binding;

        ViewHolder( @NonNull TopOffenderItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull TopOffender item, int position ) {
            final ContactInfo info = ContactsUtils.getContactInfo( context, item.phoneNumber );
            final String displayName = (info != null && info.displayName != null) ? info.displayName : item.phoneNumber;

            binding.offenderRank.setText( String.valueOf( position + 1 ));
            binding.offenderNumber.setText( displayName );
            binding.offenderCount.setText( context.getString( R.string.stats_times_blocked, (int) item.blockedCount ));
            binding.unblockBtn.setOnClickListener( v -> listener.onUnblock( item.phoneNumber ));
        }
    }

    /* TopOffenderAdapter */

    private final Context context;
    private final List<TopOffender> items = new ArrayList<>();
    private final OnUnblockListener listener;

    public TopOffenderAdapter( @NonNull Context context, @NonNull OnUnblockListener listener ) {
        this.context = context;
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submitList( @NonNull List<TopOffender> newList ) {
        items.clear();
        items.addAll( newList );
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        final LayoutInflater inflater = LayoutInflater.from( parent.getContext() );
        return new ViewHolder( TopOffenderItemBinding.inflate( inflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull ViewHolder holder, int position ) {
        final TopOffender item = items.get( position );
        holder.bind( item, position );
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}

