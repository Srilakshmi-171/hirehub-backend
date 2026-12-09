
package com.hirehub.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hirehub.dto.RecruiterProfileRequest;
import com.hirehub.dto.RecruiterProfileResponse;
import com.hirehub.service.RecruiterProfileService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class RecruiterProfileControllerTest {

    @Mock
    private RecruiterProfileService recruiterProfileService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private RecruiterProfileController recruiterProfileController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        mockMvc = MockMvcBuilders
                .standaloneSetup(recruiterProfileController)
                .setControllerAdvice(
                        new com.hirehub.exception.GlobalExceptionHandler())
                .build();
    }

    private RecruiterProfileRequest createRequest() {
        RecruiterProfileRequest request = new RecruiterProfileRequest();
        request.setCompanyName("ABC Technologies");
        request.setDesignation("HR Manager");
        request.setCompanyWebsite("https://abc.example.com");
        request.setCompanyDescription(
                "Software development and technology services company.");
        request.setCompanyLocation("Hyderabad");
        request.setContactNumber("9876543210");
        return request;
    }

    private RecruiterProfileResponse createResponse() {
        RecruiterProfileResponse response =
                new RecruiterProfileResponse();

        response.setProfileId(100L);
        response.setUserId(42L);
        response.setName("Recruiter One");
        response.setEmail("recruiter@example.com");
        response.setCompanyName("ABC Technologies");
        response.setDesignation("HR Manager");
        response.setCompanyWebsite("https://abc.example.com");
        response.setCompanyDescription(
                "Software development and technology services company.");
        response.setCompanyLocation("Hyderabad");
        response.setContactNumber("9876543210");

        return response;
    }

    @Test
    void getMyProfile_shouldReturnRecruiterProfile()
            throws Exception {

        Long userId = 42L;

        when(authentication.getPrincipal()).thenReturn(userId);
        when(recruiterProfileService.getMyProfile(userId))
                .thenReturn(createResponse());

        mockMvc.perform(get("/api/recruiters/me/profile")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(100))
                .andExpect(jsonPath("$.userId").value(42))
                .andExpect(jsonPath("$.name").value("Recruiter One"))
                .andExpect(jsonPath("$.email")
                        .value("recruiter@example.com"))
                .andExpect(jsonPath("$.companyName")
                        .value("ABC Technologies"))
                .andExpect(jsonPath("$.designation")
                        .value("HR Manager"))
                .andExpect(jsonPath("$.companyLocation")
                        .value("Hyderabad"));

        verify(recruiterProfileService).getMyProfile(userId);
        verifyNoMoreInteractions(recruiterProfileService);
    }

    @Test
    void getMyProfile_shouldUseAuthenticatedUserId()
            throws Exception {

        Long userId = 99L;

        when(authentication.getPrincipal()).thenReturn(userId);
        when(recruiterProfileService.getMyProfile(userId))
                .thenReturn(createResponse());

        mockMvc.perform(get("/api/recruiters/me/profile")
                        .principal(authentication))
                .andExpect(status().isOk());

        verify(recruiterProfileService).getMyProfile(99L);
        verifyNoMoreInteractions(recruiterProfileService);
    }

    @Test
    void createMyProfile_shouldCreateProfileAndReturnCreated()
            throws Exception {

        Long userId = 42L;
        RecruiterProfileRequest request = createRequest();

        when(authentication.getPrincipal()).thenReturn(userId);
        when(recruiterProfileService.createMyProfile(
                org.mockito.ArgumentMatchers.eq(userId),
                any(RecruiterProfileRequest.class)))
                .thenReturn(createResponse());

        mockMvc.perform(post("/api/recruiters/me/profile")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.profileId").value(100))
                .andExpect(jsonPath("$.companyName")
                        .value("ABC Technologies"));

        verify(recruiterProfileService).createMyProfile(
                org.mockito.ArgumentMatchers.eq(userId),
                argThat(actual ->
                        actual.getCompanyName().equals("ABC Technologies")
                        && actual.getDesignation().equals("HR Manager")
                        && actual.getCompanyLocation().equals("Hyderabad")
                        && actual.getContactNumber().equals("9876543210")));

        verifyNoMoreInteractions(recruiterProfileService);
    }

    @Test
    void createMyProfile_shouldRejectMissingCompanyName()
            throws Exception {

        RecruiterProfileRequest request = createRequest();
        request.setCompanyName(null);

        mockMvc.perform(post("/api/recruiters/me/profile")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoMoreInteractions(recruiterProfileService);
    }

    @Test
    void createMyProfile_shouldRejectBlankCompanyName()
            throws Exception {

        RecruiterProfileRequest request = createRequest();
        request.setCompanyName("   ");

        mockMvc.perform(post("/api/recruiters/me/profile")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoMoreInteractions(recruiterProfileService);
    }

    @Test
    void createMyProfile_shouldRejectCompanyNameExceedingMaxLength()
            throws Exception {

        RecruiterProfileRequest request = createRequest();
        request.setCompanyName("A".repeat(151));

        mockMvc.perform(post("/api/recruiters/me/profile")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoMoreInteractions(recruiterProfileService);
    }

    @Test
    void updateMyProfile_shouldUpdateProfile()
            throws Exception {

        Long userId = 42L;
        RecruiterProfileRequest request = createRequest();

        when(authentication.getPrincipal()).thenReturn(userId);
        when(recruiterProfileService.updateMyProfile(
                org.mockito.ArgumentMatchers.eq(userId),
                any(RecruiterProfileRequest.class)))
                .thenReturn(createResponse());

        mockMvc.perform(patch("/api/recruiters/me/profile")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companyName")
                        .value("ABC Technologies"))
                .andExpect(jsonPath("$.designation")
                        .value("HR Manager"));

        verify(recruiterProfileService).updateMyProfile(
                org.mockito.ArgumentMatchers.eq(userId),
                argThat(actual ->
                        actual.getCompanyName().equals("ABC Technologies")
                        && actual.getDesignation().equals("HR Manager")));

        verifyNoMoreInteractions(recruiterProfileService);
    }

    @Test
    void updateMyProfile_shouldRejectMissingCompanyName()
            throws Exception {

        RecruiterProfileRequest request = createRequest();
        request.setCompanyName(null);

        mockMvc.perform(patch("/api/recruiters/me/profile")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoMoreInteractions(recruiterProfileService);
    }

    @Test
    void updateMyProfile_shouldRejectBlankCompanyName()
            throws Exception {

        RecruiterProfileRequest request = createRequest();
        request.setCompanyName("");
        mockMvc.perform(patch("/api/recruiters/me/profile")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoMoreInteractions(recruiterProfileService);
    }

    @Test
    void updateMyProfile_shouldRejectCompanyNameExceedingMaxLength()
            throws Exception {

        RecruiterProfileRequest request = createRequest();
        request.setCompanyName("A".repeat(151));

        mockMvc.perform(patch("/api/recruiters/me/profile")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoMoreInteractions(recruiterProfileService);
    }
}
