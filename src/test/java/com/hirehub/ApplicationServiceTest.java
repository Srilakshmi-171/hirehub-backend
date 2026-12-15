
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import com.hirehub.entity.Application;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.entity.Job;
import com.hirehub.entity.JobStatus;
import com.hirehub.entity.User;
import com.hirehub.exception.ApplicationNotFoundException;
import com.hirehub.exception.DuplicateApplicationException;
import com.hirehub.exception.JobNotFoundException;
import com.hirehub.exception.JobNotOpenException;
import com.hirehub.repository.ApplicationRepository;
import com.hirehub.repository.ApplicationStatusHistoryRepository;
import com.hirehub.repository.JobRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.ApplicationService;
import com.hirehub.service.EmailService;
import com.hirehub.service.JobService;
import com.hirehub.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

	@Mock
	private ApplicationRepository applicationRepository;

	@Mock
	private ApplicationStatusHistoryRepository historyRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private JobService jobService;

	@Mock
	private JobRepository jobRepository;

	@Mock
	private NotificationService notificationService;

	@Mock
	private EmailService emailService;

	@InjectMocks
	private ApplicationService applicationService;

	private User createCandidate() {
		User candidate = new User();
		candidate.setId(10L);
		candidate.setName("Test Candidate");
		candidate.setEmail("candidate@example.com");
		candidate.setRole("CANDIDATE");
		return candidate;
	}

	private User createRecruiter() {
		User recruiter = new User();
		recruiter.setId(20L);
		recruiter.setName("Test Recruiter");
		recruiter.setEmail("recruiter@example.com");
		recruiter.setRole("RECRUITER");
		return recruiter;
	}

	private Job createJob() {
		Job job = new Job();
		job.setId(100L);
		job.setTitle("Java Developer");
		job.setCompanyName("Test Company");
		job.setLocation("Hyderabad");
		job.setStatus(JobStatus.OPEN);
		job.setRecruiter(createRecruiter());
		return job;
	}

	private Application createApplication(ApplicationStatus status) {
		Application application = new Application();
		application.setId(200L);
		application.setCandidate(createCandidate());
		application.setJob(createJob());
		application.setStatus(status);
		return application;
	}

	private void mockSaveApplication() {
		when(applicationRepository.save(any(Application.class))).thenAnswer(invocation -> invocation.getArgument(0));
	}

	// --------------------------------------------------
	// 1. applyForJob()
	// --------------------------------------------------

	@Test
	void applyForJobSuccessfully() {
		Job job = createJob();
		User candidate = createCandidate();

		when(jobService.getJobById(100L)).thenReturn(job);
		when(userRepository.findById(10L)).thenReturn(Optional.of(candidate));
		when(applicationRepository.existsByCandidateIdAndJobId(10L, 100L)).thenReturn(false);
		mockSaveApplication();

		Application result = applicationService.applyForJob(100L, 10L);

		assertEquals(ApplicationStatus.APPLIED, result.getStatus());
		assertEquals(candidate, result.getCandidate());
		assertEquals(job, result.getJob());

		verify(applicationRepository).save(any(Application.class));
		verify(historyRepository).save(any());
		verify(notificationService).createNotification(eq(job.getRecruiter()), anyString(), eq("APPLICATION"));
		verify(emailService).sendHtmlEmail(eq(candidate.getEmail()), anyString(), anyString());
	}

	@Test
	void applyForJobWhenJobIsNotOpen() {
		Job job = createJob();
		job.setStatus(null);

		when(jobService.getJobById(100L)).thenReturn(job);

		assertThrows(JobNotOpenException.class, () -> applicationService.applyForJob(100L, 10L));

		verify(userRepository, never()).findById(anyLong());
		verify(applicationRepository, never()).save(any());
	}

	@Test
	void applyForJobWhenCandidateDoesNotExist() {
		when(jobService.getJobById(100L)).thenReturn(createJob());
		when(userRepository.findById(10L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> applicationService.applyForJob(100L, 10L));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void applyForJobWhenCandidateAlreadyApplied() {
		when(jobService.getJobById(100L)).thenReturn(createJob());
		when(userRepository.findById(10L)).thenReturn(Optional.of(createCandidate()));
		when(applicationRepository.existsByCandidateIdAndJobId(10L, 100L)).thenReturn(true);

		assertThrows(DuplicateApplicationException.class, () -> applicationService.applyForJob(100L, 10L));

		verify(applicationRepository, never()).save(any());
		verify(notificationService, never()).createNotification(any(), anyString(), anyString());
		verify(emailService, never()).sendHtmlEmail(anyString(), anyString(), anyString());
	}

	// --------------------------------------------------
	// 2. updateApplicationStatus()
	// --------------------------------------------------

	@Test
	void updateApplicationStatusSuccessfully() {
		Application application = createApplication(ApplicationStatus.APPLIED);
		mockSaveApplication();

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.updateApplicationStatus(200L, 20L, ApplicationStatus.SHORTLISTED);

		assertEquals(ApplicationStatus.SHORTLISTED, result.getStatus());

		verify(applicationRepository).save(application);
		verify(historyRepository).save(any());
		verify(notificationService).createNotification(eq(application.getCandidate()), anyString(),
				eq("STATUS_UPDATE"));
		verify(emailService).sendHtmlEmail(eq(application.getCandidate().getEmail()), anyString(), anyString());
	}

	@Test
	void updateApplicationStatusWhenApplicationDoesNotExist() {
		when(applicationRepository.findById(200L)).thenReturn(Optional.empty());

		assertThrows(ApplicationNotFoundException.class,
				() -> applicationService.updateApplicationStatus(200L, 20L, ApplicationStatus.SHORTLISTED));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void updateApplicationStatusWhenRecruiterDoesNotOwnJob() {
		Application application = createApplication(ApplicationStatus.APPLIED);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		assertThrows(AccessDeniedException.class,
				() -> applicationService.updateApplicationStatus(200L, 999L, ApplicationStatus.SHORTLISTED));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void updateApplicationStatusWhenNewStatusIsNull() {
		Application application = createApplication(ApplicationStatus.APPLIED);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		assertThrows(ResponseStatusException.class, () -> applicationService.updateApplicationStatus(200L, 20L, null));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void updateApplicationStatusWhenStatusIsUnchanged() {
		Application application = createApplication(ApplicationStatus.APPLIED);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.updateApplicationStatus(200L, 20L, ApplicationStatus.APPLIED);

		assertEquals(ApplicationStatus.APPLIED, result.getStatus());

		verify(applicationRepository, never()).save(any());
		verify(historyRepository, never()).save(any());
		verify(notificationService, never()).createNotification(any(), anyString(), anyString());
		verify(emailService, never()).sendHtmlEmail(anyString(), anyString(), anyString());
	}

	@Test
	void updateApplicationStatusWhenTransitionIsInvalid() {
		Application application = createApplication(ApplicationStatus.SELECTED);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		assertThrows(ResponseStatusException.class,
				() -> applicationService.updateApplicationStatus(200L, 20L, ApplicationStatus.APPLIED));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void updateApplicationStatusAllowsAppliedToInterview() {
		Application application = createApplication(ApplicationStatus.APPLIED);
		mockSaveApplication();

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.updateApplicationStatus(200L, 20L, ApplicationStatus.INTERVIEW);

		assertEquals(ApplicationStatus.INTERVIEW, result.getStatus());
	}

	@Test
	void updateApplicationStatusAllowsInterviewToSelected() {
		Application application = createApplication(ApplicationStatus.INTERVIEW);
		mockSaveApplication();

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.updateApplicationStatus(200L, 20L, ApplicationStatus.SELECTED);

		assertEquals(ApplicationStatus.SELECTED, result.getStatus());
	}

	// --------------------------------------------------
	// 3. getMyApplications()
	// --------------------------------------------------

	@Test
	void getMyApplicationsSuccessfully() {
		Application application = createApplication(ApplicationStatus.APPLIED);

		when(userRepository.findById(10L)).thenReturn(Optional.of(createCandidate()));

		when(applicationRepository.findByCandidateIdWithJob(10L)).thenReturn(List.of(application));

		var result = applicationService.getMyApplications(10L);

		assertEquals(1, result.size());
		assertEquals(200L, result.get(0).getApplicationId());
		assertEquals(100L, result.get(0).getJobId());
		assertEquals("Java Developer", result.get(0).getJobTitle());
		assertEquals("Test Company", result.get(0).getCompanyName());
		assertEquals("Hyderabad", result.get(0).getLocation());
		assertEquals(ApplicationStatus.APPLIED, result.get(0).getStatus());
	}

	@Test
	void getMyApplicationsWhenNoApplicationsExist() {
		when(userRepository.findById(10L)).thenReturn(Optional.of(createCandidate()));
		when(applicationRepository.findByCandidateIdWithJob(10L)).thenReturn(List.of());

		var result = applicationService.getMyApplications(10L);

		assertTrue(result.isEmpty());
	}

	// --------------------------------------------------
	// 4. withdrawApplication()
	// --------------------------------------------------

	@Test
	void withdrawApplicationSuccessfully() {
		Application application = createApplication(ApplicationStatus.APPLIED);
		mockSaveApplication();

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.withdrawApplication(200L, 10L);

		assertEquals(ApplicationStatus.WITHDRAWN, result.getStatus());

		verify(applicationRepository).save(application);
		verify(historyRepository).save(any());
		verify(notificationService).createNotification(eq(application.getJob().getRecruiter()), anyString(),
				eq("WITHDRAWAL"));
	}

	@Test
	void withdrawApplicationWhenApplicationDoesNotExist() {
		when(applicationRepository.findById(200L)).thenReturn(Optional.empty());

		assertThrows(ApplicationNotFoundException.class, () -> applicationService.withdrawApplication(200L, 10L));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void withdrawApplicationWhenCandidateDoesNotOwnApplication() {
		Application application = createApplication(ApplicationStatus.APPLIED);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		assertThrows(AccessDeniedException.class, () -> applicationService.withdrawApplication(200L, 999L));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void withdrawApplicationWhenStatusIsSelected() {
		Application application = createApplication(ApplicationStatus.SELECTED);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		assertThrows(ResponseStatusException.class, () -> applicationService.withdrawApplication(200L, 10L));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void withdrawApplicationWhenStatusIsRejected() {
		Application application = createApplication(ApplicationStatus.REJECTED);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		assertThrows(ResponseStatusException.class, () -> applicationService.withdrawApplication(200L, 10L));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void withdrawApplicationWhenAlreadyWithdrawn() {
		Application application = createApplication(ApplicationStatus.WITHDRAWN);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		assertThrows(ResponseStatusException.class, () -> applicationService.withdrawApplication(200L, 10L));

		verify(applicationRepository, never()).save(any());
	}

	// --------------------------------------------------
	// 5. getApplicantsForJob()
	// --------------------------------------------------

	@Test
	void getApplicantsForJobSuccessfully() {
		Job job = createJob();
		Application application = createApplication(ApplicationStatus.APPLIED);

		when(jobRepository.findById(100L)).thenReturn(Optional.of(job));

		when(applicationRepository.findByJobIdWithJob(100L)).thenReturn(List.of(application));

		var result = applicationService.getApplicantsForJob(100L, 20L);

		assertEquals(1, result.size());
		assertEquals(200L, result.get(0).getApplicationId());
		assertEquals("Java Developer", result.get(0).getJobTitle());
	}

	@Test
	void getApplicantsForJobWhenJobDoesNotExist() {
		when(jobRepository.findById(100L)).thenReturn(Optional.empty());

		assertThrows(JobNotFoundException.class, () -> applicationService.getApplicantsForJob(100L, 20L));

		verify(applicationRepository, never()).findByJobIdWithJob(anyLong());
	}

	@Test
	void getApplicantsForJobWhenRecruiterDoesNotOwnJob() {
		when(jobRepository.findById(100L)).thenReturn(Optional.of(createJob()));

		assertThrows(AccessDeniedException.class, () -> applicationService.getApplicantsForJob(100L, 999L));

		verify(applicationRepository, never()).findByJobIdWithJob(anyLong());
	}

	@Test
	void getApplicantsForJobWhenNoApplicantsExist() {
		when(jobRepository.findById(100L)).thenReturn(Optional.of(createJob()));

		when(applicationRepository.findByJobIdWithJob(100L)).thenReturn(List.of());

		var result = applicationService.getApplicantsForJob(100L, 20L);

		assertTrue(result.isEmpty());
	}

	// --------------------------------------------------
	// 6. getApplicationCountsByStatus()
	// --------------------------------------------------

	@Test
	void getApplicationCountsByStatusSuccessfully() {
		when(applicationRepository.countApplicationsByStatusForRecruiter(20L)).thenReturn(List.of(
				new Object[] { ApplicationStatus.APPLIED, 5L }, new Object[] { ApplicationStatus.SHORTLISTED, 3L },
				new Object[] { ApplicationStatus.INTERVIEW, 2L }));

		Map<ApplicationStatus, Long> result = applicationService.getApplicationCountsByStatus(20L);

		assertEquals(5L, result.get(ApplicationStatus.APPLIED));
		assertEquals(3L, result.get(ApplicationStatus.SHORTLISTED));
		assertEquals(2L, result.get(ApplicationStatus.INTERVIEW));
		assertEquals(0L, result.get(ApplicationStatus.SELECTED));
		assertEquals(0L, result.get(ApplicationStatus.REJECTED));
		assertEquals(0L, result.get(ApplicationStatus.WITHDRAWN));
	}

	@Test
	void getApplicationCountsByStatusWhenNoApplicationsExist() {
		when(applicationRepository.countApplicationsByStatusForRecruiter(20L)).thenReturn(List.of());

		Map<ApplicationStatus, Long> result = applicationService.getApplicationCountsByStatus(20L);

		for (ApplicationStatus status : ApplicationStatus.values()) {
			assertEquals(0L, result.get(status));
		}
	}

	// --------------------------------------------------
	// 7. markApplicationAsInterview()
	// --------------------------------------------------

	@Test
	void markApplicationAsInterviewSuccessfullyFromApplied() {
		Application application = createApplication(ApplicationStatus.APPLIED);
		mockSaveApplication();

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.markApplicationAsInterview(200L, 20L);

		assertEquals(ApplicationStatus.INTERVIEW, result.getStatus());

		verify(applicationRepository).save(application);
		verify(historyRepository).save(any());
		verify(notificationService).createNotification(eq(application.getCandidate()), anyString(),
				eq("STATUS_UPDATE"));
		verify(emailService).sendHtmlEmail(eq(application.getCandidate().getEmail()), anyString(), anyString());
	}

	@Test
	void markApplicationAsInterviewSuccessfullyFromShortlisted() {
		Application application = createApplication(ApplicationStatus.SHORTLISTED);
		mockSaveApplication();

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.markApplicationAsInterview(200L, 20L);

		assertEquals(ApplicationStatus.INTERVIEW, result.getStatus());
	}

	@Test
	void markApplicationAsInterviewWhenAlreadyInInterview() {
		Application application = createApplication(ApplicationStatus.INTERVIEW);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.markApplicationAsInterview(200L, 20L);

		assertEquals(ApplicationStatus.INTERVIEW, result.getStatus());

		verify(applicationRepository, never()).save(any());
		verify(historyRepository, never()).save(any());
		verify(notificationService, never()).createNotification(any(), anyString(), anyString());
		verify(emailService, never()).sendHtmlEmail(anyString(), anyString(), anyString());
	}

	@Test
	void markApplicationAsInterviewWhenApplicationDoesNotExist() {
		when(applicationRepository.findById(200L)).thenReturn(Optional.empty());

		assertThrows(ApplicationNotFoundException.class,
				() -> applicationService.markApplicationAsInterview(200L, 20L));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void markApplicationAsInterviewWhenRecruiterDoesNotOwnJob() {
		Application application = createApplication(ApplicationStatus.APPLIED);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		assertThrows(AccessDeniedException.class, () -> applicationService.markApplicationAsInterview(200L, 999L));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void markApplicationAsInterviewWhenCurrentStatusIsInvalid() {
		Application application = createApplication(ApplicationStatus.SELECTED);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		assertThrows(ResponseStatusException.class, () -> applicationService.markApplicationAsInterview(200L, 20L));

		verify(applicationRepository, never()).save(any());
	}

	@Test
	void updateApplicationStatusAllowsAppliedToRejected() {
		Application application = createApplication(ApplicationStatus.APPLIED);
		mockSaveApplication();

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.updateApplicationStatus(200L, 20L, ApplicationStatus.REJECTED);

		assertEquals(ApplicationStatus.REJECTED, result.getStatus());
		verify(applicationRepository).save(application);
	}

	@Test
	void updateApplicationStatusAllowsShortlistedToInterview() {
		Application application = createApplication(ApplicationStatus.SHORTLISTED);
		mockSaveApplication();

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.updateApplicationStatus(200L, 20L, ApplicationStatus.INTERVIEW);

		assertEquals(ApplicationStatus.INTERVIEW, result.getStatus());
		verify(applicationRepository).save(application);
	}

	@Test
	void updateApplicationStatusAllowsShortlistedToRejected() {
		Application application = createApplication(ApplicationStatus.SHORTLISTED);
		mockSaveApplication();

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.updateApplicationStatus(200L, 20L, ApplicationStatus.REJECTED);

		assertEquals(ApplicationStatus.REJECTED, result.getStatus());
		verify(applicationRepository).save(application);
	}

	@Test
	void updateApplicationStatusAllowsInterviewToRejected() {
		Application application = createApplication(ApplicationStatus.INTERVIEW);
		mockSaveApplication();

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		Application result = applicationService.updateApplicationStatus(200L, 20L, ApplicationStatus.REJECTED);

		assertEquals(ApplicationStatus.REJECTED, result.getStatus());
		verify(applicationRepository).save(application);
	}

	@Test
	void updateApplicationStatusRejectsAppliedToSelected() {
		assertInvalidApplicationStatusTransition(ApplicationStatus.APPLIED, ApplicationStatus.SELECTED);
	}

	@Test
	void updateApplicationStatusRejectsShortlistedToSelected() {
		assertInvalidApplicationStatusTransition(ApplicationStatus.SHORTLISTED, ApplicationStatus.SELECTED);
	}

	@Test
	void updateApplicationStatusRejectsInterviewToApplied() {
		assertInvalidApplicationStatusTransition(ApplicationStatus.INTERVIEW, ApplicationStatus.APPLIED);
	}

	@Test
	void updateApplicationStatusRejectsRejectedToApplied() {
		assertInvalidApplicationStatusTransition(ApplicationStatus.REJECTED, ApplicationStatus.APPLIED);
	}

	@Test
	void updateApplicationStatusRejectsWithdrawnToApplied() {
		assertInvalidApplicationStatusTransition(ApplicationStatus.WITHDRAWN, ApplicationStatus.APPLIED);
	}

	private void assertInvalidApplicationStatusTransition(ApplicationStatus currentStatus,
			ApplicationStatus newStatus) {

		Application application = createApplication(currentStatus);

		when(applicationRepository.findById(200L)).thenReturn(Optional.of(application));

		assertThrows(ResponseStatusException.class,
				() -> applicationService.updateApplicationStatus(200L, 20L, newStatus));

		verify(applicationRepository, never()).save(any());
		verify(historyRepository, never()).save(any());
		verify(notificationService, never()).createNotification(any(), anyString(), anyString());
		verify(emailService, never()).sendHtmlEmail(anyString(), anyString(), anyString());
	}

}
