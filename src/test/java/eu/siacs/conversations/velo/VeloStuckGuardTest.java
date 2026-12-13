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
                VeloStuckGuard.decide(T, T - 59_000, 0, 0, true, false, 0));
        assertEquals(VeloStuckGuard.Action.NEW_CIRCUITS,
                VeloStuckGuard.decide(T, T - 60_000, 0, 0, true, false, 0));
    }

    @Test
    public void neverWhileTorIsStarting() {
        assertEquals(VeloStuckGuard.Action.NONE,
                VeloStuckGuard.decide(T, T - 600_000, 0, 0, false, false, 0));
    }

    @Test
    public void anotherProfileOnlineKeepsTor() {
        assertEquals(VeloStuckGuard.Action.RECONNECT,
                VeloStuckGuard.decide(T, T - 120_000, 0, 0, true, true, 0));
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
                VeloStuckGuard.decide(T, T - 120_000, T - 240_000, 1, true, false, 0));
        assertEquals(VeloStuckGuard.Action.NEW_CIRCUITS,
                VeloStuckGuard.decide(T, T - 120_000, T - 300_000, 1, true, false, 0));
        // two in a row: now 10 minutes
        assertEquals(VeloStuckGuard.Action.NONE,
                VeloStuckGuard.decide(T, T - 120_000, T - 300_000, 2, true, false, 0));
    }

    @Test
    public void firstNewCircuitsThenTorAfterTwoMinutes() {
        // step 1 done 119 s ago: wait; 120 s: restart Tor, without waiting for the 5-minute gap
        assertEquals(VeloStuckGuard.Action.NONE,
                VeloStuckGuard.decide(T, T - 119_000, T - 119_000, 1, true, false, T - 119_000));
        assertEquals(VeloStuckGuard.Action.RESTART_TOR,
                VeloStuckGuard.decide(T, T - 120_000, T - 120_000, 1, true, false, T - 120_000));
        // Tor not ready (it is starting): never
        assertEquals(VeloStuckGuard.Action.NONE,
                VeloStuckGuard.decide(T, T - 600_000, T - 600_000, 1, false, false, T - 600_000));
    }

    @Test
    public void anotherProfileOnlineNeverRestartsTor() {
        assertEquals(VeloStuckGuard.Action.NONE,
                VeloStuckGuard.decide(T, T - 30_000, T - 200_000, 1, true, true, T - 200_000));
        assertEquals(VeloStuckGuard.Action.RECONNECT,
                VeloStuckGuard.decide(T, T - 60_000, T - 300_000, 1, true, true, T - 300_000));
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
