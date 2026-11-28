package eu.siacs.conversations.velo;

import android.content.Context;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import eu.siacs.conversations.R;
import eu.siacs.conversations.entities.Account;

/**
 * Velo 0.57: translates a message into the reader's language, all on the phone. Recognises the
 * message's language ({@link VeloLangId}), picks the models ({@link VeloTranslateRoute}), downloads
 * the ones missing ({@link VeloModelManager}) and runs them one after the other. Before 0.57 the
 * direction was always English → Italian.
 */
public final class VeloTranslator {

    /** What the translation is doing, to show it while the reader waits. */
    public interface Listener {
        void onDownloading(int percent);

        void onTranslating();
    }

    /** The translation, or the reason there is none. */
    public static final class Result {
        public final boolean ok;
        public final String text;

        private Result(final boolean ok, final String text) {
            this.ok = ok;
            this.text = text;
        }
    }

    private VeloTranslator() {}

    /** Network and native work: not on the main thread. */
    public static Result translate(
            final Context context,
            final Account account,
            final String text,
            final String reader,
            final Listener listener) {
        final String from = VeloLangId.detect(context, text);
        if (from == null) {
            return new Result(false, context.getString(R.string.velo_translate_unknown_language));
        }
        if (from.equals(reader)) {
            return new Result(false, context.getString(R.string.velo_translate_same_language));
        }
        final Set<String> dirs = VeloKnownModels.translationDirs();
        final String to = VeloTranslateRoute.target(from, reader, dirs);
        final List<String> route = VeloTranslateRoute.route(from, to, dirs);
        if (to == null || route == null || route.isEmpty()) {
            return new Result(
                    false,
                    context.getString(
                            R.string.velo_translate_not_available,
                            languageName(from, reader),
                            languageName(reader, reader)));
        }
        String current = text;
        try {
            for (final String dir : route) {
                final File config =
                        VeloModelManager.ensureModel(context, account, dir, listener::onDownloading);
                listener.onTranslating();
                final String translated =
                        VeloTranslate.nativeTranslateOnce(config.getAbsolutePath(), current);
                if (translated == null || translated.startsWith("[ERR]")) {
                    return new Result(
                            false,
                            context.getString(
                                    R.string.velo_translate_failed,
                                    translated == null ? "?" : translated));
                }
                current = translated;
            }
        } catch (final Throwable t) {
            return new Result(
                    false,
                    context.getString(R.string.velo_translate_failed, String.valueOf(t.getMessage())));
        }
        return new Result(true, current);
    }

    /** "Spanish" (or "spagnolo" for an Italian reader) for "es". */
    static String languageName(final String code, final String reader) {
        final String name = new Locale(code).getDisplayLanguage(new Locale(reader));
        return name.isEmpty() ? code : name;
    }
}
