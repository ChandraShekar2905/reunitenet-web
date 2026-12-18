package com.reunitenet.matching;

/**
 * American Soundex phonetic code. Names that sound alike get the same code,
 * e.g. "Mohammad" and "Muhammed" both encode to M530.
 */
public final class Soundex {
    private Soundex() { }

    private static char code(char c) {
        return switch (c) {
            case 'B', 'F', 'P', 'V' -> '1';
            case 'C', 'G', 'J', 'K', 'Q', 'S', 'X', 'Z' -> '2';
            case 'D', 'T' -> '3';
            case 'L' -> '4';
            case 'M', 'N' -> '5';
            case 'R' -> '6';
            default -> '0';                         // vowels, Y, H, W
        };
    }

    public static String encode(String name) {
        if (name == null) return "";
        String s = name.toUpperCase().replaceAll("[^A-Z]", "");
        if (s.isEmpty()) return "";
        StringBuilder out = new StringBuilder().append(s.charAt(0));
        char prev = code(s.charAt(0));
        for (int i = 1; i < s.length() && out.length() < 4; i++) {
            char c = s.charAt(i);
            if (c == 'H' || c == 'W') continue;     // H and W do not separate equal codes
            char d = code(c);
            if (d == '0') { prev = '0'; continue; } // vowels separate equal codes
            if (d != prev) out.append(d);
            prev = d;
        }
        while (out.length() < 4) out.append('0');
        return out.toString();
    }
}
