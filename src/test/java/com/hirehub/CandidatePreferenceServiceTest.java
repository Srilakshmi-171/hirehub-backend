
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hirehub.dto.PreferenceRequest;
import com.hirehub.dto.PreferenceResponse;
import com.hirehub.entity.AccountStatus;
import com.hirehub.entity.CandidatePreference;
import com.hirehub.entity.User;
import com.hirehub.exception.CandidatePreferenceAlreadyExistsException;
import com.hirehub.exception.CandidatePreferenceNotFoundException;
import com.hirehub.exception.ForbiddenAccessException;
import com.hirehub.exception.UserNotFoundException;
import com.hirehub.repository.CandidatePreferenceRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.CandidatePreferenceService;

@ExtendWith(MockitoExtension.class)
class CandidatePreferenceServiceTest {

    @Mock
    private CandidatePreferenceRepository preferenceRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CandidatePreferenceService preferenceService;

    private User candidate;
    private PreferenceRequest request;

    @BeforeEach
    void setUp() {
        candidate = new User();
        candidate.setId(1L);
        candidate.setRole("CANDIDATE");
        candidate.setAccountStatus(AccountStatus.ACTIVE);

        request = new PreferenceRequest();
        request.setSkills(Set.of("Java", "SQL"));
        request.setPreferredLocations(Set.of("Hyderabad", "Bangalore"));
        request.setExperienceLevel("FRESHER");
        request.setRemotePreference(true);
    }

    @Test
    void createPreferencesSuccessfully() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(preferenceRepository.existsByCandidateId(1L)).thenReturn(false);
        when(preferenceRepository.save(any(CandidatePreference.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PreferenceResponse response =
                preferenceService.createPreferences(1L, request);

        assertEquals(request.getSkills(), response.getSkills());
        assertEquals(request.getPreferredLocations(),
                response.getPreferredLocations());
        assertEquals("FRESHER", response.getExperienceLevel());
        assertTrue(response.isRemotePreference());

        verify(preferenceRepository).save(any(CandidatePreference.class));
    }

    @Test
    void createPreferencesWhenAlreadyExistsThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(preferenceRepository.existsByCandidateId(1L)).thenReturn(true);

        assertThrows(CandidatePreferenceAlreadyExistsException.class,
                () -> preferenceService.createPreferences(1L, request));

        verify(preferenceRepository, never()).save(any());
    }

    @Test
    void createPreferencesWhenCandidateDoesNotExistThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> preferenceService.createPreferences(1L, request));

        verify(preferenceRepository, never()).save(any());
    }

    @Test
    void createPreferencesWhenUserIsNotCandidateThrowsException() {
        candidate.setRole("RECRUITER");
        when(userRepository.findById(1L)).thenReturn(Optional.of(candidate));

        assertThrows(ForbiddenAccessException.class,
                () -> preferenceService.createPreferences(1L, request));

        verify(preferenceRepository, never()).save(any());
    }

    @Test
    void createPreferencesWhenCandidateIsInactiveThrowsException() {
        candidate.setAccountStatus(AccountStatus.INACTIVE);
        when(userRepository.findById(1L)).thenReturn(Optional.of(candidate));

        assertThrows(ForbiddenAccessException.class,
                () -> preferenceService.createPreferences(1L, request));

        verify(preferenceRepository, never()).save(any());
    }

    @Test
    void getPreferencesSuccessfully() {
        CandidatePreference preference = createPreference();

        when(userRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(preferenceRepository.findByCandidateId(1L))
                .thenReturn(Optional.of(preference));

        PreferenceResponse response = preferenceService.getPreferences(1L);

        assertEquals(10L, response.getId());
        assertEquals(Set.of("Java", "SQL"), response.getSkills());
        assertEquals(Set.of("Hyderabad"), response.getPreferredLocations());
        assertEquals("FRESHER", response.getExperienceLevel());
        assertTrue(response.isRemotePreference());
        assertEquals(preference.getCreatedAt(), response.getCreatedAt());
        assertEquals(preference.getUpdatedAt(), response.getUpdatedAt());
    }

    @Test
    void getPreferencesWhenCandidateDoesNotExistThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> preferenceService.getPreferences(1L));
    }

    @Test
    void getPreferencesWhenPreferencesDoNotExistThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(preferenceRepository.findByCandidateId(1L))
                .thenReturn(Optional.empty());

        assertThrows(CandidatePreferenceNotFoundException.class,
                () -> preferenceService.getPreferences(1L));
    }

    @Test
    void updatePreferencesSuccessfully() {
        CandidatePreference preference = createPreference();

        request.setSkills(Set.of("Spring Boot", "MySQL"));
        request.setPreferredLocations(Set.of("Chennai"));
        request.setExperienceLevel("0-1");
        request.setRemotePreference(false);

        when(userRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(preferenceRepository.findByCandidateId(1L))
                .thenReturn(Optional.of(preference));
        when(preferenceRepository.saveAndFlush(any(CandidatePreference.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PreferenceResponse response =
                preferenceService.updatePreferences(1L, request);

        assertEquals(Set.of("Spring Boot", "MySQL"), response.getSkills());
        assertEquals(Set.of("Chennai"), response.getPreferredLocations());
        assertEquals("0-1", response.getExperienceLevel());
        assertFalse(response.isRemotePreference());

        verify(preferenceRepository).saveAndFlush(preference);
    }

    @Test
    void updatePreferencesWhenCandidateDoesNotExistThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> preferenceService.updatePreferences(1L, request));

        verify(preferenceRepository, never())
                .saveAndFlush(any(CandidatePreference.class));
    }

    @Test
    void updatePreferencesWhenPreferencesDoNotExistThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(candidate));
        when(preferenceRepository.findByCandidateId(1L))
                .thenReturn(Optional.empty());

        assertThrows(CandidatePreferenceNotFoundException.class,
                () -> preferenceService.updatePreferences(1L, request));

        verify(preferenceRepository, never())
                .saveAndFlush(any(CandidatePreference.class));
    }

    private CandidatePreference createPreference() {
        CandidatePreference preference = new CandidatePreference();
        preference.setId(10L);
        preference.setCandidate(candidate);
        preference.setSkills(Set.of("Java", "SQL"));
        preference.setPreferredLocations(Set.of("Hyderabad"));
        preference.setExperienceLevel("FRESHER");
        preference.setRemotePreference(true);

        LocalDateTime now = LocalDateTime.now();
        preference.setCreatedAt(now.minusDays(1));
        preference.setUpdatedAt(now);

        return preference;
    }
}
