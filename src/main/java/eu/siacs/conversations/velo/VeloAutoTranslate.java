package eu.siacs.conversations.velo;

import android.app.Activity;
import android.content.Context;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import eu.siacs.conversations.entities.Account;
import eu.siacs.conversations.entities.Conversation;
import eu.siacs.conversations.entities.Message;

/**
 * Velo 0.58: "Translate automatically", switched on chat by chat from the chat's menu. The text
 * messages received in that chat are translated into the reader's language as they appear on
 * screen, one at a time and all on the phone ({@link VeloTranslator}). A message is tried once per
 * launch of the app: one already in the reader's language, or in a language without a model, is
 * left as it is, without a word. The translations live in memory only, like the ones asked for by
 * hand.
 */
public final class VeloAutoTranslate {

    public static final String ATTRIBUTE = "velo_auto_translate";

    /** Gets the translation of a message, on the main thread. */
    public interface Callback {
        void onTranslated(String uuid, String text);
    }

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final Set<String> TRIED = Collections.synchronizedSet(new HashSet<>());

    private VeloAutoTranslate() {}

    public static boolean isOn(final Conversation conversation) {
        return conversation != null && conversation.getBooleanAttribute(ATTRIBUTE, false);
    }

    /** True for a message worth translating automatically: received text, not deleted. */
    static boolean wanted(final Message message) {
        if (message == null
                || message.getStatus() != Message.STATUS_RECEIVED
                || message.getType() != Message.TYPE_TEXT
                || message.isDeleted()) {
            return false;
        }
        final String body = message.getBody();
        return body != null && !body.trim().isEmpty();
    }

    /**
     * Queues the translation of {@code message} if its chat has it switched on and it was not
     * tried yet. {@code reader} is the language of the reader.
     */
    public static void request(
            final Activity activity,
            final Message message,
            final String reader,
            final Callback callback) {
        if (!VeloTranslate.isAvailable() || !wanted(message)) {
            return;
        }
        final Conversation conversation =
                message.getConversation() instanceof Conversation
                        ? (Conversation) message.getConversation()
                        : null;
        if (!isOn(conversation)) {
            return;
        }
        final String uuid = message.getUuid();
        if (uuid == null || !TRIED.add(uuid)) {
            return;
        }
        final Account account = conversation.getAccount();
        final String text = message.getBody().trim();
        final Context context = activity.getApplicationContext();
        WORKER.execute(
                () -> {
                    final VeloTranslator.Result result =
                            VeloTranslator.translate(
                                    context,
                                    account,
                                    text,
                                    reader,
                                    new VeloTranslator.Listener() {
                                        @Override
                                        public void onDownloading(final int percent) {}

                                        @Override
                                        public void onTranslating() {}
                                    });
                    if (result.ok && !activity.isFinishing()) {
                        activity.runOnUiThread(() -> callback.onTranslated(uuid, result.text));
                    }
                });
    }
}
