
package com.hirehub;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hirehub.dto.JobRecommendationResponse;
import com.hirehub.entity.AccountStatus;
import com.hirehub.entity.CandidatePreference;
import com.hirehub.entity.Job;
import com.hirehub.entity.JobStatus;
import com.hirehub.entity.User;
import com.hirehub.exception.CandidatePreferenceNotFoundException;
import com.hirehub.exception.ForbiddenAccessException;
import com.hirehub.exception.UserNotFoundException;
import com.hirehub.repository.ApplicationRepository;
import com.hirehub.repository.CandidatePreferenceRepository;
import com.hirehub.repository.JobRepository;
import com.hirehub.repository.SavedJobRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.JobRecommendationService;

@ExtendWith(MockitoExtension.class)
class JobRecommendationServiceTest {

    @Mock
    private CandidatePreferenceRepository preferenceRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private SavedJobRepository savedJobRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private JobRecommendationService recommendationService;

    private User candidate;
    private CandidatePreference preference;

    @BeforeEach
    void setUp() {
        candidate = new User();
        candidate.setId(1L);
        candidate.setRole("CANDIDATE");
        candidate.setAccountStatus(AccountStatus.ACTIVE);

        preference = new CandidatePreference();
        preference.setCandidate(candidate);
        preference.setSkills(Set.of("Java", "SQL"));
        preference.setPreferredLocations(Set.of("Hyderabad"));
        preference.setExperienceLevel("FRESHER");
        preference.setRemotePreference(true);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));
    }

    @Test
    void getRecommendationsWithFullMatchSuccessfully() {
        Job job = createJob(
                10L, "Java, SQL, Spring", "Hyderabad",
                "FRESHER", LocalDateTime.now().minusDays(2));

        job.setSalary(new BigDecimal("600000"));

        stubRecommendationData(List.of(job), List.of(10L), List.of(10L));

        List<JobRecommendationResponse> responses =
                recommendationService.getRecommendations(1L);

        assertEquals(1, responses.size());

        JobRecommendationResponse response = responses.get(0);

        assertEquals(10L, response.getJobId());
        assertEquals("Java Developer", response.getTitle());
        assertEquals("ABC Technologies", response.getCompanyName());
        assertEquals("Hyderabad", response.getLocation());
        assertEquals(new BigDecimal("600000"), response.getSalary());

        assertEquals(50, response.getSkillsScore());
        assertEquals(25, response.getLocationScore());
        assertEquals(25, response.getExperienceScore());
        assertEquals(100, response.getMatchPercentage());

        assertTrue(response.isApplied());
        assertTrue(response.isSaved());
        assertTrue(response.isNew());

        assertEquals(List.of("java", "sql", "spring"),
                response.getRequiredSkills());

        verify(jobRepository).findByDeletedFalseAndStatus(JobStatus.OPEN);
    }

    @Test
    void getRecommendationsWithPartialMatchCalculatesScoresCorrectly() {
        Job job = createJob(
                11L, "Java", "Mumbai",
                "0-1", LocalDateTime.now().minusDays(10));

        stubRecommendationData(List.of(job), List.of(), List.of());

        JobRecommendationResponse response =
                recommendationService.getRecommendations(1L).get(0);

        assertEquals(25, response.getSkillsScore());
        assertEquals(10, response.getLocationScore());
        assertEquals(15, response.getExperienceScore());
        assertEquals(50, response.getMatchPercentage());
    }

    @Test
    void getRecommendationsWhenNoOpenJobsReturnsEmptyList() {
        stubRecommendationData(List.of(), List.of(), List.of());

        List<JobRecommendationResponse> responses =
                recommendationService.getRecommendations(1L);

        assertNotNull(responses);
        assertTrue(responses.isEmpty());
    }

    @Test
    void getRecommendationsWhenCandidateDoesNotExistThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> recommendationService.getRecommendations(1L));

        verifyNoInteractions(
                preferenceRepository,
                jobRepository,
                applicationRepository,
                savedJobRepository);
    }

    @Test
    void getRecommendationsWhenUserIsNotCandidateThrowsException() {
        candidate.setRole("RECRUITER");

        assertThrows(ForbiddenAccessException.class,
                () -> recommendationService.getRecommendations(1L));

        verifyNoInteractions(
                preferenceRepository,
                jobRepository,
                applicationRepository,
                savedJobRepository);
    }

    @Test
    void getRecommendationsWhenCandidateIsInactiveThrowsException() {
        candidate.setAccountStatus(AccountStatus.INACTIVE);

        assertThrows(ForbiddenAccessException.class,
                () -> recommendationService.getRecommendations(1L));

        verifyNoInteractions(
                preferenceRepository,
                jobRepository,
                applicationRepository,
                savedJobRepository);
    }

    @Test
    void getRecommendationsWhenPreferencesDoNotExistThrowsException() {
        when(preferenceRepository.findByCandidateId(1L))
                .thenReturn(Optional.empty());

        assertThrows(CandidatePreferenceNotFoundException.class,
                () -> recommendationService.getRecommendations(1L));

        verifyNoInteractions(
                jobRepository,
                applicationRepository,
                savedJobRepository);
    }

    @Test
    void getRecommendationsWhenJobIsNotAppliedOrSavedSetsFlagsFalse() {
        Job job = createJob(
                12L, "Java, SQL", "Hyderabad",
                "FRESHER", LocalDateTime.now());

        stubRecommendationData(List.of(job), List.of(), List.of());

        JobRecommendationResponse response =
                recommendationService.getRecommendations(1L).get(0);

        assertFalse(response.isApplied());
        assertFalse(response.isSaved());
    }

    @Test
    void getRecommendationsIdentifiesRecentAndOldJobsCorrectly() {
        LocalDateTime now = LocalDateTime.now();

        Job recentJob = createJob(
                13L, "Java", "Hyderabad",
                "FRESHER", now.minusDays(2));

        Job oldJob = createJob(
                14L, "Java", "Hyderabad",
                "FRESHER", now.minusDays(9));

        stubRecommendationData(
                List.of(recentJob, oldJob), List.of(), List.of());

        List<JobRecommendationResponse> responses =
                recommendationService.getRecommendations(1L);

        JobRecommendationResponse recentResponse = responses.stream()
                .filter(response -> response.getJobId().equals(13L))
                .findFirst()
                .orElseThrow();

        JobRecommendationResponse oldResponse = responses.stream()
                .filter(response -> response.getJobId().equals(14L))
                .findFirst()
                .orElseThrow();

        assertTrue(recentResponse.isNew());
        assertFalse(oldResponse.isNew());
    }

    @Test
    void getRecommendationsWhenJobCreationDateIsNullSetsNewFlagFalse() {
        Job job = createJob(
                15L, "Java", "Hyderabad", "FRESHER", null);

        stubRecommendationData(List.of(job), List.of(), List.of());

        JobRecommendationResponse response =
                recommendationService.getRecommendations(1L).get(0);

        assertNull(response.getCreatedAt());
        assertFalse(response.isNew());
    }

    @Test
    void getRecommendationsNormalizesSkillAliases() {
        preference.setSkills(
                Set.of("JS", "Spring Framework", "My SQL"));

        Job job = createJob(
                16L, "javascript, spring, mysql",
                "Hyderabad", "FRESHER", LocalDateTime.now());

        stubRecommendationData(List.of(job), List.of(), List.of());

        JobRecommendationResponse response =
                recommendationService.getRecommendations(1L).get(0);

        assertEquals(50, response.getSkillsScore());
        assertEquals(
                List.of("javascript", "spring", "mysql"),
                response.getRequiredSkills());
    }

    @Test
    void getRecommendationsSortsByMatchPercentageDescending() {
        Job fullMatch = createJob(
                17L, "Java, SQL", "Hyderabad",
                "FRESHER", LocalDateTime.now().minusDays(5));

        Job partialMatch = createJob(
                18L, "Java", "Mumbai",
                "0-1", LocalDateTime.now());

        stubRecommendationData(
                List.of(partialMatch, fullMatch), List.of(), List.of());

        List<JobRecommendationResponse> responses =
                recommendationService.getRecommendations(1L);

        assertEquals(17L, responses.get(0).getJobId());
        assertEquals(18L, responses.get(1).getJobId());

        assertTrue(responses.get(0).getMatchPercentage()
                > responses.get(1).getMatchPercentage());
    }

    @Test
    void getRecommendationsWithEqualScoresSortsNewestFirst() {
        LocalDateTime now = LocalDateTime.now();

        Job olderJob = createJob(
                19L, "Java, SQL", "Hyderabad",
                "FRESHER", now.minusDays(3));

        Job newerJob = createJob(
                20L, "Java, SQL", "Hyderabad",
                "FRESHER", now.minusDays(1));

        stubRecommendationData(
                List.of(olderJob, newerJob), List.of(), List.of());

        List<JobRecommendationResponse> responses =
                recommendationService.getRecommendations(1L);

        assertEquals(20L, responses.get(0).getJobId());
        assertEquals(19L, responses.get(1).getJobId());

        assertEquals(
                responses.get(0).getMatchPercentage(),
                responses.get(1).getMatchPercentage());
    }

    @Test
    void getRecommendationsPlacesNullCreationDatesLastForEqualScores() {
        Job datedJob = createJob(
                21L, "Java, SQL", "Hyderabad",
                "FRESHER", LocalDateTime.now());

        Job undatedJob = createJob(
                22L, "Java, SQL", "Hyderabad",
                "FRESHER", null);

        stubRecommendationData(
                List.of(undatedJob, datedJob), List.of(), List.of());

        List<JobRecommendationResponse> responses =
                recommendationService.getRecommendations(1L);

        assertEquals(21L, responses.get(0).getJobId());
        assertEquals(22L, responses.get(1).getJobId());
    }

    @Test
    void getRecommendationsWhenLocationAndExperienceAreMissingScoresZero() {
        Job job = createJob(
                23L, "Java, SQL", null, null, LocalDateTime.now());

        stubRecommendationData(List.of(job), List.of(), List.of());

        JobRecommendationResponse response =
                recommendationService.getRecommendations(1L).get(0);

        assertEquals(50, response.getSkillsScore());
        assertEquals(0, response.getLocationScore());
        assertEquals(0, response.getExperienceScore());
        assertEquals(50, response.getMatchPercentage());
    }

    @Test
    void getRecommendationsWhenNoSkillsMatchReturnsZeroSkillScore() {
        Job job = createJob(
                24L, "Python, Django", "Hyderabad",
                "FRESHER", LocalDateTime.now());

        stubRecommendationData(List.of(job), List.of(), List.of());

        JobRecommendationResponse response =
                recommendationService.getRecommendations(1L).get(0);

        assertEquals(0, response.getSkillsScore());
        assertEquals(25, response.getLocationScore());
        assertEquals(25, response.getExperienceScore());
        assertEquals(50, response.getMatchPercentage());
    }

    private void stubRecommendationData(
            List<Job> jobs,
            List<Long> appliedJobIds,
            List<Long> savedJobIds) {

        when(preferenceRepository.findByCandidateId(1L))
                .thenReturn(Optional.of(preference));

        when(jobRepository.findByDeletedFalseAndStatus(JobStatus.OPEN))
                .thenReturn(jobs);

        when(applicationRepository.findAppliedJobIdsByCandidateId(1L))
                .thenReturn(appliedJobIds);

        when(savedJobRepository.findSavedJobIdsByCandidateId(1L))
                .thenReturn(savedJobIds);
    }

    private Job createJob(
            Long id,
            String requiredSkills,
            String location,
            String experienceLevel,
            LocalDateTime createdAt) {

        Job job = new Job();
        job.setId(id);
        job.setTitle("Java Developer");
        job.setCompanyName("ABC Technologies");
        job.setRequiredSkills(requiredSkills);
        job.setLocation(location);
        job.setExperienceLevel(experienceLevel);
        job.setSalary(new BigDecimal("500000"));
        job.setStatus(JobStatus.OPEN);
        job.setCreatedAt(createdAt);

        return job;
    }
}
