
package com.hirehub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.hirehub.dto.RegisterUserRequest;
import com.hirehub.dto.UpdateCandidateProfileRequest;
import com.hirehub.dto.UserResponse;
import com.hirehub.entity.User;
import com.hirehub.exception.DuplicateEmailException;
import com.hirehub.exception.InvalidUserIdException;
import com.hirehub.exception.UserNotFoundException;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.UserService;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    // Helper method
    private User createUser(Long id, String name, String email, String role) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setRole(role);
        return user;
    }

    // 1. Invalid user IDs
    @Test
    void invalidInputTest() {
        assertThrows(InvalidUserIdException.class,
                () -> userService.getUserById(-1L));

        assertThrows(InvalidUserIdException.class,
                () -> userService.getUserById(0L));

        verify(userRepository, never()).findById(anyLong());
    }

    // 2. Successful user registration and password encoding
    @Test
    void registerUserPasswordHashTest() {
        RegisterUserRequest request = new RegisterUserRequest();
        request.setName("Test Candidate");
        request.setPassword("TestPass123");
        request.setEmail("test@example.com");

        User savedUser = createUser(
                1L, "Test Candidate", "test@example.com", "CANDIDATE");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("TestPass123"))
                .thenReturn("mocked-bcrypt-hash");

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        UserResponse response = userService.registerUser(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User capturedUser = userCaptor.getValue();

        assertEquals("Test Candidate", capturedUser.getName());
        assertEquals("test@example.com", capturedUser.getEmail());
        assertEquals("CANDIDATE", capturedUser.getRole());

        assertEquals("mocked-bcrypt-hash", capturedUser.getPassword());
        assertNotEquals("TestPass123", capturedUser.getPassword());

        assertEquals(1L, response.getId());
        assertEquals("Test Candidate", response.getName());
        assertEquals("test@example.com", response.getEmail());
        assertEquals("CANDIDATE", response.getRole());

        verify(passwordEncoder).encode("TestPass123");
    }

    // 3. Duplicate email registration
    @Test
    void registerUserDuplicateEmailTest() {
        RegisterUserRequest request = new RegisterUserRequest();
        request.setName("Test Candidate");
        request.setEmail("test@example.com");
        request.setPassword("TestPass123");

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(true);

        assertThrows(DuplicateEmailException.class,
                () -> userService.registerUser(request));

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
    }

    // 4. Successful user retrieval
    @Test
    void getUserByIdSuccessTest() {
        User user = createUser(
                1L, "Test Candidate", "test@example.com", "CANDIDATE");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        UserResponse response = userService.getUserById(1L);

        assertEquals(1L, response.getId());
        assertEquals("Test Candidate", response.getName());
        assertEquals("test@example.com", response.getEmail());
        assertEquals("CANDIDATE", response.getRole());

        verify(userRepository).findById(1L);
    }

    // 5. User not found
    @Test
    void getUserByIdNotFoundTest() {
        when(userRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> userService.getUserById(100L));

        verify(userRepository).findById(100L);
    }

    // 6. Successful candidate profile update
    @Test
    void updateCandidateProfileSuccessTest() {
        User user = createUser(
                1L, "Old Name", "test@example.com", "CANDIDATE");

        UpdateCandidateProfileRequest request =
                new UpdateCandidateProfileRequest();

        request.setName("Updated Name");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response =
                userService.updateCandidateProfile(1L, request);

        assertEquals("Updated Name", response.getName());
        assertEquals(1L, response.getId());
        assertEquals("test@example.com", response.getEmail());
        assertEquals("CANDIDATE", response.getRole());

        verify(userRepository).save(user);
    }

    // 7. Candidate profile update when user does not exist
    @Test
    void updateCandidateProfileUserNotFoundTest() {
        UpdateCandidateProfileRequest request =
                new UpdateCandidateProfileRequest();

        request.setName("Updated Name");

        when(userRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> userService.updateCandidateProfile(100L, request));

        verify(userRepository, never()).save(any(User.class));
    }

    // 8. Non-candidate cannot update candidate profile
    @Test
    void updateCandidateProfileAccessDeniedTest() {
        User recruiter = createUser(
                2L, "Test Recruiter", "recruiter@example.com", "RECRUITER");

        UpdateCandidateProfileRequest request =
                new UpdateCandidateProfileRequest();

        request.setName("Updated Name");

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(recruiter));

        assertThrows(AccessDeniedException.class,
                () -> userService.updateCandidateProfile(2L, request));

        verify(userRepository, never()).save(any(User.class));
    }
}
