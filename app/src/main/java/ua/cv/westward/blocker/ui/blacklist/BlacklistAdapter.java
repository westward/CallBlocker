package ua.cv.westward.blocker.ui.blacklist;

import static android.view.View.INVISIBLE;
import static android.view.View.VISIBLE;
import static com.google.android.material.listitem.SwipeableListItem.STATE_CLOSED;
import static com.google.android.material.listitem.SwipeableListItem.STATE_SWIPE_PRIMARY_ACTION;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.listitem.ListItemCardView;
import com.google.android.material.listitem.ListItemViewHolder;
import com.google.android.material.listitem.RevealableListItem;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.BlacklistItemBinding;
import ua.cv.westward.blocker.model.entity.BlacklistEntity;
import ua.cv.westward.blocker.ui.component.ContactInitialsDrawable;
import ua.cv.westward.blocker.utils.DateUtils;

public class BlacklistAdapter extends ListAdapter<BlacklistEntity, BlacklistAdapter.ViewHolder> {

    public interface OnBlacklistActionListener {
        void onItemEdit( @NonNull BlacklistEntity entry );
        void onItemRemove( @NonNull BlacklistEntity entry );
    }

    /* ViewHolder */

    public class ViewHolder extends ListItemViewHolder {
        private final BlacklistItemBinding binding;

        ViewHolder( @NonNull BlacklistItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
            // Click on card to edit
            binding.itemCardView.setOnClickListener( v -> shortClickListener() );
            binding.itemCardView.addSwipeCallback( new ListItemCardView.SwipeCallback() {
                @Override
                public void onSwipe( int swipeOffset ) {
                    // no-op
                }

                @Override
                public <T extends View & RevealableListItem> void onSwipeStateChanged( int newState, @NonNull T listItem, int revealGravity ) {
                    swipeStateListener( newState, revealGravity );
                }
            });
        }

        void bind( @NonNull BlacklistEntity entry, int position, int count ) {
            super.bind( position, count );
            // Icon
            final String initials = ContactInitialsDrawable.extractInitials( entry.phoneNumber );
            final ContactInitialsDrawable drawable = new ContactInitialsDrawable( iconTextColor, iconBgColor, initials );
            binding.blockIcon.setImageDrawable( drawable );
            // Phone number / sender name
            binding.phoneNumber.setText( entry.phoneNumber );
            // Timestamp
            final String ts = DateUtils.formatDateTime( entry.addedAt );
            binding.blockedAt.setText( context.getString( R.string.blacklist_blocked_at, ts ));
            // Indicators
            binding.indicatorSms.setVisibility( entry.blockSms ? VISIBLE : INVISIBLE );
            binding.indicatorCalls.setVisibility( entry.blockCalls ? VISIBLE : INVISIBLE );


            // Swipe delete button
            binding.blacklistDeleteBtn.setOnClickListener( v -> listener.onItemRemove( entry ));
        }

        private void shortClickListener() {
            final BlacklistEntity entity = getItem( getBindingAdapterPosition() );
            listener.onItemEdit( entity );
        }

        private void swipeStateListener( int newState, int revealGravity ) {
            if( newState == STATE_SWIPE_PRIMARY_ACTION ) {
                final int position = getBindingAdapterPosition();
                if( position != RecyclerView.NO_POSITION ) {
                    final BlacklistEntity entity = getItem( position );
                    if( revealGravity == Gravity.END ) {
                        listener.onItemRemove( entity );
                    }
                }
                itemView.postDelayed( () -> binding.itemLayout.setSwipeState( STATE_CLOSED, revealGravity ), 500 );
            }
        }
    }

    /* Adapter */

    private static final DiffUtil.ItemCallback<BlacklistEntity> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull BlacklistEntity a, @NonNull BlacklistEntity b ) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame( @NonNull BlacklistEntity a, @NonNull BlacklistEntity b ) {
            return a.phoneNumber.equals( b.phoneNumber )
                && a.blockCalls == b.blockCalls
                && a.blockSms == b.blockSms
                && a.addedAt == b.addedAt;
        }
    };

    private final Context context;
    private final LayoutInflater layoutInflater;
    private final OnBlacklistActionListener listener;

    private final int iconTextColor;
    private final int iconBgColor;

    public BlacklistAdapter( @NonNull Context context, OnBlacklistActionListener listener ) {
        super( DIFF_CALLBACK );
        this.context = context;
        this.layoutInflater = LayoutInflater.from( context );
        this.listener = listener;
        this.iconTextColor = ContextCompat.getColor( context, R.color.contact_initials );
        this.iconBgColor = ContextCompat.getColor( context, R.color.contact_background );
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType) {
        return new ViewHolder( BlacklistItemBinding.inflate( layoutInflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull ViewHolder holder, int position ) {
        holder.bind( getItem(position), position, getItemCount() );
    }
}
