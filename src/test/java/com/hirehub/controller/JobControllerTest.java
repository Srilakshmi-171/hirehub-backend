
package com.hirehub.controller;
import com.hirehub.exception.GlobalExceptionHandler;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.core.MethodParameter;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.hirehub.dto.ApplicationResponse;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.entity.Job;
import com.hirehub.entity.JobStatus;
import com.hirehub.entity.User;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.ApplicationService;
import com.hirehub.service.JobService;

@ExtendWith(MockitoExtension.class)
class JobControllerTest {

    @Mock
    private JobService jobService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationService applicationService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private JobController jobController;

    private MockMvc mockMvc;
    private User recruiter;
    private Job job;

    @BeforeEach
    void setUp() {

        HandlerMethodArgumentResolver authenticationResolver =
                new HandlerMethodArgumentResolver() {

                    @Override
                    public boolean supportsParameter(MethodParameter parameter) {
                        return Authentication.class
                                .isAssignableFrom(parameter.getParameterType());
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
        .standaloneSetup(jobController)
        .setControllerAdvice(new GlobalExceptionHandler())
        .setCustomArgumentResolvers(authenticationResolver)
        .build();

        recruiter = new User();
        recruiter.setId(1L);
        recruiter.setEmail("recruiter@example.com");
        recruiter.setName("Test Recruiter");

        job = createJob();
    }

    private Job createJob() {
        Job testJob = new Job();
        testJob.setId(10L);
        testJob.setTitle("Java Backend Developer");
        testJob.setDescription("Develop backend applications");
        testJob.setCompanyName("HireHub Technologies");
        testJob.setLocation("Hyderabad");
        testJob.setRequiredSkills("Java, Spring Boot, MySQL");
        testJob.setSalary(new BigDecimal("600000"));
        testJob.setVacancies(3);
        testJob.setExperienceLevel("FRESHER");
        testJob.setStatus(JobStatus.OPEN);
        testJob.setCreatedAt(LocalDateTime.of(2026, 1, 10, 10, 0));
        testJob.setRecruiter(recruiter);
        return testJob;
    }

    private String validJobJson() {
        return """
                {
                    "title": "Java Backend Developer",
                    "description": "Develop backend applications",
                    "companyName": "HireHub Technologies",
                    "location": "Hyderabad",
                    "requiredSkills": "Java, Spring Boot, MySQL",
                    "vacancies": 3,
                    "salary": 600000,
                    "experienceLevel": "FRESHER"
                }
                """;
    }

    @Test
    void createJob_shouldReturnCreatedJob() throws Exception {

        when(authentication.getPrincipal()).thenReturn(1L);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));

        when(jobService.createJob(any(), eq(recruiter)))
                .thenReturn(job);

        mockMvc.perform(post("/api/jobs")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJobJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title")
                        .value("Java Backend Developer"))
                .andExpect(jsonPath("$.companyName")
                        .value("HireHub Technologies"))
                .andExpect(jsonPath("$.recruiterId").value(1));

        verify(userRepository).findById(1L);
        verify(jobService).createJob(any(), eq(recruiter));
    }

    @Test
    void createJob_shouldReturnBadRequest_whenTitleIsBlank()
            throws Exception {

        String invalidJson = validJobJson()
                .replace("Java Backend Developer", " ");

        mockMvc.perform(post("/api/jobs")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService);
    }

    @Test
    void createJob_shouldReturnBadRequest_whenExperienceLevelIsInvalid()
            throws Exception {

        String invalidJson = validJobJson()
                .replace("FRESHER", "EXPERT");

        mockMvc.perform(post("/api/jobs")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService);
    }

    @Test
    void getJobById_shouldReturnJob() throws Exception {

        when(jobService.getJobById(10L)).thenReturn(job);

        mockMvc.perform(get("/api/jobs/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title")
                        .value("Java Backend Developer"))
                .andExpect(jsonPath("$.location").value("Hyderabad"))
                .andExpect(jsonPath("$.recruiterId").value(1));

        verify(jobService).getJobById(10L);
    }

