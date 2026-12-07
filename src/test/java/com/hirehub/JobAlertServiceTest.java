
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;

import com.hirehub.entity.Job;
import com.hirehub.entity.JobAlertDelivery;
import com.hirehub.entity.JobStatus;
import com.hirehub.entity.SavedSearch;
import com.hirehub.entity.User;
import com.hirehub.repository.JobAlertDeliveryRepository;
import com.hirehub.repository.SavedSearchRepository;
import com.hirehub.service.JobAlertService;
import com.hirehub.service.NotificationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.InOrder;

@ExtendWith(MockitoExtension.class)
class JobAlertServiceTest {

    @Mock
    private SavedSearchRepository savedSearchRepository;

    @Mock
    private JobAlertDeliveryRepository deliveryRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private JobAlertService jobAlertService;

    private Job job;
    private User candidate;
    private SavedSearch savedSearch;

    @BeforeEach
    void setUp() {
        job = new Job();
        job.setId(100L);
        job.setTitle("Java Backend Developer");
        job.setCompanyName("HireHub Technologies");
        job.setLocation("Hyderabad");
        job.setStatus(JobStatus.OPEN);
        job.setDeleted(false);

        candidate = new User();
        candidate.setId(1L);
        candidate.setRole("CANDIDATE");

        savedSearch = new SavedSearch();
        savedSearch.setId(10L);
        savedSearch.setCandidate(candidate);
        savedSearch.setKeyword("Java");
        savedSearch.setLocation("Hyderabad");
    }

    // JOB ELIGIBILITY TESTS

    @Test
    void sendJobAlertsForOpenNonDeletedJob() {
        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of(savedSearch));

        when(deliveryRepository.existsByCandidateIdAndJobId(
                1L, 100L))
                .thenReturn(false);

        jobAlertService.sendJobAlerts(job);

        verify(savedSearchRepository)
                .findMatchingSavedSearches(
                        "Java Backend Developer", "Hyderabad");

        verify(deliveryRepository)
                .save(any(JobAlertDelivery.class));

