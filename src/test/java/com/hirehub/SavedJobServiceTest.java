
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.hirehub.dto.SavedJobResponse;
import com.hirehub.entity.Job;
import com.hirehub.entity.JobStatus;
import com.hirehub.entity.SavedJob;
import com.hirehub.entity.User;
import com.hirehub.repository.JobRepository;
import com.hirehub.repository.SavedJobRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.SavedJobService;

@ExtendWith(MockitoExtension.class)
class SavedJobServiceTest {

    @Mock
    private SavedJobRepository savedJobRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SavedJobService savedJobService;
    private User createCandidate() {
        return createCandidate(1L);
    }

    private User createCandidate(Long candidateId) {
        User candidate = new User();
        candidate.setId(candidateId);
        candidate.setName("Test Candidate");
        candidate.setEmail("candidate@example.com");
        candidate.setRole("CANDIDATE");
        return candidate;
    }

    private Job createOpenJob() {
        Job job = new Job();
        job.setId(10L);
        job.setTitle("Java Developer");
        job.setCompanyName("Tech Company");
        job.setLocation("Hyderabad");
        job.setStatus(JobStatus.OPEN);
        job.setDeleted(false);
        return job;
    }

    private SavedJob createSavedJob(Long savedJobId) {
        SavedJob savedJob = new SavedJob();
        savedJob.setId(savedJobId);
        savedJob.setCandidate(createCandidate());
        savedJob.setJob(createOpenJob());
        savedJob.setSavedAt(LocalDateTime.of(2026, 12, 1, 10, 30));
        return savedJob;
    }

    // =========================
    // SAVE JOB TESTS
    // =========================

