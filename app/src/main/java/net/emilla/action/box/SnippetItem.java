package net.emilla.action.box;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;

import net.emilla.R;
import net.emilla.annotation.internal;
import net.emilla.config.SettingVals;
import net.emilla.sort.ItemSearchAdapter;
import net.emilla.sort.SearchItem;
import net.emilla.util.Toasts;

import java.util.function.Consumer;

public final class SnippetItem extends SearchItem {
    public SnippetItem(String name) {
        super(name);
    }

    @internal static ItemSearchAdapter<SnippetItem> adapter(
        LayoutInflater inflater,
        SharedPreferences prefs,
        Consumer<SnippetItem> itemClickAction
    ) {
        return new ItemSearchAdapter<SnippetItem>(
            inflater,
            SettingVals.snippets(prefs),
            itemClickAction,
            SnippetItem[]::new
        );
    }

    public String text(SharedPreferences prefs) {
        return SettingVals.snippet(prefs, this.displayName);
    }

    public void saveNew(Context ctx, SharedPreferences prefs, String text) {
        SettingVals.addSnippet(prefs, this.displayName, text);
        Toasts.show(ctx, R.string.toast_saved);
    }

    public void overwrite(Context ctx, SharedPreferences prefs, String text) {
        SettingVals.replaceSnippet(prefs, this.displayName, text);
        Toasts.show(ctx, R.string.toast_saved);
    }

    public void delete(Context ctx, SharedPreferences prefs) {
        SettingVals.removeSnippet(prefs, this.displayName);
        var res = ctx.getResources();
        Toasts.show(ctx, res.getString(R.string.toast_snippet_deleted, this.displayName));
    }
}
