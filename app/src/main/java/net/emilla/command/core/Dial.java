package net.emilla.command.core;

import static android.content.Intent.ACTION_DIAL;

import android.content.Intent;
import android.net.Uri;

import net.emilla.Feedback;
import net.emilla.annotation.internal;
import net.emilla.command.EmillaCommand;
import net.emilla.wadget.ActionSurface;

final class Dial extends EmillaCommand {
    @internal Dial(ActionSurface surface) {
        super(surface, CoreEntry.DIAL);
    }

    @Override
    protected Feedback run(ActionSurface surface) {
        return Feedback.succeed(new Intent(ACTION_DIAL));
    }

    @Override
    protected Feedback run(ActionSurface surface, String numberOrPhoneword) {
        return Feedback.succeed(new Intent(ACTION_DIAL)
            .setData(Uri.parse("tel:" + numberOrPhoneword))
        );
    }
}