        verify(notificationService).createNotification(
                candidate,
                "A new job matching your saved search is available: "
                        + "Java Backend Developer at HireHub Technologies",
                "JOB_ALERT");
    }

    @Test
    void sendJobAlertsDoesNothingWhenJobIsNotOpen() {
        job.setStatus(JobStatus.CLOSED);

        jobAlertService.sendJobAlerts(job);

        verifyNoInteractions(
                savedSearchRepository,
                deliveryRepository,
                notificationService);
    }

    @Test
    void sendJobAlertsDoesNothingWhenJobIsDeleted() {
        job.setDeleted(true);

        jobAlertService.sendJobAlerts(job);

        verifyNoInteractions(
                savedSearchRepository,
                deliveryRepository,
                notificationService);
    }

    @Test
    void sendJobAlertsDoesNothingWhenJobIsBothClosedAndDeleted() {
        job.setStatus(JobStatus.CLOSED);
        job.setDeleted(true);

        jobAlertService.sendJobAlerts(job);

        verifyNoInteractions(
                savedSearchRepository,
                deliveryRepository,
                notificationService);
    }

    // MATCHING SEARCH TESTS

    @Test
    void sendJobAlertsFindsMatchingSavedSearches() {
        when(savedSearchRepository.findMatchingSavedSearches(
                "Java Backend Developer", "Hyderabad"))
                .thenReturn(List.of(savedSearch));

        when(deliveryRepository.existsByCandidateIdAndJobId(
                1L, 100L))
                .thenReturn(false);

        jobAlertService.sendJobAlerts(job);

        verify(savedSearchRepository).findMatchingSavedSearches(
                "Java Backend Developer", "Hyderabad");
    }

    @Test
    void sendJobAlertsDoesNothingWhenNoSearchesMatch() {
        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of());

        jobAlertService.sendJobAlerts(job);

        verifyNoInteractions(deliveryRepository, notificationService);
    }

    @Test
    void sendJobAlertsDoesNothingWhenMatchingSearchesAreNullSafeEmpty() {
        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of());

        assertDoesNotThrow(() -> jobAlertService.sendJobAlerts(job));

        verify(deliveryRepository, never())
                .save(any(JobAlertDelivery.class));
    }

    // DUPLICATE CANDIDATE TESTS

    @Test
    void sendJobAlertsNotifiesCandidateOnlyOnceForMultipleSearches() {
        SavedSearch secondSearch = new SavedSearch();
        secondSearch.setId(11L);
        secondSearch.setCandidate(candidate);
        secondSearch.setKeyword("Backend");
        secondSearch.setLocation("Hyderabad");

        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of(savedSearch, secondSearch));

        when(deliveryRepository.existsByCandidateIdAndJobId(
                1L, 100L))
                .thenReturn(false);

        jobAlertService.sendJobAlerts(job);

        verify(deliveryRepository, times(1))
                .existsByCandidateIdAndJobId(1L, 100L);

        verify(deliveryRepository, times(1))
                .save(any(JobAlertDelivery.class));

        verify(notificationService, times(1))
                .createNotification(
                        eq(candidate), any(String.class), eq("JOB_ALERT"));
    }

    @Test
    void sendJobAlertsProcessesDifferentCandidates() {
        User secondCandidate = new User();
        secondCandidate.setId(2L);
        secondCandidate.setRole("CANDIDATE");

        SavedSearch secondSearch = new SavedSearch();
        secondSearch.setId(11L);
        secondSearch.setCandidate(secondCandidate);

        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of(savedSearch, secondSearch));

        when(deliveryRepository.existsByCandidateIdAndJobId(
                any(Long.class), eq(100L)))
                .thenReturn(false);

        jobAlertService.sendJobAlerts(job);

        verify(deliveryRepository, times(2))
                .save(any(JobAlertDelivery.class));

        verify(notificationService, times(2))
                .createNotification(
                        any(User.class), any(String.class), eq("JOB_ALERT"));
    }

    // DUPLICATE DELIVERY TESTS

    @Test
    void sendJobAlertsSkipsAlreadyDeliveredAlert() {
        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of(savedSearch));

        when(deliveryRepository.existsByCandidateIdAndJobId(
                1L, 100L))
                .thenReturn(true);

        jobAlertService.sendJobAlerts(job);

        verify(deliveryRepository)
                .existsByCandidateIdAndJobId(1L, 100L);

        verify(deliveryRepository, never())
                .save(any(JobAlertDelivery.class));

        verifyNoInteractions(notificationService);
    }

    @Test
    void sendJobAlertsChecksDuplicateUsingCandidateAndJobIds() {
        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of(savedSearch));

        when(deliveryRepository.existsByCandidateIdAndJobId(
                1L, 100L))
                .thenReturn(false);

        jobAlertService.sendJobAlerts(job);

        verify(deliveryRepository)
                .existsByCandidateIdAndJobId(1L, 100L);
    }

    // DELIVERY RECORD TESTS

    @Test
    void sendJobAlertsSavesDeliveryWithCorrectCandidateAndJob() {
        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of(savedSearch));

        when(deliveryRepository.existsByCandidateIdAndJobId(
                1L, 100L))
                .thenReturn(false);

        jobAlertService.sendJobAlerts(job);

        ArgumentCaptor<JobAlertDelivery> captor =
                ArgumentCaptor.forClass(JobAlertDelivery.class);

        verify(deliveryRepository).save(captor.capture());

        JobAlertDelivery delivery = captor.getValue();

        assertSame(candidate, delivery.getCandidate());
        assertSame(job, delivery.getJob());
    }

    @Test
    void sendJobAlertsSavesDeliveryBeforeCreatingNotification() {
        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of(savedSearch));

        when(deliveryRepository.existsByCandidateIdAndJobId(
                1L, 100L))
                .thenReturn(false);

        jobAlertService.sendJobAlerts(job);

        InOrder inOrder = inOrder(
                deliveryRepository, notificationService);

        inOrder.verify(deliveryRepository)
                .save(any(JobAlertDelivery.class));

        inOrder.verify(notificationService)
                .createNotification(
                        eq(candidate), any(String.class), eq("JOB_ALERT"));
    }

    // NOTIFICATION CONTENT TESTS

    @Test
    void sendJobAlertsCreatesNotificationWithCorrectMessage() {
        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of(savedSearch));

        when(deliveryRepository.existsByCandidateIdAndJobId(
                1L, 100L))
                .thenReturn(false);

        jobAlertService.sendJobAlerts(job);

        verify(notificationService).createNotification(
                candidate,
                "A new job matching your saved search is available: "
                        + "Java Backend Developer at HireHub Technologies",
                "JOB_ALERT");
    }

    @Test
    void sendJobAlertsUsesCorrectNotificationType() {
        when(savedSearchRepository.findMatchingSavedSearches(
                job.getTitle(), job.getLocation()))
                .thenReturn(List.of(savedSearch));

        when(deliveryRepository.existsByCandidateIdAndJobId(
                1L, 100L))
                .thenReturn(false);

        jobAlertService.sendJobAlerts(job);

        verify(notificationService).createNotification(
                eq(candidate), any(String.class), eq("JOB_ALERT"));
    }
}
