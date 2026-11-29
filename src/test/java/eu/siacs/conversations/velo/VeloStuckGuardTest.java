package eu.siacs.conversations.velo;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class VeloStuckGuardTest {

    private static final long T = 10_000_000L;

    @Test
    public void waitsAMinuteBeforeRepairing() {
        assertEquals(VeloStuckGuard.Action.NONE,
                VeloStuckGuard.decide(T, T - 59_000, 0, 0, true, false));
        assertEquals(VeloStuckGuard.Action.RESTART_TOR,
                VeloStuckGuard.decide(T, T - 60_000, 0, 0, true, false));
    }

    @Test
    public void neverWhileTorIsStarting() {
        assertEquals(VeloStuckGuard.Action.NONE,
                VeloStuckGuard.decide(T, T - 600_000, 0, 0, false, false));
    }

    @Test
    public void anotherProfileOnlineKeepsTor() {
        assertEquals(VeloStuckGuard.Action.RECONNECT,
                VeloStuckGuard.decide(T, T - 120_000, 0, 0, true, true));
    }

    @Test
    public void gapDoublesUpToAnHour() {
        assertEquals(5 * 60_000L, VeloStuckGuard.gap(0));
        assertEquals(5 * 60_000L, VeloStuckGuard.gap(1));
        assertEquals(10 * 60_000L, VeloStuckGuard.gap(2));
        assertEquals(20 * 60_000L, VeloStuckGuard.gap(3));
        assertEquals(60 * 60_000L, VeloStuckGuard.gap(10));
        // one repair 4 minutes ago: wait; 5 minutes: repair again
        assertEquals(VeloStuckGuard.Action.NONE,
                VeloStuckGuard.decide(T, T - 120_000, T - 240_000, 1, true, false));
        assertEquals(VeloStuckGuard.Action.RESTART_TOR,
                VeloStuckGuard.decide(T, T - 120_000, T - 300_000, 1, true, false));
        // two in a row: now 10 minutes
        assertEquals(VeloStuckGuard.Action.NONE,
                VeloStuckGuard.decide(T, T - 120_000, T - 300_000, 2, true, false));
    }

    @Test
    public void keepsTheNewestTen() {
        List<String> events = VeloStuckGuard.split(null);
        for (int i = 1; i <= 12; i++) {
            events = VeloStuckGuard.keep(events, "event " + i + "\nline", 10);
        }
        assertEquals(10, events.size());
        assertEquals("event 3\nline", events.get(0));
        assertEquals("event 12\nline", events.get(9));
        assertEquals(Arrays.asList("a\nb", "c"), VeloStuckGuard.split("a\nb\n---\nc\n"));
    }
}
