
package com.hirehub.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hirehub.dto.AdminJobResponse;
import com.hirehub.dto.AdminUserResponse;
import com.hirehub.dto.UpdateAccountStatusRequest;
import com.hirehub.entity.AccountStatus;
import com.hirehub.entity.JobStatus;
import com.hirehub.exception.GlobalExceptionHandler;
import com.hirehub.service.AdminService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock
    private AdminService adminService;

    @InjectMocks
    private AdminController adminController;

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    private static final String BASE_URL = "/api/admin";

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        mockMvc = MockMvcBuilders
                .standaloneSetup(adminController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private AdminUserResponse createUserResponse() {
        AdminUserResponse response = new AdminUserResponse();

        response.setId(10L);
        response.setName("Candidate One");
        response.setEmail("candidate@example.com");
        response.setRole("CANDIDATE");
        response.setAccountStatus(AccountStatus.ACTIVE);
        response.setCreatedAt(
                LocalDateTime.of(2026, 12, 1, 10, 0));

        return response;
    }

    private AdminJobResponse createJobResponse() {
        AdminJobResponse response = new AdminJobResponse();

        response.setId(100L);
        response.setTitle("Java Backend Developer");
        response.setCompanyName("ABC Technologies");
        response.setDescription("Java backend development role");
        response.setLocation("Hyderabad");
        response.setRequiredSkills("Java, Spring Boot, MySQL");
        response.setSalary(new BigDecimal("600000"));
        response.setVacancies(3);
        response.setExperienceLevel("Fresher");
        response.setStatus(JobStatus.OPEN);
        response.setCreatedAt(
                LocalDateTime.of(2026, 12, 1, 10, 0));
        response.setRecruiterId(42L);
        response.setDeleted(false);

        return response;
    }

    private UpdateAccountStatusRequest createStatusRequest(
            AccountStatus status) {

        UpdateAccountStatusRequest request =
                new UpdateAccountStatusRequest();

        request.setAccountStatus(status);

        return request;
    }

    // 1. Get all users

    @Test
    void getAllUsers_shouldReturnUserList() throws Exception {

        when(adminService.getAllUsers())
                .thenReturn(List.of(createUserResponse()));

        mockMvc.perform(get(BASE_URL + "/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].name").value("Candidate One"))
                .andExpect(jsonPath("$[0].email")
                        .value("candidate@example.com"))
                .andExpect(jsonPath("$[0].role").value("CANDIDATE"))
                .andExpect(jsonPath("$[0].accountStatus").value("ACTIVE"));

        verify(adminService).getAllUsers();
    }

    // 2. Get all users when the list is empty

    @Test
    void getAllUsers_shouldReturnEmptyList() throws Exception {

        when(adminService.getAllUsers()).thenReturn(List.of());

        mockMvc.perform(get(BASE_URL + "/users"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(adminService).getAllUsers();
    }

    // 3. Get user by ID

    @Test
    void getUserById_shouldReturnUser() throws Exception {

        when(adminService.getUserById(10L))
                .thenReturn(createUserResponse());

        mockMvc.perform(get(BASE_URL + "/users/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Candidate One"))
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"));

        verify(adminService).getUserById(10L);
    }

    // 4. Update account status successfully

    @Test
    void updateAccountStatus_shouldDeactivateUser() throws Exception {

        AdminUserResponse response = createUserResponse();
        response.setAccountStatus(AccountStatus.INACTIVE);

        when(adminService.updateAccountStatus(
                10L, AccountStatus.INACTIVE))
                .thenReturn(response);

        mockMvc.perform(patch(BASE_URL + "/users/10/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createStatusRequest(AccountStatus.INACTIVE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.accountStatus")
                        .value("INACTIVE"));

        verify(adminService).updateAccountStatus(
                10L, AccountStatus.INACTIVE);
    }

    // 5. Activate user successfully

    @Test
    void updateAccountStatus_shouldActivateUser() throws Exception {

        when(adminService.updateAccountStatus(
                10L, AccountStatus.ACTIVE))
                .thenReturn(createUserResponse());

        mockMvc.perform(patch(BASE_URL + "/users/10/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createStatusRequest(AccountStatus.ACTIVE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"));

        verify(adminService).updateAccountStatus(
                10L, AccountStatus.ACTIVE);
    }

    // 6. Reject missing account status

    @Test
    void updateAccountStatus_shouldRejectMissingStatus()
            throws Exception {

        UpdateAccountStatusRequest request =
                new UpdateAccountStatusRequest();

        mockMvc.perform(patch(BASE_URL + "/users/10/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adminService);
    }

    // 7. Reject invalid account status

    @Test
    void updateAccountStatus_shouldRejectInvalidStatus()
            throws Exception {

        String request = """
                {
                    "accountStatus": "SUSPENDED"
                }
                """;

        mockMvc.perform(patch(BASE_URL + "/users/10/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adminService);
    }

    // 8. Get all jobs

    @Test
    void getAllJobs_shouldReturnJobList() throws Exception {

        when(adminService.getAllJobs())
                .thenReturn(List.of(createJobResponse()));

        mockMvc.perform(get(BASE_URL + "/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].title")
                        .value("Java Backend Developer"))
                .andExpect(jsonPath("$[0].companyName")
                        .value("ABC Technologies"))
                .andExpect(jsonPath("$[0].recruiterId").value(42))
                .andExpect(jsonPath("$[0].deleted").value(false));

        verify(adminService).getAllJobs();
    }

    // 9. Get all jobs when the list is empty

    @Test
    void getAllJobs_shouldReturnEmptyList() throws Exception {

        when(adminService.getAllJobs()).thenReturn(List.of());

        mockMvc.perform(get(BASE_URL + "/jobs"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(adminService).getAllJobs();
    }

    // 10. Get job by ID

    @Test
    void getJobById_shouldReturnJob() throws Exception {

        when(adminService.getJobById(100L))
                .thenReturn(createJobResponse());

        mockMvc.perform(get(BASE_URL + "/jobs/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.title")
                        .value("Java Backend Developer"))
                .andExpect(jsonPath("$.status").value("OPEN"));

        verify(adminService).getJobById(100L);
    }

    // 11. Remove job successfully

    @Test
    void removeJob_shouldReturnSuccessMessage() throws Exception {

        doNothing().when(adminService).removeJob(100L);

        mockMvc.perform(patch(BASE_URL + "/jobs/100/remove"))
                .andExpect(status().isOk())
                .andExpect(content().string("Job removed successfully"));

        verify(adminService).removeJob(100L);
    }
}
