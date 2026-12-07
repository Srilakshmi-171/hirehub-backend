
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hirehub.dto.RecruiterProfileRequest;
import com.hirehub.dto.RecruiterProfileResponse;
import com.hirehub.entity.RecruiterProfile;
import com.hirehub.entity.User;
import com.hirehub.exception.ForbiddenAccessException;
import com.hirehub.exception.RecruiterProfileAlreadyExistsException;
import com.hirehub.exception.RecruiterProfileNotFoundException;
import com.hirehub.exception.UserNotFoundException;
import com.hirehub.repository.RecruiterProfileRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.RecruiterProfileService;

@ExtendWith(MockitoExtension.class)
class RecruiterProfileServiceTest {

    @Mock
    private RecruiterProfileRepository recruiterProfileRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RecruiterProfileService recruiterProfileService;

    private User recruiter;
    private RecruiterProfile profile;
    private RecruiterProfileRequest request;

    @BeforeEach
    void setUp() {
        recruiter = new User();
        recruiter.setId(1L);
        recruiter.setName("Recruiter One");
        recruiter.setEmail("recruiter@example.com");
        recruiter.setRole("RECRUITER");

        request = createRequest();
        profile = createProfile();
    }

    @Test
    void getMyProfileSuccessfully() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));
        when(recruiterProfileRepository.findByUserId(1L))
                .thenReturn(Optional.of(profile));

        RecruiterProfileResponse response =
                recruiterProfileService.getMyProfile(1L);

        assertProfileResponse(response, profile);
        verify(userRepository).findById(1L);
        verify(recruiterProfileRepository).findByUserId(1L);
    }

    @Test
    void getMyProfileWhenUserDoesNotExistThrowsException() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> recruiterProfileService.getMyProfile(1L));

        verify(recruiterProfileRepository, never()).findByUserId(any());
    }

    @Test
    void getMyProfileWhenUserIsNotRecruiterThrowsException() {
        recruiter.setRole("CANDIDATE");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));

        assertThrows(ForbiddenAccessException.class,
                () -> recruiterProfileService.getMyProfile(1L));

        verify(recruiterProfileRepository, never()).findByUserId(any());
    }

    @Test
    void getMyProfileWhenProfileDoesNotExistThrowsException() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));
        when(recruiterProfileRepository.findByUserId(1L))
                .thenReturn(Optional.empty());

        assertThrows(RecruiterProfileNotFoundException.class,
                () -> recruiterProfileService.getMyProfile(1L));
    }

    @Test
    void createMyProfileSuccessfully() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));
        when(recruiterProfileRepository.existsByUserId(1L))
                .thenReturn(false);
        when(recruiterProfileRepository.save(any(RecruiterProfile.class)))
                .thenAnswer(invocation -> {
                    RecruiterProfile saved = invocation.getArgument(0);
                    saved.setId(10L);
                    return saved;
                });

        RecruiterProfileResponse response =
                recruiterProfileService.createMyProfile(1L, request);

        assertEquals(10L, response.getProfileId());
        assertEquals(1L, response.getUserId());
        assertEquals("Recruiter One", response.getName());
        assertEquals("recruiter@example.com", response.getEmail());
        assertEquals("Tech Solutions", response.getCompanyName());
        assertEquals("HR Manager", response.getDesignation());
        assertEquals("https://example.com", response.getCompanyWebsite());
        assertEquals("Technology company", response.getCompanyDescription());
        assertEquals("Hyderabad", response.getCompanyLocation());
        assertEquals("9876543210", response.getContactNumber());

        verify(recruiterProfileRepository).save(any(RecruiterProfile.class));
    }

    @Test
    void createMyProfileWhenUserDoesNotExistThrowsException() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> recruiterProfileService.createMyProfile(1L, request));

        verify(recruiterProfileRepository, never()).save(any());
    }

    @Test
    void createMyProfileWhenUserIsNotRecruiterThrowsException() {
        recruiter.setRole("CANDIDATE");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));

        assertThrows(ForbiddenAccessException.class,
                () -> recruiterProfileService.createMyProfile(1L, request));

        verify(recruiterProfileRepository, never()).existsByUserId(any());
        verify(recruiterProfileRepository, never()).save(any());
    }

    @Test
    void createMyProfileWhenProfileAlreadyExistsThrowsException() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));
        when(recruiterProfileRepository.existsByUserId(1L))
                .thenReturn(true);

        assertThrows(RecruiterProfileAlreadyExistsException.class,
                () -> recruiterProfileService.createMyProfile(1L, request));

        verify(recruiterProfileRepository, never()).save(any());
    }

    @Test
    void updateMyProfileSuccessfully() {
        RecruiterProfileRequest updatedRequest = createRequest();
        updatedRequest.setCompanyName("Updated Company");
        updatedRequest.setDesignation("Senior HR Manager");
        updatedRequest.setCompanyWebsite("https://updated.example.com");
        updatedRequest.setCompanyDescription("Updated description");
        updatedRequest.setCompanyLocation("Bangalore");
        updatedRequest.setContactNumber("9123456780");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));
        when(recruiterProfileRepository.findByUserId(1L))
                .thenReturn(Optional.of(profile));
        when(recruiterProfileRepository.save(any(RecruiterProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RecruiterProfileResponse response =
                recruiterProfileService.updateMyProfile(1L, updatedRequest);

        assertEquals("Updated Company", response.getCompanyName());
        assertEquals("Senior HR Manager", response.getDesignation());
        assertEquals("https://updated.example.com",
                response.getCompanyWebsite());
        assertEquals("Updated description",
                response.getCompanyDescription());
        assertEquals("Bangalore", response.getCompanyLocation());
        assertEquals("9123456780", response.getContactNumber());

        verify(recruiterProfileRepository).save(profile);
    }

    @Test
    void updateMyProfileWhenUserDoesNotExistThrowsException() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> recruiterProfileService.updateMyProfile(1L, request));

        verify(recruiterProfileRepository, never()).save(any());
    }

    @Test
    void updateMyProfileWhenUserIsNotRecruiterThrowsException() {
        recruiter.setRole("CANDIDATE");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));

        assertThrows(ForbiddenAccessException.class,
                () -> recruiterProfileService.updateMyProfile(1L, request));

        verify(recruiterProfileRepository, never()).findByUserId(any());
        verify(recruiterProfileRepository, never()).save(any());
    }

    @Test
    void updateMyProfileWhenProfileDoesNotExistThrowsException() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(recruiter));
        when(recruiterProfileRepository.findByUserId(1L))
                .thenReturn(Optional.empty());

        assertThrows(RecruiterProfileNotFoundException.class,
                () -> recruiterProfileService.updateMyProfile(1L, request));

        verify(recruiterProfileRepository, never()).save(any());
    }

    private RecruiterProfileRequest createRequest() {
        RecruiterProfileRequest profileRequest =
                new RecruiterProfileRequest();

        profileRequest.setCompanyName("Tech Solutions");
        profileRequest.setDesignation("HR Manager");
        profileRequest.setCompanyWebsite("https://example.com");
        profileRequest.setCompanyDescription("Technology company");
        profileRequest.setCompanyLocation("Hyderabad");
        profileRequest.setContactNumber("9876543210");

        return profileRequest;
    }

    private RecruiterProfile createProfile() {
        RecruiterProfile recruiterProfile = new RecruiterProfile();

        recruiterProfile.setId(10L);
        recruiterProfile.setUser(recruiter);
        recruiterProfile.setCompanyName("Tech Solutions");
        recruiterProfile.setDesignation("HR Manager");
        recruiterProfile.setCompanyWebsite("https://example.com");
        recruiterProfile.setCompanyDescription("Technology company");
        recruiterProfile.setCompanyLocation("Hyderabad");
        recruiterProfile.setContactNumber("9876543210");

        return recruiterProfile;
    }

    private void assertProfileResponse(
            RecruiterProfileResponse response,
            RecruiterProfile expected) {

        assertEquals(expected.getId(), response.getProfileId());
        assertEquals(expected.getUser().getId(), response.getUserId());
        assertEquals(expected.getUser().getName(), response.getName());
        assertEquals(expected.getUser().getEmail(), response.getEmail());
        assertEquals(expected.getCompanyName(), response.getCompanyName());
        assertEquals(expected.getDesignation(), response.getDesignation());
        assertEquals(expected.getCompanyWebsite(), response.getCompanyWebsite());
        assertEquals(expected.getCompanyDescription(),
                response.getCompanyDescription());
        assertEquals(expected.getCompanyLocation(),
                response.getCompanyLocation());
        assertEquals(expected.getContactNumber(), response.getContactNumber());
    }
}
