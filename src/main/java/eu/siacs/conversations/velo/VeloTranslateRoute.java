package eu.siacs.conversations.velo;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Velo 0.57: which translation models to run, one after the other, to bring a message from its
 * language to the reader's. The models (Mozilla) all go to or from English, so a pair without
 * English goes through it: Spanish → English → Italian.
 */
public final class VeloTranslateRoute {

    private static final String PIVOT = "en";

    private VeloTranslateRoute() {}

    /**
     * The directions ("esen", "enit") to run in order; an empty list when the message is already
     * in {@code to}; null when Velo has no models for it.
     */
    public static List<String> route(final String from, final String to, final Set<String> dirs) {
        if (from == null || to == null) {
            return null;
        }
        if (from.equals(to)) {
            return Collections.emptyList();
        }
        if (dirs.contains(from + to)) {
            return Collections.singletonList(from + to);
        }
        if (!from.equals(PIVOT)
                && !to.equals(PIVOT)
                && dirs.contains(from + PIVOT)
                && dirs.contains(PIVOT + to)) {
            return Arrays.asList(from + PIVOT, PIVOT + to);
        }
        return null;
    }

    /**
     * The language to translate into: the reader's, or English when Velo can't reach the reader's
     * language from this one (a German reader of an Italian message still gets something readable).
     * Null when neither works.
     */
    public static String target(final String from, final String reader, final Set<String> dirs) {
        if (route(from, reader, dirs) != null) {
            return reader;
        }
        if (from != null && !from.equals(PIVOT) && route(from, PIVOT, dirs) != null) {
            return PIVOT;
        }
        return null;
    }
}
