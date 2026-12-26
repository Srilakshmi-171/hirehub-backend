
package com.hirehub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hirehub.dto.RecruiterDashboardResponse;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.entity.JobStatus;
import com.hirehub.repository.ApplicationRepository;
import com.hirehub.repository.JobRepository;
import com.hirehub.service.ApplicationService;
import com.hirehub.service.RecruiterDashboardService;

@ExtendWith(MockitoExtension.class)
class RecruiterDashboardServiceTest {

    private static final Long RECRUITER_ID = 10L;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicationService applicationService;

    @InjectMocks
    private RecruiterDashboardService recruiterDashboardService;

    @Test
    void getDashboard_shouldReturnCompleteDashboard() {

        Map<ApplicationStatus, Long> applicationCounts = Map.of(
                ApplicationStatus.APPLIED, 10L,
                ApplicationStatus.SHORTLISTED, 5L,
                ApplicationStatus.INTERVIEW, 4L,
                ApplicationStatus.SELECTED, 2L,
                ApplicationStatus.REJECTED, 3L,
                ApplicationStatus.WITHDRAWN, 1L
        );

        when(jobRepository.countByRecruiterIdAndDeletedFalse(RECRUITER_ID))
                .thenReturn(12L);

        when(jobRepository.countByRecruiterIdAndDeletedFalseAndStatus(
                RECRUITER_ID, JobStatus.OPEN))
                .thenReturn(7L);

        when(applicationService.getApplicationCountsByStatus(RECRUITER_ID))
                .thenReturn(applicationCounts);

        RecruiterDashboardResponse response =
                recruiterDashboardService.getDashboard(RECRUITER_ID);

        assertEquals(12L, response.getTotalJobs());
        assertEquals(7L, response.getOpenJobs());
        assertEquals(25L, response.getTotalApplications());
        assertEquals(applicationCounts, response.getApplicationsByStatus());
        assertSame(applicationCounts, response.getApplicationsByStatus());

        verify(jobRepository).countByRecruiterIdAndDeletedFalse(RECRUITER_ID);
        verify(jobRepository).countByRecruiterIdAndDeletedFalseAndStatus(
                RECRUITER_ID, JobStatus.OPEN);
        verify(applicationService).getApplicationCountsByStatus(RECRUITER_ID);
    }

    @Test
    void getDashboard_shouldReturnZeroApplicationsWhenCountsAreEmpty() {

        when(jobRepository.countByRecruiterIdAndDeletedFalse(RECRUITER_ID))
                .thenReturn(5L);

        when(jobRepository.countByRecruiterIdAndDeletedFalseAndStatus(
                RECRUITER_ID, JobStatus.OPEN))
                .thenReturn(3L);

        when(applicationService.getApplicationCountsByStatus(RECRUITER_ID))
                .thenReturn(Map.of());

        RecruiterDashboardResponse response =
                recruiterDashboardService.getDashboard(RECRUITER_ID);

        assertEquals(5L, response.getTotalJobs());
        assertEquals(3L, response.getOpenJobs());
        assertEquals(0L, response.getTotalApplications());
        assertEquals(Map.of(), response.getApplicationsByStatus());
    }

    @Test
    void getDashboard_shouldCalculateTotalFromOnlyPresentStatuses() {

        Map<ApplicationStatus, Long> applicationCounts = Map.of(
                ApplicationStatus.APPLIED, 3L,
                ApplicationStatus.REJECTED, 2L
        );

        when(jobRepository.countByRecruiterIdAndDeletedFalse(RECRUITER_ID))
                .thenReturn(4L);

        when(jobRepository.countByRecruiterIdAndDeletedFalseAndStatus(
                RECRUITER_ID, JobStatus.OPEN))
                .thenReturn(2L);

        when(applicationService.getApplicationCountsByStatus(RECRUITER_ID))
                .thenReturn(applicationCounts);

        RecruiterDashboardResponse response =
                recruiterDashboardService.getDashboard(RECRUITER_ID);

        assertEquals(5L, response.getTotalApplications());
        assertEquals(applicationCounts, response.getApplicationsByStatus());
    }

    @Test
    void getDashboard_shouldHandleZeroApplicationCounts() {

        Map<ApplicationStatus, Long> applicationCounts = Map.of(
                ApplicationStatus.APPLIED, 0L,
                ApplicationStatus.SHORTLISTED, 0L,
                ApplicationStatus.INTERVIEW, 0L
        );

        when(jobRepository.countByRecruiterIdAndDeletedFalse(RECRUITER_ID))
                .thenReturn(0L);

        when(jobRepository.countByRecruiterIdAndDeletedFalseAndStatus(
                RECRUITER_ID, JobStatus.OPEN))
                .thenReturn(0L);

        when(applicationService.getApplicationCountsByStatus(RECRUITER_ID))
                .thenReturn(applicationCounts);

        RecruiterDashboardResponse response =
                recruiterDashboardService.getDashboard(RECRUITER_ID);

        assertEquals(0L, response.getTotalJobs());
        assertEquals(0L, response.getOpenJobs());
        assertEquals(0L, response.getTotalApplications());
        assertEquals(applicationCounts, response.getApplicationsByStatus());
    }

    @Test
    void getDashboard_shouldUseCorrectRecruiterId() {

        when(jobRepository.countByRecruiterIdAndDeletedFalse(RECRUITER_ID))
                .thenReturn(8L);

        when(jobRepository.countByRecruiterIdAndDeletedFalseAndStatus(
                RECRUITER_ID, JobStatus.OPEN))
                .thenReturn(6L);

        when(applicationService.getApplicationCountsByStatus(RECRUITER_ID))
                .thenReturn(Map.of());

        recruiterDashboardService.getDashboard(RECRUITER_ID);

        verify(jobRepository).countByRecruiterIdAndDeletedFalse(RECRUITER_ID);
        verify(jobRepository).countByRecruiterIdAndDeletedFalseAndStatus(
                RECRUITER_ID, JobStatus.OPEN);
        verify(applicationService).getApplicationCountsByStatus(RECRUITER_ID);
    }

    @Test
    void getDashboard_shouldIncludeAllJobsAndOpenJobsSeparately() {

        when(jobRepository.countByRecruiterIdAndDeletedFalse(RECRUITER_ID))
                .thenReturn(20L);

        when(jobRepository.countByRecruiterIdAndDeletedFalseAndStatus(
                RECRUITER_ID, JobStatus.OPEN))
                .thenReturn(8L);

        when(applicationService.getApplicationCountsByStatus(RECRUITER_ID))
                .thenReturn(Map.of(ApplicationStatus.APPLIED, 4L));

        RecruiterDashboardResponse response =
                recruiterDashboardService.getDashboard(RECRUITER_ID);

        assertEquals(20L, response.getTotalJobs());
        assertEquals(8L, response.getOpenJobs());
        assertEquals(4L, response.getTotalApplications());
    }
}
