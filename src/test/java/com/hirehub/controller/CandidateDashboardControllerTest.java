
package com.hirehub.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.hirehub.dto.CandidateDashboardResponse;
import com.hirehub.dto.RecentApplicationResponse;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.service.CandidateDashboardService;

@ExtendWith(MockitoExtension.class)
class CandidateDashboardControllerTest {

    @Mock
    private CandidateDashboardService candidateDashboardService;

    @Mock
    private Authentication authentication;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        CandidateDashboardController controller =
                new CandidateDashboardController(candidateDashboardService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    @Test
    void getDashboard_shouldReturnDashboardSuccessfully()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        CandidateDashboardResponse response = createDashboardResponse();

        when(candidateDashboardService.getDashboard(42L))
                .thenReturn(response);

        mockMvc.perform(get("/api/candidate/dashboard")
                        .principal(authentication)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(12))
                .andExpect(jsonPath("$.statusCounts.APPLIED").value(5))
                .andExpect(jsonPath("$.statusCounts.SHORTLISTED").value(3))
                .andExpect(jsonPath("$.statusCounts.REJECTED").value(2))
                .andExpect(jsonPath("$.recentApplications.length()").value(1))
                .andExpect(jsonPath("$.recentApplications[0].applicationId")
                        .value(101))
                .andExpect(jsonPath("$.recentApplications[0].jobId")
                        .value(201))
                .andExpect(jsonPath("$.recentApplications[0].jobTitle")
                        .value("Java Backend Developer"))
                .andExpect(jsonPath("$.recentApplications[0].companyName")
                        .value("Tech Solutions"))
                .andExpect(jsonPath("$.recentApplications[0].location")
                        .value("Hyderabad"))
                .andExpect(jsonPath("$.recentApplications[0].status")
                        .value("SHORTLISTED"));

        verify(candidateDashboardService).getDashboard(42L);
    }

    @Test
    void getDashboard_shouldPassCorrectCandidateIdToService()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(75L);

        when(candidateDashboardService.getDashboard(75L))
                .thenReturn(createDashboardResponse());

        mockMvc.perform(get("/api/candidate/dashboard")
                        .principal(authentication)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(candidateDashboardService, times(1))
                .getDashboard(75L);
    }

    @Test
    void getDashboard_shouldReturnEmptyDashboardWhenCandidateHasNoApplications()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        CandidateDashboardResponse response =
                new CandidateDashboardResponse();

        response.setTotalApplications(0);
        response.setStatusCounts(Map.of());
        response.setRecentApplications(List.of());

        when(candidateDashboardService.getDashboard(42L))
                .thenReturn(response);

        mockMvc.perform(get("/api/candidate/dashboard")
                        .principal(authentication)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(0))
                .andExpect(jsonPath("$.statusCounts").isEmpty())
                .andExpect(jsonPath("$.recentApplications").isEmpty());

        verify(candidateDashboardService).getDashboard(42L);
    }

    private CandidateDashboardResponse createDashboardResponse() {

        CandidateDashboardResponse response =
                new CandidateDashboardResponse();

        response.setTotalApplications(12);

        response.setStatusCounts(Map.of(
                ApplicationStatus.APPLIED, 5L,
                ApplicationStatus.SHORTLISTED, 3L,
                ApplicationStatus.REJECTED, 2L
        ));

        RecentApplicationResponse recent =
                new RecentApplicationResponse();

        recent.setApplicationId(101L);
        recent.setJobId(201L);
        recent.setJobTitle("Java Backend Developer");
        recent.setCompanyName("Tech Solutions");
        recent.setLocation("Hyderabad");
        recent.setStatus(ApplicationStatus.SHORTLISTED);
        recent.setAppliedAt(
                LocalDateTime.of(2026, 12, 8, 10, 30));

        response.setRecentApplications(List.of(recent));

        return response;
    }
}
