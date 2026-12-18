package com.reunitenet.matching;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Tokenising helpers for free-text fields. */
final class TextUtils {
    private TextUtils() { }

    static Set<String> tokenize(String text, Set<String> stopWords) {
        if (text == null || text.isBlank()) return new LinkedHashSet<>();
        return Arrays.stream(text.toLowerCase().split("[^a-z0-9]+"))
                .filter(t -> t.length() > 1 && !stopWords.contains(t))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
