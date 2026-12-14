
package com.hirehub.controller;
import com.hirehub.exception.CandidatePreferenceNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.hirehub.dto.JobRecommendationResponse;
import com.hirehub.service.JobRecommendationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class JobRecommendationControllerTest {

    @Mock
    private JobRecommendationService recommendationService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private JobRecommendationController controller;

    private MockMvc mockMvc;

    private static final String BASE_URL =
            "/api/candidates/me/recommendations";

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    private JobRecommendationResponse createRecommendation() {

        JobRecommendationResponse response =
                new JobRecommendationResponse();

        response.setJobId(101L);
        response.setTitle("Java Backend Developer");
        response.setCompanyName("ABC Technologies");
        response.setLocation("Hyderabad");
        response.setRequiredSkills(
                List.of("Java", "Spring Boot", "MySQL"));
        response.setSalary(new BigDecimal("600000"));
        response.setExperienceLevel("Fresher");
        response.setCreatedAt(
                LocalDateTime.of(2026, 12, 1, 10, 30));
        response.setSkillsScore(90);
        response.setLocationScore(100);
        response.setExperienceScore(95);
        response.setMatchPercentage(95);
        response.setApplied(false);
        response.setSaved(true);
        response.setNew(true);

        return response;
    }

    // 1. Return recommendations successfully

    @Test
    void getRecommendations_shouldReturnRecommendations()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(75L);

        when(recommendationService.getRecommendations(75L))
                .thenReturn(List.of(createRecommendation()));

        mockMvc.perform(get(BASE_URL)
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].jobId").value(101))
                .andExpect(jsonPath("$[0].title")
                        .value("Java Backend Developer"))
                .andExpect(jsonPath("$[0].companyName")
                        .value("ABC Technologies"))
                .andExpect(jsonPath("$[0].location")
                        .value("Hyderabad"))
                .andExpect(jsonPath("$[0].matchPercentage")
                        .value(95))
                .andExpect(jsonPath("$[0].skillsScore")
                        .value(90))
                .andExpect(jsonPath("$[0].applied")
                        .value(false))
                .andExpect(jsonPath("$[0].saved")
                        .value(true))
                .andExpect(jsonPath("$[0].new")
                        .value(true));

        verify(recommendationService)
                .getRecommendations(75L);
    }

    // 2. Pass the correct authenticated candidate ID

    @Test
    void getRecommendations_shouldPassCorrectCandidateId()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(150L);

        when(recommendationService.getRecommendations(150L))
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL)
                        .principal(authentication))
                .andExpect(status().isOk());

        verify(recommendationService)
                .getRecommendations(150L);
    }

    // 3. Return an empty list when no recommendations exist

    @Test
    void getRecommendations_shouldReturnEmptyList()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(75L);

        when(recommendationService.getRecommendations(75L))
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL)
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(recommendationService)
                .getRecommendations(75L);
    }

    // 4. Verify service is called only once

    @Test
    void getRecommendations_shouldCallServiceOnlyOnce()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(75L);

        when(recommendationService.getRecommendations(75L))
                .thenReturn(List.of(createRecommendation()));

        mockMvc.perform(get(BASE_URL)
                        .principal(authentication))
                .andExpect(status().isOk());

        verify(recommendationService, times(1))
                .getRecommendations(75L);

        verifyNoMoreInteractions(recommendationService);
    }
    // 5. Return multiple recommendations successfully

    @Test
    void getRecommendations_shouldReturnMultipleRecommendations()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(75L);

        JobRecommendationResponse first = createRecommendation();

        JobRecommendationResponse second = createRecommendation();
        second.setJobId(102L);
        second.setTitle("Java Developer");
        second.setCompanyName("XYZ Technologies");

        when(recommendationService.getRecommendations(75L))
                .thenReturn(List.of(first, second));

        mockMvc.perform(get(BASE_URL)
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].jobId").value(101))
                .andExpect(jsonPath("$[1].jobId").value(102))
                .andExpect(jsonPath("$[1].title")
                        .value("Java Developer"))
                .andExpect(jsonPath("$[1].companyName")
                        .value("XYZ Technologies"));

        verify(recommendationService)
                .getRecommendations(75L);
    }

    // 6. Return all recommendation response fields correctly

    @Test
    void getRecommendations_shouldReturnAllResponseFields()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(75L);

        when(recommendationService.getRecommendations(75L))
                .thenReturn(List.of(createRecommendation()));

        mockMvc.perform(get(BASE_URL)
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].jobId").value(101))
                .andExpect(jsonPath("$[0].title")
                        .value("Java Backend Developer"))
                .andExpect(jsonPath("$[0].companyName")
                        .value("ABC Technologies"))
                .andExpect(jsonPath("$[0].location")
                        .value("Hyderabad"))
                .andExpect(jsonPath("$[0].requiredSkills.length()")
                        .value(3))
                .andExpect(jsonPath("$[0].requiredSkills[0]")
                        .value("Java"))
                .andExpect(jsonPath("$[0].salary").value(600000))
                .andExpect(jsonPath("$[0].experienceLevel")
                        .value("Fresher"))
                .andExpect(jsonPath("$[0].createdAt")
                        .value("2026-12-01T10:30:00"))
                .andExpect(jsonPath("$[0].skillsScore").value(90))
                .andExpect(jsonPath("$[0].locationScore").value(100))
                .andExpect(jsonPath("$[0].experienceScore").value(95))
                .andExpect(jsonPath("$[0].matchPercentage").value(95))
                .andExpect(jsonPath("$[0].applied").value(false))
                .andExpect(jsonPath("$[0].saved").value(true))
                .andExpect(jsonPath("$[0].new").value(true));
    }

    // 7. Propagate service exception

    @Test
    void getRecommendations_shouldPropagatePreferenceNotFoundException() {

        when(authentication.getPrincipal()).thenReturn(75L);

        when(recommendationService.getRecommendations(75L))
                .thenThrow(new CandidatePreferenceNotFoundException(
                        "Candidate preferences not found"));

        CandidatePreferenceNotFoundException exception =
                assertThrows(
                        CandidatePreferenceNotFoundException.class,
                        () -> controller.getRecommendations(authentication));

        assertEquals(
                "Candidate preferences not found",
                exception.getMessage());

        verify(recommendationService)
                .getRecommendations(75L);
    }

}
