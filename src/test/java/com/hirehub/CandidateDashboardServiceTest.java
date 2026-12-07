
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hirehub.dto.CandidateDashboardResponse;
import com.hirehub.dto.RecentApplicationResponse;
import com.hirehub.entity.Application;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.entity.Job;
import com.hirehub.entity.User;
import com.hirehub.exception.ForbiddenAccessException;
import com.hirehub.repository.ApplicationRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.CandidateDashboardService;

@ExtendWith(MockitoExtension.class)
class CandidateDashboardServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CandidateDashboardService candidateDashboardService;

    private User candidate;

    @BeforeEach
    void setUp() {
        candidate = new User();
        candidate.setId(1L);
        candidate.setName("Test Candidate");
        candidate.setRole("CANDIDATE");
    }

    @Test
    void getDashboard_ShouldReturnCompleteDashboard() {

        LocalDateTime appliedAt = LocalDateTime.of(2026, 12, 1, 10, 30);

        Application application1 = createApplication(
                101L, 201L, "Java Developer", "ABC Technologies",
                "Hyderabad", ApplicationStatus.APPLIED, appliedAt);

        Application application2 = createApplication(
                102L, 202L, "Backend Developer", "XYZ Solutions",
                "Bangalore", ApplicationStatus.SHORTLISTED, appliedAt.minusDays(1));

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        when(applicationRepository.countByCandidateId(1L))
                .thenReturn(5L);

        when(applicationRepository.countApplicationsByStatusForCandidate(1L))
                .thenReturn(List.<Object[]>of(
                        new Object[]{ApplicationStatus.APPLIED, 3L},
                        new Object[]{ApplicationStatus.SHORTLISTED, 2L}
                ));

        when(applicationRepository.findTop5ByCandidateIdOrderByAppliedAtDesc(1L))
                .thenReturn(List.of(application1, application2));

        CandidateDashboardResponse response =
                candidateDashboardService.getDashboard(1L);

        assertNotNull(response);
        assertEquals(5L, response.getTotalApplications());

        assertEquals(3L, response.getStatusCounts().get(ApplicationStatus.APPLIED));
        assertEquals(2L, response.getStatusCounts().get(ApplicationStatus.SHORTLISTED));
        assertEquals(0L, response.getStatusCounts().get(ApplicationStatus.INTERVIEW));
        assertEquals(0L, response.getStatusCounts().get(ApplicationStatus.SELECTED));
        assertEquals(0L, response.getStatusCounts().get(ApplicationStatus.REJECTED));
        assertEquals(0L, response.getStatusCounts().get(ApplicationStatus.WITHDRAWN));

        assertEquals(2, response.getRecentApplications().size());

        RecentApplicationResponse recent = response.getRecentApplications().get(0);

        assertEquals(101L, recent.getApplicationId());
        assertEquals(201L, recent.getJobId());
        assertEquals("Java Developer", recent.getJobTitle());
        assertEquals("ABC Technologies", recent.getCompanyName());
        assertEquals("Hyderabad", recent.getLocation());
        assertEquals(ApplicationStatus.APPLIED, recent.getStatus());
        assertEquals(appliedAt, recent.getAppliedAt());

        verify(userRepository).findById(1L);
        verify(applicationRepository).countByCandidateId(1L);
        verify(applicationRepository).countApplicationsByStatusForCandidate(1L);
        verify(applicationRepository).findTop5ByCandidateIdOrderByAppliedAtDesc(1L);
    }

    @Test
    void getDashboard_ShouldThrowException_WhenCandidateDoesNotExist() {

        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ForbiddenAccessException.class,
                () -> candidateDashboardService.getDashboard(99L)
        );

        verify(userRepository).findById(99L);
        verifyNoInteractions(applicationRepository);
    }

    @Test
    void getDashboard_ShouldThrowException_WhenUserIsNotCandidate() {

        User recruiter = new User();
        recruiter.setId(2L);
        recruiter.setRole("RECRUITER");

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(recruiter));

        assertThrows(
                ForbiddenAccessException.class,
                () -> candidateDashboardService.getDashboard(2L)
        );

        verify(userRepository).findById(2L);
        verifyNoInteractions(applicationRepository);
    }

    @Test
    void getDashboard_ShouldReturnZeroCounts_WhenCandidateHasNoApplications() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        when(applicationRepository.countByCandidateId(1L))
                .thenReturn(0L);

        when(applicationRepository.countApplicationsByStatusForCandidate(1L))
                .thenReturn(List.of());

        when(applicationRepository.findTop5ByCandidateIdOrderByAppliedAtDesc(1L))
                .thenReturn(List.of());

        CandidateDashboardResponse response =
                candidateDashboardService.getDashboard(1L);

        assertNotNull(response);
        assertEquals(0L, response.getTotalApplications());
        assertTrue(response.getRecentApplications().isEmpty());

        for (ApplicationStatus status : ApplicationStatus.values()) {
            assertEquals(0L, response.getStatusCounts().get(status));
        }
    }

    @Test
    void getDashboard_ShouldKeepUnreportedStatusesAtZero() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        when(applicationRepository.countByCandidateId(1L))
                .thenReturn(4L);

        when(applicationRepository.countApplicationsByStatusForCandidate(1L))
                .thenReturn(List.<Object[]>of(
                        new Object[]{ApplicationStatus.REJECTED, 4L}
                ));

        when(applicationRepository.findTop5ByCandidateIdOrderByAppliedAtDesc(1L))
                .thenReturn(List.of());

        CandidateDashboardResponse response =
                candidateDashboardService.getDashboard(1L);

        assertEquals(4L, response.getStatusCounts().get(ApplicationStatus.REJECTED));
        assertEquals(0L, response.getStatusCounts().get(ApplicationStatus.APPLIED));
        assertEquals(0L, response.getStatusCounts().get(ApplicationStatus.SHORTLISTED));
        assertEquals(0L, response.getStatusCounts().get(ApplicationStatus.INTERVIEW));
        assertEquals(0L, response.getStatusCounts().get(ApplicationStatus.SELECTED));
        assertEquals(0L, response.getStatusCounts().get(ApplicationStatus.WITHDRAWN));
    }

    @Test
    void getDashboard_ShouldMapMultipleRecentApplicationsCorrectly() {

        LocalDateTime firstDate = LocalDateTime.of(2026, 12, 5, 9, 0);
        LocalDateTime secondDate = LocalDateTime.of(2026, 12, 4, 11, 0);

        Application first = createApplication(
                101L, 201L, "Java Developer", "ABC Technologies",
                "Hyderabad", ApplicationStatus.SHORTLISTED, firstDate);

        Application second = createApplication(
                102L, 202L, "Software Engineer", "XYZ Ltd",
                "Chennai", ApplicationStatus.INTERVIEW, secondDate);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        when(applicationRepository.countByCandidateId(1L))
                .thenReturn(2L);

        when(applicationRepository.countApplicationsByStatusForCandidate(1L))
                .thenReturn(List.<Object[]>of(
                        new Object[]{ApplicationStatus.SHORTLISTED, 1L},
                        new Object[]{ApplicationStatus.INTERVIEW, 1L}
                ));

        when(applicationRepository.findTop5ByCandidateIdOrderByAppliedAtDesc(1L))
                .thenReturn(List.of(first, second));

        CandidateDashboardResponse response =
                candidateDashboardService.getDashboard(1L);

        assertEquals(2, response.getRecentApplications().size());

        RecentApplicationResponse firstResponse =
                response.getRecentApplications().get(0);

        assertEquals(101L, firstResponse.getApplicationId());
        assertEquals(201L, firstResponse.getJobId());
        assertEquals("Java Developer", firstResponse.getJobTitle());
        assertEquals("ABC Technologies", firstResponse.getCompanyName());
        assertEquals("Hyderabad", firstResponse.getLocation());
        assertEquals(ApplicationStatus.SHORTLISTED, firstResponse.getStatus());
        assertEquals(firstDate, firstResponse.getAppliedAt());

        RecentApplicationResponse secondResponse =
                response.getRecentApplications().get(1);

        assertEquals(102L, secondResponse.getApplicationId());
        assertEquals(202L, secondResponse.getJobId());
        assertEquals("Software Engineer", secondResponse.getJobTitle());
        assertEquals("XYZ Ltd", secondResponse.getCompanyName());
        assertEquals("Chennai", secondResponse.getLocation());
        assertEquals(ApplicationStatus.INTERVIEW, secondResponse.getStatus());
        assertEquals(secondDate, secondResponse.getAppliedAt());
    }

    private Application createApplication(
            Long applicationId,
            Long jobId,
            String jobTitle,
            String companyName,
            String location,
            ApplicationStatus status,
            LocalDateTime appliedAt) {

        Job job = new Job();
        job.setId(jobId);
        job.setTitle(jobTitle);
        job.setCompanyName(companyName);
        job.setLocation(location);

        Application application = new Application();
        application.setId(applicationId);
        application.setCandidate(candidate);
        application.setJob(job);
        application.setStatus(status);
        application.setAppliedAt(appliedAt);

        return application;
    }
}
