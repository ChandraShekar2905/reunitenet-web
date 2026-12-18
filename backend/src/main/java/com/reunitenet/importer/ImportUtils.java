package com.reunitenet.importer;

import java.util.List;

/** Small helpers shared by the adapters. */
final class ImportUtils {
    private ImportUtils() { }

    /** "MUHAMMED" or "muhammed" -> "Muhammed". */
    static String capitalize(String s) {
        if (s == null || s.isBlank()) return "";
        StringBuilder out = new StringBuilder();
        for (String part : s.trim().toLowerCase().split("\\s+")) {
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    static int parseAge(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return -1; }        // "unknown", "approx", blank...
    }

    /** Photo paths are kept as written in the file (relative to it); serving photos comes later. */
    static String photo(String path) {
        return path == null || path.isBlank() ? null : path.trim();
    }

    /** Reads "# key: value" header comments, e.g. "# facility-id: HOU-BCC". */
    static String header(List<String> lines, String key) {
        String prefix = "# " + key.toLowerCase() + ":";
        for (String l : lines) if (l.toLowerCase().startsWith(prefix)) return l.substring(prefix.length()).trim();
        return null;
    }
}
