package net.emilla.command.core;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.RequiresApi;

import net.emilla.annotation.internal;
import net.emilla.command.app.AppEntry;
import net.emilla.util.Intents;
import net.emilla.wadget.ActionSurface;

final class Notifications extends OpenCommand {
    @internal Notifications(ActionSurface surface) {
        super(surface, CoreEntry.NOTIFICATIONS);
    }

    @Override @RequiresApi(Build.VERSION_CODES.O)
    protected Intent defaultIntent() {
        return Intents.notificationSettings();
    }

    @Override @RequiresApi(Build.VERSION_CODES.O)
    protected Intent makeIntent(AppEntry app, PackageManager pm) {
        return Intents.notificationSettings(app.pkg);
    }
}
