package eu.siacs.conversations.xml;

import android.os.SystemClock;
import eu.siacs.conversations.velo.Log;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import eu.siacs.conversations.Config;
import im.conversations.android.xmpp.model.StreamElement;

public class TagWriter {

    private OutputStreamWriter outputStream;
    private boolean finished = false;

    // Stanzas longer than this are written (and flushed) in CHUNK_SIZE pieces so that upload
    // progress is observable while the socket is blocked on a slow or throttling server.
    private static final int CHUNK_THRESHOLD = 16 * 1024;
    private static final int CHUNK_SIZE = 8 * 1024;

    private final LinkedBlockingQueue<StreamElement> writeQueue = new LinkedBlockingQueue<>();
    private CountDownLatch stanzaWriterCountDownLatch = null;

    // True while the async writer has queued or in-flight stanzas; lastWriteProgress is the
    // elapsedRealtime of the last chunk or stanza the socket accepted. Together they tell a
    // connection that is still busy uploading (e.g. a ~230 KB OMEMO2 bundle to a server that
    // throttles client input) from one that is dead, see isMakingWriteProgress().
    private volatile boolean draining = false;
    private volatile long lastWriteProgress = 0;

    private final Thread asyncStanzaWriter =
            new Thread() {

        @Override
        public void run() {
            stanzaWriterCountDownLatch = new CountDownLatch(1);
            while (!isInterrupted()) {
                if (finished && writeQueue.isEmpty()) {
                    break;
                }
                try {
                    final var output = writeQueue.take();
                            draining = true;
                            final String data = output.toString();
                            if (data.length() > CHUNK_THRESHOLD) {
                                for (int off = 0; off < data.length(); off += CHUNK_SIZE) {
                                    outputStream.write(
                                            data, off, Math.min(CHUNK_SIZE, data.length() - off));
                                    outputStream.flush();
                                    lastWriteProgress = SystemClock.elapsedRealtime();
                                }
                            } else {
                                outputStream.write(data);
                            }
                    if (writeQueue.isEmpty()) {
                        outputStream.flush();
                    }
                            lastWriteProgress = SystemClock.elapsedRealtime();
                            draining = !writeQueue.isEmpty();
                } catch (Exception e) {
                    break;
                }
            }
            stanzaWriterCountDownLatch.countDown();
        }

    };

    public TagWriter() {
    }

    public synchronized void setOutputStream(OutputStream out) throws IOException {
        if (out == null) {
            throw new IOException();
        }
        this.outputStream = new OutputStreamWriter(out);
    }

    public void beginDocument() throws IOException {
        if (outputStream == null) {
            throw new IOException("output stream was null");
        }
        outputStream.write("<?xml version='1.0'?>");
    }

    public void writeTag(final Tag tag) throws IOException {
        writeTag(tag, true);
    }

    public synchronized void writeTag(final Tag tag, final boolean flush) throws IOException {
        if (outputStream == null) {
            throw new IOException("output stream was null");
        }
        outputStream.write(tag.toString());
        if (flush) {
            outputStream.flush();
        }
    }

    public synchronized void writeElement(final StreamElement element) throws IOException {
        if (outputStream == null) {
            throw new IOException("output stream was null");
        }
        outputStream.write(element.toString());
        outputStream.flush();
    }

    public void writeStanzaAsync(StreamElement stanza) {
        if (finished) {
            Log.d(Config.LOGTAG, "attempting to write stanza to finished TagWriter");
        } else {
            if (!asyncStanzaWriter.isAlive()) {
                try {
                    asyncStanzaWriter.start();
                } catch (IllegalThreadStateException e) {
                    // already started
                }
            }
            draining = true;
            writeQueue.add(stanza);
        }
    }

    /**
     * Whether queued stanzas are still being written and the socket accepted data within the last
     * {@code withinMs} milliseconds. A dead connection stops accepting data once the TCP send buffer
     * is full, so this turns false again on its own.
     */
    public boolean isMakingWriteProgress(final long withinMs) {
        return draining
                && outputStream != null
                && SystemClock.elapsedRealtime() - lastWriteProgress < withinMs;
    }

    public void finish() {
        this.finished = true;
    }

    public boolean await(long timeout, TimeUnit timeunit) throws InterruptedException {
        if (stanzaWriterCountDownLatch == null) {
            return true;
        } else {
            return stanzaWriterCountDownLatch.await(timeout, timeunit);
        }
    }

    public boolean isActive() {
        return outputStream != null;
    }

    public synchronized void forceClose() {
        asyncStanzaWriter.interrupt();
        if (outputStream != null) {
            try {
                outputStream.close();
            } catch (IOException e) {
                //ignoring
            }
        }
        outputStream = null;
    }
}
