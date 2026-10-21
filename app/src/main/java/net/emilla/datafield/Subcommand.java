package net.emilla.datafield;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import net.emilla.command.ImeAction;
import net.emilla.wadget.ActionSurface;

public sealed interface Subcommand<A> permits IdSubcommand, DataSubcommand {
    @StringRes
    int name();
    @DrawableRes
    int icon();
    boolean usesData();
    ImeAction imeAction();
    A action(ActionSurface surface);
}
