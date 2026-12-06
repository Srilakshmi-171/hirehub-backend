
package com.hirehub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.hirehub.dto.LoginRequest;
import com.hirehub.dto.LoginResponse;
import com.hirehub.entity.AccountStatus;
import com.hirehub.entity.User;
import com.hirehub.repository.UserRepository;
import com.hirehub.security.JwtService;
import com.hirehub.service.AuthService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private LoginRequest createRequest(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }

    private User createActiveUser() {
        User user = new User();
        user.setId(1L);
        user.setName("Test Candidate");
        user.setEmail("candidate@example.com");
        user.setPassword("stored-bcrypt-hash");
        user.setAccountStatus(AccountStatus.ACTIVE);
        return user;
    }

    @Test
    void loginWithCorrectCredentialsShouldReturnToken() {
        LoginRequest request = createRequest(
                "candidate@example.com", "CorrectPass123");
        User user = createActiveUser();

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches(
                request.getPassword(), user.getPassword()))
                .thenReturn(true);
        when(jwtService.generateToken(user))
                .thenReturn("mock-jwt-token");

        LoginResponse response = authService.login(request);

        assertEquals("mock-jwt-token", response.getToken());
        verify(userRepository).findByEmail("candidate@example.com");
        verify(passwordEncoder).matches(
                "CorrectPass123", "stored-bcrypt-hash");
        verify(jwtService).generateToken(user);
    }

    @Test
    void loginShouldGenerateTokenOnlyAfterPasswordValidation() {
        LoginRequest request = createRequest(
                "candidate@example.com", "CorrectPass123");
        User user = createActiveUser();

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString()))
                .thenReturn(true);
        when(jwtService.generateToken(user))
                .thenReturn("mock-jwt-token");

        authService.login(request);

        var order = inOrder(userRepository, passwordEncoder, jwtService);
        order.verify(userRepository).findByEmail(request.getEmail());
        order.verify(passwordEncoder).matches(
                request.getPassword(), user.getPassword());
        order.verify(jwtService).generateToken(user);
    }

    @Test
    void loginWithWrongPasswordShouldThrowException() {
        LoginRequest request = createRequest(
                "candidate@example.com", "WrongPass123");
        User user = createActiveUser();

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches(
                request.getPassword(), user.getPassword()))
                .thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> authService.login(request));

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void loginWithUnknownEmailShouldThrowException() {
        LoginRequest request = createRequest(
                "unknown@example.com", "SomePass123");

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class,
                () -> authService.login(request));

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void loginWithInactiveAccountShouldThrowException() {
        LoginRequest request = createRequest(
                "candidate@example.com", "CorrectPass123");
        User user = createActiveUser();
        user.setAccountStatus(AccountStatus.INACTIVE);

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(request));

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void loginWithNullAccountStatusShouldThrowException() {
        LoginRequest request = createRequest(
                "candidate@example.com", "CorrectPass123");
        User user = createActiveUser();
        user.setAccountStatus(null);

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(request));

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void loginWithActiveAccountShouldCheckPassword() {
        LoginRequest request = createRequest(
                "candidate@example.com", "CorrectPass123");
        User user = createActiveUser();

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches(
                request.getPassword(), user.getPassword()))
                .thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("token");

        authService.login(request);

        verify(passwordEncoder).matches(
                request.getPassword(), user.getPassword());
    }

    @Test
    void loginShouldNotGenerateTokenWhenPasswordIsIncorrect() {
        LoginRequest request = createRequest(
                "candidate@example.com", "WrongPass123");
        User user = createActiveUser();

        when(userRepository.findByEmail(request.getEmail()))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString()))
                .thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> authService.login(request));

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void loginShouldLookupUserUsingProvidedEmail() {
        LoginRequest request = createRequest(
                "specific@example.com", "CorrectPass123");
        User user = createActiveUser();

        when(userRepository.findByEmail("specific@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString()))
                .thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("token");

        authService.login(request);

        verify(userRepository).findByEmail("specific@example.com");
    }
}
