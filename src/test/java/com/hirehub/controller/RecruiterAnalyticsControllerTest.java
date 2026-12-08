
package com.hirehub.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.time.LocalDate;
import java.util.Collections;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hirehub.dto.RecruiterAnalyticsResponse;
import com.hirehub.service.RecruiterAnalyticsService;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class RecruiterAnalyticsControllerTest {

    @Mock
    private RecruiterAnalyticsService analyticsService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private RecruiterAnalyticsController analyticsController;

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        mockMvc = MockMvcBuilders
                .standaloneSetup(analyticsController)
                .build();
    }

    private RecruiterAnalyticsResponse createResponse(
            LocalDate startDate, LocalDate endDate) {

        RecruiterAnalyticsResponse response =
                new RecruiterAnalyticsResponse();

        response.setStartDate(startDate);
        response.setEndDate(endDate);
        response.setTopJobs(Collections.emptyList());

        return response;
    }

    @Test
    void getAnalytics_shouldReturnAnalyticsForAuthenticatedRecruiter()
            throws Exception {

        Long recruiterId = 42L;
        LocalDate startDate = LocalDate.of(2026, 1, 1);
        LocalDate endDate = LocalDate.of(2026, 12, 1);

        RecruiterAnalyticsResponse response =
                createResponse(startDate, endDate);

        when(authentication.getPrincipal()).thenReturn(recruiterId);

        when(analyticsService.getAnalytics(
                recruiterId, startDate, endDate))
                .thenReturn(response);

        mockMvc.perform(get("/api/recruiter/analytics")
                        .principal(authentication)
                        .param("startDate", "2026-01-01")
                        .param("endDate", "2026-12-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate")
                        .value("2026-01-01"))
                .andExpect(jsonPath("$.endDate")
                        .value("2026-12-01"))
                .andExpect(jsonPath("$.topJobs").isArray())
                .andExpect(jsonPath("$.topJobs").isEmpty());

        verify(analyticsService).getAnalytics(
                recruiterId, startDate, endDate);
        verifyNoMoreInteractions(analyticsService);
    }

    @Test
    void getAnalytics_shouldPassNullDatesWhenDatesAreNotProvided()
            throws Exception {

        Long recruiterId = 42L;

        RecruiterAnalyticsResponse response =
                createResponse(null, null);

        when(authentication.getPrincipal()).thenReturn(recruiterId);

        when(analyticsService.getAnalytics(
                recruiterId, null, null))
                .thenReturn(response);

        mockMvc.perform(get("/api/recruiter/analytics")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").doesNotExist())
                .andExpect(jsonPath("$.endDate").doesNotExist())
                .andExpect(jsonPath("$.topJobs").isArray());

        verify(analyticsService).getAnalytics(
                recruiterId, null, null);
        verifyNoMoreInteractions(analyticsService);
    }

    @Test
    void getAnalytics_shouldPassOnlyStartDateWhenEndDateIsOmitted()
            throws Exception {

        Long recruiterId = 42L;
        LocalDate startDate = LocalDate.of(2026, 1, 1);

        RecruiterAnalyticsResponse response =
                createResponse(startDate, null);

        when(authentication.getPrincipal()).thenReturn(recruiterId);

        when(analyticsService.getAnalytics(
                recruiterId, startDate, null))
                .thenReturn(response);

        mockMvc.perform(get("/api/recruiter/analytics")
                        .principal(authentication)
                        .param("startDate", "2026-01-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate")
                        .value("2026-01-01"))
                .andExpect(jsonPath("$.endDate").doesNotExist());

        verify(analyticsService).getAnalytics(
                recruiterId, startDate, null);
        verifyNoMoreInteractions(analyticsService);
    }

    @Test
    void getAnalytics_shouldPassOnlyEndDateWhenStartDateIsOmitted()
            throws Exception {

        Long recruiterId = 42L;
        LocalDate endDate = LocalDate.of(2026, 12, 1);

        RecruiterAnalyticsResponse response =
                createResponse(null, endDate);

        when(authentication.getPrincipal()).thenReturn(recruiterId);

        when(analyticsService.getAnalytics(
                recruiterId, null, endDate))
                .thenReturn(response);

        mockMvc.perform(get("/api/recruiter/analytics")
                        .principal(authentication)
                        .param("endDate", "2026-12-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").doesNotExist())
                .andExpect(jsonPath("$.endDate")
                        .value("2026-12-01"));

        verify(analyticsService).getAnalytics(
                recruiterId, null, endDate);
        verifyNoMoreInteractions(analyticsService);
    }
}
