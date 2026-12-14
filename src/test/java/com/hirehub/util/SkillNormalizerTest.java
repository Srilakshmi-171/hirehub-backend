
package com.hirehub.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

class SkillNormalizerTest {

    @Test
    void normalizeStringWithMultipleSkillsSuccessfully() {
        Set<String> result =
                SkillNormalizer.normalize("Java, SQL, Spring");

        assertEquals(
                Set.of("java", "sql", "spring"),
                result);
    }

    @Test
    void normalizeStringWithDifferentCasesSuccessfully() {
        Set<String> result =
                SkillNormalizer.normalize("JAVA, sQl, SpRiNg");

        assertEquals(
                Set.of("java", "sql", "spring"),
                result);
    }

    @Test
    void normalizeStringWithExtraWhitespaceSuccessfully() {
        Set<String> result =
                SkillNormalizer.normalize("  Java  ,  Spring   Framework  ");

        assertEquals(
                Set.of("java", "spring"),
                result);
    }

    @Test
    void normalizeStringWithAliasesSuccessfully() {
        Set<String> result =
                SkillNormalizer.normalize(
                        "JS, JavaScript, Spring Framework, My SQL, REST API");

        assertEquals(
                Set.of("javascript", "spring", "mysql", "rest"),
                result);
    }

    @Test
    void normalizeStringWithDuplicateSkillsSuccessfully() {
        Set<String> result =
                SkillNormalizer.normalize("Java, JAVA, java, SQL");

        assertEquals(
                Set.of("java", "sql"),
                result);
    }

    @Test
    void normalizeStringWithNullReturnsEmptySet() {
        assertTrue(SkillNormalizer.normalize((String) null).isEmpty());
    }

    @Test
    void normalizeStringWithBlankValueReturnsEmptySet() {
        assertTrue(SkillNormalizer.normalize("   ").isEmpty());
    }

    @Test
    void normalizeSetWithNullReturnsEmptySet() {
        assertTrue(SkillNormalizer.normalize((Set<String>) null).isEmpty());
    }

    @Test
    void normalizeSetWithNullAndBlankElementsSuccessfully() {
        Set<String> skills =
                new java.util.HashSet<>(
                        java.util.Arrays.asList(
                                "Java", null, " ", " SQL "));

        assertEquals(
                Set.of("java", "sql"),
                SkillNormalizer.normalize(skills));
    }

    @Test
    void normalizeStringWithEmptyElementsSuccessfully() {
        Set<String> result =
                SkillNormalizer.normalize("Java,,SQL, ,Spring");

        assertEquals(
                Set.of("java", "sql", "spring"),
                result);
    }
}
