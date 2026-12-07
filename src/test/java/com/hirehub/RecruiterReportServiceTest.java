
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hirehub.entity.Application;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.entity.Interview;
import com.hirehub.entity.InterviewMode;
import com.hirehub.entity.InterviewResult;
import com.hirehub.entity.InterviewStatus;
import com.hirehub.entity.Job;
import com.hirehub.entity.JobStatus;
import com.hirehub.entity.User;
import com.hirehub.repository.ApplicationRepository;
import com.hirehub.repository.InterviewRepository;
import com.hirehub.repository.JobRepository;
import com.hirehub.service.RecruiterReportService;

@ExtendWith(MockitoExtension.class)
class RecruiterReportServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private InterviewRepository interviewRepository;

    @Mock
    private JobRepository jobRepository;

    @InjectMocks
    private RecruiterReportService recruiterReportService;

    private static final Long RECRUITER_ID = 10L;
    private static final Long JOB_ID = 101L;

    private static final LocalDateTime APPLIED_AT =
            LocalDateTime.of(2026, 5, 15, 10, 30);

    private static final LocalDateTime SCHEDULED_AT =
            LocalDateTime.of(2026, 5, 20, 14, 0);

    private Application createApplication() {

        User candidate = new User();
        candidate.setId(20L);
        candidate.setName("John Candidate");
        candidate.setEmail("john@example.com");

        Job job = new Job();
        job.setId(JOB_ID);
        job.setTitle("Java Developer");
        job.setCompanyName("HireHub Technologies");
        job.setLocation("Hyderabad");

        Application application = new Application();
        application.setId(501L);
        application.setCandidate(candidate);
        application.setJob(job);
        application.setStatus(ApplicationStatus.APPLIED);
        application.setAppliedAt(APPLIED_AT);

        return application;
    }

    private Interview createInterview() {

        Interview interview = new Interview();
        interview.setId(701L);
        interview.setApplication(createApplication());
        interview.setRoundNumber(1);
        interview.setInterviewTitle("Technical Round");
        interview.setScheduledAt(SCHEDULED_AT);
        interview.setMode(InterviewMode.ONLINE);
        interview.setStatus(InterviewStatus.COMPLETED);
        interview.setResult(InterviewResult.PASSED);

        return interview;
    }

    private String csv(byte[] report) {
        return new String(report, StandardCharsets.UTF_8);
    }

    // APPLICATION REPORT TESTS

    @Test
    void exportApplications_shouldGenerateCsvReport() {

        when(applicationRepository.findApplicationsForRecruiterReport(
                RECRUITER_ID, JOB_ID, null, null))
                .thenReturn(List.of(createApplication()));

        byte[] report = recruiterReportService.exportApplications(
                RECRUITER_ID, JOB_ID, null, null, "csv");

        String content = csv(report);

        assertNotNull(report);
        assertTrue(content.startsWith("\uFEFF"));

        assertTrue(content.contains("\"Application ID\""));
        assertTrue(content.contains("\"Candidate Name\""));
        assertTrue(content.contains("\"Candidate Email\""));
        assertTrue(content.contains("\"Job Title\""));
        assertTrue(content.contains("\"Company Name\""));
        assertTrue(content.contains("\"Location\""));
        assertTrue(content.contains("\"Application Status\""));
        assertTrue(content.contains("\"Applied Date\""));

        assertTrue(content.contains("\"501\""));
        assertTrue(content.contains("\"John Candidate\""));
        assertTrue(content.contains("\"john@example.com\""));
        assertTrue(content.contains("\"Java Developer\""));
        assertTrue(content.contains("\"HireHub Technologies\""));
        assertTrue(content.contains("\"Hyderabad\""));
        assertTrue(content.contains("\"APPLIED\""));
        assertTrue(content.contains(APPLIED_AT.toString()));

        verify(applicationRepository).findApplicationsForRecruiterReport(
                RECRUITER_ID, JOB_ID, null, null);
    }

    @Test
    void exportApplications_shouldGenerateExcelReport() throws Exception {

        when(applicationRepository.findApplicationsForRecruiterReport(
                RECRUITER_ID, null, null, null))
                .thenReturn(List.of(createApplication()));

        byte[] report = recruiterReportService.exportApplications(
                RECRUITER_ID, null, null, null, "xlsx");

        assertNotNull(report);
        assertTrue(report.length > 0);

        try (Workbook workbook = WorkbookFactory.create(
                new ByteArrayInputStream(report))) {

            assertEquals("Applications",
                    workbook.getSheetAt(0).getSheetName());

            assertEquals("Application ID",
                    workbook.getSheetAt(0).getRow(0).getCell(0)
                            .getStringCellValue());

            assertEquals("Candidate Name",
                    workbook.getSheetAt(0).getRow(0).getCell(1)
                            .getStringCellValue());

            assertEquals("501",
                    workbook.getSheetAt(0).getRow(1).getCell(0)
                            .getStringCellValue());

            assertEquals("John Candidate",
                    workbook.getSheetAt(0).getRow(1).getCell(1)
                            .getStringCellValue());
        }
    }

    @Test
    void exportApplications_shouldUseCorrectDateBoundaries() {

        LocalDate startDate = LocalDate.of(2026, 5, 1);
        LocalDate endDate = LocalDate.of(2026, 5, 31);

        LocalDateTime expectedStart = startDate.atStartOfDay();
        LocalDateTime expectedEnd = endDate.atTime(LocalTime.MAX);

        when(applicationRepository.findApplicationsForRecruiterReport(
                RECRUITER_ID, JOB_ID, expectedStart, expectedEnd))
                .thenReturn(List.of());

        recruiterReportService.exportApplications(
                RECRUITER_ID, JOB_ID, startDate, endDate, "csv");

        verify(applicationRepository).findApplicationsForRecruiterReport(
                RECRUITER_ID, JOB_ID, expectedStart, expectedEnd);
    }

    @Test
    void exportApplications_shouldAllowNullFiltersAndReturnHeadersOnly() {

        when(applicationRepository.findApplicationsForRecruiterReport(
                RECRUITER_ID, null, null, null))
                .thenReturn(List.of());

        byte[] report = recruiterReportService.exportApplications(
                RECRUITER_ID, null, null, null, "csv");

        String content = csv(report);

        assertTrue(content.contains("\"Application ID\""));
        assertFalse(content.contains("\"501\""));

        verify(applicationRepository).findApplicationsForRecruiterReport(
                RECRUITER_ID, null, null, null);
    }

    // INTERVIEW REPORT TESTS

    @Test
    void exportInterviews_shouldGenerateCsvReport() {

        when(interviewRepository.findInterviewsForRecruiterReport(
                RECRUITER_ID, JOB_ID, null, null))
                .thenReturn(List.of(createInterview()));

        byte[] report = recruiterReportService.exportInterviews(
                RECRUITER_ID, JOB_ID, null, null, "csv");

        String content = csv(report);

        assertNotNull(report);
        assertTrue(content.startsWith("\uFEFF"));

        assertTrue(content.contains("\"Interview ID\""));
        assertTrue(content.contains("\"Candidate Name\""));
        assertTrue(content.contains("\"Candidate Email\""));
        assertTrue(content.contains("\"Job Title\""));
        assertTrue(content.contains("\"Company Name\""));
        assertTrue(content.contains("\"Round Number\""));
        assertTrue(content.contains("\"Interview Title\""));
        assertTrue(content.contains("\"Scheduled Date\""));
        assertTrue(content.contains("\"Interview Mode\""));
        assertTrue(content.contains("\"Interview Status\""));
        assertTrue(content.contains("\"Interview Result\""));

        assertTrue(content.contains("\"701\""));
        assertTrue(content.contains("\"John Candidate\""));
        assertTrue(content.contains("\"john@example.com\""));
        assertTrue(content.contains("\"Java Developer\""));
        assertTrue(content.contains("\"HireHub Technologies\""));
        assertTrue(content.contains("\"1\""));
        assertTrue(content.contains("\"Technical Round\""));
        assertTrue(content.contains(SCHEDULED_AT.toString()));
        assertTrue(content.contains("\"ONLINE\""));
        assertTrue(content.contains("\"COMPLETED\""));
        assertTrue(content.contains("\"PASSED\""));

        verify(interviewRepository).findInterviewsForRecruiterReport(
                RECRUITER_ID, JOB_ID, null, null);
    }

    @Test
    void exportInterviews_shouldHandleNullInterviewResult() {

        Interview interview = createInterview();
        interview.setResult(null);

        when(interviewRepository.findInterviewsForRecruiterReport(
                RECRUITER_ID, null, null, null))
                .thenReturn(List.of(interview));

        byte[] report = recruiterReportService.exportInterviews(
                RECRUITER_ID, null, null, null, "csv");

        String content = csv(report);

        assertNotNull(report);
        assertTrue(content.contains("\"COMPLETED\""));
        assertTrue(content.contains("\"Technical Round\""));

        verify(interviewRepository).findInterviewsForRecruiterReport(
                RECRUITER_ID, null, null, null);
    }

    @Test
    void exportInterviews_shouldGenerateExcelReport() throws Exception {

        when(interviewRepository.findInterviewsForRecruiterReport(
                RECRUITER_ID, null, null, null))
                .thenReturn(List.of(createInterview()));

        byte[] report = recruiterReportService.exportInterviews(
                RECRUITER_ID, null, null, null, "xlsx");

        assertNotNull(report);

        try (Workbook workbook = WorkbookFactory.create(
                new ByteArrayInputStream(report))) {

            assertEquals("Interviews",
                    workbook.getSheetAt(0).getSheetName());

            assertEquals("Interview ID",
                    workbook.getSheetAt(0).getRow(0).getCell(0)
                            .getStringCellValue());

            assertEquals("701",
                    workbook.getSheetAt(0).getRow(1).getCell(0)
                            .getStringCellValue());

            assertEquals("John Candidate",
                    workbook.getSheetAt(0).getRow(1).getCell(1)
                            .getStringCellValue());
        }
    }

    @Test
    void exportInterviews_shouldUseCorrectDateBoundaries() {

        LocalDate startDate = LocalDate.of(2026, 5, 1);
        LocalDate endDate = LocalDate.of(2026, 5, 31);

        LocalDateTime expectedStart = startDate.atStartOfDay();
        LocalDateTime expectedEnd = endDate.atTime(LocalTime.MAX);

        when(interviewRepository.findInterviewsForRecruiterReport(
                RECRUITER_ID, JOB_ID, expectedStart, expectedEnd))
                .thenReturn(List.of());

        recruiterReportService.exportInterviews(
                RECRUITER_ID, JOB_ID, startDate, endDate, "csv");

        verify(interviewRepository).findInterviewsForRecruiterReport(
                RECRUITER_ID, JOB_ID, expectedStart, expectedEnd);
    }

    @Test
    void exportInterviews_shouldAllowNullFiltersAndReturnHeadersOnly() {

        when(interviewRepository.findInterviewsForRecruiterReport(
                RECRUITER_ID, null, null, null))
                .thenReturn(List.of());

        byte[] report = recruiterReportService.exportInterviews(
                RECRUITER_ID, null, null, null, "csv");

        String content = csv(report);

        assertTrue(content.contains("\"Interview ID\""));
        assertFalse(content.contains("\"701\""));

        verify(interviewRepository).findInterviewsForRecruiterReport(
                RECRUITER_ID, null, null, null);
    }

    // JOB REPORT TESTS

    @Test
    void exportJobs_shouldGenerateCsvReport() {

        Object[] jobRow = {
                JOB_ID,
                "Java Developer",
                "Hyderabad",
                JobStatus.OPEN,
                APPLIED_AT,
                false,
                12L
        };

        when(jobRepository.findJobsForRecruiterReport(
                RECRUITER_ID, JOB_ID, null, null))
                .thenReturn(List.<Object[]>of(jobRow));

        byte[] report = recruiterReportService.exportJobs(
                RECRUITER_ID, JOB_ID, null, null, "csv");

        String content = csv(report);

        assertNotNull(report);
        assertTrue(content.startsWith("\uFEFF"));

        assertTrue(content.contains("\"Job ID\""));
        assertTrue(content.contains("\"Job Title\""));
        assertTrue(content.contains("\"Location\""));
        assertTrue(content.contains("\"Job Status\""));
        assertTrue(content.contains("\"Created Date\""));
        assertTrue(content.contains("\"Deleted\""));
        assertTrue(content.contains("\"Total Applications\""));

        assertTrue(content.contains("\"101\""));
        assertTrue(content.contains("\"Java Developer\""));
        assertTrue(content.contains("\"Hyderabad\""));
        assertTrue(content.contains("\"OPEN\""));
        assertTrue(content.contains(APPLIED_AT.toString()));
        assertTrue(content.contains("\"false\""));
        assertTrue(content.contains("\"12\""));

        verify(jobRepository).findJobsForRecruiterReport(
                RECRUITER_ID, JOB_ID, null, null);
    }

    @Test
    void exportJobs_shouldGenerateExcelReport() throws Exception {

        Object[] jobRow = {
                JOB_ID,
                "Java Developer",
                "Hyderabad",
                JobStatus.OPEN,
                APPLIED_AT,
                false,
                12L
        };

        when(jobRepository.findJobsForRecruiterReport(
                RECRUITER_ID, null, null, null))
                .thenReturn(List.<Object[]>of(jobRow));

        byte[] report = recruiterReportService.exportJobs(
                RECRUITER_ID, null, null, null, "xlsx");

        assertNotNull(report);

        try (Workbook workbook = WorkbookFactory.create(
                new ByteArrayInputStream(report))) {

            assertEquals("Job Performance",
                    workbook.getSheetAt(0).getSheetName());

            assertEquals("Job ID",
                    workbook.getSheetAt(0).getRow(0).getCell(0)
                            .getStringCellValue());

            assertEquals("101",
                    workbook.getSheetAt(0).getRow(1).getCell(0)
                            .getStringCellValue());

            assertEquals("Java Developer",
                    workbook.getSheetAt(0).getRow(1).getCell(1)
                            .getStringCellValue());
        }
    }

    @Test
    void exportJobs_shouldHandleNullFieldsAndEmptyResults() {

        Object[] jobRow = {
                102L,
                null,
                null,
                null,
                null,
                true,
                0L
        };

        when(jobRepository.findJobsForRecruiterReport(
                RECRUITER_ID, null, null, null))
                .thenReturn(List.<Object[]>of(jobRow));

        byte[] report = recruiterReportService.exportJobs(
                RECRUITER_ID, null, null, null, "csv");

        String content = csv(report);

        assertTrue(content.contains("\"102\""));
        assertTrue(content.contains("\"\""));
        assertTrue(content.contains("\"true\""));
        assertTrue(content.contains("\"0\""));
    }

    @Test
    void exportJobs_shouldUseCorrectDateBoundaries() {

        LocalDate startDate = LocalDate.of(2026, 5, 1);
        LocalDate endDate = LocalDate.of(2026, 5, 31);

        LocalDateTime expectedStart = startDate.atStartOfDay();
        LocalDateTime expectedEnd = endDate.atTime(LocalTime.MAX);

        when(jobRepository.findJobsForRecruiterReport(
                RECRUITER_ID, JOB_ID, expectedStart, expectedEnd))
                .thenReturn(List.of());

        recruiterReportService.exportJobs(
                RECRUITER_ID, JOB_ID, startDate, endDate, "csv");

        verify(jobRepository).findJobsForRecruiterReport(
                RECRUITER_ID, JOB_ID, expectedStart, expectedEnd);
    }

    // VALIDATION TESTS

    @Test
    void allExports_shouldRejectInvalidDateRanges() {

        LocalDate startDate = LocalDate.of(2026, 12, 31);
        LocalDate endDate = LocalDate.of(2026, 1, 1);

        IllegalArgumentException applicationException = assertThrows(
                IllegalArgumentException.class,
                () -> recruiterReportService.exportApplications(
                        RECRUITER_ID, null, startDate, endDate, "csv"));

        IllegalArgumentException interviewException = assertThrows(
                IllegalArgumentException.class,
                () -> recruiterReportService.exportInterviews(
                        RECRUITER_ID, null, startDate, endDate, "csv"));

        IllegalArgumentException jobException = assertThrows(
                IllegalArgumentException.class,
                () -> recruiterReportService.exportJobs(
                        RECRUITER_ID, null, startDate, endDate, "csv"));

        assertEquals("End date cannot be before start date",
                applicationException.getMessage());

        assertEquals("End date cannot be before start date",
                interviewException.getMessage());

        assertEquals("End date cannot be before start date",
                jobException.getMessage());

        verifyNoInteractions(
                applicationRepository,
                interviewRepository,
                jobRepository);
    }

    @Test
    void allExports_shouldRejectUnsupportedFormats() {

        IllegalArgumentException applicationException = assertThrows(
                IllegalArgumentException.class,
                () -> recruiterReportService.exportApplications(
                        RECRUITER_ID, null, null, null, "pdf"));

        IllegalArgumentException interviewException = assertThrows(
                IllegalArgumentException.class,
                () -> recruiterReportService.exportInterviews(
                        RECRUITER_ID, null, null, null, "pdf"));

        IllegalArgumentException jobException = assertThrows(
                IllegalArgumentException.class,
                () -> recruiterReportService.exportJobs(
                        RECRUITER_ID, null, null, null, "pdf"));

        assertEquals("Unsupported format. Use csv or xlsx",
                applicationException.getMessage());

        assertEquals("Unsupported format. Use csv or xlsx",
                interviewException.getMessage());

        assertEquals("Unsupported format. Use csv or xlsx",
                jobException.getMessage());

        // Repository queries occur before the format is validated.
        verify(applicationRepository).findApplicationsForRecruiterReport(
                RECRUITER_ID, null, null, null);

        verify(interviewRepository).findInterviewsForRecruiterReport(
                RECRUITER_ID, null, null, null);

        verify(jobRepository).findJobsForRecruiterReport(
                RECRUITER_ID, null, null, null);
    }

    @Test
    void allExports_shouldAcceptCsvFormatCaseInsensitively() {

        when(applicationRepository.findApplicationsForRecruiterReport(
                RECRUITER_ID, null, null, null))
                .thenReturn(List.of());

        byte[] report = recruiterReportService.exportApplications(
                RECRUITER_ID, null, null, null, "CSV");

        assertNotNull(report);
        assertTrue(csv(report).contains("\"Application ID\""));
    }
}
