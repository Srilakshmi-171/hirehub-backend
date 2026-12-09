
package com.hirehub.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hirehub.dto.SavedSearchRequest;
import com.hirehub.dto.SavedSearchResponse;
import com.hirehub.service.SavedSearchService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class SavedSearchControllerTest {

    private static final String BASE_URL =
            "/api/candidates/me/saved-searches";

    @Mock
    private SavedSearchService savedSearchService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private SavedSearchController savedSearchController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        LocalValidatorFactoryBean validator =
                new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(savedSearchController)
                .setValidator(validator)
                .build();
    }

    // CREATE SAVED SEARCH

    @Test
    void createSavedSearch_shouldReturnCreatedResponse() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        SavedSearchResponse response = createResponse();

        when(savedSearchService.createSavedSearch(
                eq(10L), any(SavedSearchRequest.class)))
                .thenReturn(response);

        SavedSearchRequest request = createRequest();

        mockMvc.perform(post(BASE_URL)
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.keyword").value("Java Developer"))
                .andExpect(jsonPath("$.location").value("Hyderabad"));

        verify(savedSearchService)
                .createSavedSearch(eq(10L), any(SavedSearchRequest.class));
    }

    @Test
    void createSavedSearch_shouldPassAuthenticatedCandidateId()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(25L);

        when(savedSearchService.createSavedSearch(
                eq(25L), any(SavedSearchRequest.class)))
                .thenReturn(createResponse());

        mockMvc.perform(post(BASE_URL)
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest())))
                .andExpect(status().isCreated());

        verify(savedSearchService)
                .createSavedSearch(eq(25L), any(SavedSearchRequest.class));
    }

    @Test
    void createSavedSearch_shouldForwardRequestFields() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        when(savedSearchService.createSavedSearch(
                eq(10L), any(SavedSearchRequest.class)))
                .thenReturn(createResponse());

        SavedSearchRequest request = createRequest();

        mockMvc.perform(post(BASE_URL)
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        ArgumentCaptor<SavedSearchRequest> captor =
                ArgumentCaptor.forClass(SavedSearchRequest.class);

        verify(savedSearchService)
                .createSavedSearch(eq(10L), captor.capture());

        org.junit.jupiter.api.Assertions.assertEquals(
                "Java Developer", captor.getValue().getKeyword());

        org.junit.jupiter.api.Assertions.assertEquals(
                "Hyderabad", captor.getValue().getLocation());
    }

    // GET SAVED SEARCHES

    @Test
    void getMySavedSearches_shouldReturnSavedSearches() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        when(savedSearchService.getMySavedSearches(10L))
                .thenReturn(List.of(createResponse()));

        mockMvc.perform(get(BASE_URL)
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].keyword").value("Java Developer"))
                .andExpect(jsonPath("$[0].location").value("Hyderabad"));

        verify(savedSearchService).getMySavedSearches(10L);
    }

    @Test
    void getMySavedSearches_shouldReturnEmptyList() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        when(savedSearchService.getMySavedSearches(10L))
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL)
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(savedSearchService).getMySavedSearches(10L);
    }

    // UPDATE SAVED SEARCH

    @Test
    void updateSavedSearch_shouldReturnUpdatedResponse() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        SavedSearchResponse response = createResponse();
        response.setKeyword("Spring Boot Developer");

        when(savedSearchService.updateSavedSearch(
                eq(5L), eq(10L), any(SavedSearchRequest.class)))
                .thenReturn(response);

        SavedSearchRequest request = createRequest();
        request.setKeyword("Spring Boot Developer");

        mockMvc.perform(put(BASE_URL + "/5")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keyword")
                        .value("Spring Boot Developer"));

        verify(savedSearchService)
                .updateSavedSearch(
                        eq(5L), eq(10L), any(SavedSearchRequest.class));
    }

    @Test
    void updateSavedSearch_shouldPassSearchIdAndCandidateId()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(20L);

        when(savedSearchService.updateSavedSearch(
                eq(8L), eq(20L), any(SavedSearchRequest.class)))
                .thenReturn(createResponse());

        mockMvc.perform(put(BASE_URL + "/8")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest())))
                .andExpect(status().isOk());

        verify(savedSearchService)
                .updateSavedSearch(
                        eq(8L), eq(20L), any(SavedSearchRequest.class));
    }

    @Test
    void updateSavedSearch_shouldForwardUpdatedRequestFields()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(10L);

        when(savedSearchService.updateSavedSearch(
                eq(5L), eq(10L), any(SavedSearchRequest.class)))
                .thenReturn(createResponse());

        SavedSearchRequest request = new SavedSearchRequest();
        request.setKeyword("Backend Developer");
        request.setLocation("Bangalore");

        mockMvc.perform(put(BASE_URL + "/5")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<SavedSearchRequest> captor =
                ArgumentCaptor.forClass(SavedSearchRequest.class);

        verify(savedSearchService)
                .updateSavedSearch(eq(5L), eq(10L), captor.capture());

        org.junit.jupiter.api.Assertions.assertEquals(
                "Backend Developer", captor.getValue().getKeyword());

        org.junit.jupiter.api.Assertions.assertEquals(
                "Bangalore", captor.getValue().getLocation());
    }

    // DELETE SAVED SEARCH

    @Test
    void deleteSavedSearch_shouldReturnNoContent() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        mockMvc.perform(delete(BASE_URL + "/5")
                .principal(authentication))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(savedSearchService).deleteSavedSearch(5L, 10L);
    }

    @Test
    void deleteSavedSearch_shouldPassSearchIdAndCandidateId()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(30L);

        mockMvc.perform(delete(BASE_URL + "/12")
                .principal(authentication))
                .andExpect(status().isNoContent());

        verify(savedSearchService).deleteSavedSearch(12L, 30L);
    }

    // REQUEST VALIDATION

    @Test
    void createSavedSearch_shouldRejectKeywordExceeding100Characters()
            throws Exception {

        SavedSearchRequest request = new SavedSearchRequest();
        request.setKeyword("a".repeat(101));
        request.setLocation("Hyderabad");

        mockMvc.perform(post(BASE_URL)
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(savedSearchService);
    }

    @Test
    void updateSavedSearch_shouldRejectLocationExceeding100Characters()
            throws Exception {

        SavedSearchRequest request = new SavedSearchRequest();
        request.setKeyword("Java Developer");
        request.setLocation("a".repeat(101));

        mockMvc.perform(put(BASE_URL + "/5")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(savedSearchService);
    }

    // TEST DATA

    private SavedSearchRequest createRequest() {
        SavedSearchRequest request = new SavedSearchRequest();
        request.setKeyword("Java Developer");
        request.setLocation("Hyderabad");
        return request;
    }

    private SavedSearchResponse createResponse() {
        SavedSearchResponse response = new SavedSearchResponse();
        response.setId(1L);
        response.setKeyword("Java Developer");
        response.setLocation("Hyderabad");
        response.setCreatedAt(
                LocalDateTime.of(2026, 12, 9, 10, 30));
        response.setUpdatedAt(
                LocalDateTime.of(2026, 12, 9, 11, 30));
        return response;
    }
}
