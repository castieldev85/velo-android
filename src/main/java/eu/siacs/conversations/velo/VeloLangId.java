package eu.siacs.conversations.velo;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

/**
 * Velo 0.57: recognises the language of a message on the phone (fastText and its lid.176 model,
 * {@code libvelolangid.so}), so the offline translation can pick its direction by itself. The
 * model (~0.9 MB) ships in the assets and is copied once to the app's files, where fastText can
 * read it.
 */
public final class VeloLangId {

    private static final String ASSET = "velo-langid/lid.176.ftz";
    /** Below this confidence the guess is not used: a short "ok" can look like anything. */
    static final float MIN_CONFIDENCE = 0.4f;

    private static final boolean LOADED;
    private static boolean ready = false;

    static {
        boolean ok;
        try {
            System.loadLibrary("velolangid");
            ok = true;
        } catch (final Throwable t) {
            ok = false;
        }
        LOADED = ok;
    }

    private VeloLangId() {}

    /**
     * The two-letter code of the language of {@code text} ("it", "en", …), or null when it can't
     * be told. Disk work the first time: not on the main thread.
     */
    public static String detect(final Context context, final String text) {
        if (text == null || text.trim().isEmpty() || !load(context)) {
            return null;
        }
        return parse(nativeDetect(text), MIN_CONFIDENCE);
    }

    /** "it 0.97" → "it"; null when empty, malformed or less sure than {@code min}. */
    static String parse(final String raw, final float min) {
        if (raw == null) {
            return null;
        }
        final String[] parts = raw.trim().split(" ");
        if (parts.length != 2 || !parts[0].matches("[a-z]{2,3}")) {
            return null;
        }
        final float confidence;
        try {
            confidence = Float.parseFloat(parts[1]);
        } catch (final NumberFormatException e) {
            return null;
        }
        return confidence >= min ? parts[0].toLowerCase(Locale.ROOT) : null;
    }

    private static synchronized boolean load(final Context context) {
        if (ready) {
            return true;
        }
        if (!LOADED) {
            return false;
        }
        try {
            final File file = new File(context.getFilesDir(), ASSET);
            copyAsset(context, file);
            ready = nativeLoad(file.getAbsolutePath());
        } catch (final IOException e) {
            ready = false;
        }
        return ready;
    }

    /** Copies the model out of the APK, again whenever its size changes (a new Velo). */
    private static void copyAsset(final Context context, final File out) throws IOException {
        final long size;
        try (final android.content.res.AssetFileDescriptor fd = context.getAssets().openFd(ASSET)) {
            size = fd.getLength();
        } catch (final IOException e) {
            // compressed in the APK: no length up front, copy every time
            copy(context, out);
            return;
        }
        if (out.length() != size) {
            copy(context, out);
        }
    }

    private static void copy(final Context context, final File out) throws IOException {
        final File dir = out.getParentFile();
        if (dir != null && !dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("no folder for the language model");
        }
        final File tmp = new File(out.getPath() + ".part");
        try (final InputStream in = context.getAssets().open(ASSET);
                final OutputStream os = new FileOutputStream(tmp)) {
            final byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                os.write(buffer, 0, read);
            }
        }
        if (!tmp.renameTo(out)) {
            tmp.delete();
            throw new IOException("can't save the language model");
        }
    }

    private static native boolean nativeLoad(String path);

    private static native String nativeDetect(String text);
}
