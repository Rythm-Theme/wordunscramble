package com.boxi.wordunscramble

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordUtilsTest {
    @Test
    fun canValidateAWordAgainstTheDictionary() {
        val words = setOf("planet", "starlight")

        assertTrue(WordUtils.isValidWord("planet", words))
        assertFalse(WordUtils.isValidWord("unknown", words))
    }

    @Test
    fun canCheckThatLettersAreUsedOnlyOnce() {
        assertTrue(WordUtils.canFormFromLetters("cat", "cat"))
        assertFalse(WordUtils.canFormFromLetters("cat", "car"))
    }
}
