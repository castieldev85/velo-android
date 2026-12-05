package eu.siacs.conversations.crypto.axolotl;

import java.security.SecureRandom;
import java.util.Set;

/**
 * Decides whether a freshly generated own device id may be published. Run once per new id, before
 * anything is published under it, against the account's own legacy and OMEMO2 device lists: if
 * another device of the account already announces the id, a new one is drawn that neither list
 * contains. Pure, so the rule is unit-testable apart from the XMPP round trips.
 */
public final class OwnDeviceIdCheck {

    private OwnDeviceIdCheck() {}

    /** The outcome: keep {@link #deviceId}, or switch to it if {@link #replaced}. */
    public static final class Result {
        public final boolean replaced;
        public final int deviceId;

        private Result(final boolean replaced, final int deviceId) {
            this.replaced = replaced;
            this.deviceId = deviceId;
        }
    }

    public static Result resolve(
            final int ownId,
            final Set<Integer> legacyIds,
            final Set<Integer> omemo2Ids,
            final SecureRandom random) {
        if (!legacyIds.contains(ownId) && !omemo2Ids.contains(ownId)) {
            return new Result(false, ownId);
        }
        int candidate;
        do {
            candidate = SQLiteAxolotlStore.randomDeviceId(random);
        } while (candidate == ownId || legacyIds.contains(candidate) || omemo2Ids.contains(candidate));
        return new Result(true, candidate);
    }
}
