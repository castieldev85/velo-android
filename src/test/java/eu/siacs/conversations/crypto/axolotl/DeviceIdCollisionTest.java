package eu.siacs.conversations.crypto.axolotl;

import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import org.junit.Assert;
import org.junit.Test;

public class DeviceIdCollisionTest {

    @Test
    public void unusedIdIsKept() {
        final var result =
                OwnDeviceIdCheck.resolve(42, Set.of(1, 2), Set.of(3, 4), new SecureRandom());
        Assert.assertFalse(result.replaced);
        Assert.assertEquals(42, result.deviceId);
    }

    @Test
    public void emptyListsKeepTheId() {
        final var result = OwnDeviceIdCheck.resolve(42, Set.of(), Set.of(), new SecureRandom());
        Assert.assertFalse(result.replaced);
        Assert.assertEquals(42, result.deviceId);
    }

    @Test
    public void idTakenOnTheLegacyListIsReplaced() {
        final var result = OwnDeviceIdCheck.resolve(42, Set.of(42), Set.of(), new SecureRandom());
        Assert.assertTrue(result.replaced);
        Assert.assertNotEquals(42, result.deviceId);
    }

    @Test
    public void idTakenOnTheOmemo2ListIsReplaced() {
        final var result = OwnDeviceIdCheck.resolve(42, Set.of(), Set.of(42), new SecureRandom());
        Assert.assertTrue(result.replaced);
        Assert.assertNotEquals(42, result.deviceId);
    }

    @Test
    public void replacementSkipsEveryTakenId() {
        // nextInt(bound) + 1: the scripted draws yield 42 (own), 7 (legacy), 8 (OMEMO2), then 99.
        final var result =
                OwnDeviceIdCheck.resolve(42, Set.of(42, 7), Set.of(8), scripted(41, 6, 7, 98));
        Assert.assertTrue(result.replaced);
        Assert.assertEquals(99, result.deviceId);
    }

    @Test
    public void replacementStaysInRange() {
        final SecureRandom random = new SecureRandom();
        for (int i = 0; i < 1_000; i++) {
            final var result = OwnDeviceIdCheck.resolve(5, Set.of(5), Set.of(5), random);
            Assert.assertTrue(result.deviceId >= 1);
            Assert.assertTrue(result.deviceId <= Integer.MAX_VALUE);
        }
    }

    private static SecureRandom scripted(final int... values) {
        final Deque<Integer> queue = new ArrayDeque<>();
        for (final int v : values) queue.add(v);
        return new SecureRandom() {
            @Override
            public int nextInt(final int bound) {
                return queue.removeFirst();
            }
        };
    }
}
