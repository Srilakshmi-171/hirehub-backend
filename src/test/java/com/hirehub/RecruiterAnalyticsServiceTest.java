
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import com.hirehub.dto.RecruiterAnalyticsResponse;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.entity.InterviewResult;
import com.hirehub.entity.InterviewStatus;
import com.hirehub.entity.JobStatus;
import com.hirehub.repository.ApplicationRepository;
import com.hirehub.repository.InterviewRepository;
import com.hirehub.repository.JobRepository;
import com.hirehub.service.RecruiterAnalyticsService;

@ExtendWith(MockitoExtension.class)
class RecruiterAnalyticsServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private InterviewRepository interviewRepository;

    @InjectMocks
    private RecruiterAnalyticsService recruiterAnalyticsService;

    private static final Long RECRUITER_ID = 10L;

    @Test
    void getAnalytics_shouldReturnCompleteAnalytics() {

        LocalDate startDate = LocalDate.of(2026, 1, 1);
        LocalDate endDate = LocalDate.of(2026, 12, 31);

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(LocalTime.MAX);

        when(jobRepository.countTotalJobsForAnalytics(
                RECRUITER_ID, start, end)).thenReturn(20L);

        when(jobRepository.countActiveJobsByStatusForAnalytics(
                RECRUITER_ID, JobStatus.OPEN, start, end)).thenReturn(8L);

        when(jobRepository.countActiveJobsByStatusForAnalytics(
                RECRUITER_ID, JobStatus.CLOSED, start, end)).thenReturn(7L);

        when(jobRepository.countDeletedJobsForAnalytics(
                RECRUITER_ID, start, end)).thenReturn(5L);

        when(applicationRepository.countApplicationsByStatusForAnalytics(
                RECRUITER_ID, start, end)).thenReturn(List.<Object[]>of(
                        new Object[] { ApplicationStatus.APPLIED, 30L },
                        new Object[] { ApplicationStatus.SHORTLISTED, 15L },
                        new Object[] { ApplicationStatus.INTERVIEW, 10L },
                        new Object[] { ApplicationStatus.SELECTED, 5L },
                        new Object[] { ApplicationStatus.REJECTED, 8L },
                        new Object[] { ApplicationStatus.WITHDRAWN, 2L }
                ));

        when(interviewRepository.countTotalInterviewsForAnalytics(
                RECRUITER_ID, start, end)).thenReturn(12L);

        when(interviewRepository.countInterviewsByStatusForAnalytics(
                RECRUITER_ID, start, end)).thenReturn(List.<Object[]>of(
                        new Object[] { InterviewStatus.SCHEDULED, 3L },
                        new Object[] { InterviewStatus.ACCEPTED, 2L },
                        new Object[] { InterviewStatus.REJECTED, 1L },
                        new Object[] { InterviewStatus.RESCHEDULE_REQUESTED, 2L },
                        new Object[] { InterviewStatus.CANCELLED, 1L },
                        new Object[] { InterviewStatus.COMPLETED, 3L }
                ));

        when(interviewRepository.countInterviewsByResultForAnalytics(
                RECRUITER_ID, start, end)).thenReturn(List.<Object[]>of(
                        new Object[] { InterviewResult.PASSED, 5L },
                        new Object[] { InterviewResult.FAILED, 4L },
                        new Object[] { InterviewResult.ON_HOLD, 3L }
                ));

        when(applicationRepository.findTopJobsByApplicationsForAnalytics(
                eq(RECRUITER_ID), eq(start), eq(end), any(PageRequest.class)))
                .thenReturn(List.<Object[]>of(
                        new Object[] { 101L, "Java Developer", 15L },
                        new Object[] { 102L, "Backend Developer", 10L }
                ));

        RecruiterAnalyticsResponse response =
                recruiterAnalyticsService.getAnalytics(
                        RECRUITER_ID, startDate, endDate);

        assertNotNull(response);

        assertEquals(startDate, response.getStartDate());
        assertEquals(endDate, response.getEndDate());

        // Job analytics
        assertEquals(20L, response.getJobOverview().getTotalJobs());
        assertEquals(8L, response.getJobOverview().getOpenJobs());
        assertEquals(7L, response.getJobOverview().getClosedJobs());
        assertEquals(5L, response.getJobOverview().getDeletedJobs());

        // Application analytics
        assertEquals(70L,
                response.getApplicationOverview().getTotalApplications());
        assertEquals(30L, response.getApplicationOverview().getApplied());
        assertEquals(15L, response.getApplicationOverview().getShortlisted());
        assertEquals(10L, response.getApplicationOverview().getInterview());
        assertEquals(5L, response.getApplicationOverview().getSelected());
        assertEquals(8L, response.getApplicationOverview().getRejected());
        assertEquals(2L, response.getApplicationOverview().getWithdrawn());

        // Interview analytics
        assertEquals(12L, response.getInterviewOverview().getTotalInterviews());
        assertEquals(3L, response.getInterviewOverview().getScheduled());
        assertEquals(2L, response.getInterviewOverview().getAccepted());
        assertEquals(1L, response.getInterviewOverview().getRejected());
        assertEquals(2L,
                response.getInterviewOverview().getRescheduleRequested());
        assertEquals(1L, response.getInterviewOverview().getCancelled());
        assertEquals(3L, response.getInterviewOverview().getCompleted());

        assertEquals(5L, response.getInterviewOverview().getPassed());
        assertEquals(4L, response.getInterviewOverview().getFailed());
        assertEquals(3L, response.getInterviewOverview().getOnHold());

        // Hiring funnel
        assertEquals(30L, response.getHiringFunnel().getApplied());
        assertEquals(15L, response.getHiringFunnel().getShortlisted());
        assertEquals(10L, response.getHiringFunnel().getInterview());
        assertEquals(5L, response.getHiringFunnel().getSelected());

        // Top jobs
        assertEquals(2, response.getTopJobs().size());

        assertEquals(101L, response.getTopJobs().get(0).getJobId());
        assertEquals("Java Developer",
                response.getTopJobs().get(0).getJobTitle());
        assertEquals(15L,
                response.getTopJobs().get(0).getTotalApplications());

        assertEquals(102L, response.getTopJobs().get(1).getJobId());
        assertEquals("Backend Developer",
                response.getTopJobs().get(1).getJobTitle());
        assertEquals(10L,
                response.getTopJobs().get(1).getTotalApplications());
    }

    @Test
    void getAnalytics_shouldUseCorrectDateBoundaries() {

        LocalDate startDate = LocalDate.of(2026, 5, 10);
        LocalDate endDate = LocalDate.of(2026, 5, 20);

        LocalDateTime expectedStart = startDate.atStartOfDay();
        LocalDateTime expectedEnd = endDate.atTime(LocalTime.MAX);

        when(applicationRepository.countApplicationsByStatusForAnalytics(
                RECRUITER_ID, expectedStart, expectedEnd))
                .thenReturn(List.<Object[]>of());

        when(applicationRepository.findTopJobsByApplicationsForAnalytics(
                eq(RECRUITER_ID), eq(expectedStart), eq(expectedEnd),
                any(PageRequest.class)))
                .thenReturn(List.<Object[]>of());

        recruiterAnalyticsService.getAnalytics(
                RECRUITER_ID, startDate, endDate);

        verify(jobRepository).countTotalJobsForAnalytics(
                RECRUITER_ID, expectedStart, expectedEnd);

        verify(interviewRepository).countTotalInterviewsForAnalytics(
                RECRUITER_ID, expectedStart, expectedEnd);
    }

    @Test
    void getAnalytics_shouldAllowNullDates() {

        when(applicationRepository.countApplicationsByStatusForAnalytics(
                RECRUITER_ID, null, null))
                .thenReturn(List.<Object[]>of());

        when(applicationRepository.findTopJobsByApplicationsForAnalytics(
                eq(RECRUITER_ID), isNull(), isNull(),
                any(PageRequest.class)))
                .thenReturn(List.<Object[]>of());

        RecruiterAnalyticsResponse response =
                recruiterAnalyticsService.getAnalytics(
                        RECRUITER_ID, null, null);

        assertNotNull(response);
        assertNull(response.getStartDate());
        assertNull(response.getEndDate());

        verify(jobRepository).countTotalJobsForAnalytics(
                RECRUITER_ID, null, null);

        verify(interviewRepository).countTotalInterviewsForAnalytics(
                RECRUITER_ID, null, null);
    }

    @Test
    void getAnalytics_shouldRejectEndDateBeforeStartDate() {

        LocalDate startDate = LocalDate.of(2026, 12, 31);
        LocalDate endDate = LocalDate.of(2026, 1, 1);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> recruiterAnalyticsService.getAnalytics(
                        RECRUITER_ID, startDate, endDate));

        assertEquals(
                "End date cannot be before start date",
                exception.getMessage());

        verifyNoInteractions(
                jobRepository,
                applicationRepository,
                interviewRepository);
    }

    @Test
    void getAnalytics_shouldReturnZeroCountsWhenRepositoriesReturnEmptyLists() {

        when(applicationRepository.countApplicationsByStatusForAnalytics(
                RECRUITER_ID, null, null))
                .thenReturn(List.<Object[]>of());

        when(interviewRepository.countInterviewsByStatusForAnalytics(
                RECRUITER_ID, null, null))
                .thenReturn(List.<Object[]>of());

        when(interviewRepository.countInterviewsByResultForAnalytics(
                RECRUITER_ID, null, null))
                .thenReturn(List.<Object[]>of());

        when(applicationRepository.findTopJobsByApplicationsForAnalytics(
                eq(RECRUITER_ID), isNull(), isNull(),
                any(PageRequest.class)))
                .thenReturn(List.<Object[]>of());

        RecruiterAnalyticsResponse response =
                recruiterAnalyticsService.getAnalytics(
                        RECRUITER_ID, null, null);

        assertNotNull(response);

        assertEquals(0L,
                response.getApplicationOverview().getTotalApplications());
        assertEquals(0L,
                response.getApplicationOverview().getApplied());
        assertEquals(0L,
                response.getApplicationOverview().getShortlisted());
        assertEquals(0L,
                response.getApplicationOverview().getInterview());
        assertEquals(0L,
                response.getApplicationOverview().getSelected());
        assertEquals(0L,
                response.getApplicationOverview().getRejected());
        assertEquals(0L,
                response.getApplicationOverview().getWithdrawn());

        assertEquals(0L, response.getInterviewOverview().getTotalInterviews());
        assertEquals(0L, response.getInterviewOverview().getScheduled());
        assertEquals(0L, response.getInterviewOverview().getCompleted());
        assertEquals(0L, response.getInterviewOverview().getPassed());
        assertEquals(0L, response.getInterviewOverview().getFailed());
        assertEquals(0L, response.getInterviewOverview().getOnHold());

        assertEquals(0L, response.getHiringFunnel().getApplied());
        assertEquals(0L, response.getHiringFunnel().getShortlisted());
        assertEquals(0L, response.getHiringFunnel().getInterview());
        assertEquals(0L, response.getHiringFunnel().getSelected());

        assertTrue(response.getTopJobs().isEmpty());
    }

    @Test
    void getAnalytics_shouldDefaultMissingApplicationStatusesToZero() {

        when(applicationRepository.countApplicationsByStatusForAnalytics(
                RECRUITER_ID, null, null)).thenReturn(List.<Object[]>of(
                        new Object[] { ApplicationStatus.APPLIED, 10L },
                        new Object[] { ApplicationStatus.SELECTED, 2L }
                ));

        when(applicationRepository.findTopJobsByApplicationsForAnalytics(
                eq(RECRUITER_ID), isNull(), isNull(),
                any(PageRequest.class)))
                .thenReturn(List.<Object[]>of());

        RecruiterAnalyticsResponse response =
                recruiterAnalyticsService.getAnalytics(
                        RECRUITER_ID, null, null);

        assertEquals(12L,
                response.getApplicationOverview().getTotalApplications());

        assertEquals(10L, response.getApplicationOverview().getApplied());
        assertEquals(0L, response.getApplicationOverview().getShortlisted());
        assertEquals(0L, response.getApplicationOverview().getInterview());
        assertEquals(2L, response.getApplicationOverview().getSelected());
        assertEquals(0L, response.getApplicationOverview().getRejected());
        assertEquals(0L, response.getApplicationOverview().getWithdrawn());

        assertEquals(10L, response.getHiringFunnel().getApplied());
        assertEquals(0L, response.getHiringFunnel().getShortlisted());
        assertEquals(0L, response.getHiringFunnel().getInterview());
        assertEquals(2L, response.getHiringFunnel().getSelected());
    }

    @Test
    void getAnalytics_shouldDefaultMissingInterviewStatusesAndResultsToZero() {

        when(applicationRepository.countApplicationsByStatusForAnalytics(
                RECRUITER_ID, null, null))
                .thenReturn(List.<Object[]>of());

        when(interviewRepository.countInterviewsByStatusForAnalytics(
                RECRUITER_ID, null, null)).thenReturn(List.<Object[]>of(
                        new Object[] { InterviewStatus.SCHEDULED, 4L },
                        new Object[] { InterviewStatus.COMPLETED, 2L }
                ));

        when(interviewRepository.countInterviewsByResultForAnalytics(
                RECRUITER_ID, null, null)).thenReturn(List.<Object[]>of(
                        new Object[] { InterviewResult.PASSED, 2L }
                ));

        when(applicationRepository.findTopJobsByApplicationsForAnalytics(
                eq(RECRUITER_ID), isNull(), isNull(),
                any(PageRequest.class)))
                .thenReturn(List.<Object[]>of());

        RecruiterAnalyticsResponse response =
                recruiterAnalyticsService.getAnalytics(
                        RECRUITER_ID, null, null);

        assertEquals(4L, response.getInterviewOverview().getScheduled());
        assertEquals(0L, response.getInterviewOverview().getAccepted());
        assertEquals(0L, response.getInterviewOverview().getRejected());
        assertEquals(0L,
                response.getInterviewOverview().getRescheduleRequested());
        assertEquals(0L, response.getInterviewOverview().getCancelled());
        assertEquals(2L, response.getInterviewOverview().getCompleted());

        assertEquals(2L, response.getInterviewOverview().getPassed());
        assertEquals(0L, response.getInterviewOverview().getFailed());
        assertEquals(0L, response.getInterviewOverview().getOnHold());
    }

    @Test
    void getAnalytics_shouldRequestOnlyTopFiveJobs() {

        when(applicationRepository.countApplicationsByStatusForAnalytics(
                RECRUITER_ID, null, null))
                .thenReturn(List.<Object[]>of());

        when(applicationRepository.findTopJobsByApplicationsForAnalytics(
                eq(RECRUITER_ID), isNull(), isNull(),
                any(PageRequest.class)))
                .thenReturn(List.<Object[]>of());

        recruiterAnalyticsService.getAnalytics(
                RECRUITER_ID, null, null);

        verify(applicationRepository).findTopJobsByApplicationsForAnalytics(
                eq(RECRUITER_ID),
                isNull(),
                isNull(),
                argThat(pageable ->
                        pageable.getPageNumber() == 0
                        && pageable.getPageSize() == 5));
    }
}
