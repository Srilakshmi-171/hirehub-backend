
package com.hirehub.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hirehub.dto.PreferenceRequest;
import com.hirehub.dto.PreferenceResponse;
import com.hirehub.service.CandidatePreferenceService;
import com.hirehub.exception.GlobalExceptionHandler;

@ExtendWith(MockitoExtension.class)
class CandidatePreferenceControllerTest {

    @Mock
    private CandidatePreferenceService preferenceService;

    @Mock
    private Authentication authentication;

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {

        CandidatePreferenceController controller =
                new CandidatePreferenceController(preferenceService);

        objectMapper = new ObjectMapper();

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createPreferences_shouldReturnCreatedPreferences()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        PreferenceRequest request = createPreferenceRequest();
        PreferenceResponse response = createPreferenceResponse();

        when(preferenceService.createPreferences(
        eq(42L), any(PreferenceRequest.class)))
        .thenReturn(response);

        mockMvc.perform(post("/api/candidates/me/preferences")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.experienceLevel").value("FRESHER"))
                .andExpect(jsonPath("$.remotePreference").value(true))
                .andExpect(jsonPath("$.skills").isArray())
                .andExpect(jsonPath("$.preferredLocations").isArray());

        verify(preferenceService).createPreferences(
        eq(42L),
        argThat(actual ->
                actual.getSkills().equals(request.getSkills())
                && actual.getPreferredLocations()
                        .equals(request.getPreferredLocations())
                && actual.getExperienceLevel()
                        .equals(request.getExperienceLevel())
                && actual.getRemotePreference()
                        .equals(request.getRemotePreference())
        )
);
    }

    @Test
    void getPreferences_shouldReturnCandidatePreferences()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        when(preferenceService.getPreferences(42L))
                .thenReturn(createPreferenceResponse());

        mockMvc.perform(get("/api/candidates/me/preferences")
                        .principal(authentication)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.experienceLevel").value("FRESHER"))
                .andExpect(jsonPath("$.remotePreference").value(true))
                .andExpect(jsonPath("$.skills").isArray())
                .andExpect(jsonPath("$.preferredLocations").isArray());

        verify(preferenceService).getPreferences(42L);
    }

    @Test
    void updatePreferences_shouldReturnUpdatedPreferences()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(75L);

        PreferenceRequest request = createPreferenceRequest();
        PreferenceResponse response = createPreferenceResponse();

       when(preferenceService.updatePreferences(
        eq(75L), any(PreferenceRequest.class)))
        .thenReturn(response);

        mockMvc.perform(put("/api/candidates/me/preferences")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.experienceLevel").value("FRESHER"))
                .andExpect(jsonPath("$.remotePreference").value(true));

       verify(preferenceService).updatePreferences(
        eq(75L),
        argThat(actual ->
                actual.getSkills().equals(request.getSkills())
                && actual.getPreferredLocations()
                        .equals(request.getPreferredLocations())
                && actual.getExperienceLevel()
                        .equals(request.getExperienceLevel())
                && actual.getRemotePreference()
                        .equals(request.getRemotePreference())
        )
);
    }

    @Test
    void createPreferences_shouldRejectEmptySkills()
            throws Exception {

        PreferenceRequest request = createPreferenceRequest();
        request.setSkills(Set.of());

        mockMvc.perform(post("/api/candidates/me/preferences")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(preferenceService);
    }

    @Test
    void createPreferences_shouldRejectInvalidExperienceLevel()
            throws Exception {

        PreferenceRequest request = createPreferenceRequest();
        request.setExperienceLevel("EXPERT");

        mockMvc.perform(post("/api/candidates/me/preferences")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(preferenceService);
    }

    @Test
    void createPreferences_shouldRejectMissingRemotePreference()
            throws Exception {

        PreferenceRequest request = createPreferenceRequest();
        request.setRemotePreference(null);

        mockMvc.perform(post("/api/candidates/me/preferences")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(preferenceService);
    }

    private PreferenceRequest createPreferenceRequest() {

        PreferenceRequest request = new PreferenceRequest();

        request.setSkills(Set.of("Java", "Spring Boot", "SQL"));
        request.setPreferredLocations(Set.of("Hyderabad", "Bengaluru"));
        request.setExperienceLevel("FRESHER");
        request.setRemotePreference(true);

        return request;
    }

    private PreferenceResponse createPreferenceResponse() {

        PreferenceResponse response = new PreferenceResponse();

        response.setId(10L);
        response.setSkills(Set.of("Java", "Spring Boot", "SQL"));
        response.setPreferredLocations(Set.of("Hyderabad", "Bengaluru"));
        response.setExperienceLevel("FRESHER");
        response.setRemotePreference(true);
        response.setCreatedAt(
                LocalDateTime.of(2026, 12, 8, 10, 0));
        response.setUpdatedAt(
                LocalDateTime.of(2026, 12, 8, 10, 30));

        return response;
    }
}
