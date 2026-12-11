package de.silvan.createtsa.client;

import java.util.function.Predicate;

/** Exact station audio wins; otherwise try shorter whole-word prefixes. */
public final class StationAudioResolver {
    private StationAudioResolver() {}

    public static String resolve(String station, boolean complete, String phase,
                                 Predicate<String> exists) {
        if (station == null || !station.matches("[a-z0-9_]+")) return null;
        String candidate = station;
        while (!candidate.isEmpty()) {
            String path = complete ? "complete/" + candidate + "/" + phase
                                   : "stations/" + candidate;
            if (exists.test(path)) return path;
            int split = candidate.lastIndexOf('_');
            if (split < 0) break;
            candidate = candidate.substring(0, split);
        }
        return null;
    }
}
