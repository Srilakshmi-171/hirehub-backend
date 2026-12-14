
package com.hirehub.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ExperienceMatcherTest {

    @Test
    void calculateScoreWithSameExperienceLevelReturns25() {
        assertEquals(
                25,
                ExperienceMatcher.calculateScore("FRESHER", "FRESHER"));
    }

    @Test
    void calculateScoreWithAdjacentExperienceLevelReturns15() {
        assertEquals(
                15,
                ExperienceMatcher.calculateScore("FRESHER", "0-1"));
    }

    @Test
    void calculateScoreWithDistantExperienceLevelReturns5() {
        assertEquals(
                5,
                ExperienceMatcher.calculateScore("FRESHER", "2-3"));
    }

    @Test
    void calculateScoreWithDifferentCaseReturns25() {
        assertEquals(
                25,
                ExperienceMatcher.calculateScore("fresher", "FRESHER"));
    }

    @Test
    void calculateScoreWithExtraWhitespaceReturns25() {
        assertEquals(
                25,
                ExperienceMatcher.calculateScore("  1-2  ", "1-2"));
    }

    @Test
    void calculateScoreWithNullCandidateExperienceReturnsZero() {
        assertEquals(
                0,
                ExperienceMatcher.calculateScore(null, "FRESHER"));
    }

    @Test
    void calculateScoreWithNullJobExperienceReturnsZero() {
        assertEquals(
                0,
                ExperienceMatcher.calculateScore("FRESHER", null));
    }

    @Test
    void calculateScoreWithBlankExperienceReturnsZero() {
        assertEquals(
                0,
                ExperienceMatcher.calculateScore("   ", "FRESHER"));
    }

    @Test
    void calculateScoreWithUnknownExperienceLevelReturnsZero() {
        assertEquals(
                0,
                ExperienceMatcher.calculateScore("FRESHER", "10-15"));
    }
}
