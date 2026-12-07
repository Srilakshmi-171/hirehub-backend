
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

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

import com.hirehub.dto.AdminJobResponse;
import com.hirehub.dto.AdminUserResponse;
import com.hirehub.entity.AccountStatus;
import com.hirehub.entity.Job;
import com.hirehub.entity.JobStatus;
import com.hirehub.entity.User;
import com.hirehub.exception.JobNotFoundException;
import com.hirehub.exception.UserNotFoundException;
import com.hirehub.repository.JobRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.AdminService;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JobRepository jobRepository;

    @InjectMocks
    private AdminService adminService;

    private User user;
    private User recruiter;
    private Job job;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setName("Candidate One");
        user.setEmail("candidate@example.com");
        user.setRole("CANDIDATE");
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setCreatedAt(LocalDateTime.of(2026, 1, 10, 10, 0));

        recruiter = new User();
        recruiter.setId(2L);
        recruiter.setName("Recruiter One");
        recruiter.setEmail("recruiter@example.com");
        recruiter.setRole("RECRUITER");

        job = new Job();
        job.setId(10L);
        job.setTitle("Java Developer");
        job.setCompanyName("Tech Solutions");
        job.setDescription("Backend development role");
        job.setLocation("Hyderabad");
        job.setRequiredSkills("Java, Spring Boot, MySQL");
        job.setSalary(new BigDecimal("600000"));
        job.setVacancies(3);
        job.setExperienceLevel("FRESHER");
        job.setStatus(JobStatus.OPEN);
        job.setCreatedAt(LocalDateTime.of(2026, 2, 1, 9, 0));
        job.setRecruiter(recruiter);
        job.setDeleted(false);
    }

    @Test
    void getAllUsersSuccessfully() {
        when(userRepository.findAll()).thenReturn(List.of(user));

        List<AdminUserResponse> responses = adminService.getAllUsers();

        assertEquals(1, responses.size());
        assertUserResponse(responses.get(0), user);

        verify(userRepository).findAll();
    }

    @Test
    void getAllUsersWhenNoUsersExistReturnsEmptyList() {
        when(userRepository.findAll()).thenReturn(List.of());

        List<AdminUserResponse> responses = adminService.getAllUsers();

        assertTrue(responses.isEmpty());
    }

    @Test
    void getUserByIdSuccessfully() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        AdminUserResponse response = adminService.getUserById(1L);

        assertUserResponse(response, user);
    }

    @Test
    void getUserByIdWhenUserDoesNotExistThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> adminService.getUserById(1L));
    }

    @Test
    void updateAccountStatusSuccessfully() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AdminUserResponse response =
                adminService.updateAccountStatus(1L, AccountStatus.INACTIVE);

        assertEquals(AccountStatus.INACTIVE, user.getAccountStatus());
        assertEquals(AccountStatus.INACTIVE, response.getAccountStatus());

        verify(userRepository).save(user);
    }

    @Test
    void updateAccountStatusWhenUserDoesNotExistThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> adminService.updateAccountStatus(
                        1L, AccountStatus.INACTIVE));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void getAllJobsSuccessfully() {
        when(jobRepository.findAll()).thenReturn(List.of(job));

        List<AdminJobResponse> responses = adminService.getAllJobs();

        assertEquals(1, responses.size());
        assertJobResponse(responses.get(0), job);

        verify(jobRepository).findAll();
    }

    @Test
    void getAllJobsIncludesDeletedJobs() {
        job.setDeleted(true);
        when(jobRepository.findAll()).thenReturn(List.of(job));

        List<AdminJobResponse> responses = adminService.getAllJobs();

        assertEquals(1, responses.size());
        assertTrue(responses.get(0).isDeleted());
    }

    @Test
    void getAllJobsWhenNoJobsExistReturnsEmptyList() {
        when(jobRepository.findAll()).thenReturn(List.of());

        List<AdminJobResponse> responses = adminService.getAllJobs();

        assertTrue(responses.isEmpty());
    }

    @Test
    void getJobByIdSuccessfully() {
        when(jobRepository.findById(10L)).thenReturn(Optional.of(job));

        AdminJobResponse response = adminService.getJobById(10L);

        assertJobResponse(response, job);
    }

    @Test
    void getJobByIdWhenJobDoesNotExistThrowsException() {
        when(jobRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(JobNotFoundException.class,
                () -> adminService.getJobById(10L));
    }

    @Test
    void removeJobSuccessfully() {
        when(jobRepository.findById(10L)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(Job.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        adminService.removeJob(10L);

        assertTrue(job.isDeleted());
        verify(jobRepository).save(job);
    }

    @Test
    void removeJobWhenJobDoesNotExistThrowsException() {
        when(jobRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(JobNotFoundException.class,
                () -> adminService.removeJob(10L));

        verify(jobRepository, never()).save(any(Job.class));
    }

    @Test
    void getJobByIdReturnsDeletedJob() {
        job.setDeleted(true);
        when(jobRepository.findById(10L)).thenReturn(Optional.of(job));

        AdminJobResponse response = adminService.getJobById(10L);

        assertTrue(response.isDeleted());
        assertEquals(10L, response.getId());
    }

    private void assertUserResponse(
            AdminUserResponse response, User expected) {

        assertEquals(expected.getId(), response.getId());
        assertEquals(expected.getName(), response.getName());
        assertEquals(expected.getEmail(), response.getEmail());
        assertEquals(expected.getRole(), response.getRole());
        assertEquals(expected.getAccountStatus(), response.getAccountStatus());
        assertEquals(expected.getCreatedAt(), response.getCreatedAt());
    }

    private void assertJobResponse(
            AdminJobResponse response, Job expected) {

        assertEquals(expected.getId(), response.getId());
        assertEquals(expected.getTitle(), response.getTitle());
        assertEquals(expected.getCompanyName(), response.getCompanyName());
        assertEquals(expected.getDescription(), response.getDescription());
        assertEquals(expected.getLocation(), response.getLocation());
        assertEquals(expected.getRequiredSkills(), response.getRequiredSkills());
        assertEquals(expected.getSalary(), response.getSalary());
        assertEquals(expected.getVacancies(), response.getVacancies());
        assertEquals(expected.getExperienceLevel(), response.getExperienceLevel());
        assertEquals(expected.getStatus(), response.getStatus());
        assertEquals(expected.getCreatedAt(), response.getCreatedAt());
        assertEquals(expected.getRecruiter().getId(), response.getRecruiterId());
        assertEquals(expected.isDeleted(), response.isDeleted());
    }
}
