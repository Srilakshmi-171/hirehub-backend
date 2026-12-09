
package com.hirehub.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.hirehub.service.RecruiterReportService;

@ExtendWith(MockitoExtension.class)
class RecruiterReportControllerTest {

    @Mock
    private RecruiterReportService reportService;

    @InjectMocks
    private RecruiterReportController reportController;

    private MockMvc mockMvc;

    private UsernamePasswordAuthenticationToken authentication;

    private final Long recruiterId = 42L;

    private final byte[] reportBytes = "report-data".getBytes();

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(reportController)
                .build();

        authentication = new UsernamePasswordAuthenticationToken(
                recruiterId,
                null
        );
    }

    // APPLICATION REPORT TESTS

    @Test
    void exportApplications_shouldReturnCsvFile() throws Exception {

        when(reportService.exportApplications(
                recruiterId, null, null, null, "csv"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/applications")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.parseMediaType("text/csv")))
                .andExpect(header().string(
                        "Content-Disposition",
                        "attachment; filename=\"applications-report.csv\""))
                .andExpect(content().bytes(reportBytes));

        verify(reportService).exportApplications(
                recruiterId, null, null, null, "csv");
    }

    @Test
    void exportApplications_shouldReturnExcelFile() throws Exception {

        when(reportService.exportApplications(
                recruiterId, null, null, null, "xlsx"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/applications")
                .principal(authentication)
                .param("format", "xlsx"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")))
                .andExpect(header().string(
                        "Content-Disposition",
                        "attachment; filename=\"applications-report.xlsx\""))
                .andExpect(content().bytes(reportBytes));

        verify(reportService).exportApplications(
                recruiterId, null, null, null, "xlsx");
    }

    @Test
    void exportApplications_shouldUseDefaultCsvFormat() throws Exception {

        when(reportService.exportApplications(
                recruiterId, null, null, null, "csv"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/applications")
                .principal(authentication))
                .andExpect(status().isOk());

        verify(reportService).exportApplications(
                recruiterId, null, null, null, "csv");
    }

    @Test
    void exportApplications_shouldPassJobIdAndDateFilters() throws Exception {

        LocalDate startDate = LocalDate.of(2026, 1, 1);
        LocalDate endDate = LocalDate.of(2026, 1, 31);

        when(reportService.exportApplications(
                recruiterId, 10L, startDate, endDate, "csv"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/applications")
                .principal(authentication)
                .param("jobId", "10")
                .param("startDate", "2026-01-01")
                .param("endDate", "2026-01-31"))
                .andExpect(status().isOk());

        verify(reportService).exportApplications(
                recruiterId, 10L, startDate, endDate, "csv");
    }

    // INTERVIEW REPORT TESTS

    @Test
    void exportInterviews_shouldReturnCsvFile() throws Exception {

        when(reportService.exportInterviews(
                recruiterId, null, null, null, "csv"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/interviews")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.parseMediaType("text/csv")))
                .andExpect(header().string(
                        "Content-Disposition",
                        "attachment; filename=\"interviews-report.csv\""))
                .andExpect(content().bytes(reportBytes));

        verify(reportService).exportInterviews(
                recruiterId, null, null, null, "csv");
    }

    @Test
    void exportInterviews_shouldReturnExcelFile() throws Exception {

        when(reportService.exportInterviews(
                recruiterId, null, null, null, "xlsx"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/interviews")
                .principal(authentication)
                .param("format", "xlsx"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")))
                .andExpect(header().string(
                        "Content-Disposition",
                        "attachment; filename=\"interviews-report.xlsx\""))
                .andExpect(content().bytes(reportBytes));

        verify(reportService).exportInterviews(
                recruiterId, null, null, null, "xlsx");
    }

    @Test
    void exportInterviews_shouldUseDefaultCsvFormat() throws Exception {

        when(reportService.exportInterviews(
                recruiterId, null, null, null, "csv"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/interviews")
                .principal(authentication))
                .andExpect(status().isOk());

        verify(reportService).exportInterviews(
                recruiterId, null, null, null, "csv");
    }

    @Test
    void exportInterviews_shouldPassJobIdAndDateFilters() throws Exception {

        LocalDate startDate = LocalDate.of(2026, 2, 1);
        LocalDate endDate = LocalDate.of(2026, 2, 28);

        when(reportService.exportInterviews(
                recruiterId, 20L, startDate, endDate, "csv"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/interviews")
                .principal(authentication)
                .param("jobId", "20")
                .param("startDate", "2026-02-01")
                .param("endDate", "2026-02-28"))
                .andExpect(status().isOk());

        verify(reportService).exportInterviews(
                recruiterId, 20L, startDate, endDate, "csv");
    }

    // JOB REPORT TESTS

    @Test
    void exportJobs_shouldReturnCsvFile() throws Exception {

        when(reportService.exportJobs(
                recruiterId, null, null, null, "csv"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/jobs")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.parseMediaType("text/csv")))
                .andExpect(header().string(
                        "Content-Disposition",
                        "attachment; filename=\"jobs-report.csv\""))
                .andExpect(content().bytes(reportBytes));

        verify(reportService).exportJobs(
                recruiterId, null, null, null, "csv");
    }

    @Test
    void exportJobs_shouldReturnExcelFile() throws Exception {

        when(reportService.exportJobs(
                recruiterId, null, null, null, "xlsx"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/jobs")
                .principal(authentication)
                .param("format", "xlsx"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")))
                .andExpect(header().string(
                        "Content-Disposition",
                        "attachment; filename=\"jobs-report.xlsx\""))
                .andExpect(content().bytes(reportBytes));

        verify(reportService).exportJobs(
                recruiterId, null, null, null, "xlsx");
    }

    @Test
    void exportJobs_shouldUseDefaultCsvFormat() throws Exception {

        when(reportService.exportJobs(
                recruiterId, null, null, null, "csv"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/jobs")
                .principal(authentication))
                .andExpect(status().isOk());

        verify(reportService).exportJobs(
                recruiterId, null, null, null, "csv");
    }

    @Test
    void exportJobs_shouldPassJobIdAndDateFilters() throws Exception {

        LocalDate startDate = LocalDate.of(2026, 3, 1);
        LocalDate endDate = LocalDate.of(2026, 3, 31);

        when(reportService.exportJobs(
                recruiterId, 30L, startDate, endDate, "csv"))
                .thenReturn(reportBytes);

        mockMvc.perform(get("/api/recruiter/reports/jobs")
                .principal(authentication)
                .param("jobId", "30")
                .param("startDate", "2026-03-01")
                .param("endDate", "2026-03-31"))
                .andExpect(status().isOk());

        verify(reportService).exportJobs(
                recruiterId, 30L, startDate, endDate, "csv");
    }
}
