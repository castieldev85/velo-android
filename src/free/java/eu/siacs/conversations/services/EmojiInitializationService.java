package eu.siacs.conversations.services;

import android.content.Context;

// Velo 0.63: the bundled emoji font (10 MB) is gone and EmojiCompat is never started:
// emoji are drawn by the phone. The androidx startup initializer is removed in
// src/velo/AndroidManifest.xml so nothing asks Google Play services for a font either.
public class EmojiInitializationService {

    public static void execute(final Context context) {}
}
