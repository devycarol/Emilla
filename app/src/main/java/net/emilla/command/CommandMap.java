package net.emilla.command;

import android.content.res.Resources;

import androidx.annotation.Nullable;

import net.emilla.activity.AssistActivity;
import net.emilla.annotation.internal;
import net.emilla.lang.Lang;
import net.emilla.trie.PhraseTree;
import net.emilla.trie.PrefixResult;
import net.emilla.wadget.ActionSurface;

public final class CommandMap {
    private final PhraseTree<CommandYielder> mPhraseTree;
    private final CommandYielder mDefaultYielder;

    @internal CommandMap(Resources res, CommandYielder defaultYielder) {
        mPhraseTree = Lang.phraseTree(res, CommandYielder[]::new);
        mDefaultYielder = defaultYielder;
    }

    @internal void put(String command, CommandYielder yielder) {
        mPhraseTree.put(command, yielder, yielder.usesInstruction());
    }

    @Nullable
    public EmillaCommand get(AssistActivity act, String fullCommand) {
        PrefixResult<CommandYielder, String> get = mPhraseTree.get(fullCommand);
        return PrefixResult.toEmillaCommand(act, get);
    }

    public EmillaCommand getDefault(ActionSurface surface) {
        return mDefaultYielder.command(surface);
    }

    public EmillaCommand getDefault(ActionSurface surface, String fullCommand) {
        return mDefaultYielder.command(surface, fullCommand);
    }
}
