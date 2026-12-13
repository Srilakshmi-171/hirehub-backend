
package com.hirehub.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hirehub.dto.InterviewResponse;
import com.hirehub.dto.ScheduleInterviewRequest;
import com.hirehub.entity.InterviewMode;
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
class InterviewControllerTest {

    @Mock
    private InterviewService interviewService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private InterviewController interviewController;

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    private static final String BASE_URL = "/api/applications";

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        mockMvc = MockMvcBuilders
                .standaloneSetup(interviewController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private ScheduleInterviewRequest createValidRequest() {
        ScheduleInterviewRequest request =
                new ScheduleInterviewRequest();

        request.setRoundNumber(1);
        request.setInterviewTitle("Technical Interview");
        request.setScheduledAt(
                LocalDateTime.of(2099, 6, 15, 10, 30));
        request.setMode(InterviewMode.ONLINE);
        request.setMeetingLink(
                "https://meet.google.com/abc-defg-hij");
        request.setInstructions(
                "Please join five minutes early");

        return request;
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
        response.setStatus(InterviewStatus.SCHEDULED);
        response.setRecruiterId(42L);
        response.setRecruiterName("Recruiter One");

        return response;
    }

    @Test
    void scheduleInterview_shouldReturnCreatedResponse()
            throws Exception {

        ScheduleInterviewRequest request = createValidRequest();
        InterviewResponse response = createInterviewResponse();

        when(authentication.getPrincipal()).thenReturn(42L);

        when(interviewService.scheduleInterview(
                eq(100L),
                eq(42L),
                any(ScheduleInterviewRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post(BASE_URL + "/100/interviews")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.applicationId").value(100))
                .andExpect(jsonPath("$.roundNumber").value(1))
                .andExpect(jsonPath("$.interviewTitle")
                        .value("Technical Interview"))
                .andExpect(jsonPath("$.mode").value("ONLINE"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        verify(interviewService).scheduleInterview(
                eq(100L),
                eq(42L),
                any(ScheduleInterviewRequest.class));
    }

    @Test
    void scheduleInterview_shouldPassCorrectIdsAndRequest()
            throws Exception {

        ScheduleInterviewRequest request = createValidRequest();

        when(authentication.getPrincipal()).thenReturn(75L);

        when(interviewService.scheduleInterview(
                eq(200L),
                eq(75L),
                any(ScheduleInterviewRequest.class)))
                .thenReturn(createInterviewResponse());

        mockMvc.perform(post(BASE_URL + "/200/interviews")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        ArgumentCaptor<ScheduleInterviewRequest> captor =
                ArgumentCaptor.forClass(ScheduleInterviewRequest.class);

        verify(interviewService).scheduleInterview(
                eq(200L),
                eq(75L),
                captor.capture());

        ScheduleInterviewRequest actual = captor.getValue();

        assertEquals(1, actual.getRoundNumber());
        assertEquals(
                "Technical Interview",
                actual.getInterviewTitle());
        assertEquals(InterviewMode.ONLINE, actual.getMode());
        assertEquals(
                "https://meet.google.com/abc-defg-hij",
                actual.getMeetingLink());
        assertEquals(
                request.getScheduledAt(),
                actual.getScheduledAt());
    }

    @Test
    void scheduleInterview_shouldRejectInvalidOnlineMeetingLink()
            throws Exception {

        ScheduleInterviewRequest request = createValidRequest();
        request.setMeetingLink("invalid-meeting-link");

        mockMvc.perform(post(BASE_URL + "/100/interviews")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    @Test
    void scheduleInterview_shouldRejectOfflineInterviewWithoutVenue()
            throws Exception {

        ScheduleInterviewRequest request = createValidRequest();
        request.setMode(InterviewMode.OFFLINE);
        request.setMeetingLink(null);
        request.setVenueName("Office");

        mockMvc.perform(post(BASE_URL + "/100/interviews")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    @Test
    void scheduleInterview_shouldRejectPastScheduledDate()
            throws Exception {

        ScheduleInterviewRequest request = createValidRequest();
        request.setScheduledAt(
                LocalDateTime.of(2020, 1, 1, 10, 0));

        mockMvc.perform(post(BASE_URL + "/100/interviews")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    @Test
    void scheduleInterview_shouldRejectMissingRoundNumber()
            throws Exception {

        ScheduleInterviewRequest request = createValidRequest();
        request.setRoundNumber(null);

        mockMvc.perform(post(BASE_URL + "/100/interviews")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    @Test
    void scheduleInterview_shouldRejectBlankInterviewTitle()
            throws Exception {

        ScheduleInterviewRequest request = createValidRequest();
        request.setInterviewTitle(" ");

        mockMvc.perform(post(BASE_URL + "/100/interviews")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(interviewService);
    }

    @Test
    void getInterviews_shouldReturnInterviewList()
            throws Exception {

        InterviewResponse response = createInterviewResponse();

        when(authentication.getPrincipal()).thenReturn(42L);

        when(interviewService.getInterviewsForApplication(100L, 42L))
                .thenReturn(List.of(response));

        mockMvc.perform(get(BASE_URL + "/100/interviews")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].applicationId").value(100))
                .andExpect(jsonPath("$[0].interviewTitle")
                        .value("Technical Interview"));

        verify(interviewService)
                .getInterviewsForApplication(100L, 42L);
    }

    @Test
    void getInterviews_shouldPassCorrectApplicationAndUserIds()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(75L);

        when(interviewService.getInterviewsForApplication(200L, 75L))
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL + "/200/interviews")
                        .principal(authentication))
                .andExpect(status().isOk());

        verify(interviewService)
                .getInterviewsForApplication(200L, 75L);
    }

    @Test
    void getInterviews_shouldReturnEmptyList()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        when(interviewService.getInterviewsForApplication(100L, 42L))
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL + "/100/interviews")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(interviewService)
                .getInterviewsForApplication(100L, 42L);
    }
@Test
void scheduleInterview_shouldRejectMissingScheduledAt()
        throws Exception {

    ScheduleInterviewRequest request = createValidRequest();
    request.setScheduledAt(null);

    mockMvc.perform(post(BASE_URL + "/100/interviews")
                    .principal(authentication)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

    verifyNoInteractions(interviewService);
}

@Test
void scheduleInterview_shouldRejectMissingMode()
        throws Exception {

    ScheduleInterviewRequest request = createValidRequest();
    request.setMode(null);

    mockMvc.perform(post(BASE_URL + "/100/interviews")
                    .principal(authentication)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

    verifyNoInteractions(interviewService);
}

@Test
void scheduleInterview_shouldRejectRoundNumberBelowOne()
        throws Exception {

    ScheduleInterviewRequest request = createValidRequest();
    request.setRoundNumber(0);

    mockMvc.perform(post(BASE_URL + "/100/interviews")
                    .principal(authentication)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

    verifyNoInteractions(interviewService);
}

@Test
void scheduleInterview_shouldRejectOfflineInterviewWithoutVenueAddress()
        throws Exception {

    ScheduleInterviewRequest request = createValidRequest();
    request.setMode(InterviewMode.OFFLINE);
    request.setMeetingLink(null);
    request.setVenueName("Office");
    request.setVenueAddress(null);

    mockMvc.perform(post(BASE_URL + "/100/interviews")
                    .principal(authentication)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

    verifyNoInteractions(interviewService);
}

@Test
void scheduleInterview_shouldRejectMissingInterviewTitle()
        throws Exception {

    ScheduleInterviewRequest request = createValidRequest();
    request.setInterviewTitle(null);

    mockMvc.perform(post(BASE_URL + "/100/interviews")
                    .principal(authentication)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());

    verifyNoInteractions(interviewService);
}

}
