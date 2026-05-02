package ua.cv.westward.blocker.ui.component;

import android.content.Context;
import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.utils.Utils;

public class SegmentedListDecoration extends RecyclerView.ItemDecoration {
    private final int spacing;

    public SegmentedListDecoration( @NonNull Context context ) {
        this.spacing = context.getResources().getDimensionPixelSize( R.dimen.segmented_item_padding );
    }

    public SegmentedListDecoration( @NonNull Context context, int spacing ) {
        this.spacing = Utils.dpToPx( context, spacing );
    }

    @Override
    public void getItemOffsets( @NonNull Rect outRect, @NonNull View view,
                                @NonNull RecyclerView parent, @NonNull RecyclerView.State state ) {
        if( parent.getChildAdapterPosition( view ) > 0 ) {
            outRect.top = spacing;
        }
    }
}
