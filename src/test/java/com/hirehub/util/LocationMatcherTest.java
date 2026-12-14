
package com.hirehub.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;

import org.junit.jupiter.api.Test;

class LocationMatcherTest {

    @Test
    void calculateScoreWithExactLocationMatchReturns25() {
        assertEquals(
                25,
                LocationMatcher.calculateScore(
                        Set.of("Hyderabad"),
                        false,
                        "Hyderabad"));
    }

    @Test
    void calculateScoreWithDifferentCaseReturns25() {
        assertEquals(
                25,
                LocationMatcher.calculateScore(
                        Set.of("HYDERABAD"),
                        false,
                        "hyderabad"));
    }

    @Test
    void calculateScoreWithExtraWhitespaceReturns25() {
        assertEquals(
                25,
                LocationMatcher.calculateScore(
                        Set.of(" Hyderabad "),
                        false,
                        "  Hyderabad  "));
    }

    @Test
    void calculateScoreForRemoteJobWithRemotePreferenceReturns25() {
        assertEquals(
                25,
                LocationMatcher.calculateScore(
                        Set.of("Hyderabad"),
                        true,
                        "Remote"));
    }

    @Test
    void calculateScoreForRemoteJobWithoutRemotePreferenceReturns10() {
        assertEquals(
                10,
                LocationMatcher.calculateScore(
                        Set.of("Hyderabad"),
                        false,
                        "Remote"));
    }

    @Test
    void calculateScoreWithDifferentLocationReturns10() {
        assertEquals(
                10,
                LocationMatcher.calculateScore(
                        Set.of("Hyderabad"),
                        false,
                        "Mumbai"));
    }

    @Test
    void calculateScoreWithNullPreferredLocationsReturns10() {
        assertEquals(
                10,
                LocationMatcher.calculateScore(
                        null,
                        false,
                        "Mumbai"));
    }

    @Test
    void calculateScoreWithNullJobLocationReturnsZero() {
        assertEquals(
                0,
                LocationMatcher.calculateScore(
                        Set.of("Hyderabad"),
                        false,
                        null));
    }

    @Test
    void calculateScoreWithBlankJobLocationReturnsZero() {
        assertEquals(
                0,
                LocationMatcher.calculateScore(
                        Set.of("Hyderabad"),
                        false,
                        "   "));
    }
}
