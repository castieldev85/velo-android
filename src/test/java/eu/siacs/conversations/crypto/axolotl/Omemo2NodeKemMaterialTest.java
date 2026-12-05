package eu.siacs.conversations.crypto.axolotl;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import eu.siacs.conversations.xml.Element;
import eu.siacs.conversations.xml.Namespace;
import im.conversations.android.xmpp.model.stanza.Iq;
import org.junit.Test;

/**
 * Pins {@link AxolotlService#omemo2NodeHasKemMaterial}: the server-side KEM check that runs on the
 * reconciliation fetch in publishBundlesIfNeeded() (it used to be a separate, racing fetch that
 * caused a second full bundle publish on every fresh connect).
 */
public class Omemo2NodeKemMaterialTest {

    private static Element bundleIn(final Iq iq) {
        return iq.addChild("pubsub", Namespace.PUBSUB)
                .addChild("items")
                .addChild("item")
                .addChild("bundle", Namespace.OMEMO2);
    }

    @Test
    public void errorOrEmptyResultHasNoKemMaterial() {
        assertFalse(AxolotlService.omemo2NodeHasKemMaterial(new Iq(Iq.Type.ERROR)));
        assertFalse(AxolotlService.omemo2NodeHasKemMaterial(new Iq(Iq.Type.RESULT)));
    }

    @Test
    public void ecOnlyBundleHasNoKemMaterial() {
        final Iq iq = new Iq(Iq.Type.RESULT);
        final Element bundle = bundleIn(iq);
        bundle.addChild("spk").setContent("AA==");
        bundle.addChild("kem-prekeys"); // empty
        assertFalse(AxolotlService.omemo2NodeHasKemMaterial(iq));
    }

    @Test
    public void signedKemPrekeyNeedsItsSignature() {
        final Iq iq = new Iq(Iq.Type.RESULT);
        final Element bundle = bundleIn(iq);
        bundle.addChild("kem-spk").setContent("AA==");
        assertFalse(AxolotlService.omemo2NodeHasKemMaterial(iq));
        bundle.addChild("kem-spks").setContent("AA==");
        assertTrue(AxolotlService.omemo2NodeHasKemMaterial(iq));
    }

    @Test
    public void oneTimeKemPrekeyCounts() {
        final Iq iq = new Iq(Iq.Type.RESULT);
        bundleIn(iq).addChild("kem-prekeys").addChild("kem-pk").setContent("AA==");
        assertTrue(AxolotlService.omemo2NodeHasKemMaterial(iq));
    }
}
