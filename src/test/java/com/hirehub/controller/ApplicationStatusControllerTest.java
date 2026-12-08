
package com.hirehub.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.hirehub.entity.Application;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.exception.GlobalExceptionHandler;
import com.hirehub.service.ApplicationService;

@ExtendWith(MockitoExtension.class)
class ApplicationStatusControllerTest {

    @Mock
    private ApplicationService applicationService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private ApplicationStatusController applicationStatusController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        HandlerMethodArgumentResolver authenticationResolver =
                new HandlerMethodArgumentResolver() {

                    @Override
                    public boolean supportsParameter(
                            MethodParameter parameter) {

                        return Authentication.class
                                .isAssignableFrom(
                                        parameter.getParameterType());
                    }

                    @Override
                    public Object resolveArgument(
                            MethodParameter parameter,
                            ModelAndViewContainer mavContainer,
                            NativeWebRequest webRequest,
                            WebDataBinderFactory binderFactory) {

                        return authentication;
                    }
                };

        mockMvc = MockMvcBuilders
                .standaloneSetup(applicationStatusController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(authenticationResolver)
                .build();
    }

    private Application createApplication(ApplicationStatus status) {

        Application application = new Application();
        application.setId(100L);
        application.setStatus(status);

        return application;
    }

    @Test
    void updateApplicationStatus_shouldReturnUpdatedStatus()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(5L);

        Application application =
                createApplication(ApplicationStatus.SHORTLISTED);

        when(applicationService.updateApplicationStatus(
                100L, 5L, ApplicationStatus.SHORTLISTED))
                .thenReturn(application);

        mockMvc.perform(patch("/api/applications/100/status")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "status": "SHORTLISTED"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Application status updated to SHORTLISTED"));

        verify(applicationService).updateApplicationStatus(
                100L, 5L, ApplicationStatus.SHORTLISTED);
    }

    @Test
    void updateApplicationStatus_shouldPassCorrectRecruiterId()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(25L);

        Application application =
                createApplication(ApplicationStatus.SELECTED);

        when(applicationService.updateApplicationStatus(
                200L, 25L, ApplicationStatus.SELECTED))
                .thenReturn(application);

        mockMvc.perform(patch("/api/applications/200/status")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "status": "SELECTED"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Application status updated to SELECTED"));

        verify(applicationService).updateApplicationStatus(
                200L, 25L, ApplicationStatus.SELECTED);
    }

    @Test
    void updateApplicationStatus_shouldAcceptRejectedStatus()
            throws Exception {

        when(authentication.getPrincipal()).thenReturn(5L);

        Application application =
                createApplication(ApplicationStatus.REJECTED);

        when(applicationService.updateApplicationStatus(
                100L, 5L, ApplicationStatus.REJECTED))
                .thenReturn(application);

        mockMvc.perform(patch("/api/applications/100/status")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "status": "REJECTED"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Application status updated to REJECTED"));

        verify(applicationService).updateApplicationStatus(
                100L, 5L, ApplicationStatus.REJECTED);
    }

    @Test
    void updateApplicationStatus_shouldReturnBadRequestWhenStatusIsMissing()
            throws Exception {

        mockMvc.perform(patch("/api/applications/100/status")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {}
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(applicationService);
    }

    @Test
    void updateApplicationStatus_shouldReturnBadRequestForInvalidStatus()
            throws Exception {

        mockMvc.perform(patch("/api/applications/100/status")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "status": "INVALID_STATUS"
                        }
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(applicationService);
    }
}
