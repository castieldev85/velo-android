package eu.siacs.conversations.xml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import im.conversations.android.xmpp.model.stanza.Iq;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

/**
 * Large stanzas are written in chunks so a slow upload counts as progress (and does not trip the
 * ping timeout), and chunking must not change the bytes on the wire.
 */
public class TagWriterTest {

    /** Accepts data slowly, like a server that throttles client input. */
    private static final class SlowStream extends OutputStream {
        final ByteArrayOutputStream sink = new ByteArrayOutputStream();
        final CountDownLatch firstWrite = new CountDownLatch(1);

        @Override
        public synchronized void write(final int b) {
            sink.write(b);
        }

        @Override
        public synchronized void write(final byte[] b, final int off, final int len) {
            sink.write(b, off, len);
            firstWrite.countDown();
            try {
                Thread.sleep(20);
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Test
    public void largeStanzaIsWrittenUnchangedAndCountsAsProgressWhileDraining() throws Exception {
        final SlowStream out = new SlowStream();
        final TagWriter writer = new TagWriter();
        writer.setOutputStream(out);
        assertFalse(writer.isMakingWriteProgress(60_000));

        final Iq iq = new Iq(Iq.Type.SET);
        final StringBuilder big = new StringBuilder();
        for (int i = 0; i < 100_000; i++) {
            big.append((char) ('A' + (i % 26)));
        }
        big.append("äöü€"); // non-ASCII across the tail of the last chunk
        iq.addChild("payload", "urn:test").setContent(big.toString());
        final String expected = iq.toString();

        writer.writeStanzaAsync(iq);
        assertTrue(out.firstWrite.await(5, TimeUnit.SECONDS));
        assertTrue(writer.isMakingWriteProgress(60_000));

        final long deadline = System.currentTimeMillis() + 30_000;
        while (writer.isMakingWriteProgress(60_000) && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertFalse(writer.isMakingWriteProgress(60_000));
        writer.forceClose();
        assertEquals(expected, out.sink.toString(StandardCharsets.UTF_8.name()));
    }
}
