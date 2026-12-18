package com.reunitenet.matching;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Ported from legacy SoundexTest. */
class SoundexTest {
    @Test
    void transliteratedNamesShareACode() {
        assertEquals("M530", Soundex.encode("Mohammad"));
        assertEquals("M530", Soundex.encode("Muhammed"));
        assertEquals(Soundex.encode("Smith"), Soundex.encode("Smyth"));
    }

    @Test
    void standardSoundexExamples() {
        assertEquals("R163", Soundex.encode("Robert"));
        assertEquals("R163", Soundex.encode("Rupert"));
        assertEquals("A261", Soundex.encode("Ashcraft"));   // H does not separate S and C
        assertEquals("T522", Soundex.encode("Tymczak"));
        assertEquals("R550", Soundex.encode("Rahman"));
    }

    @Test
    void blankInputGivesEmptyCode() {
        assertEquals("", Soundex.encode(""));
        assertEquals("", Soundex.encode(null));
        assertEquals("", Soundex.encode("123"));
    }
}
