
package com.hirehub.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.hirehub.dto.ApplicationStatusHistoryResponse;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.service.ApplicationStatusHistoryService;

@ExtendWith(MockitoExtension.class)
class ApplicationStatusHistoryControllerTest {

    @Mock
    private ApplicationStatusHistoryService historyService;

    @Mock
    private Authentication authentication;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        ApplicationStatusHistoryController controller =
                new ApplicationStatusHistoryController(historyService);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    @Test
    void getApplicationHistory_shouldReturnHistorySuccessfully()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        ApplicationStatusHistoryResponse response =
                createHistoryResponse();

        when(historyService.getApplicationHistory(10L, 42L))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/applications/10/history")
                        .principal(authentication)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].historyId").value(101))
                .andExpect(jsonPath("$[0].applicationId").value(10))
                .andExpect(jsonPath("$[0].previousStatus")
                        .value("APPLIED"))
                .andExpect(jsonPath("$[0].newStatus")
                        .value("SHORTLISTED"))
                .andExpect(jsonPath("$[0].changedBy").value(42))
                .andExpect(jsonPath("$[0].remarks")
                        .value("Candidate shortlisted"));

        verify(historyService).getApplicationHistory(10L, 42L);
    }

    @Test
    void getApplicationHistory_shouldPassCorrectApplicationAndUserIds()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(75L);

        when(historyService.getApplicationHistory(25L, 75L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/applications/25/history")
                        .principal(authentication)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(historyService, times(1))
                .getApplicationHistory(25L, 75L);
    }

    @Test
    void getApplicationHistory_shouldReturnEmptyListWhenNoHistoryExists()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        when(historyService.getApplicationHistory(10L, 42L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/applications/10/history")
                        .principal(authentication)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(historyService).getApplicationHistory(10L, 42L);
    }

    private ApplicationStatusHistoryResponse createHistoryResponse() {

        ApplicationStatusHistoryResponse response =
                new ApplicationStatusHistoryResponse();

        response.setHistoryId(101L);
        response.setApplicationId(10L);
        response.setPreviousStatus(ApplicationStatus.APPLIED);
        response.setNewStatus(ApplicationStatus.SHORTLISTED);
        response.setChangedBy(42L);
        response.setChangedAt(
                LocalDateTime.of(2026, 12, 8, 10, 30));
        response.setRemarks("Candidate shortlisted");

        return response;
    }
}
