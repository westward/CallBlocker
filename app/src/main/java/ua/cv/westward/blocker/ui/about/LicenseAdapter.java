package ua.cv.westward.blocker.ui.about;

import android.content.Intent;
import android.net.Uri;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.databinding.ItemLicenseBinding;

/**
 * RecyclerView adapter for the Licenses screen.
 * Each item displays library metadata with an expandable collapsed license text.
 */
public class LicenseAdapter extends RecyclerView.Adapter<LicenseAdapter.ViewHolder> {

    private final List<LicenseEntry> entries;

    public LicenseAdapter( @NonNull List<LicenseEntry> entries ) {
        this.entries = entries;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder( @NonNull ViewGroup parent, int viewType ) {
        final ItemLicenseBinding binding = ItemLicenseBinding.inflate(
            LayoutInflater.from( parent.getContext() ), parent, false );
        return new ViewHolder( binding );
    }

    @Override
    public void onBindViewHolder( @NonNull ViewHolder holder, int position ) {
        holder.bind( entries.get( position ) );
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    // ----------------------------------------------------------------

    class ViewHolder extends RecyclerView.ViewHolder {

        private final ItemLicenseBinding b;

        ViewHolder( @NonNull ItemLicenseBinding binding ) {
            super( binding.getRoot() );
            this.b = binding;
        }

        void bind( @NonNull LicenseEntry entry ) {
            b.textLibraryName.setText( entry.libraryName );
            b.textVersion.setText( entry.version );
            b.textCopyright.setText( entry.copyright );
            b.chipLicenseType.setText( entry.licenseType );
            b.textLicenseBody.setText( entry.licenseText );

            // Sync expanded state without animation on initial bind
            b.layoutExpanded.setVisibility( entry.expanded ? View.VISIBLE : View.GONE );
            b.iconExpand.setImageResource(
                entry.expanded ? R.drawable.outline_expand_less_24
                               : R.drawable.outline_expand_more_24 );

            // Toggle on header click
            b.layoutHeader.setOnClickListener( v -> toggleExpanded( entry ) );

            // "View full license" opens a browser
            b.btnViewFullLicense.setOnClickListener( v -> {
                final Intent intent = new Intent( Intent.ACTION_VIEW, Uri.parse( entry.licenseUrl ) );
                v.getContext().startActivity( intent );
            });
        }

        private void toggleExpanded( @NonNull LicenseEntry entry ) {
            entry.expanded = !entry.expanded;
            // Animate the expand / collapse
            TransitionManager.beginDelayedTransition(
                (ViewGroup) itemView, new AutoTransition() );
            b.layoutExpanded.setVisibility( entry.expanded ? View.VISIBLE : View.GONE );
            b.iconExpand.setImageResource(
                entry.expanded ? R.drawable.outline_expand_less_24
                               : R.drawable.outline_expand_more_24 );
        }
    }
}

