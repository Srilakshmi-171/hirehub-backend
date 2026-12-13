
package com.hirehub.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hirehub.dto.CompleteInterviewRequest;
import com.hirehub.dto.InterviewFeedbackResponse;
import com.hirehub.dto.InterviewResponse;
import com.hirehub.dto.InterviewResponseRequest;
import com.hirehub.dto.RescheduleDecisionRequest;
import com.hirehub.dto.RescheduleInterviewRequest;
import com.hirehub.entity.InterviewMode;
import com.hirehub.entity.InterviewResult;
import com.hirehub.entity.InterviewStatus;
import com.hirehub.exception.GlobalExceptionHandler;
import com.hirehub.service.InterviewService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class InterviewResponseControllerTest {

    @Mock
    private InterviewService interviewService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private InterviewResponseController interviewResponseController;

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    private static final String BASE_URL = "/api/interviews";

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        mockMvc = MockMvcBuilders
                .standaloneSetup(interviewResponseController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private InterviewResponse createInterviewResponse() {
        InterviewResponse response = new InterviewResponse();

        response.setId(10L);
        response.setApplicationId(100L);
        response.setCandidateName("Candidate One");
        response.setRoundNumber(1);
        response.setInterviewTitle("Technical Interview");
        response.setScheduledAt(
                LocalDateTime.of(2099, 6, 15, 10, 30));
        response.setMode(InterviewMode.ONLINE);
        response.setMeetingLink(
                "https://meet.google.com/abc-defg-hij");
        response.setStatus(InterviewStatus.ACCEPTED);
        response.setRecruiterId(42L);
        response.setRecruiterName("Recruiter One");

        return response;
    }

    private InterviewResponseRequest createResponseRequest() {
        InterviewResponseRequest request =
                new InterviewResponseRequest();

        request.setResponse(InterviewStatus.ACCEPTED);

        return request;
    }

    private RescheduleInterviewRequest createRescheduleRequest() {
        RescheduleInterviewRequest request =
                new RescheduleInterviewRequest();

        request.setRequestedNewTime(
                LocalDateTime.of(2099, 7, 20, 11, 0));
        request.setRescheduleReason(
                "I have another commitment at the scheduled time.");

        return request;
    }

    private RescheduleDecisionRequest createDecisionRequest() {
        RescheduleDecisionRequest request =
                new RescheduleDecisionRequest();

        request.setApproved(true);

        return request;
    }

    private CompleteInterviewRequest createCompleteRequest() {
        CompleteInterviewRequest request =
                new CompleteInterviewRequest();

        request.setRecruiterFeedback(
                "The candidate demonstrated strong technical knowledge.");
        request.setResult(InterviewResult.PASSED);

        return request;
    }

    private InterviewFeedbackResponse createFeedbackResponse() {
        InterviewFeedbackResponse response =
                new InterviewFeedbackResponse();

        response.setInterviewId(10L);
        response.setApplicationId(100L);
        response.setInterviewTitle("Technical Interview");
        response.setRecruiterFeedback(
                "The candidate demonstrated strong technical knowledge.");
        response.setResult(InterviewResult.PASSED);
        response.setStatus(InterviewStatus.COMPLETED);

        return response;
    }

    // 1. Candidate responds to interview successfully

    @Test
    void respondToInterview_shouldReturnSuccessfulResponse()
            throws Exception {

        InterviewResponse response = createInterviewResponse();

        when(authentication.getPrincipal()).thenReturn(75L);

        when(interviewService.respondToInterview(
                eq(10L),
                eq(75L),
                eq(InterviewStatus.ACCEPTED)))
                .thenReturn(response);

        mockMvc.perform(patch(BASE_URL + "/10/response")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createResponseRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        verify(interviewService).respondToInterview(
                10L, 75L, InterviewStatus.ACCEPTED);
    }

    // 2. Verify candidate response and IDs are passed correctly

    @Test
    void respondToInterview_shouldPassCorrectCandidateAndInterviewIds()
            throws Exception {

        InterviewResponseRequest request =
                createResponseRequest();

        request.setResponse(InterviewStatus.REJECTED);

        when(authentication.getPrincipal()).thenReturn(90L);

        when(interviewService.respondToInterview(
                eq(25L),
                eq(90L),
                eq(InterviewStatus.REJECTED)))
                .thenReturn(createInterviewResponse());

        mockMvc.perform(patch(BASE_URL + "/25/response")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(interviewService).respondToInterview(
                25L, 90L, InterviewStatus.REJECTED);
    }

    // 3. Reject missing interview response

    @Test
    void respondToInterview_shouldRejectMissingResponse()
            throws Exception {

        InterviewResponseRequest request =
                new InterviewResponseRequest();

        mockMvc.perform(patch(BASE_URL + "/10/response")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    // 4. Reject invalid interview response status

    @Test
    void respondToInterview_shouldRejectInvalidResponseStatus()
            throws Exception {

        String request = """
                {
                    "response": "SCHEDULED"
                }
                """;

        mockMvc.perform(patch(BASE_URL + "/10/response")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    // 5. Candidate requests rescheduling successfully

    @Test
    void requestReschedule_shouldReturnSuccessfulResponse()
            throws Exception {

        RescheduleInterviewRequest request =
                createRescheduleRequest();

        when(authentication.getPrincipal()).thenReturn(75L);

        when(interviewService.requestReschedule(
                eq(10L),
                eq(75L),
                any(RescheduleInterviewRequest.class)))
                .thenReturn(createInterviewResponse());

        mockMvc.perform(patch(BASE_URL + "/10/reschedule")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));

        ArgumentCaptor<RescheduleInterviewRequest> captor =
                ArgumentCaptor.forClass(
                        RescheduleInterviewRequest.class);

        verify(interviewService).requestReschedule(
                eq(10L), eq(75L), captor.capture());

        assertEquals(
                request.getRequestedNewTime(),
                captor.getValue().getRequestedNewTime());

        assertEquals(
                request.getRescheduleReason(),
                captor.getValue().getRescheduleReason());
    }

    // 6. Reject past reschedule date

    @Test
    void requestReschedule_shouldRejectPastDate()
            throws Exception {

        RescheduleInterviewRequest request =
                createRescheduleRequest();

        request.setRequestedNewTime(
                LocalDateTime.of(2020, 1, 1, 10, 0));

        mockMvc.perform(patch(BASE_URL + "/10/reschedule")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    // 7. Reject missing proposed reschedule time

    @Test
    void requestReschedule_shouldRejectMissingProposedTime()
            throws Exception {

        RescheduleInterviewRequest request =
                new RescheduleInterviewRequest();

        mockMvc.perform(patch(BASE_URL + "/10/reschedule")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    // 8. Recruiter decides reschedule request successfully

    @Test
    void decideReschedule_shouldReturnSuccessfulResponse()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        when(interviewService.decideReschedule(
                eq(10L),
                eq(42L),
                any(RescheduleDecisionRequest.class)))
                .thenReturn(createInterviewResponse());

        mockMvc.perform(patch(
                        BASE_URL + "/10/reschedule-decision")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createDecisionRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));

        verify(interviewService).decideReschedule(
                eq(10L),
                eq(42L),
                any(RescheduleDecisionRequest.class));
    }

    // 9. Reject missing approval decision

    @Test
    void decideReschedule_shouldRejectMissingApprovalDecision()
            throws Exception {

        RescheduleDecisionRequest request =
                new RescheduleDecisionRequest();

        mockMvc.perform(patch(
                        BASE_URL + "/10/reschedule-decision")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    // 10. Recruiter cancels interview successfully

    @Test
    void cancelInterview_shouldReturnSuccessfulResponse()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        when(interviewService.cancelInterview(10L, 42L))
                .thenReturn(createInterviewResponse());

        mockMvc.perform(patch(BASE_URL + "/10/cancel")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));

        verify(interviewService).cancelInterview(10L, 42L);
    }

    // 11. Recruiter completes interview successfully

    @Test
    void completeInterview_shouldReturnSuccessfulResponse()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        when(interviewService.completeInterview(
                eq(10L),
                eq(42L),
                any(CompleteInterviewRequest.class)))
                .thenReturn(createInterviewResponse());

        mockMvc.perform(patch(BASE_URL + "/10/complete")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createCompleteRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));

        verify(interviewService).completeInterview(
                eq(10L),
                eq(42L),
                any(CompleteInterviewRequest.class));
    }

    // 12. Reject blank recruiter feedback

    @Test
    void completeInterview_shouldRejectBlankFeedback()
            throws Exception {

        CompleteInterviewRequest request =
                createCompleteRequest();

        request.setRecruiterFeedback(" ");

        mockMvc.perform(patch(BASE_URL + "/10/complete")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    // 13. Reject missing interview result

    @Test
    void completeInterview_shouldRejectMissingResult()
            throws Exception {

        CompleteInterviewRequest request =
                createCompleteRequest();

        request.setResult(null);

        mockMvc.perform(patch(BASE_URL + "/10/complete")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    // 14. Recruiter retrieves interview feedback

    @Test
    void getInterviewFeedback_shouldReturnFeedback()
            throws Exception {

        InterviewFeedbackResponse response =
                createFeedbackResponse();

        when(authentication.getPrincipal()).thenReturn(42L);

        when(interviewService.getInterviewFeedback(10L, 42L))
                .thenReturn(response);

        mockMvc.perform(get(BASE_URL + "/10/feedback")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interviewId").value(10))
                .andExpect(jsonPath("$.applicationId").value(100))
                .andExpect(jsonPath("$.interviewTitle")
                        .value("Technical Interview"))
                .andExpect(jsonPath("$.result").value("PASSED"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        verify(interviewService).getInterviewFeedback(10L, 42L);
    }

    // 15. Candidate retrieves interview feedback

    @Test
    void getCandidateInterviewFeedback_shouldReturnFeedback()
            throws Exception {

        InterviewFeedbackResponse response =
                createFeedbackResponse();

        when(authentication.getPrincipal()).thenReturn(75L);

        when(interviewService.getCandidateInterviewFeedback(10L, 75L))
                .thenReturn(response);

        mockMvc.perform(get(BASE_URL + "/10/candidate-feedback")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interviewId").value(10))
                .andExpect(jsonPath("$.applicationId").value(100))
                .andExpect(jsonPath("$.recruiterFeedback")
                        .value("The candidate demonstrated strong technical knowledge."))
                .andExpect(jsonPath("$.result").value("PASSED"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        verify(interviewService)
                .getCandidateInterviewFeedback(10L, 75L);
    }
@Test
void requestReschedule_shouldRejectReasonExceedingMaximumLength()
        throws Exception {

    RescheduleInterviewRequest request = createRescheduleRequest();
    request.setRescheduleReason("A".repeat(1001));

    mockMvc.perform(patch(BASE_URL + "/10/reschedule")
                    .principal(authentication)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

    verifyNoInteractions(interviewService);
}

@Test
void completeInterview_shouldRejectMissingFeedback()
        throws Exception {

    CompleteInterviewRequest request = createCompleteRequest();
    request.setRecruiterFeedback(null);

    mockMvc.perform(patch(BASE_URL + "/10/complete")
                    .principal(authentication)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

    verifyNoInteractions(interviewService);
}

@Test
void completeInterview_shouldRejectFeedbackExceedingMaximumLength()
        throws Exception {

    CompleteInterviewRequest request = createCompleteRequest();
    request.setRecruiterFeedback("A".repeat(3001));

    mockMvc.perform(patch(BASE_URL + "/10/complete")
                    .principal(authentication)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

    verifyNoInteractions(interviewService);
}

@Test
void decideReschedule_shouldPassExplicitRejectionToService()
        throws Exception {

    RescheduleDecisionRequest request = createDecisionRequest();
    request.setApproved(false);

    when(authentication.getPrincipal()).thenReturn(42L);

    when(interviewService.decideReschedule(
            eq(10L),
            eq(42L),
            any(RescheduleDecisionRequest.class)))
            .thenReturn(createInterviewResponse());

    mockMvc.perform(patch(BASE_URL + "/10/reschedule-decision")
                    .principal(authentication)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

    ArgumentCaptor<RescheduleDecisionRequest> captor =
            ArgumentCaptor.forClass(RescheduleDecisionRequest.class);

    verify(interviewService).decideReschedule(
            eq(10L),
            eq(42L),
            captor.capture());

    assertEquals(Boolean.FALSE, captor.getValue().getApproved());
}

}
