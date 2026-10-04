package net.emilla.command.core;

import android.content.Intent;
import android.content.pm.PackageManager;

import androidx.annotation.Nullable;

import net.emilla.annotation.internal;
import net.emilla.command.app.AppEntry;
import net.emilla.util.Intents;
import net.emilla.wadget.ActionSurface;

final class Uninstall extends OpenCommand {
    @internal Uninstall(ActionSurface surface) {
        super(surface, CoreEntry.UNINSTALL);
    }

    @Override @Nullable
    protected Intent defaultIntent() {
        return null;
    }

    @Override
    protected Intent makeIntent(AppEntry app, PackageManager pm) {
        return Intents.uninstallApp(app.pkg, pm);
    }
}
