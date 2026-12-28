package lostfound.util;

import java.util.HashSet;
import java.util.Set;

public class TextUtil {
    // Noise words dropped before matching so "the bag near the door" and "bag by door"
    // don't score higher just because of common English words.
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "with", "for", "from", "that", "this", "was", "were",
            "have", "has", "very", "some", "into", "its", "his", "her", "near");

    public static Set<String> words(String text) {
        Set<String> result = new HashSet<>();
        if (text == null) return result;
        // split on anything that isn't a letter or digit (punctuation, spaces, emoji, ...).
        // drop tokens shorter than 3 (a, an, of) and stop words.
        // Set -> deduped, so repeated words don't inflate the score.
        for (String w : text.toLowerCase().split("[^\\p{L}\\p{N}]+")) {
            if (w.length() >= 3 && !STOP_WORDS.contains(w)) {
                result.add(w);
            }
        }
        return result;
    }

    public static double overlap(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0;
        int common = 0;
        for (String w : a) {
            if (b.contains(w)) common++;
        }
        // divide by the SMALLER size so a short description that is fully covered
        // still scores 1.0 (a long description can't be penalised for extra words).
        return (double) common / Math.min(a.size(), b.size());
    }

    public static boolean present(String s) {
        return s != null && !s.isBlank();
    }

    public static boolean sameText(String a, String b) {
        String x = a.trim().toLowerCase();
        String y = b.trim().toLowerCase();
        // equals OR substring either way: "silver" matches "silver-blue".
        // Used by AttributeCriterion (color/brand) where users type loosely.
        return x.equals(y) || x.contains(y) || y.contains(x);
    }
}