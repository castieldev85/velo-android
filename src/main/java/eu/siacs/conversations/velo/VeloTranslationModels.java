package eu.siacs.conversations.velo;

import android.app.Activity;
import android.content.Context;
import android.text.format.Formatter;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import eu.siacs.conversations.R;

/**
 * Velo 0.58: Settings → Attachments → "Translation languages": the translation models downloaded
 * to this phone (about 36 MB each), with their size, and a way to delete them to free space. A
 * deleted model is downloaded again the next time it is needed.
 */
public final class VeloTranslationModels {

    private VeloTranslationModels() {}

    private static File root(final Context context) {
        return new File(context.getFilesDir(), "velo-models");
    }

    /** The downloaded directions ("enit", …), sorted. */
    static List<String> downloaded(final Context context) {
        final List<String> dirs = new ArrayList<>();
        final File[] children = root(context).listFiles();
        if (children != null) {
            for (final File child : children) {
                if (child.isDirectory() && VeloModelManager.isReady(context, child.getName())) {
                    dirs.add(child.getName());
                }
            }
        }
        java.util.Collections.sort(dirs);
        return dirs;
    }

    private static long size(final File file) {
        if (file.isFile()) {
            return file.length();
        }
        long total = 0;
        final File[] children = file.listFiles();
        if (children != null) {
            for (final File child : children) {
                total += size(child);
            }
        }
        return total;
    }

    private static void delete(final File file) {
        final File[] children = file.listFiles();
        if (children != null) {
            for (final File child : children) {
                delete(child);
            }
        }
        file.delete();
    }

    /** "English → Italian" (in the reader's language) for "enit". */
    static String label(final String dir, final String reader) {
        if (dir.length() != 4) {
            return dir;
        }
        final String from = VeloTranslator.languageName(dir.substring(0, 2), reader);
        return from.substring(0, 1).toUpperCase(new java.util.Locale(reader))
                + from.substring(1)
                + " → "
                + VeloTranslator.languageName(dir.substring(2), reader);
    }

    public static void show(final Activity activity, final Runnable onChanged) {
        final String reader =
                androidx.core.os.ConfigurationCompat.getLocales(
                                activity.getResources().getConfiguration())
                        .get(0)
                        .getLanguage();
        final List<String> dirs = downloaded(activity);
        if (dirs.isEmpty()) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.velo_translation_models)
                    .setMessage(R.string.velo_translation_models_none)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }
        final String[] items = new String[dirs.size()];
        for (int i = 0; i < items.length; i++) {
            final String dir = dirs.get(i);
            items[i] =
                    label(dir, reader)
                            + " · "
                            + Formatter.formatShortFileSize(activity, size(new File(root(activity), dir)));
        }
        final boolean[] checked = new boolean[items.length];
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.velo_translation_models)
                .setMultiChoiceItems(items, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(
                        R.string.velo_translation_models_delete,
                        (d, w) -> {
                            int deleted = 0;
                            for (int i = 0; i < checked.length; i++) {
                                if (checked[i]) {
                                    delete(new File(root(activity), dirs.get(i)));
                                    deleted++;
                                }
                            }
                            if (deleted > 0) {
                                onChanged.run();
                                Toast.makeText(
                                                activity,
                                                R.string.velo_translation_models_deleted,
                                                Toast.LENGTH_SHORT)
                                        .show();
                            }
                        })
                .show();
    }

    /** Only for the summary: how many languages and how much space. */
    public static String summary(final Context context) {
        final List<String> dirs = downloaded(context);
        long total = 0;
        for (final String dir : dirs) {
            total += size(new File(root(context), dir));
        }
        return context.getResources()
                        .getQuantityString(
                                R.plurals.velo_translation_models_summary, dirs.size(), dirs.size())
                + (dirs.isEmpty() ? "" : " · " + Formatter.formatShortFileSize(context, total));
    }
}
