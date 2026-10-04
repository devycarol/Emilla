package net.emilla.content;

import android.content.ActivityNotFoundException;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.Nullable;

import net.emilla.Feedback;
import net.emilla.R;
import net.emilla.wadget.ActionSurface;

public enum ResultLaunchers {;
    public static <I> boolean tryLaunch(
        ActionSurface surface,
        ActivityResultLauncher<I> launcher,
        @Nullable I input
    ) {
        try {
            launcher.launch(input);
            return true;
        } catch (ActivityNotFoundException e) {
            surface.take(Feedback.fail(R.string.error, R.string.error_no_app));
            return false;
        }
    }
}
