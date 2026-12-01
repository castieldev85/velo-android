package eu.siacs.conversations.velo;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import eu.siacs.conversations.entities.Message;
import org.junit.Test;

public class VeloReactionGuardTest {

    @Test
    public void onlyOmemo2CarriesReactions() {
        assertTrue(VeloReactionGuard.allowed(Message.ENCRYPTION_AXOLOTL_OMEMO2));
    }

    @Test
    public void legacyOmemoAndClearTextNever() {
        assertFalse(VeloReactionGuard.allowed(Message.ENCRYPTION_AXOLOTL));
        assertFalse(VeloReactionGuard.allowed(Message.ENCRYPTION_NONE));
        assertFalse(VeloReactionGuard.allowed(Message.ENCRYPTION_PGP));
        assertFalse(VeloReactionGuard.allowed(Message.ENCRYPTION_DECRYPTED));
    }
}
