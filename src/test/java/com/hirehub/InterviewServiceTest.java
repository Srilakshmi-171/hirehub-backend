package com.hirehub;
import com.hirehub.dto.ScheduleInterviewRequest;
import com.hirehub.entity.InterviewMode;
import com.hirehub.repository.InterviewRepository;
import com.hirehub.repository.ApplicationRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.InterviewService;
import com.hirehub.service.NotificationService;
import com.hirehub.service.EmailService;
import com.hirehub.service.ApplicationService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.hirehub.dto.CompleteInterviewRequest;
import com.hirehub.dto.InterviewFeedbackResponse;
import com.hirehub.dto.InterviewResponse;
import com.hirehub.dto.RescheduleDecisionRequest;
import com.hirehub.dto.RescheduleInterviewRequest;
import com.hirehub.entity.Application;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.entity.Interview;
import com.hirehub.entity.InterviewResult;
import com.hirehub.entity.InterviewStatus;
import com.hirehub.entity.Job;
import com.hirehub.entity.User;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    @Mock
    private InterviewRepository interviewRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private EmailService emailService;

    @Mock
    private ApplicationService applicationService;
    @InjectMocks
    private InterviewService interviewService;
    private Interview createInterview(ApplicationStatus applicationStatus) {
        User recruiter = new User();
        recruiter.setId(302L);

        Job job = new Job();
        job.setRecruiter(recruiter);

        User candidate = new User();
        candidate.setId(752L);

        Application application = new Application();
        application.setJob(job);
        application.setCandidate(candidate);
        application.setStatus(applicationStatus);

        Interview interview = new Interview();
        interview.setId(10L);
        interview.setApplication(application);
        interview.setStatus(InterviewStatus.ACCEPTED);
        interview.setScheduledAt(
                java.time.LocalDateTime.now().minusHours(1));

        return interview;
    }
    @Test
    void completeInterview_shouldRejectRejectedApplication() {

        Interview interview = createInterview(ApplicationStatus.REJECTED);

        when(interviewRepository.findById(10L))
                .thenReturn(java.util.Optional.of(interview));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interviewService.completeInterview(10L, 302L, null)
        );

        assertEquals(400, exception.getStatusCode().value());
        assertEquals(
                "Cannot complete an interview for a rejected or withdrawn application",
                exception.getReason()
        );

        verify(interviewRepository, never()).save(any(Interview.class));
        verifyNoInteractions(notificationService);
    }

    @Test
    void completeInterview_shouldRejectWithdrawnApplication() {

        Interview interview = createInterview(ApplicationStatus.WITHDRAWN);

        when(interviewRepository.findById(10L))
                .thenReturn(java.util.Optional.of(interview));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> interviewService.completeInterview(10L, 302L, null)
        );

        assertEquals(400, exception.getStatusCode().value());
        assertEquals(
                "Cannot complete an interview for a rejected or withdrawn application",
                exception.getReason()
        );

        verify(interviewRepository, never()).save(any(Interview.class));
        verifyNoInteractions(notificationService);
    }
    
	
	@Test
	void completeInterview_shouldCompleteSuccessfully() {
	
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	
	    when(interviewRepository.findById(10L))
	            .thenReturn(java.util.Optional.of(interview));
	
	    when(interviewRepository.save(any(Interview.class)))
	            .thenAnswer(invocation -> invocation.getArgument(0));
	
	    CompleteInterviewRequest request = new CompleteInterviewRequest();
	    request.setRecruiterFeedback("Excellent technical knowledge");
	    request.setResult(InterviewResult.PASSED);
	
	    InterviewResponse response = interviewService.completeInterview(
	            10L, 302L, request
	    );
	
	    // Verify interview status and result
	    assertEquals(InterviewStatus.COMPLETED, interview.getStatus());
	    assertEquals(InterviewResult.PASSED, interview.getResult());
	    assertEquals("Excellent technical knowledge",
	            interview.getRecruiterFeedback());
	
	    // Verify response
	    assertNotNull(response);
	    assertEquals(10L, response.getId());
	    assertEquals(InterviewStatus.COMPLETED, response.getStatus());
	    assertEquals(InterviewResult.PASSED, response.getResult());
	
	    // Verify repository and notification
	    verify(interviewRepository).save(interview);
	    verify(notificationService).createNotification(
	            eq(interview.getApplication().getCandidate()),
	            contains("PASSED"),
	            eq("INTERVIEW")
	    );
	}
	
		
	
	@Test
	void completeInterview_shouldRejectUnauthorizedRecruiter() {
	
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	
	    when(interviewRepository.findById(10L))
	            .thenReturn(java.util.Optional.of(interview));
	
	    CompleteInterviewRequest request = new CompleteInterviewRequest();
	    request.setRecruiterFeedback("Good performance");
	    request.setResult(InterviewResult.PASSED);
	
	    assertThrows(
	            org.springframework.security.access.AccessDeniedException.class,
	            () -> interviewService.completeInterview(10L, 999L, request)
	    );
	
	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void completeInterview_shouldRejectFutureScheduledInterview() {

	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);

	    interview.setScheduledAt(
	            java.time.LocalDateTime.now().plusDays(1)
	    );

	    when(interviewRepository.findById(10L))
	            .thenReturn(java.util.Optional.of(interview));

	    CompleteInterviewRequest request = new CompleteInterviewRequest();
	    request.setRecruiterFeedback("Good performance");
	    request.setResult(InterviewResult.PASSED);

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.completeInterview(10L, 302L, request)
	    );

	    assertEquals(400, exception.getStatusCode().value());
	    assertEquals(
	            "An interview cannot be completed before its scheduled time",
	            exception.getReason()
	    );

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void completeInterview_shouldRejectScheduledInterview() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.SCHEDULED);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    CompleteInterviewRequest request = new CompleteInterviewRequest();
	    request.setRecruiterFeedback("Good performance");
	    request.setResult(InterviewResult.PASSED);

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.completeInterview(10L, 302L, request)
	    );

	    assertEquals(400, exception.getStatusCode().value());
	    assertEquals(
	            "Only accepted interviews can be completed",
	            exception.getReason()
	    );

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verify(notificationService, never()).createNotification(any(), any(), any());
	}
	
	@Test
	void cancelInterview_shouldCancelSuccessfully() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setInterviewTitle("Java Technical Round");

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    InterviewResponse response =
	            interviewService.cancelInterview(10L, 302L);

	    assertEquals(InterviewStatus.CANCELLED, interview.getStatus());
	    assertEquals(InterviewStatus.CANCELLED, response.getStatus());

	    verify(interviewRepository).save(interview);

	    verify(notificationService).createNotification(
	            interview.getApplication().getCandidate(),
	            "Your interview Java Technical Round has been cancelled by the recruiter.",
	            "INTERVIEW"
	    );
	}
	
	@Test
	void cancelInterview_shouldRejectUnauthorizedRecruiter() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    assertThrows(
	            org.springframework.security.access.AccessDeniedException.class,
	            () -> interviewService.cancelInterview(10L, 999L)
	    );

	    assertEquals(InterviewStatus.ACCEPTED, interview.getStatus());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verify(notificationService, never()).createNotification(any(), any(), any());
	}
	
	@Test
	void cancelInterview_shouldRejectCompletedInterview() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.COMPLETED);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.cancelInterview(10L, 302L)
	    );

	    assertEquals(400, exception.getStatusCode().value());
	    assertEquals(
	            "Cancelled or completed interviews cannot be cancelled",
	            exception.getReason()
	    );

	    assertEquals(InterviewStatus.COMPLETED, interview.getStatus());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verify(notificationService, never()).createNotification(any(), any(), any());
	}
	
	@Test
	void cancelInterview_shouldRejectAlreadyCancelledInterview() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.CANCELLED);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.cancelInterview(10L, 302L)
	    );

	    assertEquals(400, exception.getStatusCode().value());
	    assertEquals(
	            "Cancelled or completed interviews cannot be cancelled",
	            exception.getReason()
	    );

	    assertEquals(InterviewStatus.CANCELLED, interview.getStatus());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verify(notificationService, never()).createNotification(any(), any(), any());
	}
	
	@Test
	void cancelInterview_shouldRejectWhenInterviewNotFound() {
	    when(interviewRepository.findById(999L))
	            .thenReturn(Optional.empty());

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.cancelInterview(999L, 302L)
	    );

	    assertEquals(404, exception.getStatusCode().value());
	    assertEquals("Interview not found", exception.getReason());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void respondToInterview_shouldAcceptSuccessfully() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.SCHEDULED);

	    interview.getApplication().getCandidate().setName("Candidate One");

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));
	    when(interviewRepository.save(any(Interview.class)))
	            .thenAnswer(invocation -> invocation.getArgument(0));

	    InterviewResponse response = interviewService.respondToInterview(
	            10L, 752L, InterviewStatus.ACCEPTED
	    );

	    assertEquals(InterviewStatus.ACCEPTED, interview.getStatus());
	    assertEquals(InterviewStatus.ACCEPTED, response.getStatus());

	    verify(interviewRepository).save(interview);

	    verify(notificationService).createNotification(
	            interview.getApplication().getJob().getRecruiter(),
	            "Candidate Candidate One has accepted the interview: " + interview.getInterviewTitle(),
	            "INTERVIEW"
	    );
	}
	
	@Test
	void respondToInterview_shouldRejectSuccessfully() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.SCHEDULED);
	    interview.getApplication().getCandidate().setName("Candidate One");

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));
	    when(interviewRepository.save(any(Interview.class)))
	            .thenAnswer(invocation -> invocation.getArgument(0));

	    InterviewResponse response = interviewService.respondToInterview(
	            10L, 752L, InterviewStatus.REJECTED
	    );

	    assertEquals(InterviewStatus.REJECTED, interview.getStatus());
	    assertEquals(InterviewStatus.REJECTED, response.getStatus());

	    verify(interviewRepository).save(interview);

	    verify(notificationService).createNotification(
	            interview.getApplication().getJob().getRecruiter(),
	            "Candidate Candidate One has rejected the interview: " + interview.getInterviewTitle(),
	            "INTERVIEW"
	    );
	}
	
	@Test
	void respondToInterview_shouldRejectUnauthorizedCandidate() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.SCHEDULED);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    assertThrows(
	            org.springframework.security.access.AccessDeniedException.class,
	            () -> interviewService.respondToInterview(
	                    10L, 999L, InterviewStatus.ACCEPTED
	            )
	    );

	    assertEquals(InterviewStatus.SCHEDULED, interview.getStatus());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}

	@Test
	void respondToInterview_shouldRejectInvalidResponseStatus() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.SCHEDULED);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    IllegalArgumentException exception = assertThrows(
	            IllegalArgumentException.class,
	            () -> interviewService.respondToInterview(
	                    10L, 752L, InterviewStatus.CANCELLED
	            )
	    );

	    assertEquals("Response must be ACCEPTED or REJECTED", exception.getMessage());

	    assertEquals(InterviewStatus.SCHEDULED, interview.getStatus());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void respondToInterview_shouldRejectWhenInterviewIsNotScheduled() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.ACCEPTED);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.respondToInterview(
	                    10L, 752L, InterviewStatus.REJECTED
	            )
	    );

	    assertEquals(409, exception.getStatusCode().value());
	    assertEquals(
	            "This interview cannot be responded to in its current status",
	            exception.getReason()
	    );

	    assertEquals(InterviewStatus.ACCEPTED, interview.getStatus());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void respondToInterview_shouldRejectWhenInterviewNotFound() {
	    when(interviewRepository.findById(999L))
	            .thenReturn(Optional.empty());

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.respondToInterview(
	                    999L, 752L, InterviewStatus.ACCEPTED
	            )
	    );

	    assertEquals(404, exception.getStatusCode().value());
	    assertEquals("Interview not found with ID: 999", exception.getReason());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void requestReschedule_shouldWorkSuccessfully() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.ACCEPTED);
	    interview.getApplication().getCandidate().setName("Candidate One");

	    LocalDateTime newTime = LocalDateTime.now().plusDays(3);

	    RescheduleInterviewRequest request = new RescheduleInterviewRequest();
	    request.setRequestedNewTime(newTime);
	    request.setRescheduleReason("I have another commitment");

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));
	    when(interviewRepository.save(any(Interview.class)))
	            .thenAnswer(invocation -> invocation.getArgument(0));

	    InterviewResponse response =
	            interviewService.requestReschedule(10L, 752L, request);

	    assertEquals(InterviewStatus.RESCHEDULE_REQUESTED, interview.getStatus());
	    assertEquals(InterviewStatus.ACCEPTED, interview.getStatusBeforeReschedule());
	    assertEquals(newTime, interview.getRequestedNewTime());
	    assertEquals("I have another commitment", interview.getRescheduleReason());

	    assertEquals(InterviewStatus.RESCHEDULE_REQUESTED, response.getStatus());

	    verify(interviewRepository).save(interview);

	    verify(notificationService).createNotification(
	            interview.getApplication().getJob().getRecruiter(),
	            "Candidate Candidate One requested to reschedule the interview: "
	                    + interview.getInterviewTitle(),
	            "INTERVIEW"
	    );
	}
	@Test
	void requestReschedule_shouldWorkForScheduledInterview() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.SCHEDULED);

	    LocalDateTime newTime = LocalDateTime.now().plusDays(2);

	    RescheduleInterviewRequest request = new RescheduleInterviewRequest();
	    request.setRequestedNewTime(newTime);
	    request.setRescheduleReason("Personal commitment");

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));
	    when(interviewRepository.save(any(Interview.class)))
	            .thenAnswer(invocation -> invocation.getArgument(0));

	    InterviewResponse response =
	            interviewService.requestReschedule(10L, 752L, request);

	    assertEquals(InterviewStatus.RESCHEDULE_REQUESTED, interview.getStatus());
	    assertEquals(InterviewStatus.SCHEDULED, interview.getStatusBeforeReschedule());
	    assertEquals(newTime, interview.getRequestedNewTime());
	    assertEquals(InterviewStatus.RESCHEDULE_REQUESTED, response.getStatus());

	    verify(interviewRepository).save(interview);
	    verify(notificationService).createNotification(
	            interview.getApplication().getJob().getRecruiter(),
	            "Candidate " + interview.getApplication().getCandidate().getName()
	                    + " requested to reschedule the interview: " + interview.getInterviewTitle(),
	            "INTERVIEW"
	    );
	}
	
	@Test
	void requestReschedule_shouldRejectUnauthorizedCandidate() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.SCHEDULED);

	    RescheduleInterviewRequest request = new RescheduleInterviewRequest();
	    request.setRequestedNewTime(LocalDateTime.now().plusDays(2));
	    request.setRescheduleReason("Personal commitment");

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    assertThrows(
	            org.springframework.security.access.AccessDeniedException.class,
	            () -> interviewService.requestReschedule(10L, 999L, request)
	    );

	    assertEquals(InterviewStatus.SCHEDULED, interview.getStatus());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void requestReschedule_shouldRejectCompletedInterview() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.COMPLETED);

	    RescheduleInterviewRequest request = new RescheduleInterviewRequest();
	    request.setRequestedNewTime(LocalDateTime.now().plusDays(2));
	    request.setRescheduleReason("Personal commitment");

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.requestReschedule(10L, 752L, request)
	    );

	    assertEquals(409, exception.getStatusCode().value());
	    assertEquals(
	            "Rescheduling cannot be requested in the current interview status",
	            exception.getReason()
	    );

	    assertEquals(InterviewStatus.COMPLETED, interview.getStatus());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void requestReschedule_shouldRejectWhenInterviewNotFound() {
	    RescheduleInterviewRequest request = new RescheduleInterviewRequest();
	    request.setRequestedNewTime(LocalDateTime.now().plusDays(2));
	    request.setRescheduleReason("Personal commitment");

	    when(interviewRepository.findById(999L))
	            .thenReturn(Optional.empty());

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.requestReschedule(999L, 752L, request)
	    );

	    assertEquals(404, exception.getStatusCode().value());
	    assertEquals("Interview not found with ID: 999", exception.getReason());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void decideReschedule_shouldApproveSuccessfully() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);

	    LocalDateTime originalTime = LocalDateTime.now().plusDays(1);
	    LocalDateTime requestedTime = LocalDateTime.now().plusDays(4);

	    interview.setScheduledAt(originalTime);
	    interview.setStatus(InterviewStatus.RESCHEDULE_REQUESTED);
	    interview.setStatusBeforeReschedule(InterviewStatus.ACCEPTED);
	    interview.setRequestedNewTime(requestedTime);
	    interview.setRescheduleReason("Personal commitment");

	    RescheduleDecisionRequest request = new RescheduleDecisionRequest();
	    request.setApproved(true);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));
	    when(interviewRepository.save(any(Interview.class)))
	            .thenAnswer(invocation -> invocation.getArgument(0));

	    InterviewResponse response =
	            interviewService.decideReschedule(10L, 302L, request);

	    assertEquals(requestedTime, interview.getScheduledAt());
	    assertEquals(InterviewStatus.ACCEPTED, interview.getStatus());
	    assertNull(interview.getStatusBeforeReschedule());
	    assertNull(interview.getRequestedNewTime());
	    assertNull(interview.getRescheduleReason());

	    assertEquals(InterviewStatus.ACCEPTED, response.getStatus());

	    verify(interviewRepository).save(interview);
	    verify(notificationService).createNotification(
	            interview.getApplication().getCandidate(),
	            "Your rescheduling request for " + interview.getInterviewTitle()
	                    + " has been approved. The new interview time is " + requestedTime,
	            "INTERVIEW"
	    );
	}
	
	@Test
	void decideReschedule_shouldRejectSuccessfully() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);

	    LocalDateTime originalTime = LocalDateTime.now().plusDays(1);
	    LocalDateTime requestedTime = LocalDateTime.now().plusDays(4);

	    interview.setScheduledAt(originalTime);
	    interview.setStatus(InterviewStatus.RESCHEDULE_REQUESTED);
	    interview.setStatusBeforeReschedule(InterviewStatus.SCHEDULED);
	    interview.setRequestedNewTime(requestedTime);
	    interview.setRescheduleReason("Personal commitment");

	    RescheduleDecisionRequest request = new RescheduleDecisionRequest();
	    request.setApproved(false);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));
	    when(interviewRepository.save(any(Interview.class)))
	            .thenAnswer(invocation -> invocation.getArgument(0));

	    InterviewResponse response =
	            interviewService.decideReschedule(10L, 302L, request);

	    assertEquals(originalTime, interview.getScheduledAt());
	    assertEquals(InterviewStatus.SCHEDULED, interview.getStatus());
	    assertNull(interview.getStatusBeforeReschedule());
	    assertNull(interview.getRequestedNewTime());
	    assertNull(interview.getRescheduleReason());

	    assertEquals(InterviewStatus.SCHEDULED, response.getStatus());

	    verify(interviewRepository).save(interview);
	    verify(notificationService).createNotification(
	            interview.getApplication().getCandidate(),
	            "Your rescheduling request for " + interview.getInterviewTitle()
	                    + " has been rejected. The original interview schedule remains unchanged.",
	            "INTERVIEW"
	    );
	}
	
	@Test
	void decideReschedule_shouldRejectUnauthorizedRecruiter() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);

	    LocalDateTime originalTime = LocalDateTime.now().plusDays(1);
	    LocalDateTime requestedTime = LocalDateTime.now().plusDays(4);

	    interview.setScheduledAt(originalTime);
	    interview.setStatus(InterviewStatus.RESCHEDULE_REQUESTED);
	    interview.setStatusBeforeReschedule(InterviewStatus.ACCEPTED);
	    interview.setRequestedNewTime(requestedTime);

	    RescheduleDecisionRequest request = new RescheduleDecisionRequest();
	    request.setApproved(true);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    assertThrows(
	            org.springframework.security.access.AccessDeniedException.class,
	            () -> interviewService.decideReschedule(10L, 999L, request)
	    );

	    assertEquals(InterviewStatus.RESCHEDULE_REQUESTED, interview.getStatus());
	    assertEquals(originalTime, interview.getScheduledAt());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void decideReschedule_shouldRejectWhenNoPendingRequest() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.ACCEPTED);

	    RescheduleDecisionRequest request = new RescheduleDecisionRequest();
	    request.setApproved(true);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.decideReschedule(10L, 302L, request)
	    );

	    assertEquals(409, exception.getStatusCode().value());
	    assertEquals(
	            "There is no pending rescheduling request",
	            exception.getReason()
	    );

	    assertEquals(InterviewStatus.ACCEPTED, interview.getStatus());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void decideReschedule_shouldRejectWhenInterviewNotFound() {
	    RescheduleDecisionRequest request = new RescheduleDecisionRequest();
	    request.setApproved(true);

	    when(interviewRepository.findById(999L))
	            .thenReturn(Optional.empty());

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.decideReschedule(999L, 302L, request)
	    );

	    assertEquals(404, exception.getStatusCode().value());
	    assertEquals("Interview not found with ID: 999", exception.getReason());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService);
	}
	
	@Test
	void decideReschedule_shouldRestoreScheduledWhenPreviousStatusIsNull() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);

	    LocalDateTime originalTime = LocalDateTime.now().plusDays(1);
	    LocalDateTime requestedTime = LocalDateTime.now().plusDays(3);

	    interview.setScheduledAt(originalTime);
	    interview.setStatus(InterviewStatus.RESCHEDULE_REQUESTED);
	    interview.setStatusBeforeReschedule(null);
	    interview.setRequestedNewTime(requestedTime);

	    RescheduleDecisionRequest request = new RescheduleDecisionRequest();
	    request.setApproved(true);

	    when(interviewRepository.findById(10L))
	            .thenReturn(Optional.of(interview));
	    when(interviewRepository.save(any(Interview.class)))
	            .thenAnswer(invocation -> invocation.getArgument(0));

	    InterviewResponse response =
	            interviewService.decideReschedule(10L, 302L, request);

	    assertEquals(requestedTime, interview.getScheduledAt());
	    assertEquals(InterviewStatus.SCHEDULED, interview.getStatus());
	    assertNull(interview.getStatusBeforeReschedule());
	    assertNull(interview.getRequestedNewTime());

	    assertEquals(InterviewStatus.SCHEDULED, response.getStatus());

	    verify(interviewRepository).save(interview);
	    verify(notificationService).createNotification(
	            interview.getApplication().getCandidate(),
	            "Your rescheduling request for " + interview.getInterviewTitle()
	                    + " has been approved. The new interview time is " + requestedTime,
	            "INTERVIEW"
	    );
	}
	
	@Test
	void scheduleInterview_shouldScheduleOnlineInterviewSuccessfully() {

	    Application application = createInterview(ApplicationStatus.APPLIED).getApplication();

	    application.getCandidate().setName("Candidate One");
	    application.getCandidate().setEmail("candidate@example.com");
	    application.getJob().setTitle("Java Backend Developer");

	    ScheduleInterviewRequest request = new ScheduleInterviewRequest();
	    request.setRoundNumber(1);
	    request.setInterviewTitle("Java Technical Round");
	    request.setScheduledAt(LocalDateTime.now().plusDays(2));
	    request.setMode(InterviewMode.ONLINE);
	    request.setMeetingLink("https://meet.google.com/abc-defg-hij");
	    request.setInstructions("Join 10 minutes early");

	    when(applicationRepository.findById(1L))
	            .thenReturn(Optional.of(application));

	    when(interviewRepository.existsByApplicationIdAndRoundNumber(1L, 1))
	            .thenReturn(false);

	    when(interviewRepository.save(any(Interview.class)))
	            .thenAnswer(invocation -> {
	                Interview interview = invocation.getArgument(0);
	                interview.setId(20L);
	                return interview;
	            });

	    InterviewResponse response =
	            interviewService.scheduleInterview(1L, 302L, request);

	    assertNotNull(response);
	    assertEquals(20L, response.getId());
	    assertEquals(1, response.getRoundNumber());
	    assertEquals("Java Technical Round", response.getInterviewTitle());
	    assertEquals(InterviewMode.ONLINE, response.getMode());
	    assertEquals(InterviewStatus.SCHEDULED, response.getStatus());
	    assertEquals("https://meet.google.com/abc-defg-hij", response.getMeetingLink());

	    verify(applicationService).markApplicationAsInterview(1L, 302L);
	    verify(interviewRepository).save(any(Interview.class));

	    verify(notificationService).createNotification(
	            eq(application.getCandidate()),
	            contains("Java Technical Round"),
	            eq("INTERVIEW")
	    );

	    verify(emailService).sendHtmlEmail(
	            eq("candidate@example.com"),
	            eq("Interview Scheduled - Java Technical Round"),
	            anyString()
	    );
	}
	
	@Test
	void scheduleInterview_shouldScheduleOfflineInterviewSuccessfully() {
	    Application application = createInterview(ApplicationStatus.SHORTLISTED).getApplication();
	    application.getCandidate().setName("Candidate One");
	    application.getCandidate().setEmail("candidate@example.com");
	    application.getJob().setTitle("Java Backend Developer");

	    ScheduleInterviewRequest request = new ScheduleInterviewRequest();
	    request.setRoundNumber(2);
	    request.setInterviewTitle("Final Technical Round");
	    request.setScheduledAt(LocalDateTime.now().plusDays(3));
	    request.setMode(InterviewMode.OFFLINE);
	    request.setVenueName("Company Office");
	    request.setVenueAddress("Hyderabad, Telangana");
	    request.setInstructions("Bring your resume");

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
	    when(interviewRepository.existsByApplicationIdAndRoundNumber(1L, 2)).thenReturn(false);
	    when(interviewRepository.save(any(Interview.class))).thenAnswer(invocation -> {
	        Interview interview = invocation.getArgument(0);
	        interview.setId(21L);
	        return interview;
	    });

	    InterviewResponse response = interviewService.scheduleInterview(1L, 302L, request);

	    assertNotNull(response);
	    assertEquals(21L, response.getId());
	    assertEquals(2, response.getRoundNumber());
	    assertEquals(InterviewMode.OFFLINE, response.getMode());
	    assertEquals("Company Office", response.getVenueName());
	    assertEquals("Hyderabad, Telangana", response.getVenueAddress());
	    assertEquals(InterviewStatus.SCHEDULED, response.getStatus());

	    verify(applicationService).markApplicationAsInterview(1L, 302L);
	    verify(interviewRepository).save(any(Interview.class));
	    verify(notificationService).createNotification(eq(application.getCandidate()),
	            contains("Final Technical Round"), eq("INTERVIEW"));
	    verify(emailService).sendHtmlEmail(eq("candidate@example.com"),
	            eq("Interview Scheduled - Final Technical Round"), anyString());
	}

	@Test
	void scheduleInterview_shouldRejectWhenApplicationNotFound() {
	    ScheduleInterviewRequest request = new ScheduleInterviewRequest();

	    when(applicationRepository.findById(1L)).thenReturn(Optional.empty());

	    assertThrows(
	            com.hirehub.exception.ApplicationNotFoundException.class,
	            () -> interviewService.scheduleInterview(1L, 302L, request)
	    );

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService, emailService);
	}

	@Test
	void scheduleInterview_shouldRejectUnauthorizedRecruiter() {
	    Application application = createInterview(ApplicationStatus.APPLIED).getApplication();
	    ScheduleInterviewRequest request = new ScheduleInterviewRequest();

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));

	    assertThrows(
	            org.springframework.security.access.AccessDeniedException.class,
	            () -> interviewService.scheduleInterview(1L, 999L, request)
	    );

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService, emailService);
	}

	@Test
	void scheduleInterview_shouldRejectRejectedApplication() {
	    Application application = createInterview(ApplicationStatus.REJECTED).getApplication();
	    ScheduleInterviewRequest request = new ScheduleInterviewRequest();

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.scheduleInterview(1L, 302L, request)
	    );

	    assertEquals(409, exception.getStatusCode().value());
	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService, emailService);
	}

	@Test
	void scheduleInterview_shouldRejectWithdrawnApplication() {
	    Application application = createInterview(ApplicationStatus.WITHDRAWN).getApplication();
	    ScheduleInterviewRequest request = new ScheduleInterviewRequest();

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.scheduleInterview(1L, 302L, request)
	    );

	    assertEquals(409, exception.getStatusCode().value());
	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService, emailService);
	}

	@Test
	void scheduleInterview_shouldRejectDuplicateRound() {
	    Application application = createInterview(ApplicationStatus.APPLIED).getApplication();

	    ScheduleInterviewRequest request = new ScheduleInterviewRequest();
	    request.setRoundNumber(1);

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
	    when(interviewRepository.existsByApplicationIdAndRoundNumber(1L, 1)).thenReturn(true);

	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> interviewService.scheduleInterview(1L, 302L, request)
	    );

	    assertEquals(409, exception.getStatusCode().value());
	    assertEquals("This interview round already exists", exception.getReason());

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService, emailService);
	}

	@Test
	void scheduleInterview_shouldRejectMissingMode() {
	    Application application = createInterview(ApplicationStatus.APPLIED).getApplication();

	    ScheduleInterviewRequest request = new ScheduleInterviewRequest();
	    request.setRoundNumber(1);

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
	    when(interviewRepository.existsByApplicationIdAndRoundNumber(1L, 1)).thenReturn(false);

	    assertThrows(
	            IllegalArgumentException.class,
	            () -> interviewService.scheduleInterview(1L, 302L, request)
	    );

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService, emailService);
	}

	@Test
	void scheduleInterview_shouldRejectMissingOnlineMeetingLink() {
	    Application application = createInterview(ApplicationStatus.APPLIED).getApplication();

	    ScheduleInterviewRequest request = new ScheduleInterviewRequest();
	    request.setRoundNumber(1);
	    request.setMode(InterviewMode.ONLINE);
	    request.setMeetingLink(" ");

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
	    when(interviewRepository.existsByApplicationIdAndRoundNumber(1L, 1)).thenReturn(false);

	    assertThrows(
	            IllegalArgumentException.class,
	            () -> interviewService.scheduleInterview(1L, 302L, request)
	    );

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService, emailService);
	}

	@Test
	void scheduleInterview_shouldRejectMissingOfflineVenueDetails() {
	    Application application = createInterview(ApplicationStatus.APPLIED).getApplication();

	    ScheduleInterviewRequest request = new ScheduleInterviewRequest();
	    request.setRoundNumber(1);
	    request.setMode(InterviewMode.OFFLINE);
	    request.setVenueName("Company Office");

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
	    when(interviewRepository.existsByApplicationIdAndRoundNumber(1L, 1)).thenReturn(false);

	    assertThrows(
	            IllegalArgumentException.class,
	            () -> interviewService.scheduleInterview(1L, 302L, request)
	    );

	    verify(interviewRepository, never()).save(any(Interview.class));
	    verifyNoInteractions(notificationService, emailService);
	}
	
	@Test
	void getInterviewsForApplication_shouldReturnInterviewsForCandidate() {
	    Interview interview = createInterview(ApplicationStatus.APPLIED);
	    Application application = interview.getApplication();

	    application.setId(1L);
	    application.getCandidate().setName("Candidate One");
	    application.getJob().getRecruiter().setName("Recruiter One");

	    interview.setRoundNumber(1);
	    interview.setInterviewTitle("Java Technical Round");

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
	    when(interviewRepository.findByApplicationIdOrderByRoundNumberAsc(1L))
	            .thenReturn(List.of(interview));

	    List<InterviewResponse> responses =
	            interviewService.getInterviewsForApplication(1L, 752L);

	    assertEquals(1, responses.size());
	    assertEquals(10L, responses.get(0).getId());
	    assertEquals(1L, responses.get(0).getApplicationId());
	    assertEquals("Candidate One", responses.get(0).getCandidateName());
	    assertEquals("Recruiter One", responses.get(0).getRecruiterName());
	    assertEquals("Java Technical Round", responses.get(0).getInterviewTitle());
	}

	@Test
	void getInterviewsForApplication_shouldAllowRecruiterToViewInterviews() {
	    Interview interview = createInterview(ApplicationStatus.APPLIED);
	    Application application = interview.getApplication();

	    application.setId(1L);

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
	    when(interviewRepository.findByApplicationIdOrderByRoundNumberAsc(1L))
	            .thenReturn(List.of(interview));

	    List<InterviewResponse> responses =
	            interviewService.getInterviewsForApplication(1L, 302L);

	    assertEquals(1, responses.size());
	    verify(interviewRepository).findByApplicationIdOrderByRoundNumberAsc(1L);
	}

	@Test
	void getInterviewsForApplication_shouldRejectUnauthorizedUser() {
	    Interview interview = createInterview(ApplicationStatus.APPLIED);
	    Application application = interview.getApplication();

	    when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));

	    assertThrows(org.springframework.security.access.AccessDeniedException.class,
	            () -> interviewService.getInterviewsForApplication(1L, 999L));

	    verify(interviewRepository, never())
	            .findByApplicationIdOrderByRoundNumberAsc(anyLong());
	}

	@Test
	void getInterviewsForApplication_shouldRejectWhenApplicationNotFound() {
	    when(applicationRepository.findById(1L)).thenReturn(Optional.empty());

	    assertThrows(com.hirehub.exception.ApplicationNotFoundException.class,
	            () -> interviewService.getInterviewsForApplication(1L, 752L));

	    verify(interviewRepository, never())
	            .findByApplicationIdOrderByRoundNumberAsc(anyLong());
	}
	
	@Test
	void getInterviewFeedback_shouldReturnFeedbackForRecruiter() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    Application application = interview.getApplication();

	    application.setId(1L);
	    interview.setRecruiterFeedback("Strong Java and Spring Boot knowledge");
	    interview.setResult(InterviewResult.PASSED);
	    interview.setStatus(InterviewStatus.COMPLETED);
	    interview.setInterviewTitle("Java Technical Round");

	    when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

	    InterviewFeedbackResponse response =
	            interviewService.getInterviewFeedback(10L, 302L);

	    assertNotNull(response);
	    assertEquals(10L, response.getInterviewId());
	    assertEquals(1L, response.getApplicationId());
	    assertEquals("Java Technical Round", response.getInterviewTitle());
	    assertEquals("Strong Java and Spring Boot knowledge",
	            response.getRecruiterFeedback());
	    assertEquals(InterviewResult.PASSED, response.getResult());
	    assertEquals(InterviewStatus.COMPLETED, response.getStatus());
	}

	@Test
	void getInterviewFeedback_shouldRejectUnauthorizedRecruiter() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);

	    when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

	    assertThrows(org.springframework.security.access.AccessDeniedException.class,
	            () -> interviewService.getInterviewFeedback(10L, 999L));
	}

	@Test
	void getInterviewFeedback_shouldRejectWhenInterviewNotFound() {
	    when(interviewRepository.findById(10L)).thenReturn(Optional.empty());

	    org.springframework.web.server.ResponseStatusException exception =
	            assertThrows(
	                    org.springframework.web.server.ResponseStatusException.class,
	                    () -> interviewService.getInterviewFeedback(10L, 302L));

	    assertEquals(404, exception.getStatusCode().value());
	}
	
	@Test
	void getCandidateInterviewFeedback_shouldReturnFeedbackForCandidate() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    Application application = interview.getApplication();

	    application.setId(1L);
	    interview.setStatus(InterviewStatus.COMPLETED);
	    interview.setInterviewTitle("Java Technical Round");
	    interview.setRecruiterFeedback("Excellent performance");
	    interview.setResult(InterviewResult.PASSED);

	    when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

	    InterviewFeedbackResponse response =
	            interviewService.getCandidateInterviewFeedback(10L, 752L);

	    assertNotNull(response);
	    assertEquals(10L, response.getInterviewId());
	    assertEquals(1L, response.getApplicationId());
	    assertEquals("Java Technical Round", response.getInterviewTitle());
	    assertEquals("Excellent performance", response.getRecruiterFeedback());
	    assertEquals(InterviewResult.PASSED, response.getResult());
	    assertEquals(InterviewStatus.COMPLETED, response.getStatus());
	}

	@Test
	void getCandidateInterviewFeedback_shouldRejectUnauthorizedCandidate() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.COMPLETED);

	    when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

	    assertThrows(org.springframework.security.access.AccessDeniedException.class,
	            () -> interviewService.getCandidateInterviewFeedback(10L, 999L));
	}

	@Test
	void getCandidateInterviewFeedback_shouldRejectWhenInterviewNotCompleted() {
	    Interview interview = createInterview(ApplicationStatus.INTERVIEW);
	    interview.setStatus(InterviewStatus.ACCEPTED);

	    when(interviewRepository.findById(10L)).thenReturn(Optional.of(interview));

	    org.springframework.web.server.ResponseStatusException exception =
	            assertThrows(
	                    org.springframework.web.server.ResponseStatusException.class,
	                    () -> interviewService.getCandidateInterviewFeedback(10L, 752L));

	    assertEquals(400, exception.getStatusCode().value());
	    assertEquals(
	            "Interview feedback is not available until the interview is completed",
	            exception.getReason());
	}

	@Test
	void getCandidateInterviewFeedback_shouldRejectWhenInterviewNotFound() {
	    when(interviewRepository.findById(10L)).thenReturn(Optional.empty());

	    org.springframework.web.server.ResponseStatusException exception =
	            assertThrows(
	                    org.springframework.web.server.ResponseStatusException.class,
	                    () -> interviewService.getCandidateInterviewFeedback(10L, 752L));

	    assertEquals(404, exception.getStatusCode().value());
	}

}