
package com.hirehub.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.hirehub.entity.InterviewMode;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class ScheduleInterviewRequestTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    private ScheduleInterviewRequest createOnlineRequest(String meetingLink) {
        ScheduleInterviewRequest request = new ScheduleInterviewRequest();

        request.setRoundNumber(1);
        request.setInterviewTitle("Technical Interview");
        request.setScheduledAt(LocalDateTime.now().plusDays(1));
        request.setMode(InterviewMode.ONLINE);
        request.setMeetingLink(meetingLink);

        return request;
    }

    private ScheduleInterviewRequest createOfflineRequest() {
        ScheduleInterviewRequest request = new ScheduleInterviewRequest();

        request.setRoundNumber(1);
        request.setInterviewTitle("Technical Interview");
        request.setScheduledAt(LocalDateTime.now().plusDays(1));
        request.setMode(InterviewMode.OFFLINE);
        request.setVenueName("Main Office");
        request.setVenueAddress("Hyderabad");

        return request;
    }

    @Test
    void validHttpsMeetingLinkShouldPass() {
        ScheduleInterviewRequest request =
                createOnlineRequest("https://meet.example.com/room123");

        Set<ConstraintViolation<ScheduleInterviewRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    void validHttpMeetingLinkShouldPass() {
        ScheduleInterviewRequest request =
                createOnlineRequest("http://meet.example.com/room123");

        Set<ConstraintViolation<ScheduleInterviewRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    void missingOnlineMeetingLinkShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest(null);

        Set<ConstraintViolation<ScheduleInterviewRequest>> violations =
                validator.validate(request);

        assertFalse(violations.isEmpty());
    }

    @Test
    void malformedOnlineMeetingLinkShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest("https:// ");

        Set<ConstraintViolation<ScheduleInterviewRequest>> violations =
                validator.validate(request);

        assertFalse(violations.isEmpty());
    }

    @Test
    void offlineInterviewWithoutVenueDetailsShouldFail() {
        ScheduleInterviewRequest request = new ScheduleInterviewRequest();

        request.setRoundNumber(1);
        request.setInterviewTitle("Technical Interview");
        request.setScheduledAt(LocalDateTime.now().plusDays(1));
        request.setMode(InterviewMode.OFFLINE);

        Set<ConstraintViolation<ScheduleInterviewRequest>> violations =
                validator.validate(request);

        assertFalse(violations.isEmpty());
    }

    @Test
    void missingRoundNumberShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest(
                "https://meet.example.com/room123");
        request.setRoundNumber(null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void roundNumberBelowOneShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest(
                "https://meet.example.com/room123");
        request.setRoundNumber(0);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void blankInterviewTitleShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest(
                "https://meet.example.com/room123");
        request.setInterviewTitle(" ");

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void missingScheduledAtShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest(
                "https://meet.example.com/room123");
        request.setScheduledAt(null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void pastScheduledAtShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest(
                "https://meet.example.com/room123");
        request.setScheduledAt(LocalDateTime.now().minusDays(1));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void missingInterviewModeShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest(
                "https://meet.example.com/room123");
        request.setMode(null);

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void interviewTitleExceedingMaximumLengthShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest(
                "https://meet.example.com/room123");
        request.setInterviewTitle("A".repeat(151));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void meetingLinkExceedingMaximumLengthShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest(
                "https://meet.example.com/room123");

        request.setMeetingLink("https://" + "a".repeat(500) + ".com");

        assertTrue(validator.validate(request).stream()
                .anyMatch(violation ->
                        violation.getPropertyPath().toString()
                                .equals("meetingLink")
                        && violation.getMessage().contains("500")));
    }

    @Test
    void venueNameExceedingMaximumLengthShouldFail() {
        ScheduleInterviewRequest request = createOfflineRequest();
        request.setVenueName("A".repeat(201));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void venueAddressExceedingMaximumLengthShouldFail() {
        ScheduleInterviewRequest request = createOfflineRequest();
        request.setVenueAddress("A".repeat(501));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void instructionsExceedingMaximumLengthShouldFail() {
        ScheduleInterviewRequest request = createOnlineRequest(
                "https://meet.example.com/room123");
        request.setInstructions("A".repeat(2001));

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void validOfflineInterviewDetailsShouldPass() {
        ScheduleInterviewRequest request = createOfflineRequest();

        assertTrue(validator.validate(request).isEmpty());
    }
}
