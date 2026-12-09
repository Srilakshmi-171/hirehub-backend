
package com.hirehub.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hirehub.dto.SavedJobResponse;
import com.hirehub.service.SavedJobService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class SavedJobControllerTest {

    @Mock
    private SavedJobService savedJobService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private SavedJobController savedJobController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        mockMvc = MockMvcBuilders
                .standaloneSetup(savedJobController)
                .build();
    }

    @Test
    void saveJob_shouldReturnCreatedStatusAndSuccessMessage() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        mockMvc.perform(post("/api/jobs/20/save")
                .principal(authentication))
                .andExpect(status().isCreated())
                .andExpect(content().string("Job saved successfully"));

        verify(savedJobService).saveJob(10L, 20L);
    }

    @Test
    void saveJob_shouldPassAuthenticatedCandidateIdAndJobId() throws Exception {
        when(authentication.getPrincipal()).thenReturn(25L);

        mockMvc.perform(post("/api/jobs/45/save")
                .principal(authentication))
                .andExpect(status().isCreated());

        verify(savedJobService).saveJob(25L, 45L);
    }

    @Test
    void saveJob_shouldCallServiceOnlyOnce() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        mockMvc.perform(post("/api/jobs/20/save")
                .principal(authentication))
                .andExpect(status().isCreated());

        verify(savedJobService, times(1)).saveJob(10L, 20L);
        verifyNoMoreInteractions(savedJobService);
    }

    @Test
    void getSavedJobs_shouldReturnSavedJobs() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        SavedJobResponse response = createSavedJobResponse();

        when(savedJobService.getSavedJobs(10L))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/jobs/saved")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].savedJobId").value(1))
                .andExpect(jsonPath("$[0].jobId").value(20))
                .andExpect(jsonPath("$[0].jobTitle").value("Java Developer"))
                .andExpect(jsonPath("$[0].companyName").value("ABC Technologies"))
                .andExpect(jsonPath("$[0].location").value("Hyderabad"))
                .andExpect(jsonPath("$[0].savedAt")
        	.value("2026-12-09T10:30:00"));

        verify(savedJobService).getSavedJobs(10L);
    }

    @Test
    void getSavedJobs_shouldReturnEmptyListWhenNoJobsAreSaved() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);
        when(savedJobService.getSavedJobs(10L)).thenReturn(List.of());

        mockMvc.perform(get("/api/jobs/saved")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(savedJobService).getSavedJobs(10L);
    }

    @Test
    void getSavedJobs_shouldPassAuthenticatedCandidateId() throws Exception {
        when(authentication.getPrincipal()).thenReturn(35L);
        when(savedJobService.getSavedJobs(35L)).thenReturn(List.of());

        mockMvc.perform(get("/api/jobs/saved")
                .principal(authentication))
                .andExpect(status().isOk());

        verify(savedJobService).getSavedJobs(35L);
    }

    @Test
    void removeSavedJob_shouldReturnSuccessMessage() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        mockMvc.perform(delete("/api/jobs/20/save")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().string("Saved job removed successfully"));

        verify(savedJobService).removeSavedJob(10L, 20L);
    }

    @Test
    void removeSavedJob_shouldPassAuthenticatedCandidateIdAndJobId() throws Exception {
        when(authentication.getPrincipal()).thenReturn(50L);

        mockMvc.perform(delete("/api/jobs/75/save")
                .principal(authentication))
                .andExpect(status().isOk());

        verify(savedJobService).removeSavedJob(50L, 75L);
    }

    @Test
    void removeSavedJob_shouldCallServiceOnlyOnce() throws Exception {
        when(authentication.getPrincipal()).thenReturn(10L);

        mockMvc.perform(delete("/api/jobs/20/save")
                .principal(authentication))
                .andExpect(status().isOk());

        verify(savedJobService, times(1)).removeSavedJob(10L, 20L);
        verifyNoMoreInteractions(savedJobService);
    }

    private SavedJobResponse createSavedJobResponse() {
        SavedJobResponse response = new SavedJobResponse();
        response.setSavedJobId(1L);
        response.setJobId(20L);
        response.setJobTitle("Java Developer");
        response.setCompanyName("ABC Technologies");
        response.setLocation("Hyderabad");
        response.setSavedAt(LocalDateTime.of(2026, 12, 9, 10, 30));
        return response;
    }
}
