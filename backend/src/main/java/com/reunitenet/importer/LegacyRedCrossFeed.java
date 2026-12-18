package com.reunitenet.importer;

import java.util.List;

/**
 * Adaptee: an old relief-camp system we cannot modify. Its interface and its data format
 * (pipe-delimited, names as "LAST, FIRST", one-letter sex codes) are incompatible with ours.
 */
class LegacyRedCrossFeed {
    private final List<String> lines;

    LegacyRedCrossFeed(String content) { this.lines = content.lines().toList(); }

    /** Format: ID|LAST, FIRST|AGE|SEX|LOCATION|DESCRIPTION|DATE[|PHOTO[|INCIDENT]] */
    public String[] readPipeDelimitedLines() {
        return lines.stream().filter(l -> !l.isBlank() && !l.startsWith("#")).toArray(String[]::new);
    }

    /** Reads a "# key: value" comment line from the top of the feed. */
    public String readHeader(String key) { return ImportUtils.header(lines, key); }
}
