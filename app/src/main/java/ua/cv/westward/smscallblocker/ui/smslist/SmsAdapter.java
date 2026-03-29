package ua.cv.westward.smscallblocker.ui.smslist;

import static com.google.android.material.listitem.SwipeableListItem.STATE_CLOSED;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.listitem.ListItemCardView;
import com.google.android.material.listitem.ListItemViewHolder;
import com.google.android.material.listitem.RevealableListItem;
import com.google.android.material.listitem.SwipeableListItem;

import ua.cv.westward.smscallblocker.databinding.SmsHeaderItemBinding;
import ua.cv.westward.smscallblocker.databinding.SmsItemBinding;
import ua.cv.westward.smscallblocker.model.entity.SmsMessageEntity;
import ua.cv.westward.smscallblocker.utils.DateUtils;

public class SmsAdapter extends ListAdapter<SmsListItem, RecyclerView.ViewHolder> {

    public interface OnSmsActionListener {
        void onDelete( @NonNull SmsMessageEntity msg );
        void onBlock( @NonNull SmsMessageEntity msg );
        void onSwipe( @NonNull SmsMessageEntity msg, @SwipeableListItem.SwipeState int newState );
    }

    /* ---- DateHeaderViewHolder ---- */

    static class DateHeaderViewHolder extends RecyclerView.ViewHolder {
        private final SmsHeaderItemBinding binding;

        DateHeaderViewHolder( @NonNull SmsHeaderItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull SmsListItem.DateHeader header ) {
            binding.headerDateText.setText( header.dateLabel );
        }
    }

    /* ---- SmsViewHolder ---- */

    class SmsViewHolder extends ListItemViewHolder {
        private final SmsItemBinding binding;

        SmsViewHolder( @NonNull SmsItemBinding binding ) {
            super( binding.getRoot() );
            this.binding = binding;
        }

        void bind( @NonNull SmsMessageEntity msg ) {
            super.bind( msg.indexInSection, msg.sectionCount );
            binding.sender.setText( msg.sender );
            binding.smsDate.setText( DateUtils.formatDate( msg.timestamp ));
            binding.smsTime.setText( DateUtils.formatTime( msg.timestamp ));
            binding.smsBody.setText( msg.body );

            binding.btnBlock.setOnClickListener( v -> listener.onBlock( msg ) );
            binding.btnDelete.setOnClickListener( v -> listener.onDelete( msg ) );
            binding.itemCardView.addSwipeCallback( new ListItemCardView.SwipeCallback() {
                @Override
                public void onSwipe( int swipeOffset ) {
                    // no-op
                }

                @Override
                public <T extends View & RevealableListItem> void onSwipeStateChanged( int newState, @NonNull T listItem, int revealGravity ) {
                    if( newState == STATE_CLOSED ) {
                        listener.onSwipe( msg, newState );
                    }
                }
            });
        }
    }

    /* ---- Adapter ---- */

    private final LayoutInflater layoutInflater;
    private final OnSmsActionListener listener;

    private static final DiffUtil.ItemCallback<SmsListItem> DIFF_CALLBACK = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame( @NonNull SmsListItem a, @NonNull SmsListItem b ) {
            if( a.getItemType() != b.getItemType() ) return false;
            if( a instanceof SmsListItem.DateHeader ) {
                return ((SmsListItem.DateHeader) a).dateLabel.equals( ((SmsListItem.DateHeader) b).dateLabel );
            } else {
                return ((SmsListItem.SmsItem) a).entity.id == ((SmsListItem.SmsItem) b).entity.id;
            }
        }

        @Override
        public boolean areContentsTheSame( @NonNull SmsListItem a, @NonNull SmsListItem b ) {
            if( a instanceof SmsListItem.DateHeader ) {
                return a.getLabel().equals( b.getLabel() );
            } else {
                final SmsMessageEntity ea = ((SmsListItem.SmsItem) a).entity;
                final SmsMessageEntity eb = ((SmsListItem.SmsItem) b).entity;
                return ea.sender.equals( eb.sender )
                    && ea.body.equals( eb.body )
                    && ea.timestamp == eb.timestamp
                    && ea.indexInSection == eb.indexInSection
                    && ea.sectionCount == eb.sectionCount;
            }
        }
    };

    public SmsAdapter( @NonNull Context context, OnSmsActionListener listener ) {
        super( DIFF_CALLBACK );
        this.layoutInflater = LayoutInflater.from( context );
        this.listener = listener;
    }

    @Override
    public int getItemViewType( int position ) {
        return getItem( position ).getItemType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        return viewType == SmsListItem.TYPE_HEADER
            ? new DateHeaderViewHolder( SmsHeaderItemBinding.inflate( layoutInflater, parent, false ))
            : new SmsViewHolder( SmsItemBinding.inflate( layoutInflater, parent, false ));
    }

    @Override
    public void onBindViewHolder( @NonNull RecyclerView.ViewHolder holder, int position ) {
        final SmsListItem item = getItem( position );
        if( holder instanceof DateHeaderViewHolder ) {
            ((DateHeaderViewHolder) holder).bind( (SmsListItem.DateHeader) item );
        } else if( holder instanceof SmsViewHolder ) {
            ((SmsViewHolder) holder).bind( ((SmsListItem.SmsItem) item).entity );
        }
    }
}
