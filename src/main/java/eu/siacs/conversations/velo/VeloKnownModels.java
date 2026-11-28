package eu.siacs.conversations.velo;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Velo: the language and speech models this app accepts. The server only hosts them: their names
 * and SHA-256 are built into the app, as the APK's signature protects the app itself, so a server
 * taken over can't plant a file of its choosing or write outside the model folder. A new model
 * needs a new version of Velo.
 */
final class VeloKnownModels {

    /**
     * Velo 0.52: one Vosk model per speech language, {lang, folder, SHA-256 of the ZIP}. All
     * "small" models from alphacephei.com, Apache-2.0.
     */
    private static final String[][] SPEECH = {
        {"it", "vosk-model-small-it-0.22",
            "9ec65e75861d1c6c2e457cccd932705340dcdf233f5b239f00733b4de0bf3267"},
        {"en", "vosk-model-small-en-us-0.15",
            "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"},
        {"es", "vosk-model-small-es-0.42",
            "09b239888f633ef2f0b4e09736e3d9936acfd810bc65d53fad45261762c6511f"},
        {"fr", "vosk-model-small-fr-0.22",
            "cabf6180e177eb9b3a9a9d43a437bd5e549f3a7d09525e5d69a3fed787be12ad"},
    };

    /** The model folder for a speech language, or null when Velo has no model for it. */
    static String speechDir(final String lang) {
        for (final String[] m : SPEECH) {
            if (m[0].equals(lang)) {
                return m[1];
            }
        }
        return null;
    }

    /** The SHA-256 of that language's ZIP, or null. */
    static String speechSha256(final String lang) {
        for (final String[] m : SPEECH) {
            if (m[0].equals(lang)) {
                return m[2];
            }
        }
        return null;
    }

    /** true for the folder of one of the models above (anything else in the model folder is old). */
    static boolean isSpeechDir(final String dir) {
        for (final String[] m : SPEECH) {
            if (m[1].equals(dir)) {
                return true;
            }
        }
        return false;
    }