    @Test
    void updateJob_shouldReturnUpdatedJob() throws Exception {

        when(authentication.getPrincipal()).thenReturn(1L);

        when(jobService.updateJob(eq(10L), any(), eq(1L)))
                .thenReturn(job);

        mockMvc.perform(put("/api/jobs/10")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validJobJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title")
                        .value("Java Backend Developer"));

        verify(jobService).updateJob(eq(10L), any(), eq(1L));
    }

    @Test
    void updateJob_shouldReturnBadRequest_whenSalaryIsNotPositive()
            throws Exception {

        String invalidJson = validJobJson()
                .replace("600000", "0");

        mockMvc.perform(put("/api/jobs/10")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService);
    }

    @Test
    void deleteJob_shouldReturnNoContent() throws Exception {

        when(authentication.getPrincipal()).thenReturn(1L);

        mockMvc.perform(delete("/api/jobs/10")
                .principal(authentication))
                .andExpect(status().isNoContent());

        verify(jobService).deleteJob(10L, 1L);
    }

    @Test
    void searchActiveJobs_shouldReturnMatchingJobs() throws Exception {

        when(jobService.searchActiveJobs("Java", "Hyderabad"))
                .thenReturn(List.of(job));

        mockMvc.perform(get("/api/jobs/search")
                .param("keyword", "Java")
                .param("location", "Hyderabad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title")
                        .value("Java Backend Developer"))
                .andExpect(jsonPath("$[0].recruiterId").value(1));

        verify(jobService).searchActiveJobs("Java", "Hyderabad");
    }

    @Test
    void getAllActiveJobs_shouldReturnPaginatedJobs() throws Exception {

        when(jobService.getActiveJobs(any(Pageable.class)))
                .thenReturn(new PageImpl<>(
                        List.of(job),
                        PageRequest.of(0, 10),
                        1));

        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(10));

        verify(jobService).getActiveJobs(any(Pageable.class));
    }

    @Test
    void getAllActiveJobs_shouldRejectNegativePage() throws Exception {

        mockMvc.perform(get("/api/jobs").param("page", "-1"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService);
    }

    @Test
    void getAllActiveJobs_shouldRejectInvalidPageSize() throws Exception {

        mockMvc.perform(get("/api/jobs").param("size", "101"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService);
    }

    @Test
    void getAllActiveJobs_shouldRejectZeroPageSize() throws Exception {

        mockMvc.perform(get("/api/jobs").param("size", "0"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService);
    }

    @Test
    void getAllActiveJobs_shouldRejectInvalidSortField() throws Exception {

        mockMvc.perform(get("/api/jobs").param("sortBy", "password"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService);
    }

    @Test
    void getAllActiveJobs_shouldRejectInvalidSortDirection()
            throws Exception {

        mockMvc.perform(get("/api/jobs").param("direction", "sideways"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(jobService);
    }

    @Test
    void getAllActiveJobs_shouldAcceptValidCustomSorting()
            throws Exception {

        when(jobService.getActiveJobs(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(job)));

        mockMvc.perform(get("/api/jobs")
                .param("page", "1")
                .param("size", "5")
                .param("sortBy", "title")
                .param("direction", "asc"))
                .andExpect(status().isOk());

        verify(jobService).getActiveJobs(any(Pageable.class));
    }

    @Test
    void getApplicantsForJob_shouldReturnApplications() throws Exception {

        when(authentication.getPrincipal()).thenReturn(1L);

        ApplicationResponse response = new ApplicationResponse();
        response.setApplicationId(100L);
        response.setJobId(10L);
        response.setJobTitle("Java Backend Developer");
        response.setCompanyName("HireHub Technologies");
        response.setLocation("Hyderabad");
        response.setStatus(ApplicationStatus.APPLIED);

        when(applicationService.getApplicantsForJob(10L, 1L))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/jobs/10/applications")
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].applicationId").value(100))
                .andExpect(jsonPath("$[0].jobId").value(10))
                .andExpect(jsonPath("$[0].jobTitle")
                        .value("Java Backend Developer"));

        verify(applicationService).getApplicantsForJob(10L, 1L);
    }
}
