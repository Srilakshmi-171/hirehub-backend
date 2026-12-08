
package com.hirehub.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hirehub.dto.RecruiterDashboardResponse;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.service.RecruiterDashboardService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class RecruiterDashboardControllerTest {

    @Mock
    private RecruiterDashboardService dashboardService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private RecruiterDashboardController dashboardController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();

        mockMvc = MockMvcBuilders
                .standaloneSetup(dashboardController)
                .build();
    }

    private RecruiterDashboardResponse createResponse(
            long totalJobs,
            long openJobs,
            long totalApplications,
            Map<ApplicationStatus, Long> applicationsByStatus) {

        RecruiterDashboardResponse response =
                new RecruiterDashboardResponse();

        response.setTotalJobs(totalJobs);
        response.setOpenJobs(openJobs);
        response.setTotalApplications(totalApplications);
        response.setApplicationsByStatus(applicationsByStatus);

        return response;
    }

    @Test
    void getDashboard_shouldReturnDashboardForAuthenticatedRecruiter()
            throws Exception {

        Long recruiterId = 42L;

        RecruiterDashboardResponse response = createResponse(
                10,
                7,
                50,
                Map.of(
                        ApplicationStatus.APPLIED, 20L,
                        ApplicationStatus.SHORTLISTED, 15L,
                        ApplicationStatus.INTERVIEW, 10L,
                        ApplicationStatus.SELECTED, 3L,
                        ApplicationStatus.REJECTED, 2L));

        when(authentication.getPrincipal()).thenReturn(recruiterId);
        when(dashboardService.getDashboard(recruiterId))
                .thenReturn(response);

        mockMvc.perform(get("/api/recruiter/dashboard")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalJobs").value(10))
                .andExpect(jsonPath("$.openJobs").value(7))
                .andExpect(jsonPath("$.totalApplications").value(50))
                .andExpect(jsonPath("$.applicationsByStatus.APPLIED")
                        .value(20))
                .andExpect(jsonPath("$.applicationsByStatus.SHORTLISTED")
                        .value(15))
                .andExpect(jsonPath("$.applicationsByStatus.INTERVIEW")
                        .value(10))
                .andExpect(jsonPath("$.applicationsByStatus.SELECTED")
                        .value(3))
                .andExpect(jsonPath("$.applicationsByStatus.REJECTED")
                        .value(2));

        verify(dashboardService).getDashboard(recruiterId);
        verifyNoMoreInteractions(dashboardService);
    }

    @Test
    void getDashboard_shouldPassCorrectRecruiterIdToService()
            throws Exception {

        Long recruiterId = 99L;

        RecruiterDashboardResponse response =
                createResponse(0, 0, 0, Map.of());

        when(authentication.getPrincipal()).thenReturn(recruiterId);
        when(dashboardService.getDashboard(recruiterId))
                .thenReturn(response);

        mockMvc.perform(get("/api/recruiter/dashboard")
                        .principal(authentication))
                .andExpect(status().isOk());

        verify(dashboardService).getDashboard(99L);
        verifyNoMoreInteractions(dashboardService);
    }

    @Test
    void getDashboard_shouldReturnEmptyDashboard()
            throws Exception {

        Long recruiterId = 42L;

        RecruiterDashboardResponse response =
                createResponse(0, 0, 0, Map.of());

        when(authentication.getPrincipal()).thenReturn(recruiterId);
        when(dashboardService.getDashboard(recruiterId))
                .thenReturn(response);

        mockMvc.perform(get("/api/recruiter/dashboard")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalJobs").value(0))
                .andExpect(jsonPath("$.openJobs").value(0))
                .andExpect(jsonPath("$.totalApplications").value(0))
                .andExpect(jsonPath("$.applicationsByStatus").isEmpty());

        verify(dashboardService).getDashboard(recruiterId);
        verifyNoMoreInteractions(dashboardService);
    }
}
