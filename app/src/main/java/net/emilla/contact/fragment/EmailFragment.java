package net.emilla.contact.fragment;

import static net.emilla.contact.adapter.ContactEmailAdapter.INDEX_ADDRESS;

import android.database.Cursor;

import androidx.annotation.Nullable;

import net.emilla.contact.adapter.ContactCursorAdapter;
import net.emilla.contact.adapter.ContactEmailAdapter;

public final class EmailFragment extends ContactsFragment<String> {
    public static EmailFragment newInstance() {
        return newInstance(new EmailFragment(), true);
    }

    @Override
    protected ContactCursorAdapter cursorAdapter() {
        return new ContactEmailAdapter(requireContext());
    }

    @Override @Nullable
    protected String selectedContactsInternal(ContactCursorAdapter adapter, Cursor cur) {
        return multiSelectedCsv(adapter, cur, INDEX_ADDRESS);
    }

    @Nullable
    public String subject() {
        // Todo
        return null;
    }
}
