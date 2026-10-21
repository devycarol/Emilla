package net.emilla.command.app;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import androidx.annotation.Nullable;

import net.emilla.Feedback;
import net.emilla.R;
import net.emilla.activity.AssistActivity;
import net.emilla.annotation.internal;
import net.emilla.command.ImeAction;
import net.emilla.datafield.DataDirective;
import net.emilla.datafield.DataSubcommand;
import net.emilla.datafield.IdSubcommand;
import net.emilla.datafield.Subcommands;
import net.emilla.lang.Lines;
import net.emilla.util.Dialogs;
import net.emilla.util.Permission;
import net.emilla.util.TaskerIntent;
import net.emilla.wadget.ActionSurface;

import java.util.Comparator;
import java.util.TreeSet;

final class Tasker extends AppCommand {
    private static final String COL_TASK_NAME = "name";
    private static final String COL_PROJECT_NAME = "project_name";

    private sealed interface TaskerAction permits Id, Run {
    }

    private enum Id implements TaskerAction {
        LIST, // Todo: replace with live search
    }

    private record Run(@Nullable String params) implements TaskerAction {
    }

    private final Subcommands<TaskerAction> mSubcommands = new Subcommands<>(
        new DataSubcommand<>(
            Run::new,
            R.string.action_run,
            R.drawable.ic_command,
            ImeAction.DO,
            R.string.data_hint_parameters
        ),
        new IdSubcommand<>(
            Id.LIST,
            R.string.action_list,
            R.drawable.ic_list,
            ImeAction.DO
        )
    );

    @internal Tasker(ActionSurface surface, AppEntry appEntry) {
        super(surface, appEntry);
        // todo: in the far future, you could have a rudimentary UI for creating
        //  tasks
    }

    @Override
    public DataDirective dataDirective() {
        return mSubcommands;
    }

    @Override
    protected Feedback run(ActionSurface surface) {
        return run(surface, "");
    }

    @Override
    protected Feedback run(ActionSurface surface, String task) {
        return switch (mSubcommands.get(surface)) {
            case Run(@Nullable String params) -> trySearchRun(surface, task, params);
            case Id id -> switch (id) {
                // Todo: watch for the stupid error requiring this nested switch
                //  to be fixed
                case LIST -> trySearchRun(surface, "", null);
            };
        };
    }

    private Feedback trySearchRun(
        ActionSurface surface,
        String task,
        @Nullable String params
    ) {
        var act = surface.getAssistActivity();
        return switch (TaskerIntent.testStatus(act)) {
            case OK -> searchRun(act, task, params);
            case NOT_ENABLED -> Feedback.fail(
                Dialogs.dual(
                    act,
                    this.name,
                    R.string.error_tasker_not_enabled,
                    R.string.dlg_yes_tasker_open,
                    (dlg, which) -> act.take(
                        Feedback.offer(
                            this.appEntry.launchIntent(),
                            true
                        )
                    )
                )
            );
            case NO_ACCESS -> Feedback.fail(
                Dialogs.dual(
                    act,
                    this.name,
                    R.string.error_tasker_blocked,
                    R.string.dlg_yes_tasker_external_access_settings,
                    (dlg, which) -> act.take(
                        Feedback.offer(
                            TaskerIntent.getExternalAccessPrefsIntent(),
                            false
                        )
                    )
                )
            );
            case NO_PERMISSION -> {
                Permission.TASKER.flow(
                    act,
                    () -> surface.take(trySearchRun(surface, task, params))
                );
                yield Feedback.silence();
            }
            case NO_RECEIVER -> Feedback.fail(R.string.error_tasker_no_receiver);
        };
    }

    private static Feedback searchRun(AssistActivity act, String task, @Nullable String params) {
        var res = act.getResources();
        var cr = act.getContentResolver();
        var contentUri = Uri.parse("content://net.dinglisch.android.tasker/tasks");
        String[] projection = {COL_TASK_NAME, COL_PROJECT_NAME};
        Cursor cur = cr.query(contentUri, projection, null, null, null);

        if (cur == null) {
            return Feedback.fail(res.getString(R.string.error_tasker_no_tasks, task));
        }

        int nameCol = 0;
        int projectCol = 1;

        String lcTask = task.toLowerCase();
        var tasks = new TreeSet<Task>(taskComparator(lcTask));

        while (cur.moveToNext()) {
            String taskName = cur.getString(nameCol);
            if (taskName.toLowerCase().contains(task.toLowerCase())) {
                String projectName = cur.getString(projectCol);
                tasks.add(new Task(projectName, taskName));
            }
        }

        cur.close();

        if (tasks.isEmpty()) {
            return Feedback.fail(res.getString(R.string.error_tasker_no_tasks, task));
        }

        int size = tasks.size();
        if (size == 1) {
            String taskName = tasks.first().taskName;
            if (taskName.equalsIgnoreCase(task)) {
                return runTask(act, taskName, params);
            }
        }

        var taskNames = new String[size];
        var taskLabels = new String[size];
        int i = 0;
        for (Task tsk : tasks) {
            taskNames[i] = tsk.taskName;
            taskLabels[i] = tsk.toString();
            ++i;
        }

        return Feedback.offer(
            Dialogs.list(
                act,
                R.string.dialog_tasker_select_task,
                taskLabels,
                (dlg, which) -> act.take(runTask(act, taskNames[which], params))
            )
        );
        // todo: see if it's possible to display task/project icons
    }

    private static Comparator<Task> taskComparator(String lcTask) {
        return (a, b) -> {
            boolean aStarts = a.taskName.toLowerCase().startsWith(lcTask);
            boolean bStarts = b.taskName.toLowerCase().startsWith(lcTask);
            if (aStarts != bStarts) {
                return aStarts
                    ? -1
                    : 1
                ;
            }

            int projectComp = a.projectName.compareTo(b.projectName);
            if (projectComp != 0) {
                return projectComp;
            }

            return a.taskName.compareTo(b.taskName);
        };
    }

    private record Task(String projectName, String taskName) {
        @Override
        public String toString() {
            return taskName + " | " + projectName;
        }
    }

    private static Feedback runTask(
        Context ctx,
        String taskName,
        @Nullable String params
    ) {
        var intent = new TaskerIntent(taskName);
        if (params != null) {
            for (String param : new Lines(params, false)) {
                intent.addParameter(param);
            }
        }
        ctx.sendBroadcast(intent);
        return Feedback.give();
    }
}
