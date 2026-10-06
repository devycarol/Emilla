package net.emilla.contact.adapter;

import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.provider.ContactsContract.Contacts;
import android.util.SparseBooleanArray;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import net.emilla.R;
import net.emilla.contact.ContactItemView;

import java.util.Arrays;

public abstract class ContactCursorAdapter extends RecyclerView.Adapter<ContactCursorAdapter.ViewHolder> {
    protected static final String[] BASE_COLS = {
        Contacts._ID,
        Contacts.LOOKUP_KEY,
        Contacts.DISPLAY_NAME_PRIMARY,
        Contacts.PHOTO_THUMBNAIL_URI,
        Contacts.STARRED,
    };

    public static final int INDEX_ID = 0;
    public static final int INDEX_KEY = 1;
    public static final int INDEX_NAME = 2;
    public static final int INDEX_PHOTO = 3;
    public static final int INDEX_STARRED = 4;

    protected static String[] projection(String[] addCols) {
        String[] fromCols = ContactCursorAdapter.BASE_COLS;
        String[] projection = Arrays.copyOf(fromCols, fromCols.length + addCols.length);
        System.arraycopy(addCols, 0, projection, fromCols.length, addCols.length);
        return projection;
    }

    protected static Uri deduplicate(Uri uri) {
        return uri.buildUpon()
            .appendQueryParameter(ContactsContract.REMOVE_DUPLICATE_ENTRIES, "true")
            .build()
        ;
    }

    protected static Uri deduplicateFilter(Uri filterUri, String search) {
        return filterUri.buildUpon()
            .appendPath(search)
            .appendQueryParameter(ContactsContract.REMOVE_DUPLICATE_ENTRIES, "true")
            .build()
        ;
    }

    public interface OnItemClickListener {
        void onItemClick(View view, int position);
    }

    public interface OnItemLongClickListener {
        boolean onItemLongClick(View view, int position);
    }

    protected final Resources resources;
    private final LayoutInflater mInflater;
    @Nullable
    private Cursor mCursor;
    private final SparseBooleanArray mSelectedPositions = new SparseBooleanArray();
    private boolean mHasMultiSelect;
    private OnItemClickListener mOnItemClickListener;
    private OnItemLongClickListener mOnItemLongClickListener;

    protected ContactCursorAdapter(Context ctx) {
        this.resources = ctx.getResources();
        mInflater = LayoutInflater.from(ctx);
    }

    public void setHasMultiSelect(boolean hasMultiSelect) {
        mHasMultiSelect = hasMultiSelect;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        mOnItemClickListener = listener;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
        mOnItemLongClickListener = listener;
    }

    public abstract Uri contentUri();
    public abstract Uri filterUri(String search);
    public abstract String[] projection();

    @Nullable
    public Cursor getCursor() {
        return mCursor;
    }

    public void swapCursor(@Nullable Cursor newCursor) {
        if (mCursor == newCursor) {
            return;
        }
        mCursor = newCursor;
        mSelectedPositions.clear();
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return mCursor != null && !mCursor.isClosed() ? mCursor.getCount() : 0;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = mInflater.inflate(R.layout.contact_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        if (mCursor == null || mCursor.isClosed() || !mCursor.moveToPosition(position)) {
            return;
        }

        bindView(holder.itemView, holder.itemView.getContext(), mCursor);

        if (holder.itemView instanceof ContactItemView itemView) {
            boolean isSelected = isItemChecked(position);
            itemView.markSelected(isSelected);
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
                return;
            }

            toggleSelection(pos);
            if (mOnItemClickListener != null) {
                mOnItemClickListener.onItemClick(v, pos);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) {
                return false;
            }

            if (mOnItemLongClickListener != null) {
                return mOnItemLongClickListener.onItemLongClick(v, pos);
            }

            return false;
        });
    }

    public abstract void bindView(View view, Context ctx, Cursor cur);

    private void toggleSelection(int position) {
        if (mHasMultiSelect) {
            boolean currentState = mSelectedPositions.get(position, false);
            if (currentState) {
                mSelectedPositions.delete(position);
            } else {
                mSelectedPositions.put(position, true);
            }
            notifyItemChanged(position);
        } else {
            int prevSelected = getCheckedItemPosition();
            if (prevSelected != RecyclerView.NO_POSITION && prevSelected != position) {
                mSelectedPositions.delete(prevSelected);
                notifyItemChanged(prevSelected);
            }
            mSelectedPositions.clear();
            mSelectedPositions.put(position, true);
            notifyItemChanged(position);
        }
    }

    public void setItemChecked(int position, boolean checked) {
        if (checked) {
            if (!mHasMultiSelect) {
                mSelectedPositions.clear();
            }
            mSelectedPositions.put(position, true);
        } else {
            mSelectedPositions.delete(position);
        }
        notifyItemChanged(position);
    }

    public boolean isItemChecked(int position) {
        return mSelectedPositions.get(position, false);
    }

    public SparseBooleanArray getCheckedItemPositions() {
        return mSelectedPositions;
    }

    public int getCheckedItemPosition() {
        for (int i = 0; i < mSelectedPositions.size(); i++) {
            if (mSelectedPositions.valueAt(i)) {
                return mSelectedPositions.keyAt(i);
            }
        }
        return RecyclerView.NO_POSITION;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public ViewHolder(View itemView) {
            super(itemView);
        }
    }
}
