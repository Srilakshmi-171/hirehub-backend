
package com.hirehub.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;

import org.junit.jupiter.api.Test;

class SkillMatcherTest {

    @Test
    void calculateScoreWithFullSkillMatchReturns50() {
        assertEquals(
                50,
                SkillMatcher.calculateScore(
                        Set.of("Java", "SQL"),
                        "Java, SQL, Spring"));
    }

    @Test
    void calculateScoreWithPartialSkillMatchReturns25() {
        assertEquals(
                25,
                SkillMatcher.calculateScore(
                        Set.of("Java", "SQL", "Python", "HTML"),
                        "Java, SQL, Spring"));
    }

    @Test
    void calculateScoreWithNoMatchingSkillsReturnsZero() {
        assertEquals(
                0,
                SkillMatcher.calculateScore(
                        Set.of("Python", "Django"),
                        "Java, Spring"));
    }

    @Test
    void calculateScoreWithEmptyCandidateSkillsReturnsZero() {
        assertEquals(
                0,
                SkillMatcher.calculateScore(
                        Set.of(),
                        "Java, SQL"));
    }

    @Test
    void calculateScoreWithNullCandidateSkillsReturnsZero() {
        assertEquals(
                0,
                SkillMatcher.calculateScore(
                        null,
                        "Java, SQL"));
    }

    @Test
    void calculateScoreWithNullJobSkillsReturnsZero() {
        assertEquals(
                0,
                SkillMatcher.calculateScore(
                        Set.of("Java", "SQL"),
                        null));
    }
}