    @Test
    void saveJobSuccessfully() {
        User candidate = createCandidate();
        Job job = createOpenJob();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));
        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));
        when(savedJobRepository.existsByCandidateIdAndJobId(1L, 10L))
                .thenReturn(false);
        when(savedJobRepository.save(any(SavedJob.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SavedJob result = savedJobService.saveJob(1L, 10L);

        assertNotNull(result);
        assertEquals(candidate, result.getCandidate());
        assertEquals(job, result.getJob());

        verify(savedJobRepository).save(any(SavedJob.class));
    }

    @Test
    void saveJobShouldThrowWhenCandidateDoesNotExist() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> savedJobService.saveJob(1L, 10L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(jobRepository, never()).findById(anyLong());
        verify(savedJobRepository, never()).save(any(SavedJob.class));
    }

    @Test
    void saveJobShouldRejectNonCandidateUser() {
        User recruiter = createCandidate();
        recruiter.setRole("RECRUITER");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> savedJobService.saveJob(1L, 10L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(jobRepository, never()).findById(anyLong());
        verify(savedJobRepository, never()).save(any(SavedJob.class));
    }

    @Test
    void saveJobShouldThrowWhenJobDoesNotExist() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createCandidate()));
        when(jobRepository.findById(10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> savedJobService.saveJob(1L, 10L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(savedJobRepository, never()).save(any(SavedJob.class));
    }

    @Test
    void saveJobShouldRejectDeletedJob() {
        Job job = createOpenJob();
        job.setDeleted(true);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createCandidate()));
        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> savedJobService.saveJob(1L, 10L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(savedJobRepository, never()).save(any(SavedJob.class));
    }

    @Test
    void saveJobShouldRejectClosedJob() {
        Job job = createOpenJob();
        job.setStatus(JobStatus.CLOSED);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createCandidate()));
        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> savedJobService.saveJob(1L, 10L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(savedJobRepository, never()).save(any(SavedJob.class));
    }

    @Test
    void saveJobShouldRejectDuplicateSavedJob() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createCandidate()));
        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(createOpenJob()));
        when(savedJobRepository.existsByCandidateIdAndJobId(1L, 10L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> savedJobService.saveJob(1L, 10L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(savedJobRepository, never()).save(any(SavedJob.class));
    }

    @Test
    void saveJobShouldCheckDuplicateUsingCorrectIds() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createCandidate()));
        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(createOpenJob()));
        when(savedJobRepository.existsByCandidateIdAndJobId(1L, 10L))
                .thenReturn(false);
        when(savedJobRepository.save(any(SavedJob.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        savedJobService.saveJob(1L, 10L);

        verify(savedJobRepository)
                .existsByCandidateIdAndJobId(1L, 10L);
    }

    // =========================
    // GET SAVED JOBS TESTS
    // =========================


    // =========================
    // GET SAVED JOBS TESTS
    // =========================

    @Test
    void getSavedJobsShouldReturnMappedResponse() {
        SavedJob savedJob = createSavedJob(100L);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createCandidate()));

        when(savedJobRepository
                .findByCandidateIdAndJobDeletedFalseAndJobStatusOrderBySavedAtDesc(
                        1L, JobStatus.OPEN))
                .thenReturn(List.of(savedJob));

        List<SavedJobResponse> result =
                savedJobService.getSavedJobs(1L);

        assertEquals(1, result.size());

        SavedJobResponse response = result.get(0);

        assertEquals(100L, response.getSavedJobId());
        assertEquals(10L, response.getJobId());
        assertEquals("Java Developer", response.getJobTitle());
        assertEquals("Tech Company", response.getCompanyName());
        assertEquals("Hyderabad", response.getLocation());
        assertEquals(savedJob.getSavedAt(), response.getSavedAt());
    }

    @Test
    void getSavedJobsShouldReturnEmptyListWhenNoJobsExist() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createCandidate()));

        when(savedJobRepository
                .findByCandidateIdAndJobDeletedFalseAndJobStatusOrderBySavedAtDesc(
                        1L, JobStatus.OPEN))
                .thenReturn(List.of());

        List<SavedJobResponse> result =
                savedJobService.getSavedJobs(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getSavedJobsShouldMapMultipleRecords() {
        SavedJob first = createSavedJob(100L);
        SavedJob second = createSavedJob(101L);

        second.getJob().setId(20L);
        second.getJob().setTitle("Spring Boot Developer");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(createCandidate()));

        when(savedJobRepository
                .findByCandidateIdAndJobDeletedFalseAndJobStatusOrderBySavedAtDesc(
                        1L, JobStatus.OPEN))
                .thenReturn(List.of(first, second));

        List<SavedJobResponse> result =
                savedJobService.getSavedJobs(1L);

        assertEquals(2, result.size());
        assertEquals("Java Developer", result.get(0).getJobTitle());
        assertEquals("Spring Boot Developer", result.get(1).getJobTitle());
        assertEquals(100L, result.get(0).getSavedJobId());
        assertEquals(101L, result.get(1).getSavedJobId());
    }

    @Test
    void getSavedJobsShouldQueryUsingCorrectCandidateId() {
        when(userRepository.findById(5L))
                .thenReturn(Optional.of(createCandidate(5L)));

        when(savedJobRepository
                .findByCandidateIdAndJobDeletedFalseAndJobStatusOrderBySavedAtDesc(
                        5L, JobStatus.OPEN))
                .thenReturn(List.of());

        savedJobService.getSavedJobs(5L);

        verify(savedJobRepository)
                .findByCandidateIdAndJobDeletedFalseAndJobStatusOrderBySavedAtDesc(
                        5L, JobStatus.OPEN);
    }


    // =========================
    // REMOVE SAVED JOB TESTS
    // =========================

    @Test
    void removeSavedJobSuccessfully() {
        SavedJob savedJob = createSavedJob(100L);

        when(savedJobRepository.findByCandidateIdAndJobId(1L, 10L))
                .thenReturn(Optional.of(savedJob));

        assertDoesNotThrow(
                () -> savedJobService.removeSavedJob(1L, 10L));

        verify(savedJobRepository).delete(savedJob);
    }

    @Test
    void removeSavedJobShouldThrowWhenRecordDoesNotExist() {
        when(savedJobRepository.findByCandidateIdAndJobId(1L, 10L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> savedJobService.removeSavedJob(1L, 10L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(savedJobRepository, never()).delete(any(SavedJob.class));
    }

    @Test
    void removeSavedJobShouldUseCorrectCandidateAndJobIds() {
        SavedJob savedJob = createSavedJob(100L);

        when(savedJobRepository.findByCandidateIdAndJobId(5L, 20L))
                .thenReturn(Optional.of(savedJob));

        savedJobService.removeSavedJob(5L, 20L);

        verify(savedJobRepository).findByCandidateIdAndJobId(5L, 20L);
        verify(savedJobRepository).delete(savedJob);
    }
}
