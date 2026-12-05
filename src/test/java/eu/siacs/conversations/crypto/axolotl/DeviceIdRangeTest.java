package eu.siacs.conversations.crypto.axolotl;

import java.security.SecureRandom;
import org.junit.Assert;
import org.junit.Test;

public class DeviceIdRangeTest {

    @Test
    public void deviceIdsAreUniformOverThirtyOneBits() {
        final SecureRandom random = new SecureRandom();
        int aboveLegacyRange = 0;
        for (int i = 0; i < 10_000; i++) {
            final int id = SQLiteAxolotlStore.randomDeviceId(random);
            Assert.assertTrue("device id must be positive: " + id, id >= 1);
            Assert.assertTrue("device id must fit 31 bits: " + id, id <= Integer.MAX_VALUE);
            if (id > 16380) aboveLegacyRange++;
        }
        // 16380 / 2^31 of the range is below the old 14-bit bound; nearly every draw is above it.
        Assert.assertTrue("ids still look 14-bit: " + aboveLegacyRange, aboveLegacyRange > 9_900);
    }

    @Test
    public void boundsAreReachable() {
        Assert.assertEquals(1, SQLiteAxolotlStore.randomDeviceId(fixed(0)));
        Assert.assertEquals(Integer.MAX_VALUE, SQLiteAxolotlStore.randomDeviceId(fixed(Integer.MAX_VALUE - 1)));
    }

    /** A SecureRandom whose nextInt(bound) always returns {@code value}. */
    private static SecureRandom fixed(final int value) {
        return new SecureRandom() {
            @Override
            public int nextInt(final int bound) {
                Assert.assertEquals(Integer.MAX_VALUE, bound);
                return value;
            }
        };
    }
}
