package net.emilla.contact.fragment;

import static net.emilla.chime.Chime.RESUME;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract.Contacts;
import android.util.SparseBooleanArray;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.CursorLoader;
import androidx.loader.content.Loader;

import net.emilla.R;
import net.emilla.action.Gadget;
import net.emilla.action.box.ActionBox;
import net.emilla.activity.AssistActivity;
import net.emilla.contact.ContactItemView;
import net.emilla.contact.MultiSearch;
import net.emilla.contact.adapter.ContactCursorAdapter;
import net.emilla.databinding.FragmentContactsBinding;
import net.emilla.util.Intents;
import net.emilla.util.Permission;
import net.emilla.wadget.ActionSurface;

import java.util.ArrayList;

public abstract class ContactsFragment<T> extends ActionBox implements
    Gadget,
    LoaderManager.LoaderCallbacks<Cursor>
{
    private FragmentContactsBinding mBinding;

    private /*late*/ ContactCursorAdapter mCursorAdapter;
    @Nullable
    private String mSearchString = null;

    private /*late*/ boolean mHasMultiSelect;

    public ContactsFragment() {
        super(R.layout.fragment_contacts);
    }

    protected static <F extends ContactsFragment<?>> F newInstance(F base, boolean multiSelect) {
        var args = new Bundle();
        args.putBoolean("multiSelect", multiSelect);
        base.setArguments(args);

        return base;
    }

    @Override
    public final void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        mHasMultiSelect = requireArguments().getBoolean("multiSelect");
        mBinding = FragmentContactsBinding.bind(view);

        if (Permission.CONTACTS.has(requireContext())) {
            populateContacts();
        } else {
            deactivateContacts();
        }
    }

    @Override
    public void onDestroyView() {
        mBinding = null;
        super.onDestroyView();
    }

    private void deactivateContacts() {
        mBinding.contactList.setVisibility(View.GONE);
        mBinding.permissionContainer.setVisibility(View.VISIBLE);
        mBinding.permissionButton.setOnClickListener(v -> {
            var act = (AssistActivity) requireActivity();
            Permission.CONTACTS.with(
                act,
                this::activateContacts,
                () -> startActivity(Intents.appInfo()),
                () -> act.chime(RESUME)
            );
        });
    }

    private void activateContacts() {
        mBinding.permissionContainer.setVisibility(View.GONE);
        mBinding.contactList.setVisibility(View.VISIBLE);
        populateContacts();
    }

    private void populateContacts() {
        mCursorAdapter = cursorAdapter();
        mCursorAdapter.setHasMultiSelect(mHasMultiSelect);

        mCursorAdapter.setOnItemClickListener(this::onItemClick);
        mCursorAdapter.setOnItemLongClickListener(this::onItemLongClick);

        mBinding.contactList.setAdapter(mCursorAdapter);
        LoaderManager.getInstance(this).initLoader(0, null, this);
    }

    protected abstract ContactCursorAdapter cursorAdapter();

    @Override
    public final void instruct(ActionSurface surface, @Nullable String search) {
        mSearchString = search;
        var ctx = getContext();
        if (ctx == null || !Permission.CONTACTS.has(ctx)) {
            return;
        }

        LoaderManager.getInstance(this).restartLoader(0, null, this);
    }

    @Override
    public final Loader<Cursor> onCreateLoader(int id, @Nullable Bundle args) {
        Uri uri;
        String selection;
        String[] selectionArgs;
        if (mSearchString != null) {
            String baseSelection = Contacts.DISPLAY_NAME_PRIMARY + " LIKE ?";
            if (mHasMultiSelect) {
                var ms = MultiSearch.instance(baseSelection, mSearchString);
                if (ms.hasMultipleTerms()) {
                    return makeLoader(
                        mCursorAdapter.contentUri(),
                        ms.selection(),
                        ms.selectionArgs()
                    );
                }
            }

            uri = mCursorAdapter.filterUri(mSearchString);
            selection = baseSelection;
            selectionArgs = new String[]{'%' + mSearchString + '%'};
        } else {
            uri = mCursorAdapter.contentUri();
            selection = null;
            selectionArgs = null;
        }

        return makeLoader(uri, selection, selectionArgs);
    }

    private CursorLoader makeLoader(
        Uri uri,
        @Nullable String selection,
        @Nullable String[] selectionArgs
    ) {
        return new CursorLoader(
            requireContext(),
            uri,
            mCursorAdapter.projection(),
            selection,
            selectionArgs,
            Contacts.STARRED + " DESC, " + Contacts.SORT_KEY_PRIMARY + " ASC"
        );
        // Todo: prioritize results that start with the query.
    }

    @Override
    public final void onLoadFinished(Loader<Cursor> loader, Cursor data) {
        mCursorAdapter.swapCursor(data);
    }

    @Override
    public final void onLoaderReset(Loader<Cursor> loader) {
        mCursorAdapter.swapCursor(null);
    }

    private void onItemClick(View view, int pos) {
        if (mHasMultiSelect) {
            var item = (ContactItemView) view;
            item.markSelected(mCursorAdapter.isItemChecked(pos));
        }
    }

    private boolean onItemLongClick(View view, int pos) {
        if (!mCursorAdapter.isItemChecked(pos)) {
            return false;
        }

        mCursorAdapter.setItemChecked(pos, false);
        var item = (ContactItemView) view;
        item.markSelected(false);
        return true;
    }

    @Nullable
    public final T selectedContacts() {
        // todo: when there's only one contact, highlight it to indicate it's automatically selected.
        // TODO ACC: have a more available feedback for users to know which contacts are
        //  selected without having to scour the whole list.
        if (Permission.CONTACTS.has(requireContext())) {
            Cursor cur = mCursorAdapter.getCursor();
            if (cur == null || cur.isClosed()) {
                return null;
            }

            return selectedContactsInternal(mCursorAdapter, cur);
        }
        return null;
    }

    @Nullable
    protected abstract T selectedContactsInternal(ContactCursorAdapter adapter, Cursor cur);

    @Nullable
    protected final String multiSelectedCsv(ContactCursorAdapter adapter, Cursor cur, int colIndex) {
        int count = cur.getCount();
        if (count == 1) {
            cur.moveToFirst();
            return cur.getString(colIndex);
        }

        if (count > 1) {
            if (mHasMultiSelect) {
                SparseBooleanArray selecteds = adapter.getCheckedItemPositions();
                var validPositions = new ArrayList<Integer>();
                for (int i = 0; i < selecteds.size(); ++i) {
                    if (selecteds.valueAt(i)) {
                        validPositions.add(selecteds.keyAt(i));
                    }
                }
                if (validPositions.isEmpty()) {
                    return null;
                }

                int firstPos = validPositions.get(0).intValue();
                if (!cur.moveToPosition(firstPos)) {
                    return null;
                }
                String firstContact = cur.getString(colIndex);

                if (validPositions.size() == 1) {
                    return firstContact;
                }

                var contacts = new StringBuilder(firstContact);
                for (int i = 1; i < validPositions.size(); ++i) {
                    int pos = validPositions.get(i).intValue();
                    if (cur.moveToPosition(pos)) {
                        contacts.append(',').append(cur.getString(colIndex));
                    }
                }
                return contacts.toString();
            }

            int pos = adapter.getCheckedItemPosition();
            if (cur.moveToPosition(pos)) {
                return cur.getString(colIndex);
            }
        }

        return null;
    }
}
