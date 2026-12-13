package eu.siacs.conversations.velo;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.Nullable;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import eu.siacs.conversations.BuildConfig;
import eu.siacs.conversations.Config;
import eu.siacs.conversations.entities.Account;
import eu.siacs.conversations.services.XmppConnectionService;
import eu.siacs.conversations.xmpp.XmppConnection;

/**
 * Velo 0.59: a profile stuck "connecting" while Tor is ready. On 29/11/2026 a phone stayed there
 * until the app was force-stopped; reopening it connected at once. After a minute stuck, Velo now
 * does the same by itself: a fresh connection, and a fresh Tor too when no profile is online (if
 * one is, Tor works and only the stuck profile starts over). Each repair is written to a small
 * file that survives a force stop, shown and copied as text in Diagnostics: the release blocks
 * screenshots, and the user may have only that phone. No names, servers or addresses are written.
 *
 * <p>Velo 0.63: in steps. With one profile the old repair always restarted Tor, even when Tor was
 * healthy for hours, and the phone then came back only 5-10 minutes later (diagnostics of a real
 * phone, 05-12/12/2026). Now the first step only asks Tor for new circuits and starts the
 * connection over; Tor is restarted only if the profile is still stuck two minutes later.
 */
public final class VeloStuckGuard {

    /** Stuck for this long, with Tor ready, before Velo repairs. */
    static final long STUCK_MS = 60_000L;
    /** Still stuck this long after the first step (new circuits): restart Tor. */
    static final long STEP_TWO_MS = 2 * 60_000L;
    /** First gap between repairs; it doubles while the profile stays offline, up to MAX_GAP_MS. */
    static final long MIN_GAP_MS = 5 * 60_000L;
    static final long MAX_GAP_MS = 60 * 60_000L;
    private static final int MAX_EVENTS = 10;
    private static final String FILE = "velo-blocchi.txt";
    private static final String SEPARATOR = "\n---\n";

    private static final Map<String, Long> notOnlineSince = new HashMap<>();
    private static final Map<String, Long> repairedAt = new HashMap<>();
    private static final Map<String, Action> repairedWith = new HashMap<>();
    /** When the first step (new circuits) was done for a profile in this episode. */
    private static final Map<String, Long> stepOneAt = new HashMap<>();
    private static long lastRepair = 0;
    private static int repairsInARow = 0;

    private VeloStuckGuard() {}

    /** What to do for a profile: nothing, start its connection over, or restart Tor as well. */
    enum Action {
        NONE,
        RECONNECT,
        NEW_CIRCUITS,
        RESTART_TOR
    }

    /** The gap Velo leaves after {@code repairs} repairs in a row that did not bring it online. */
    static long gap(final int repairs) {
        long gap = MIN_GAP_MS;
        for (int i = 1; i < repairs && gap < MAX_GAP_MS; i++) {
            gap *= 2;
        }
        return Math.min(gap, MAX_GAP_MS);
    }

    /** The decision, kept free of Android so it can be tested. */
    static Action decide(
            final long now,
            final long since,
            final long last,
            final int repairs,
            final boolean torReady,
            final boolean anotherOnline,
            final long stepOne) {
        if (since <= 0 || !torReady) {
            return Action.NONE;
        }
        if (stepOne > 0 && !anotherOnline) {
            // first step done and still not online: second step after STEP_TWO_MS
            return now - stepOne >= STEP_TWO_MS ? Action.RESTART_TOR : Action.NONE;
        }
        if (now - since < STUCK_MS) {
            return Action.NONE;
        }
        if (last > 0 && now - last < gap(repairs)) {
            return Action.NONE;
        }
        return anotherOnline ? Action.RECONNECT : Action.NEW_CIRCUITS;
    }

