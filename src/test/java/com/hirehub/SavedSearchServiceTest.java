
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.hirehub.dto.SavedSearchRequest;
import com.hirehub.dto.SavedSearchResponse;
import com.hirehub.entity.AccountStatus;
import com.hirehub.entity.SavedSearch;
import com.hirehub.entity.User;
import com.hirehub.exception.ForbiddenAccessException;
import com.hirehub.exception.SavedSearchNotFoundException;
import com.hirehub.repository.SavedSearchRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.SavedSearchService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SavedSearchServiceTest {

    @Mock
    private SavedSearchRepository savedSearchRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SavedSearchService savedSearchService;

    private User candidate;

    @BeforeEach
    void setUp() {
        candidate = new User();
        candidate.setId(1L);
        candidate.setRole("CANDIDATE");
        candidate.setAccountStatus(AccountStatus.ACTIVE);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        // Simulate persistence callbacks and generated ID.
        lenient().when(savedSearchRepository.save(any(SavedSearch.class)))
                .thenAnswer(invocation -> prepareSavedSearch(
                        invocation.getArgument(0)));

        lenient().when(savedSearchRepository.saveAndFlush(any(SavedSearch.class)))
                .thenAnswer(invocation -> prepareSavedSearch(
                        invocation.getArgument(0)));
    }

    private SavedSearch prepareSavedSearch(SavedSearch search) {
        if (search.getId() == null) {
            search.setId(100L);
        }

        if (search.getCreatedAt() == null) {
            search.setCreatedAt(LocalDateTime.now());
        }

        if (search.getUpdatedAt() == null) {
            search.setUpdatedAt(LocalDateTime.now());
        }

        return search;
    }

    private SavedSearchRequest request(String keyword, String location) {
        SavedSearchRequest request = new SavedSearchRequest();
        request.setKeyword(keyword);
        request.setLocation(location);
        return request;
    }

    private SavedSearch savedSearch(
            Long id, String keyword, String location) {

        SavedSearch search = new SavedSearch();
        search.setId(id);
        search.setCandidate(candidate);
        search.setKeyword(keyword);
        search.setLocation(location);

        LocalDateTime now = LocalDateTime.now();
        search.setCreatedAt(now);
        search.setUpdatedAt(now);

        return search;
    }

    // CREATE SAVED SEARCH TESTS

    @Test
    void createSavedSearchWithKeywordAndLocation() {
        SavedSearchResponse response =
                savedSearchService.createSavedSearch(
                        1L, request("Java Developer", "Hyderabad"));

        assertNotNull(response);
        assertEquals(100L, response.getId());
        assertEquals("Java Developer", response.getKeyword());
        assertEquals("Hyderabad", response.getLocation());
        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getUpdatedAt());

        verify(savedSearchRepository).save(any(SavedSearch.class));
    }

    @Test
    void createSavedSearchWithKeywordOnly() {
        SavedSearchResponse response =
                savedSearchService.createSavedSearch(
                        1L, request("Java Developer", null));

        assertEquals("Java Developer", response.getKeyword());
        assertNull(response.getLocation());
    }

    @Test
    void createSavedSearchWithLocationOnly() {
        SavedSearchResponse response =
                savedSearchService.createSavedSearch(
                        1L, request(null, "Hyderabad"));

        assertNull(response.getKeyword());
        assertEquals("Hyderabad", response.getLocation());
    }

    @Test
    void createSavedSearchTrimsWhitespace() {
        SavedSearchResponse response =
                savedSearchService.createSavedSearch(
                        1L, request("  Java Developer  ", "  Hyderabad  "));

        assertEquals("Java Developer", response.getKeyword());
        assertEquals("Hyderabad", response.getLocation());
    }

    @Test
    void createSavedSearchRejectsEmptyCriteria() {
        assertThrows(IllegalArgumentException.class,
                () -> savedSearchService.createSavedSearch(
                        1L, request("  ", "  ")));

        verify(savedSearchRepository, never())
                .save(any(SavedSearch.class));
    }

    @Test
    void createSavedSearchRejectsNullCriteria() {
        assertThrows(IllegalArgumentException.class,
                () -> savedSearchService.createSavedSearch(
                        1L, request(null, null)));
    }

    @Test
    void createSavedSearchRejectsMissingCandidate() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> savedSearchService.createSavedSearch(
                        1L, request("Java", null)));

        verify(savedSearchRepository, never())
                .save(any(SavedSearch.class));
    }

    @Test
    void createSavedSearchRejectsNonCandidateUser() {
        candidate.setRole("RECRUITER");

        assertThrows(ForbiddenAccessException.class,
                () -> savedSearchService.createSavedSearch(
                        1L, request("Java", null)));

        verify(savedSearchRepository, never())
                .save(any(SavedSearch.class));
    }

    @Test
    void createSavedSearchRejectsInactiveCandidate() {
        candidate.setAccountStatus(AccountStatus.INACTIVE);

        assertThrows(ForbiddenAccessException.class,
                () -> savedSearchService.createSavedSearch(
                        1L, request("Java", null)));

        verify(savedSearchRepository, never())
                .save(any(SavedSearch.class));
    }

    // GET SAVED SEARCHES TESTS

    @Test
    void getMySavedSearchesReturnsCandidateSearches() {
        SavedSearch first = savedSearch(
                10L, "Java Developer", "Hyderabad");

        SavedSearch second = savedSearch(
                11L, "Spring Boot", "Bangalore");

        when(savedSearchRepository
                .findByCandidateIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(first, second));

        List<SavedSearchResponse> responses =
                savedSearchService.getMySavedSearches(1L);

        assertEquals(2, responses.size());

        assertEquals(10L, responses.get(0).getId());
        assertEquals("Java Developer",
                responses.get(0).getKeyword());

        assertEquals(11L, responses.get(1).getId());
        assertEquals("Spring Boot",
                responses.get(1).getKeyword());

        assertNotNull(responses.get(0).getCreatedAt());
        assertNotNull(responses.get(0).getUpdatedAt());

        verify(savedSearchRepository)
                .findByCandidateIdOrderByCreatedAtDesc(1L);
    }

    @Test
    void getMySavedSearchesReturnsEmptyList() {
        when(savedSearchRepository
                .findByCandidateIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of());

        List<SavedSearchResponse> responses =
                savedSearchService.getMySavedSearches(1L);

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }

    @Test
    void getMySavedSearchesRejectsMissingCandidate() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> savedSearchService.getMySavedSearches(1L));

        verify(savedSearchRepository, never())
                .findByCandidateIdOrderByCreatedAtDesc(1L);
    }

    // UPDATE SAVED SEARCH TESTS

    @Test
    void updateSavedSearchSuccessfully() {
        SavedSearch existing = savedSearch(
                10L, "Java", "Chennai");

        when(savedSearchRepository.findByIdAndCandidateId(10L, 1L))
                .thenReturn(Optional.of(existing));

        SavedSearchResponse response =
                savedSearchService.updateSavedSearch(
                        10L, 1L,
                        request("  Spring Boot  ", "  Hyderabad  "));

        assertEquals(10L, response.getId());
        assertEquals("Spring Boot", response.getKeyword());
        assertEquals("Hyderabad", response.getLocation());

        verify(savedSearchRepository)
                .saveAndFlush(existing);
    }

    @Test
    void updateSavedSearchWithKeywordOnly() {
        SavedSearch existing = savedSearch(
                10L, "Java", "Chennai");

        when(savedSearchRepository.findByIdAndCandidateId(10L, 1L))
                .thenReturn(Optional.of(existing));

        SavedSearchResponse response =
                savedSearchService.updateSavedSearch(
                        10L, 1L, request("Spring", null));

        assertEquals("Spring", response.getKeyword());
        assertNull(response.getLocation());
    }

    @Test
    void updateSavedSearchRejectsEmptyCriteria() {
        SavedSearch existing = savedSearch(
                10L, "Java", "Chennai");

        when(savedSearchRepository.findByIdAndCandidateId(10L, 1L))
                .thenReturn(Optional.of(existing));

        assertThrows(IllegalArgumentException.class,
                () -> savedSearchService.updateSavedSearch(
                        10L, 1L, request(" ", " ")));

        verify(savedSearchRepository, never())
                .saveAndFlush(any(SavedSearch.class));
    }

    @Test
    void updateSavedSearchRejectsMissingSearch() {
        when(savedSearchRepository.findByIdAndCandidateId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(SavedSearchNotFoundException.class,
                () -> savedSearchService.updateSavedSearch(
                        10L, 1L, request("Java", null)));

        verify(savedSearchRepository, never())
                .saveAndFlush(any(SavedSearch.class));
    }

    @Test
    void updateSavedSearchRejectsSearchOwnedByAnotherCandidate() {
        when(savedSearchRepository.findByIdAndCandidateId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(SavedSearchNotFoundException.class,
                () -> savedSearchService.updateSavedSearch(
                        10L, 1L, request("Java", null)));
    }

    @Test
    void updateSavedSearchRejectsMissingCandidate() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> savedSearchService.updateSavedSearch(
                        10L, 1L, request("Java", null)));

        verify(savedSearchRepository, never())
                .findByIdAndCandidateId(any(), any());
    }

    // DELETE SAVED SEARCH TESTS

    @Test
    void deleteSavedSearchSuccessfully() {
        SavedSearch existing = savedSearch(
                10L, "Java", "Hyderabad");

        when(savedSearchRepository.findByIdAndCandidateId(10L, 1L))
                .thenReturn(Optional.of(existing));

        assertDoesNotThrow(
                () -> savedSearchService.deleteSavedSearch(10L, 1L));

        verify(savedSearchRepository).delete(existing);
    }

    @Test
    void deleteSavedSearchRejectsMissingSearch() {
        when(savedSearchRepository.findByIdAndCandidateId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(SavedSearchNotFoundException.class,
                () -> savedSearchService.deleteSavedSearch(10L, 1L));

        verify(savedSearchRepository, never())
                .delete(any(SavedSearch.class));
    }

    @Test
    void deleteSavedSearchRejectsSearchOwnedByAnotherCandidate() {
        when(savedSearchRepository.findByIdAndCandidateId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(SavedSearchNotFoundException.class,
                () -> savedSearchService.deleteSavedSearch(10L, 1L));
    }

    @Test
    void deleteSavedSearchRejectsMissingCandidate() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> savedSearchService.deleteSavedSearch(10L, 1L));

        verify(savedSearchRepository, never())
                .delete(any(SavedSearch.class));
    }
}
