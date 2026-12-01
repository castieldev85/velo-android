package eu.siacs.conversations.velo;

import android.app.Dialog;

import java.lang.ref.WeakReference;

/**
 * Velo 0.59.2: "is that window on screen?" asked to the window itself. Before, a static flag set
 * when the window opened and cleared only by its dismiss listener stayed true when the window went
 * away without a dismiss (its activity closed under another first-launch window, battery or
 * gallery): the welcome cards then never came back until the app was restarted.
 */
final class VeloOpenDialog {

    private WeakReference<Dialog> dialog = new WeakReference<>(null);

    synchronized boolean isOpen() {
        final Dialog d = dialog.get();
        return d != null && d.isShowing();
    }

    synchronized void set(final Dialog d) {
        dialog = new WeakReference<>(d);
    }
}
