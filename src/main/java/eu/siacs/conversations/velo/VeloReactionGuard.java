package eu.siacs.conversations.velo;

import eu.siacs.conversations.entities.Message;

/**
 * Velo 0.59.1 (security review 01/12/2026, R2): reactions, and so poll votes, leave only inside
 * OMEMO2, where the list of reactions travels in the encrypted SCE envelope. With legacy OMEMO the
 * {@code <reactions>} element went out in clear next to the encrypted text (and taking a reaction
 * back went out in clear only); without encryption all of it was in clear. As for messages,
 * nothing ever leaves unencrypted.
 */
public final class VeloReactionGuard {

    private VeloReactionGuard() {}

    /** True when reactions may be sent in a chat whose next encryption is {@code encryption}. */
    public static boolean allowed(final int encryption) {
        return encryption == Message.ENCRYPTION_AXOLOTL_OMEMO2;
    }
}