    /**
     * Called by the service for each profile that should be connected, with internet. Returns true
     * when it repaired: the service then starts that profile's connection over.
     */
    public static synchronized boolean check(
            final XmppConnectionService service, final Account account) {
        final String key = account.getUuid();
        final long now = SystemClock.elapsedRealtime();
        if (account.getStatus() == Account.State.ONLINE) {
            notOnlineSince.remove(key);
            stepOneAt.remove(key);
            final Long repaired = repairedAt.remove(key);
            final Action with = repairedWith.remove(key);
            if (repaired != null) {
                repairsInARow = 0;
                append(service, timestamp() + "  profile " + index(service, account)
                        + ": online again " + seconds(now - repaired) + " after the repair ("
                        + stepName(with) + ")");
            }
            return false;
        }
        final Long seen = notOnlineSince.get(key);
        if (seen == null) {
            notOnlineSince.put(key, now);
            return false;
        }
        boolean anotherOnline = false;
        for (final Account other : service.getAccounts()) {
            if (other != account && other.getStatus() == Account.State.ONLINE) {
                anotherOnline = true;
            }
        }
        final boolean torReady = VeloTor.isReady(service);
        final Long stepOne = stepOneAt.get(key);
        final Action action = decide(
                now, seen, lastRepair, repairsInARow, torReady, anotherOnline,
                stepOne == null ? 0 : stepOne);
        if (action == Action.NONE) {
            return false;
        }
        lastRepair = now;
        repairsInARow++;
        repairedAt.put(key, now);
        repairedWith.put(key, action);
        notOnlineSince.put(key, now);
        if (action == Action.NEW_CIRCUITS) {
            stepOneAt.put(key, now);
        } else {
            stepOneAt.remove(key);
        }
        final long stuckMs = now - (action == Action.RESTART_TOR && stepOne != null ? stepOne : seen);
        Log.d(Config.LOGTAG, "VeloStuckGuard: profile stuck for " + stuckMs + " ms, " + action);
        final Runnable work = () -> {
            // Tor's control channel: never on the main thread
            append(service, describe(service, account, stuckMs, action));
            if (action == Action.NEW_CIRCUITS) {
                VeloTor.newCircuits(service);
            } else if (action == Action.RESTART_TOR) {
                VeloTor.restart(service);
            }
        };
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            new Thread(work, "velo-stuck-repair").start();
        } else {
            work.run();
        }
        return true;
    }

    private static String stepName(@Nullable final Action action) {
        if (action == Action.NEW_CIRCUITS) return "step 1: new Tor circuits";
        if (action == Action.RESTART_TOR) return "step 2: Tor restarted";
        if (action == Action.RECONNECT) return "connection started over";
        return "?";
    }

    /** No internet: the wait starts again when the network is back. */
    public static synchronized void forget(final Account account) {
        notOnlineSince.remove(account.getUuid());
    }

    private static String describe(
            final XmppConnectionService service,
            final Account account,
            final long stuckMs,
            final Action action) {
        final long now = SystemClock.elapsedRealtime();
        final StringBuilder out = new StringBuilder();
        out.append(timestamp()).append("  profile ").append(index(service, account))
                .append(" stuck ").append(seconds(stuckMs)).append('\n');
        out.append("state: ").append(account.getStatus().name()).append('\n');
        final XmppConnection connection = account.getXmppConnection();
        if (connection != null) {
            out.append("attempts: ").append(connection.getAttempt()).append('\n');
            out.append("this attempt: ").append(seconds(connection.getConnectionDuration())).append('\n');
            final long packet = connection.getLastPacketReceived();
            out.append("last packet: ").append(packet <= 0 ? "never" : seconds(now - packet) + " ago").append('\n');
            out.append("last good connect took: ").append(seconds(connection.getVeloLastConnectMs())).append('\n');
        }
        out.append("tor: ").append(VeloTor.statusText(service))
                .append(", ready for ").append(seconds(VeloTor.readyForMs()))
                .append(", circuits ").append(VeloTor.circuitsNow(service)).append('\n');
        out.append("other profile online: ").append(action == Action.RECONNECT ? "yes" : "no").append('\n');
        out.append("network: ").append(network(service)).append('\n');
        final PowerManager power = (PowerManager) service.getSystemService(Context.POWER_SERVICE);
        out.append("battery saver for Velo: ")
                .append(power != null && power.isIgnoringBatteryOptimizations(service.getPackageName()) ? "off" : "on")
                .append('\n');
        out.append("velo ").append(BuildConfig.VERSION_NAME).append('\n');
        out.append("repair: ").append(
                action == Action.RESTART_TOR ? "step 2: Tor restarted and connection started over"
                        : action == Action.NEW_CIRCUITS ? "step 1: new Tor circuits and connection started over"
                        : "connection started over");
        return out.toString();
    }

    /** The saved repairs, newest last, or null when there are none. */
    @Nullable
    public static String events(final Context context) {
        final List<String> events = read(context);
        return events.isEmpty() ? null : String.join(SEPARATOR, events);
    }

    /** Keeps the newest {@code max} entries of {@code events} plus {@code entry}. */
    static List<String> keep(final List<String> events, final String entry, final int max) {
        final List<String> out = new ArrayList<>(events);
        out.add(entry);
        while (out.size() > max) {
            out.remove(0);
        }
        return out;
    }

    static List<String> split(final String content) {
        final List<String> out = new ArrayList<>();
        if (content == null) {
            return out;
        }
        for (final String part : content.split("\n---\n")) {
            if (!part.trim().isEmpty()) {
                out.add(part.trim());
            }
        }
        return out;
    }

    private static List<String> read(final Context context) {
        final File file = new File(context.getFilesDir(), FILE);
        if (!file.isFile()) {
            return new ArrayList<>();
        }
        try {
            return split(new String(java.nio.file.Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
        } catch (final Exception e) {
            return new ArrayList<>();
        }
    }

    private static void append(final Context context, final String entry) {
        final List<String> events = keep(read(context), entry, MAX_EVENTS);
        final File file = new File(context.getFilesDir(), FILE);
        final File temp = new File(context.getFilesDir(), FILE + ".tmp");
        try {
            java.nio.file.Files.write(temp.toPath(), String.join(SEPARATOR, events).getBytes(StandardCharsets.UTF_8));
            if (!temp.renameTo(file)) {
                java.nio.file.Files.write(file.toPath(), String.join(SEPARATOR, events).getBytes(StandardCharsets.UTF_8));
                temp.delete();
            }
        } catch (final Exception e) {
            Log.d(Config.LOGTAG, "VeloStuckGuard: record not saved (" + e.getClass().getSimpleName() + ")");
        }
    }

    private static int index(final XmppConnectionService service, final Account account) {
        final List<Account> accounts = service.getAccounts();
        return accounts == null ? 1 : Math.max(1, accounts.indexOf(account) + 1);
    }

    private static String network(final Context context) {
        try {
            final ConnectivityManager cm = context.getSystemService(ConnectivityManager.class);
            final NetworkCapabilities caps = cm == null ? null : cm.getNetworkCapabilities(cm.getActiveNetwork());
            if (caps == null) return "none";
            final List<String> kinds = new ArrayList<>();
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) kinds.add("wifi");
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) kinds.add("mobile");
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) kinds.add("vpn");
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) kinds.add("ethernet");
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) kinds.add("not validated");
            return kinds.isEmpty() ? "other" : String.join(", ", kinds);
        } catch (final Exception e) {
            return "?";
        }
    }

    private static String timestamp() {
        return new SimpleDateFormat("dd/MM HH:mm:ss", Locale.ROOT).format(new Date());
    }

    static String seconds(final long ms) {
        if (ms <= 0) return "—";
        final long s = ms / 1000;
        return s >= 60 ? (s / 60) + "m " + (s % 60) + "s" : s + "s";
    }
}
