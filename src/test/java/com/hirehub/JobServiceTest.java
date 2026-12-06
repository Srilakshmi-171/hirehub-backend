
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import com.hirehub.dto.CreateJobRequest;
import com.hirehub.dto.UpdateJobRequest;
import com.hirehub.entity.Job;
import com.hirehub.entity.JobStatus;
import com.hirehub.entity.User;
import com.hirehub.exception.JobNotFoundException;
import com.hirehub.repository.JobRepository;
import com.hirehub.service.JobAlertService;
import com.hirehub.service.JobService;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private JobAlertService jobAlertService;

    @InjectMocks
    private JobService jobService;

    private User createRecruiter(Long id) {
        User recruiter = new User();
        recruiter.setId(id);
        recruiter.setName("Test Recruiter");
        recruiter.setEmail("recruiter@example.com");
        recruiter.setRole("RECRUITER");
        return recruiter;
    }

    private Job createJob(Long id, User recruiter) {
        Job job = new Job();
        job.setId(id);
        job.setTitle("Java Developer");
        job.setDescription("Backend development");
        job.setCompanyName("ABC Technologies");
        job.setLocation("Hyderabad");
        job.setRequiredSkills("Java, Spring Boot, SQL");
        job.setVacancies(3);
        job.setSalary(new BigDecimal("600000"));
        job.setExperienceLevel("FRESHER");
        job.setStatus(JobStatus.OPEN);
        job.setRecruiter(recruiter);
        job.setDeleted(false);
        return job;
    }

    private CreateJobRequest createJobRequest() {
        CreateJobRequest request = new CreateJobRequest();
        request.setTitle("Java Developer");
        request.setDescription("Backend development");
        request.setCompanyName("ABC Technologies");
        request.setLocation("Hyderabad");
        request.setRequiredSkills("Java, Spring Boot, SQL");
        request.setVacancies(3);
        request.setSalary(new BigDecimal("600000"));
        request.setExperienceLevel("FRESHER");
        return request;
    }

    private UpdateJobRequest updateJobRequest() {
        UpdateJobRequest request = new UpdateJobRequest();
        request.setTitle("Senior Java Developer");
        request.setDescription("Advanced backend development");
        request.setCompanyName("XYZ Technologies");
        request.setLocation("Bangalore");
        request.setRequiredSkills("Java, Spring Boot, Microservices");
        request.setVacancies(5);
        request.setSalary(new BigDecimal("900000"));
        request.setExperienceLevel("3-5");
        return request;
    }

    // --------------------------------------------------
    // CREATE JOB TESTS
    // --------------------------------------------------

    @Test
    void createJobSuccessTest() {
        User recruiter = createRecruiter(1L);
        CreateJobRequest request = createJobRequest();

        Job savedJob = createJob(10L, recruiter);

        when(jobRepository.save(any(Job.class))).thenReturn(savedJob);

        Job response = jobService.createJob(request, recruiter);

        assertEquals(10L, response.getId());
        assertEquals("Java Developer", response.getTitle());

        verify(jobRepository).save(any(Job.class));
        verify(jobAlertService).sendJobAlerts(savedJob);
    }

    @Test
    void createJobMapsAllFieldsTest() {
        User recruiter = createRecruiter(1L);
        CreateJobRequest request = createJobRequest();

        when(jobRepository.save(any(Job.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Job response = jobService.createJob(request, recruiter);

        assertEquals("Java Developer", response.getTitle());
        assertEquals("Backend development", response.getDescription());
        assertEquals("ABC Technologies", response.getCompanyName());
        assertEquals("Hyderabad", response.getLocation());
        assertEquals("Java, Spring Boot, SQL", response.getRequiredSkills());
        assertEquals(3, response.getVacancies());
        assertEquals(new BigDecimal("600000"), response.getSalary());
        assertEquals("FRESHER", response.getExperienceLevel());
        assertEquals(JobStatus.OPEN, response.getStatus());
        assertSame(recruiter, response.getRecruiter());
        assertFalse(response.isDeleted());
    }

    @Test
    void createJobSetsOpenStatusTest() {
        User recruiter = createRecruiter(1L);

        when(jobRepository.save(any(Job.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Job response = jobService.createJob(createJobRequest(), recruiter);

        assertEquals(JobStatus.OPEN, response.getStatus());
    }

    @Test
    void createJobAssignsRecruiterTest() {
        User recruiter = createRecruiter(1L);

        when(jobRepository.save(any(Job.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Job response = jobService.createJob(createJobRequest(), recruiter);

        assertEquals(1L, response.getRecruiter().getId());
    }

    @Test
    void createJobSendsJobAlertsTest() {
        User recruiter = createRecruiter(1L);
        Job savedJob = createJob(10L, recruiter);

        when(jobRepository.save(any(Job.class))).thenReturn(savedJob);

        jobService.createJob(createJobRequest(), recruiter);

        verify(jobAlertService).sendJobAlerts(savedJob);
    }

    // --------------------------------------------------
    // GET JOB BY ID TESTS
    // --------------------------------------------------

    @Test
    void getJobByIdSuccessTest() {
        User recruiter = createRecruiter(1L);
        Job job = createJob(10L, recruiter);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        Job response = jobService.getJobById(10L);

        assertSame(job, response);
        assertEquals("Java Developer", response.getTitle());
    }

    @Test
    void getJobByIdNotFoundTest() {
        when(jobRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(JobNotFoundException.class,
                () -> jobService.getJobById(100L));
    }

    @Test
    void getJobByIdDeletedJobTest() {
        User recruiter = createRecruiter(1L);
        Job job = createJob(10L, recruiter);
        job.setDeleted(true);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        assertThrows(JobNotFoundException.class,
                () -> jobService.getJobById(10L));
    }

    // --------------------------------------------------
    // UPDATE JOB TESTS
    // --------------------------------------------------

    @Test
    void updateJobSuccessTest() {
        User recruiter = createRecruiter(1L);
        Job job = createJob(10L, recruiter);

        UpdateJobRequest request = updateJobRequest();

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        when(jobRepository.save(any(Job.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Job response = jobService.updateJob(10L, request, 1L);

        assertEquals("Senior Java Developer", response.getTitle());
        assertEquals("XYZ Technologies", response.getCompanyName());
        assertEquals("Bangalore", response.getLocation());
        assertEquals(5, response.getVacancies());
        assertEquals(new BigDecimal("900000"), response.getSalary());
        assertEquals("3-5", response.getExperienceLevel());

        verify(jobRepository).save(job);
    }

    @Test
    void updateJobMapsAllFieldsTest() {
        User recruiter = createRecruiter(1L);
        Job job = createJob(10L, recruiter);

        UpdateJobRequest request = updateJobRequest();

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        when(jobRepository.save(any(Job.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Job response = jobService.updateJob(10L, request, 1L);

        assertEquals("Advanced backend development", response.getDescription());
        assertEquals("Java, Spring Boot, Microservices", response.getRequiredSkills());
        assertEquals(JobStatus.OPEN, response.getStatus());
        assertEquals(1L, response.getRecruiter().getId());
    }

    @Test
    void updateJobUnauthorizedRecruiterTest() {
        User recruiter = createRecruiter(1L);
        Job job = createJob(10L, recruiter);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        assertThrows(AccessDeniedException.class,
                () -> jobService.updateJob(10L, updateJobRequest(), 2L));

        verify(jobRepository, never()).save(any(Job.class));
    }

    @Test
    void updateJobNotFoundTest() {
        when(jobRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(JobNotFoundException.class,
                () -> jobService.updateJob(100L, updateJobRequest(), 1L));

        verify(jobRepository, never()).save(any(Job.class));
    }

    // --------------------------------------------------
    // DELETE JOB TESTS
    // --------------------------------------------------

    @Test
    void deleteJobSoftDeleteSuccessTest() {
        User recruiter = createRecruiter(1L);
        Job job = createJob(10L, recruiter);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        when(jobRepository.save(any(Job.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        jobService.deleteJob(10L, 1L);

        assertTrue(job.isDeleted());
        verify(jobRepository).save(job);
    }

    @Test
    void deleteJobUnauthorizedRecruiterTest() {
        User recruiter = createRecruiter(1L);
        Job job = createJob(10L, recruiter);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        assertThrows(AccessDeniedException.class,
                () -> jobService.deleteJob(10L, 2L));

        assertFalse(job.isDeleted());
        verify(jobRepository, never()).save(any(Job.class));
    }

    @Test
    void deleteJobNotFoundTest() {
        when(jobRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(JobNotFoundException.class,
                () -> jobService.deleteJob(100L, 1L));

        verify(jobRepository, never()).save(any(Job.class));
    }

    @Test
    void deleteAlreadyDeletedJobTest() {
        User recruiter = createRecruiter(1L);
        Job job = createJob(10L, recruiter);
        job.setDeleted(true);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        assertThrows(JobNotFoundException.class,
                () -> jobService.deleteJob(10L, 1L));

        verify(jobRepository, never()).save(any(Job.class));
    }

    // --------------------------------------------------
    // GET ALL ACTIVE JOBS TESTS
    // --------------------------------------------------

    @Test
    void getAllActiveJobsSuccessTest() {
        User recruiter = createRecruiter(1L);

        List<Job> jobs = List.of(
                createJob(1L, recruiter),
                createJob(2L, recruiter)
        );

        when(jobRepository.findByDeletedFalse()).thenReturn(jobs);

        List<Job> response = jobService.getAllActiveJobs();

        assertEquals(2, response.size());
        assertSame(jobs, response);

        verify(jobRepository).findByDeletedFalse();
    }

    @Test
    void getAllActiveJobsEmptyTest() {
        when(jobRepository.findByDeletedFalse()).thenReturn(List.of());

        List<Job> response = jobService.getAllActiveJobs();

        assertTrue(response.isEmpty());
    }

    // --------------------------------------------------
    // SEARCH ACTIVE JOBS TESTS
    // --------------------------------------------------

    @Test
    void searchJobsByKeywordTest() {
        User recruiter = createRecruiter(1L);
        List<Job> jobs = List.of(createJob(1L, recruiter));

        when(jobRepository.searchActiveJobs("Java", null))
                .thenReturn(jobs);

        List<Job> response = jobService.searchActiveJobs("Java", null);

        assertEquals(1, response.size());
        verify(jobRepository).searchActiveJobs("Java", null);
    }

    @Test
    void searchJobsByLocationTest() {
        User recruiter = createRecruiter(1L);
        List<Job> jobs = List.of(createJob(1L, recruiter));

        when(jobRepository.searchActiveJobs(null, "Hyderabad"))
                .thenReturn(jobs);

        List<Job> response = jobService.searchActiveJobs(null, "Hyderabad");

        assertEquals(1, response.size());
        verify(jobRepository).searchActiveJobs(null, "Hyderabad");
    }

    @Test
    void searchJobsByKeywordAndLocationTest() {
        User recruiter = createRecruiter(1L);
        List<Job> jobs = List.of(createJob(1L, recruiter));

        when(jobRepository.searchActiveJobs("Java", "Hyderabad"))
                .thenReturn(jobs);

        List<Job> response =
                jobService.searchActiveJobs("Java", "Hyderabad");

        assertEquals(1, response.size());
        verify(jobRepository).searchActiveJobs("Java", "Hyderabad");
    }

    @Test
    void searchJobsTrimsWhitespaceTest() {
        when(jobRepository.searchActiveJobs("Java", "Hyderabad"))
                .thenReturn(List.of());

        jobService.searchActiveJobs("  Java  ", "  Hyderabad  ");

        verify(jobRepository).searchActiveJobs("Java", "Hyderabad");
    }

    @Test
    void searchJobsBlankKeywordTest() {
        when(jobRepository.searchActiveJobs(null, "Hyderabad"))
                .thenReturn(List.of());

        jobService.searchActiveJobs("   ", "Hyderabad");

        verify(jobRepository).searchActiveJobs(null, "Hyderabad");
    }

    @Test
    void searchJobsBlankLocationTest() {
        when(jobRepository.searchActiveJobs("Java", null))
                .thenReturn(List.of());

        jobService.searchActiveJobs("Java", "   ");

        verify(jobRepository).searchActiveJobs("Java", null);
    }

    @Test
    void searchJobsBothInputsBlankTest() {
        List<Job> response = jobService.searchActiveJobs("  ", "  ");

        assertTrue(response.isEmpty());

        verify(jobRepository, never())
                .searchActiveJobs(any(), any());
    }

    @Test
    void searchJobsBothInputsNullTest() {
        List<Job> response = jobService.searchActiveJobs(null, null);

        assertTrue(response.isEmpty());

        verify(jobRepository, never())
                .searchActiveJobs(any(), any());
    }

    // --------------------------------------------------
    // PAGINATION TESTS
    // --------------------------------------------------

    @Test
    void getActiveJobsPaginationTest() {
        User recruiter = createRecruiter(1L);

        List<Job> jobs = List.of(
                createJob(1L, recruiter),
                createJob(2L, recruiter)
        );

        PageRequest pageable = PageRequest.of(0, 2);
        Page<Job> page = new PageImpl<>(jobs, pageable, 2);

        when(jobRepository.findByDeletedFalse(pageable))
                .thenReturn(page);

        Page<Job> response = jobService.getActiveJobs(pageable);

        assertEquals(2, response.getContent().size());
        assertEquals(2, response.getTotalElements());
        assertEquals(0, response.getNumber());
        assertEquals(2, response.getSize());

        verify(jobRepository).findByDeletedFalse(pageable);
    }

    @Test
    void getActiveJobsEmptyPageTest() {
        PageRequest pageable = PageRequest.of(0, 5);
        Page<Job> emptyPage = Page.empty(pageable);

        when(jobRepository.findByDeletedFalse(pageable))
                .thenReturn(emptyPage);

        Page<Job> response = jobService.getActiveJobs(pageable);

        assertTrue(response.isEmpty());
        assertEquals(0, response.getTotalElements());
    }
}
