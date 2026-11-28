package eu.siacs.conversations.velo;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

public class VeloTranslateRouteTest {

    private static final Set<String> IT_EN = new HashSet<>(Arrays.asList("enit", "iten"));
    private static final Set<String> MANY =
            new HashSet<>(Arrays.asList("enit", "iten", "enes", "esen", "ende", "deen"));

    @Test
    public void directPairs() {
        Assert.assertEquals(Collections.singletonList("enit"), VeloTranslateRoute.route("en", "it", IT_EN));
        Assert.assertEquals(Collections.singletonList("iten"), VeloTranslateRoute.route("it", "en", IT_EN));
    }

    @Test
    public void sameLanguageNeedsNothing() {
        Assert.assertEquals(Collections.emptyList(), VeloTranslateRoute.route("it", "it", IT_EN));
    }

    @Test
    public void pairsWithoutEnglishGoThroughIt() {
        Assert.assertEquals(Arrays.asList("esen", "enit"), VeloTranslateRoute.route("es", "it", MANY));
        Assert.assertEquals(Arrays.asList("iten", "ende"), VeloTranslateRoute.route("it", "de", MANY));
        Assert.assertNull(VeloTranslateRoute.route("es", "it", IT_EN));
        Assert.assertNull(VeloTranslateRoute.route("ja", "it", MANY));
        Assert.assertNull(VeloTranslateRoute.route(null, "it", MANY));
    }

    @Test
    public void targetIsTheReaderOrElseEnglish() {
        Assert.assertEquals("it", VeloTranslateRoute.target("en", "it", IT_EN));
        // a German reader of an Italian message, without German models: English
        Assert.assertEquals("en", VeloTranslateRoute.target("it", "de", IT_EN));
        // an English message for a German reader, without German models: nothing
        Assert.assertNull(VeloTranslateRoute.target("en", "de", IT_EN));
        Assert.assertNull(VeloTranslateRoute.target("es", "it", IT_EN));
    }

    @Test
    public void knownDirectionsCoverEveryLanguageBothWays() {
        final Set<String> dirs = VeloKnownModels.translationDirs();
        for (final String l : new String[] {"it", "es", "fr", "de", "pt", "nl", "pl", "tr", "ru", "uk"}) {
            Assert.assertTrue("en" + l, dirs.contains("en" + l));
            Assert.assertTrue(l + "en", dirs.contains(l + "en"));
        }
        Assert.assertEquals(20, dirs.size());
        // Spanish to Italian goes through English
        Assert.assertEquals(Arrays.asList("esen", "enit"), VeloTranslateRoute.route("es", "it", dirs));
    }

    @Test
    public void languageNamesAreInTheReadersLanguage() {
        Assert.assertEquals("Inglese → italiano", VeloTranslationModels.label("enit", "it"));
        Assert.assertEquals("Spanish → English", VeloTranslationModels.label("esen", "en"));
    }

    @Test
    public void langIdAnswerIsParsed() {
        Assert.assertEquals("it", VeloLangId.parse("it 0.97", 0.4f));
        Assert.assertEquals("en", VeloLangId.parse("en 0.4", 0.4f));
        Assert.assertNull(VeloLangId.parse("fr 0.2", 0.4f));
        Assert.assertNull(VeloLangId.parse("", 0.4f));
        Assert.assertNull(VeloLangId.parse(null, 0.4f));
        Assert.assertNull(VeloLangId.parse("it", 0.4f));
        Assert.assertNull(VeloLangId.parse("it x", 0.4f));
    }
}
