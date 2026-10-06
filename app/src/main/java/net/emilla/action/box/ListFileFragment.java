package net.emilla.action.box;

import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.emilla.R;
import net.emilla.activity.AssistActivity;
import net.emilla.config.SettingVals;
import net.emilla.content.ResultLaunchers;
import net.emilla.cursor.Cursors;
import net.emilla.cursor.FileDisplayName;
import net.emilla.databinding.FragmentNotesBinding;
import net.emilla.util.MimeTypes;

public final class ListFileFragment extends ActionBox {
    private final ActivityResultLauncher<String[]> mFileSwitcher = registerForActivityResult(
        new OpenDocument(),
        this::onFileChosen
    );

    public ListFileFragment() {
        super(R.layout.fragment_notes);
    }

    public static ListFileFragment newInstance() {
        return new ListFileFragment();
    }

    private /*late*/ FragmentNotesBinding mBinding;
    private /*late*/ ListFileAdapter mAdapter;

    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mBinding = FragmentNotesBinding.bind(view);
        Toolbar toolbar = mBinding.toolbar;
        toolbar.inflateMenu(R.menu.list_file_toolbar);
        toolbar.setOnMenuItemClickListener(menuItem -> {
            if (menuItem.getItemId() == R.id.switch_file) {
                switchFile();
                return true;
            }
            return false;
        });

        var act = (AssistActivity) requireActivity();
        RecyclerView recycler = mBinding.recycler;

        var manager = new LinearLayoutManager(act);
        recycler.setLayoutManager(manager);

        var res = act.getResources();
        var inflater = act.getLayoutInflater();
        mAdapter = new ListFileAdapter(res, inflater);
        recycler.setAdapter(mAdapter);

        TextView fileRequester = mBinding.fileRequester;
        fileRequester.setText(R.string.request_todo_file);
        fileRequester.setOnClickListener((View v) -> switchFile());

        var cr = act.getContentResolver();
        var prefs = act.getSharedPreferences();
        Uri todoFile = SettingVals.todoFile(prefs);
        if (todoFile != null) {
            boolean __ = loadFile(cr, prefs, todoFile);
        }
    }

    @Override
    public void onDestroyView() {
        mBinding = null;
        mAdapter = null;
        super.onDestroyView();
    }

    private void switchFile() {
        var act = (AssistActivity) requireActivity();

        String[] mimeTypes = { MimeTypes.ANY_TEXT };
        boolean __ = ResultLaunchers.tryLaunch(act, mFileSwitcher, mimeTypes);
    }

    private void onFileChosen(@Nullable Uri file) {
        if (file == null) {
            return;
        }

        var act = (AssistActivity) requireActivity();
        var cr = act.getContentResolver();
        var prefs = act.getSharedPreferences();

        if (loadFile(cr, prefs, file)) {
            int takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
            // todo: this should probably be checked for in the result contract. if these flags
            //  aren't given by the intent, the URI should be null to indicate failure. check the
            //  intent flags and try-catch a SecurityException in a custom contract. also this will
            //  almost never happen.
            cr.takePersistableUriPermission(file, takeFlags);
            SettingVals.setTodoFile(prefs, file);
        }
    }

    private boolean loadFile(ContentResolver cr, SharedPreferences prefs, Uri file) {
        boolean loaded = loadedFile(cr, file);
        if (loaded) {
            mBinding.recycler.setVisibility(View.VISIBLE);
            mBinding.fileRequester.setVisibility(View.GONE);
        } else {
            SettingVals.forgetTodoFile(prefs);

            mBinding.toolbar.setTitle(R.string.command_todo);

            mBinding.recycler.setVisibility(View.GONE);
            mBinding.fileRequester.setVisibility(View.VISIBLE);
        }
        return loaded;
    }

    private boolean loadedFile(ContentResolver cr, Uri file) {
        String filename = Cursors.extractFirst(cr, file, FileDisplayName.INSTANCE);
        if (filename == null || !mAdapter.loadFile(cr, file)) {
            return false;
        }

        int dotIndex = filename.lastIndexOf('.');
        if (0 < dotIndex && dotIndex < filename.length() - 1 && filename.indexOf('.') == dotIndex) {
            filename = filename.substring(0, dotIndex);
        }

        mBinding.toolbar.setTitle(filename);
        return true;
    }

    @Nullable
    public Uri file() {
        return mAdapter.file();
    }

    public TriResult addTask(ContentResolver cr, String task) {
        return mAdapter.addItem(cr, task);
    }

    @Nullable
    public TriResult completeSelection(ContentResolver cr) {
        return mAdapter.dismissSelection(cr);
    }
}
