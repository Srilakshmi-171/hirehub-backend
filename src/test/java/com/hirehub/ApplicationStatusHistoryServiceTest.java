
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
import org.springframework.security.access.AccessDeniedException;

import com.hirehub.dto.ApplicationStatusHistoryResponse;
import com.hirehub.entity.Application;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.entity.ApplicationStatusHistory;
import com.hirehub.entity.Job;
import com.hirehub.entity.User;
import com.hirehub.exception.ApplicationNotFoundException;
import com.hirehub.repository.ApplicationRepository;
import com.hirehub.repository.ApplicationStatusHistoryRepository;
import com.hirehub.service.ApplicationStatusHistoryService;

@ExtendWith(MockitoExtension.class)
class ApplicationStatusHistoryServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicationStatusHistoryRepository historyRepository;

    @InjectMocks
    private ApplicationStatusHistoryService historyService;

    private User candidate;
    private User recruiter;
    private User unrelatedUser;
    private Application application;

    @BeforeEach
    void setUp() {
        candidate = new User();
        candidate.setId(1L);
        candidate.setName("Candidate One");
        candidate.setRole("CANDIDATE");

        recruiter = new User();
        recruiter.setId(2L);
        recruiter.setName("Recruiter One");
        recruiter.setRole("RECRUITER");

        unrelatedUser = new User();
        unrelatedUser.setId(3L);
        unrelatedUser.setName("Unrelated User");
        unrelatedUser.setRole("CANDIDATE");

        Job job = new Job();
        job.setId(20L);
        job.setRecruiter(recruiter);

        application = new Application();
        application.setId(10L);
        application.setCandidate(candidate);
        application.setJob(job);
        application.setStatus(ApplicationStatus.APPLIED);
    }

    @Test
    void getApplicationHistorySuccessfullyForCandidate() {
        List<ApplicationStatusHistory> histories = createHistoryRecords();

        when(applicationRepository.findById(10L))
                .thenReturn(Optional.of(application));
        when(historyRepository.findByApplicationIdOrderByChangedAtDesc(10L))
                .thenReturn(histories);

        List<ApplicationStatusHistoryResponse> responses =
                historyService.getApplicationHistory(10L, 1L);

        assertEquals(2, responses.size());

        assertHistoryResponse(responses.get(0), histories.get(0));
        assertHistoryResponse(responses.get(1), histories.get(1));

        verify(applicationRepository).findById(10L);
        verify(historyRepository)
                .findByApplicationIdOrderByChangedAtDesc(10L);
    }

    @Test
    void getApplicationHistorySuccessfullyForRecruiter() {
        List<ApplicationStatusHistory> histories = createHistoryRecords();

        when(applicationRepository.findById(10L))
                .thenReturn(Optional.of(application));
        when(historyRepository.findByApplicationIdOrderByChangedAtDesc(10L))
                .thenReturn(histories);

        List<ApplicationStatusHistoryResponse> responses =
                historyService.getApplicationHistory(10L, 2L);

        assertEquals(2, responses.size());
        assertEquals(ApplicationStatus.SHORTLISTED,
                responses.get(0).getNewStatus());

        verify(historyRepository)
                .findByApplicationIdOrderByChangedAtDesc(10L);
    }

    @Test
    void getApplicationHistoryWhenApplicationDoesNotExistThrowsException() {
        when(applicationRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(ApplicationNotFoundException.class,
                () -> historyService.getApplicationHistory(10L, 1L));

        verify(historyRepository, never())
                .findByApplicationIdOrderByChangedAtDesc(any());
    }

    @Test
    void getApplicationHistoryWhenUserIsUnauthorizedThrowsException() {
        when(applicationRepository.findById(10L))
                .thenReturn(Optional.of(application));

        assertThrows(AccessDeniedException.class,
                () -> historyService.getApplicationHistory(10L, 3L));

        verify(historyRepository, never())
                .findByApplicationIdOrderByChangedAtDesc(any());
    }

    @Test
    void getApplicationHistoryWhenNoHistoryExistsReturnsEmptyList() {
        when(applicationRepository.findById(10L))
                .thenReturn(Optional.of(application));
        when(historyRepository.findByApplicationIdOrderByChangedAtDesc(10L))
                .thenReturn(List.of());

        List<ApplicationStatusHistoryResponse> responses =
                historyService.getApplicationHistory(10L, 1L);

        assertNotNull(responses);
        assertTrue(responses.isEmpty());

        verify(historyRepository)
                .findByApplicationIdOrderByChangedAtDesc(10L);
    }

    @Test
    void getApplicationHistoryMapsInitialRecordWithNullPreviousStatus() {
        ApplicationStatusHistory initialHistory =
                new ApplicationStatusHistory();

        initialHistory.setId(100L);
        initialHistory.setApplication(application);
        initialHistory.setPreviousStatus(null);
        initialHistory.setNewStatus(ApplicationStatus.APPLIED);
        initialHistory.setChangedBy(candidate);
        initialHistory.setChangedAt(
                LocalDateTime.of(2026, 12, 1, 10, 30));
        initialHistory.setRemarks("Application submitted");

        when(applicationRepository.findById(10L))
                .thenReturn(Optional.of(application));
        when(historyRepository.findByApplicationIdOrderByChangedAtDesc(10L))
                .thenReturn(List.of(initialHistory));

        List<ApplicationStatusHistoryResponse> responses =
                historyService.getApplicationHistory(10L, 1L);

        assertEquals(1, responses.size());

        ApplicationStatusHistoryResponse response = responses.get(0);

        assertEquals(100L, response.getHistoryId());
        assertEquals(10L, response.getApplicationId());
        assertNull(response.getPreviousStatus());
        assertEquals(ApplicationStatus.APPLIED, response.getNewStatus());
        assertEquals(1L, response.getChangedBy());
        assertEquals(initialHistory.getChangedAt(), response.getChangedAt());
        assertEquals("Application submitted", response.getRemarks());
    }

    @Test
    void getApplicationHistoryMapsAllResponseFields() {
        ApplicationStatusHistory history =
                new ApplicationStatusHistory();

        LocalDateTime changedAt =
                LocalDateTime.of(2026, 12, 5, 14, 45);

        history.setId(101L);
        history.setApplication(application);
        history.setPreviousStatus(ApplicationStatus.APPLIED);
        history.setNewStatus(ApplicationStatus.SHORTLISTED);
        history.setChangedBy(recruiter);
        history.setChangedAt(changedAt);
        history.setRemarks("Candidate shortlisted");

        when(applicationRepository.findById(10L))
                .thenReturn(Optional.of(application));
        when(historyRepository.findByApplicationIdOrderByChangedAtDesc(10L))
                .thenReturn(List.of(history));

        List<ApplicationStatusHistoryResponse> responses =
                historyService.getApplicationHistory(10L, 2L);

        assertEquals(1, responses.size());

        ApplicationStatusHistoryResponse response = responses.get(0);

        assertEquals(101L, response.getHistoryId());
        assertEquals(10L, response.getApplicationId());
        assertEquals(ApplicationStatus.APPLIED,
                response.getPreviousStatus());
        assertEquals(ApplicationStatus.SHORTLISTED,
                response.getNewStatus());
        assertEquals(2L, response.getChangedBy());
        assertEquals(changedAt, response.getChangedAt());
        assertEquals("Candidate shortlisted", response.getRemarks());
    }

    private List<ApplicationStatusHistory> createHistoryRecords() {
        ApplicationStatusHistory first = new ApplicationStatusHistory();
        first.setId(101L);
        first.setApplication(application);
        first.setPreviousStatus(ApplicationStatus.APPLIED);
        first.setNewStatus(ApplicationStatus.SHORTLISTED);
        first.setChangedBy(recruiter);
        first.setChangedAt(LocalDateTime.of(2026, 12, 5, 14, 45));
        first.setRemarks("Candidate shortlisted");

        ApplicationStatusHistory second = new ApplicationStatusHistory();
        second.setId(100L);
        second.setApplication(application);
        second.setPreviousStatus(null);
        second.setNewStatus(ApplicationStatus.APPLIED);
        second.setChangedBy(candidate);
        second.setChangedAt(LocalDateTime.of(2026, 12, 1, 10, 30));
        second.setRemarks("Application submitted");

        return List.of(first, second);
    }

    private void assertHistoryResponse(
            ApplicationStatusHistoryResponse response,
            ApplicationStatusHistory expected) {

        assertEquals(expected.getId(), response.getHistoryId());
        assertEquals(expected.getApplication().getId(),
                response.getApplicationId());
        assertEquals(expected.getPreviousStatus(),
                response.getPreviousStatus());
        assertEquals(expected.getNewStatus(),
                response.getNewStatus());
        assertEquals(expected.getChangedBy().getId(),
                response.getChangedBy());
        assertEquals(expected.getChangedAt(), response.getChangedAt());
        assertEquals(expected.getRemarks(), response.getRemarks());
    }
}
