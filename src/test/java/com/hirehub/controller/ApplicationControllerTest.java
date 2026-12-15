
package com.hirehub.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.hirehub.dto.ApplicationResponse;
import com.hirehub.entity.Application;
import com.hirehub.service.ApplicationService;
import com.hirehub.exception.GlobalExceptionHandler;
import com.hirehub.exception.ApplicationNotFoundException;
import com.hirehub.exception.DuplicateApplicationException;
import com.hirehub.exception.JobNotOpenException;

@ExtendWith(MockitoExtension.class)
class ApplicationControllerTest {

	@Mock
	private ApplicationService applicationService;

	@Mock
	private Authentication authentication;

	@InjectMocks
	private ApplicationController applicationController;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {

		HandlerMethodArgumentResolver authenticationResolver = new HandlerMethodArgumentResolver() {

			@Override
			public boolean supportsParameter(MethodParameter parameter) {

				return Authentication.class.isAssignableFrom(parameter.getParameterType());
			}

			@Override
			public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
					NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {

				return authentication;
			}
		};

		mockMvc = MockMvcBuilders.standaloneSetup(applicationController)
				.setControllerAdvice(new GlobalExceptionHandler()).setCustomArgumentResolvers(authenticationResolver)
				.build();
	}

	@Test
	void applyForJob_shouldReturnCreatedApplication() throws Exception {

		when(authentication.getPrincipal()).thenReturn(5L);

		Application application = new Application();
		application.setId(100L);

		when(applicationService.applyForJob(10L, 5L)).thenReturn(application);

		mockMvc.perform(post("/api/applications/10/apply").principal(authentication)).andExpect(status().isCreated())
				.andExpect(content().string("Application submitted successfully. Application ID: 100"));

		verify(applicationService).applyForJob(10L, 5L);
	}

	@Test
	void applyForJob_shouldPassCorrectCandidateId() throws Exception {

		when(authentication.getPrincipal()).thenReturn(25L);

		Application application = new Application();
		application.setId(200L);

		when(applicationService.applyForJob(15L, 25L)).thenReturn(application);

		mockMvc.perform(post("/api/applications/15/apply").principal(authentication)).andExpect(status().isCreated());

		verify(applicationService).applyForJob(15L, 25L);
	}

	@Test
	void getMyApplications_shouldReturnCandidateApplications() throws Exception {

		when(authentication.getPrincipal()).thenReturn(5L);

		ApplicationResponse response = new ApplicationResponse();
		response.setApplicationId(100L);
		response.setJobId(10L);
		response.setJobTitle("Java Backend Developer");

		when(applicationService.getMyApplications(5L)).thenReturn(List.of(response));

		mockMvc.perform(get("/api/applications/my").principal(authentication)).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].applicationId").value(100))
				.andExpect(jsonPath("$[0].jobId").value(10))
				.andExpect(jsonPath("$[0].jobTitle").value("Java Backend Developer"));

		verify(applicationService).getMyApplications(5L);
	}

	@Test
	void getMyApplications_shouldReturnEmptyListWhenNoApplications() throws Exception {

		when(authentication.getPrincipal()).thenReturn(5L);

		when(applicationService.getMyApplications(5L)).thenReturn(List.of());

		mockMvc.perform(get("/api/applications/my").principal(authentication)).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));

		verify(applicationService).getMyApplications(5L);
	}

	@Test
	void withdrawApplication_shouldReturnSuccessMessage() throws Exception {

		when(authentication.getPrincipal()).thenReturn(5L);

		mockMvc.perform(delete("/api/applications/100").principal(authentication)).andExpect(status().isOk())
				.andExpect(content().string("Application withdrawn successfully"));

		verify(applicationService).withdrawApplication(100L, 5L);
	}

	@Test
	void withdrawApplication_shouldPassCorrectCandidateId() throws Exception {

		when(authentication.getPrincipal()).thenReturn(25L);

		mockMvc.perform(delete("/api/applications/200").principal(authentication)).andExpect(status().isOk());

		verify(applicationService).withdrawApplication(200L, 25L);
	}

	@Test
	void withdrawApplication_shouldReturnNotFoundWhenApplicationDoesNotExist() throws Exception {

		when(authentication.getPrincipal()).thenReturn(5L);

		doThrow(new ApplicationNotFoundException("Application not found")).when(applicationService)
				.withdrawApplication(999L, 5L);

		mockMvc.perform(delete("/api/applications/999").principal(authentication)).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Application not found"))
				.andExpect(jsonPath("$.status").value(404));

		verify(applicationService).withdrawApplication(999L, 5L);
	}

	@Test
	void applyForJob_shouldReturnConflictWhenApplicationAlreadyExists() throws Exception {

		when(authentication.getPrincipal()).thenReturn(5L);

		when(applicationService.applyForJob(10L, 5L))
				.thenThrow(new DuplicateApplicationException("You have already applied for this job"));

		mockMvc.perform(post("/api/applications/10/apply").principal(authentication)).andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("You have already applied for this job"))
				.andExpect(jsonPath("$.status").value(409));

		verify(applicationService).applyForJob(10L, 5L);
	}

	@Test
	void applyForJob_shouldReturnConflictWhenJobIsNotOpen() throws Exception {

		when(authentication.getPrincipal()).thenReturn(5L);

		when(applicationService.applyForJob(10L, 5L))
				.thenThrow(new JobNotOpenException("Job is not open for applications"));

		mockMvc.perform(post("/api/applications/10/apply").principal(authentication)).andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Job is not open for applications"))
				.andExpect(jsonPath("$.status").value(409));

		verify(applicationService).applyForJob(10L, 5L);
	}

}
