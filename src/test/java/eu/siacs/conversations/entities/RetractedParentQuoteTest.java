package eu.siacs.conversations.entities;

import eu.siacs.conversations.xml.Element;
import eu.siacs.conversations.xml.Namespace;
import eu.siacs.conversations.xmpp.Jid;
import java.util.UUID;
import org.junit.Assert;
import org.junit.Test;

/** Replies to retracted messages: fallback stripping and the gone/retracted checks. */
public class RetractedParentQuoteTest {

    private static Message message(final String body) {
        return new Message(
                null,
                UUID.randomUUID().toString(),
                "conversation",
                Jid.of("peer@example.com"),
                null,
                body,
                System.currentTimeMillis(),
                Message.ENCRYPTION_NONE,
                Message.STATUS_RECEIVED,
                Message.TYPE_TEXT,
                false,
                UUID.randomUUID().toString(),
                null,
                null,
                null,
                true,
                null,
                false,
                null,
                null,
                false,
                false,
                null,
                null,
                null,
                System.currentTimeMillis(),
                null,
                null,
                null,
                null,
                0,
                0);
    }

    private static int cp(final String s) {
        return s.codePointCount(0, s.length());
    }

    private static Element fallback(final String forNs, final Integer start, final Integer end) {
        final Element fallback =
                new Element("fallback", "urn:xmpp:fallback:0").setAttribute("for", forNs);
        final Element body = fallback.addChild("body", "urn:xmpp:fallback:0");
        if (start != null) body.setAttribute("start", String.valueOf(start));
        if (end != null) body.setAttribute("end", String.valueOf(end));
        return fallback;
    }

    @Test
    public void replyFallbackIsDroppedAndOtherSpansMove() {
        final String quote = "> 🙂 aesgcm://up.example/sticker.webp#00ff\n\n";
        final String own = "nice ";
        final String url = "https://up.example/photo.jpg";
        final Message reply = message(quote + own + url);
        reply.addPayload(new Element("reply", "urn:xmpp:reply:0").setAttribute("id", "parent-id"));
        reply.addPayload(fallback("urn:xmpp:reply:0", 0, cp(quote)));
        final Element oob = fallback(Namespace.OOB, cp(quote + own), cp(quote + own + url));
        reply.addPayload(oob);

        Assert.assertTrue(reply.stripReplyFallback());
        Assert.assertEquals(own + url, reply.getRawBody());
        Assert.assertTrue(reply.getFallbacks("urn:xmpp:reply:0").isEmpty());
        Assert.assertNotNull(reply.getReply());
        final Element span = oob.findChild("body", "urn:xmpp:fallback:0");
        Assert.assertEquals(String.valueOf(cp(own)), span.getAttribute("start"));
        Assert.assertEquals(String.valueOf(cp(own + url)), span.getAttribute("end"));
        // nothing left to strip
        Assert.assertFalse(reply.stripReplyFallback());
    }

    @Test
    public void fallbackWithoutRangeIsTheWholeBody() {
        final Message reply = message("> https://up.example/sticker.webp#00ff");
        reply.addPayload(fallback("urn:xmpp:reply:0", null, null));
        Assert.assertTrue(reply.stripReplyFallback());
        Assert.assertEquals("", reply.getRawBody());
    }

    @Test
    public void invalidRangeLeavesTheBodyAlone() {
        final Message reply = message("> short");
        reply.addPayload(fallback("urn:xmpp:reply:0", 0, 99));
        Assert.assertFalse(reply.stripReplyFallback());
        Assert.assertEquals("> short", reply.getRawBody());
    }

    @Test
    public void retractedOrDeletedParentIsGone() {
        Assert.assertFalse(message("hello").isGoneFromChat());

        final Message retracted = message("");
        retracted.setRetractId("retraction-id");
        Assert.assertTrue(retracted.isGoneFromChat());

        final Message ownRetracted = message(Message.DELETED_MESSAGE_BODY);
        Assert.assertTrue(ownRetracted.isGoneFromChat());

        final Message deleted = message("hello");
        deleted.setDeleted(true);
        Assert.assertTrue(deleted.isGoneFromChat());
    }

    @Test
    public void onlyARetractionCountsAsRetracted() {
        Assert.assertFalse(message("hello").isRetracted());

        final Message retracted = message("");
        retracted.setRetractId("retraction-id");
        Assert.assertTrue(retracted.isRetracted());

        Assert.assertTrue(message(Message.DELETED_MESSAGE_BODY).isRetracted());

        // deleted locally only: not retracted
        final Message deleted = message("hello");
        deleted.setDeleted(true);
        Assert.assertFalse(deleted.isRetracted());
    }

    @Test
    public void dropFileTypeKeepsPrivate() {
        final int[][] cases = {
            {Message.TYPE_PRIVATE_FILE, Message.TYPE_PRIVATE},
            {Message.TYPE_IMAGE, Message.TYPE_TEXT},
            {Message.TYPE_FILE, Message.TYPE_TEXT},
            {Message.TYPE_PRIVATE, Message.TYPE_PRIVATE},
            {Message.TYPE_TEXT, Message.TYPE_TEXT},
        };
        for (final int[] c : cases) {
            final Message m = message("");
            m.setType(c[0]);
            m.dropFileType();
            Assert.assertEquals(c[1], m.getType());
        }
    }
}