    private static final Set<String> TRANSLATION_FILES =
            new HashSet<>(Arrays.asList("model.intgemm.alphas.bin", "vocab.spm", "lex.s2t.bin"));
    /**
     * Velo 0.58: SHA-256 of every translation file (model, vocab, lex) of the directions below, as
     * published by Mozilla (Remote Settings "translations-models"; velo-bergamot/models/
     * prepara-modelli-traduzione.py prints them).
     */
    private static final Set<String> TRANSLATION_SHA256 =
            new HashSet<>(
                    Arrays.asList(
                            "06dbab3baa3bbceab746bc6a3bba807878f38536382c03acddf59d3edf3b5d94",
                            "0700d6d70b30490e68ff9deca0b45b80310745b491855bde3a13e1692d0cbce1",
                            "07892fd2544ee79dcb643615d8f2debb9793fae16842e87c328e27a3dd26a770",
                            "113b98460468360cca68c042e1cddf49c4e1931cbb975ed04349c9a3bd607010",
                            "15f997bc0d13808b0b0fbd0786e684a3c8a52adcd8071844b76123fdacbf2b90",
                            "184cb5cda528eeefc0f75f5d0035d787b71d74af135e3c5608d01ae02ecfb920",
                            "2000f182efa8ce5f69bc3f9e574666b5bc2c0af684eedd32f69d15aa9021ea85",
                            "21b70978ce2f3b4da7a06b5de86a09abe3acd30b9eee1b2ebb3582b9bad790bf",
                            "248f47568788ecc351da7e5e07064d4153b4f71e011364ae2c931ffeec4d1cc2",
                            "2585ed98d3af0bc949865aedeb390493d591f56870814376e73e4144c41ed059",
                            "2685d8b6530be92a4db4cc61f15a097eb114552be15cb6c1699e9d2d99d24470",
                            "2e7b8bc9d2569d8b4ae244e964cdc343a0aa3735cc83ecb664be84a37cb45f48",
                            "32b5e0df493671a223cb5cb32430181cbb7fe6b5562c91dbc3d35410d37e5ff6",
                            "3aba0be842bd4c192659c781e6fdce8eb9b2b1fff29a40d22f75da369d59f46f",
                            "3b1c399511c01c84c36fae5c0524df44096288efdc8236e182b5c97d7ad2244c",
                            "3e6f7c2c2425d10824797270b382bee718ff34af2cab9308841c82ca46dc6f20",
                            "3ef0211d4ae6db21440892f180f2019fe2bfc110a330ffa9d2eca9665e4f2bc5",
                            "4aed7734152ae0045d1a69ae49c86cfda18f53c61f90e95e1d1de1c7c7c3b033",
                            "4d91839726b960e70b6d05c53d0cffd16262832b1c0e1ea99d66f412dcc6a239",
                            "4dd6a91feff71e745395dcc0d52f885848ca0d843d5f70628ca51b3be1b70b45",
                            "56ee63e14e8cb926c394242adc3ed7cc602644c3d33058cff2ce2959d52a6258",
                            "5ae254fa9b15aa182e70fd2a6186b1333c63a29a48043a9224c6aa4fcac058ad",
                            "6322e296d4fecfe395a8d5723da4ec37ecbe6d7613bb1dfcf4b28e2a47498b68",
                            "69f730becafa48e3bb2c244eab66456877c08959a02f2bd5519b5a3088b62f9c",
                            "783abf3abe075afdf8d85d233994bef2c3a064e935ab1bed946820aff6ac002a",
                            "7b854f1ec5a485dd33efd7c1bc01dd7d5a57f566957c5e47722af333f0ce9157",
                            "7d51237c0a07027dcd61643cfbbb0f8c48597d19907ef53d2cae9d6bec2cf25c",
                            "7e8402da61972dc2fdcf7147c7f1e12f7916a6d9349514ee7a731288357575a9",
                            "7ed39f1cffbd68a27ddf05bbfe068de2060f1d7e69f1a20e27ae923551dd7393",
                            "811ac8f9dcbd12706e2d73a7057a7bbe6b9f0607d15170ffe9439977e8229b41",
                            "87c6752ea908f5f0347c10ac0cf7d80d9c2f4f20c81c90168f3e8230b56d4440",
                            "8b21914804625b2777dae7fdb636eb78f02a3eb8b7bceaa50f29ac740961da93",
                            "8b51480dfc4ca2d7a08d2bfdaa9e57353ca97e6cf3d5f9aba4c0179d3665bfc0",
                            "8df29d9494d19f47fd5d97c6a73474c6f657e9f81c1a607c431d02befdf3810f",
                            "a220363d60391f7ce3df8ec9785424dbc00c24d5786d1a4308cf8ca3ed3385c2",
                            "aa0efa194b3dbd2da129ba0b8db8ef139126cb0914e57072f62061294746f1e2",
                            "b0b59716bcc8f46b8dc6ab5c32a2732acaad42a5a6d9ae9b472526a1bb0d71d4",
                            "b295dfefa7022a62e105276e8c39fdfd67bffe588f4fd78583edd4e04ee0cb3b",
                            "bb4922718f8ca6d746ad090c0a88110a664dc050ee3f311bce33698b4e1679e9",
                            "bd18594ac5a7f1d9997e7ea5bd80272082219cf8b1ce604766e4f207eb86abbf",
                            "c09588ca5662b230ed65bd39a07f58d9f7dd21c3a19e4aeb1bff39bf3b297c56",
                            "c944e753f298bbdf6506388de7257fb48cbd12c83e2807e2c284fc323771895b",
                            "ccb4c31c9e1899d77a200e71a86958e6ef6c8649627d0bbf3f873b57d9f236bd",
                            "d3374ab5267a73ee1aa1d926a298bd349426835f40856991ee959bc5cd4f9fce",
                            "d7d7b364673f633763c9f8f2e8ee9c7a184e92f4086e8b84abe870a2a8dbe5d5",
                            "d9f46182823d5bbc84201252b2dfcac28f63e561f0ec827ed858f241864c9def",
                            "dbfd4f8dc95da9c575164f7fc95ef00a2fb5f7d9f51b656559f99eeebdb57c87",
                            "de8af5f87e231ee4016cec4bb482e6b584cb1ca34dcb624fc7b8398f25bb35df",
                            "e2610211d3b9577d012638fe7e7e74ed7b4b708ce96b9e792e67c282a6492daa",
                            "ea3cd4ee09de190df265c78d84260e277a9a8a3ddff05eb55d72afe7fc0fdbf4",
                            "ed328e589a3ccd70fd3ce7773fc3c01d8b7b18c687464cacf17fd40a8c0daadd",
                            "ed8bb4a811e1c45a259e91052080d25e5c8b4e2df0e59cb1521c04a57855ef97",
                            "ff987741ff15a5d94fff16cbef28f2b0a85a6e9547d982fad60ac09d16d11270"));

    /**
     * Velo 0.57: the translation directions whose files are listed above ("enit" = English to
     * Italian); 0.58: ten languages, each both ways with English. The server's velo-models.json has one entry for each.
     */
    private static final Set<String> TRANSLATION_DIRS =
            new HashSet<>(
                    Arrays.asList(
                            "enit", "iten", "enes", "esen", "enfr", "fren",
                            "ende", "deen", "enpt", "pten", "ennl", "nlen",
                            "enpl", "plen", "entr", "tren", "enru", "ruen",
                            "enuk", "uken"));

    /** The translation directions Velo can download. */
    static Set<String> translationDirs() {
        return java.util.Collections.unmodifiableSet(TRANSLATION_DIRS);
    }

    private VeloKnownModels() {}

    static boolean isTranslationFile(final String local, final String sha256) {
        return TRANSLATION_FILES.contains(local) && TRANSLATION_SHA256.contains(sha256);
    }

    /** A file name on the server: one path segment, no way up. */
    static boolean isServerFileName(final String name) {
        return name.matches("[A-Za-z0-9][A-Za-z0-9._-]*");
    }
}
