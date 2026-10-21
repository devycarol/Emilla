package net.emilla.datafield;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import net.emilla.command.ImeAction;
import net.emilla.wadget.ActionSurface;

public record IdSubcommand<A>(
    A id,
    @Override @StringRes int name,
    @Override @DrawableRes int icon,
    @Override ImeAction imeAction
) implements Subcommand<A> {
    @Override
    public boolean usesData() {
        return false;
    }

    @Override
    public A action(ActionSurface surface) {
        return id;
    }
}
