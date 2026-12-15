
package com.hirehub;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.mysql.MySQLContainer;

import com.hirehub.entity.AccountStatus;
import com.hirehub.entity.Application;
import com.hirehub.entity.ApplicationStatus;
import com.hirehub.entity.CandidateResume;
import com.hirehub.entity.Job;
import com.hirehub.entity.JobStatus;
import com.hirehub.entity.User;
import com.hirehub.repository.ApplicationRepository;
import com.hirehub.repository.CandidateResumeRepository;
import com.hirehub.repository.JobRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.security.JwtService;
import com.hirehub.service.EmailService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class HirehubBackendApplicationTests {

	static final MySQLContainer mysql = new MySQLContainer("mysql:8.0.35");

	static {
		mysql.start();
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private CandidateResumeRepository candidateResumeRepository;

	@Autowired
	private JobRepository jobRepository;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ApplicationRepository applicationRepository;

	@MockitoBean
	private EmailService emailService;

	@DynamicPropertySource
	static void configureDatabase(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", mysql::getJdbcUrl);
		registry.add("spring.datasource.username", mysql::getUsername);
		registry.add("spring.datasource.password", mysql::getPassword);
	}

	// Application context and basic authentication tests

	@Test
	void contextLoads() {
	}

	@Test
	void unauthenticatedRequestShouldReturn401() throws Exception {
		mockMvc.perform(get("/api/jobs")).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401)).andExpect(jsonPath("$.error").value("Unauthorized"))
				.andExpect(jsonPath("$.message").value("Authentication required"))
				.andExpect(jsonPath("$.path").value("/api/jobs")).andExpect(jsonPath("$.timestamp").exists())
				.andExpect(jsonPath("$.validationErrors").isMap());
	}

	@Test
	void invalidJwtShouldReturn401() throws Exception {
		mockMvc.perform(get("/api/jobs").header("Authorization", "Bearer invalid.token.value"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void validCandidateJwtShouldAuthenticateSuccessfully() throws Exception {

		User candidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(candidate);

		mockMvc.perform(get("/api/candidates/me/preferences").header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void inactiveAccountShouldRejectPreviouslyValidJwt() throws Exception {

		User candidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(candidate);

		candidate.setAccountStatus(AccountStatus.INACTIVE);
		userRepository.saveAndFlush(candidate);

		mockMvc.perform(get("/api/candidates/me/preferences").header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void deletedUserShouldNotUsePreviouslyValidJwt() throws Exception {

		User candidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(candidate);

		userRepository.delete(candidate);
		userRepository.flush();

		mockMvc.perform(get("/api/candidates/me/preferences").header("Authorization", "Bearer " + token))
				.andExpect(status().isUnauthorized());
	}

	// Login and registration integration tests

	@Test
	void loginEndpointShouldBePublicAndAuthenticateUser() throws Exception {

		User candidate = createUser("CANDIDATE");

		candidate.setPassword(passwordEncoder.encode("Password123!"));
		userRepository.saveAndFlush(candidate);

		String loginRequest = """
				{
				    "email": "%s",
				    "password": "Password123!"
				}
				""".formatted(candidate.getEmail());

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginRequest))
				.andExpect(status().isOk());
	}

	@Test
	void inactiveUserShouldNotBeAbleToLogin() throws Exception {

		User candidate = createUser("CANDIDATE");

		candidate.setPassword(passwordEncoder.encode("Password123!"));
		candidate.setAccountStatus(AccountStatus.INACTIVE);
		userRepository.saveAndFlush(candidate);

		String loginRequest = """
				{
				    "email": "%s",
				    "password": "Password123!"
				}
				""".formatted(candidate.getEmail());

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginRequest))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void registrationEndpointShouldBePublic() throws Exception {

		String email = "registration-" + UUID.randomUUID() + "@test.com";

		String registrationRequest = """
				{
				    "name": "Registration Test",
				    "email": "%s",
				    "password": "Password123!"
				}
				""".formatted(email);

		mockMvc.perform(
				post("/api/users/register").contentType(MediaType.APPLICATION_JSON).content(registrationRequest))
				.andExpect(status().isOk());

		org.junit.jupiter.api.Assertions.assertTrue(userRepository.findByEmail(email).isPresent());
	}

	// User profile authorization integration tests

	@Test
	void userShouldAccessOwnProfile() throws Exception {

		User candidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(candidate);

		mockMvc.perform(get("/api/users/" + candidate.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
	}

	@Test
	void userShouldNotAccessAnotherUsersProfile() throws Exception {

		User firstCandidate = createUser("CANDIDATE");
		User secondCandidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(firstCandidate);

		mockMvc.perform(get("/api/users/" + secondCandidate.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	// Role-based authorization integration tests

	@Test
	void candidateCannotCreateJob() throws Exception {

		String token = createToken("CANDIDATE");

		mockMvc.perform(post("/api/jobs").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
	}

	@Test
	void candidateCannotAccessRecruiterDashboard() throws Exception {

		String token = createToken("CANDIDATE");

		mockMvc.perform(get("/api/recruiter/dashboard").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.error").value("Forbidden"))
				.andExpect(jsonPath("$.message").value("Access denied"))
				.andExpect(jsonPath("$.path").value("/api/recruiter/dashboard"))
				.andExpect(jsonPath("$.timestamp").exists()).andExpect(jsonPath("$.validationErrors").isMap());
	}

	@Test
	void candidateCannotAccessAdminUsers() throws Exception {

		String token = createToken("CANDIDATE");

		mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void candidateCannotAccessRecruiterResume() throws Exception {

		String token = createToken("CANDIDATE");

		mockMvc.perform(get("/api/applications/1/resume").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterCanDownloadCandidateResume() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		Job job = createJob(recruiter);
		Application application = submitApplication(candidate, job);

		byte[] resumeData = "HireHub integration test PDF".getBytes();

		CandidateResume resume = new CandidateResume();
		resume.setCandidate(candidate);
		resume.setFileName("candidate-resume.pdf");
		resume.setContentType("application/pdf");
		resume.setFileData(resumeData);

		candidateResumeRepository.saveAndFlush(resume);

		String token = jwtService.generateToken(recruiter);

		mockMvc.perform(
				get("/api/applications/" + application.getId() + "/resume").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
						.contentType(MediaType.APPLICATION_PDF))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string("Content-Disposition", org.hamcrest.Matchers.containsString("candidate-resume.pdf")))
				.andExpect(
						org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().bytes(resumeData));
	}

	@Test
	void recruiterCannotDownloadCandidateResumeDirectly() throws Exception {
		String token = createToken("RECRUITER");
		mockMvc.perform(get("/api/candidates/me/resume/download").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterCannotAccessCandidateResumeManagement() throws Exception {
		String token = createToken("RECRUITER");
		mockMvc.perform(get("/api/candidates/me/resume").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterCannotUploadCandidateResume() throws Exception {
		String token = createToken("RECRUITER");
		org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile("file",
				"resume.pdf", "application/pdf", "Test PDF data".getBytes());
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
				.multipart("/api/candidates/me/resume").file(file).header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterCannotDeleteCandidateResume() throws Exception {
		String token = createToken("RECRUITER");
		mockMvc.perform(delete("/api/candidates/me/resume").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void candidateCanUploadOwnResume() throws Exception {
		User candidate = createUser("CANDIDATE");
		String token = jwtService.generateToken(candidate);
		byte[] pdfData = createValidPdf("Upload Resume");
		org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile("file",
				"my-resume.pdf", "application/pdf", pdfData);
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
				.multipart("/api/candidates/me/resume").file(file).header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.resumeId").exists())
				.andExpect(jsonPath("$.contentType").value("application/pdf"));
		CandidateResume savedResume = candidateResumeRepository.findByCandidateId(candidate.getId()).orElseThrow();
		org.junit.jupiter.api.Assertions.assertArrayEquals(pdfData, savedResume.getFileData());
	}

	@Test
	void candidateCanReplaceOwnResume() throws Exception {
		User candidate = createUser("CANDIDATE");
		String token = jwtService.generateToken(candidate);
		byte[] firstPdf = createValidPdf("Original Resume");
		org.springframework.mock.web.MockMultipartFile firstFile = new org.springframework.mock.web.MockMultipartFile(
				"file", "first.pdf", "application/pdf", firstPdf);
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
				.multipart("/api/candidates/me/resume").file(firstFile).header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated());
		CandidateResume original = candidateResumeRepository.findByCandidateId(candidate.getId()).orElseThrow();
		Long originalResumeId = original.getId();
		byte[] replacementPdf = createValidPdf("Replacement Resume");
		org.springframework.mock.web.MockMultipartFile replacementFile = new org.springframework.mock.web.MockMultipartFile(
				"file", "replacement.pdf", "application/pdf", replacementPdf);
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
				.multipart("/api/candidates/me/resume").file(replacementFile)
				.header("Authorization", "Bearer " + token)).andExpect(status().isCreated());
		CandidateResume updated = candidateResumeRepository.findByCandidateId(candidate.getId()).orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals(originalResumeId, updated.getId());
		org.junit.jupiter.api.Assertions.assertArrayEquals(replacementPdf, updated.getFileData());
	}

	@Test
	void candidateCanViewOwnResumeDetails() throws Exception {
		User candidate = createUser("CANDIDATE");
		CandidateResume resume = new CandidateResume();
		resume.setCandidate(candidate);
		resume.setFileName("my-resume.pdf");
		resume.setContentType("application/pdf");
		resume.setFileData(createValidPdf("View Resume"));
		candidateResumeRepository.saveAndFlush(resume);
		String token = jwtService.generateToken(candidate);
		mockMvc.perform(get("/api/candidates/me/resume").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.fileName").value("my-resume.pdf"))
				.andExpect(jsonPath("$.contentType").value("application/pdf"));
	}

	@Test
	void candidateCanDownloadOwnResume() throws Exception {
		User candidate = createUser("CANDIDATE");
		byte[] pdfData = createValidPdf("Download Resume");
		CandidateResume resume = new CandidateResume();
		resume.setCandidate(candidate);
		resume.setFileName("my-resume.pdf");
		resume.setContentType("application/pdf");
		resume.setFileData(pdfData);
		candidateResumeRepository.saveAndFlush(resume);
		String token = jwtService.generateToken(candidate);
		mockMvc.perform(get("/api/candidates/me/resume/download").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
						.contentType(MediaType.APPLICATION_PDF))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().bytes(pdfData));
	}

	@Test
	void candidateCanDeleteOwnResume() throws Exception {
		User candidate = createUser("CANDIDATE");
		CandidateResume resume = new CandidateResume();
		resume.setCandidate(candidate);
		resume.setFileName("my-resume.pdf");
		resume.setContentType("application/pdf");
		resume.setFileData(createValidPdf("Delete Resume"));
		candidateResumeRepository.saveAndFlush(resume);
		String token = jwtService.generateToken(candidate);
		mockMvc.perform(delete("/api/candidates/me/resume").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());
		org.junit.jupiter.api.Assertions.assertFalse(candidateResumeRepository.existsByCandidateId(candidate.getId()));
	}

	@Test
	void candidateCannotAccessAnotherCandidatesResume() throws Exception {
		User resumeOwner = createUser("CANDIDATE");
		User anotherCandidate = createUser("CANDIDATE");
		CandidateResume resume = new CandidateResume();
		resume.setCandidate(resumeOwner);
		resume.setFileName("private-resume.pdf");
		resume.setContentType("application/pdf");
		resume.setFileData(createValidPdf("Private Resume"));
		candidateResumeRepository.saveAndFlush(resume);
		String token = jwtService.generateToken(anotherCandidate);
		mockMvc.perform(get("/api/candidates/me/resume").header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void adminCannotAccessCandidateResumeManagement() throws Exception {
		String token = createToken("ADMIN");
		byte[] pdfData = createValidPdf("Admin Upload Attempt");
		org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile("file",
				"resume.pdf", "application/pdf", pdfData);
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
				.multipart("/api/candidates/me/resume").file(file).header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/candidates/me/resume").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/candidates/me/resume/download").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/candidates/me/resume").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterCannotDownloadResumeForAnotherRecruitersJob() throws Exception {

		User firstRecruiter = createUser("RECRUITER");
		User secondRecruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		Job job = createJob(firstRecruiter);
		Application application = submitApplication(candidate, job);

		CandidateResume resume = new CandidateResume();
		resume.setCandidate(candidate);
		resume.setFileName("candidate-resume.pdf");
		resume.setContentType("application/pdf");
		resume.setFileData("Test resume data".getBytes());

		candidateResumeRepository.saveAndFlush(resume);

		String token = jwtService.generateToken(secondRecruiter);

		mockMvc.perform(
				get("/api/applications/" + application.getId() + "/resume").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminCanAccessAdminUsers() throws Exception {

		String token = createToken("ADMIN");

		mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
	}

	@Test
	void recruiterCannotAccessCandidatePreferences() throws Exception {

		String token = createToken("RECRUITER");

		mockMvc.perform(get("/api/candidates/me/preferences").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterCannotApplyForJob() throws Exception {

		String token = createToken("RECRUITER");

		mockMvc.perform(post("/api/applications/1/apply").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void candidateCannotScheduleInterview() throws Exception {

		String token = createToken("CANDIDATE");

		mockMvc.perform(post("/api/applications/1/interviews").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterCannotAccessAdminUsers() throws Exception {

		String token = createToken("RECRUITER");

		mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminCannotAccessRecruiterDashboard() throws Exception {

		String token = createToken("ADMIN");

		mockMvc.perform(get("/api/recruiter/dashboard").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	// Reusable test-data helpers

	private User createUser(String role) {

		User user = new User();
		user.setName("Integration Test " + role);
		user.setEmail(role.toLowerCase() + "-" + UUID.randomUUID() + "@test.com");
		user.setPassword("encoded-test-password");
		user.setRole(role);
		user.setAccountStatus(AccountStatus.ACTIVE);

		return userRepository.saveAndFlush(user);
	}

	private String createToken(String role) {

		User user = createUser(role);

		return jwtService.generateToken(user);
	}

	// Job workflow integration tests

	@Test
	void recruiterCanCreateJob() throws Exception {

		String token = createToken("RECRUITER");

		mockMvc.perform(post("/api/jobs").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(validJobRequest())).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").exists()).andExpect(jsonPath("$.title").value("Java Backend Developer"))
				.andExpect(jsonPath("$.companyName").value("HireHub Test Company"))
				.andExpect(jsonPath("$.status").value("OPEN"));
	}

	@Test
	void candidateCannotCreateJobEvenWithValidRequest() throws Exception {

		String token = createToken("CANDIDATE");

		mockMvc.perform(post("/api/jobs").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(validJobRequest())).andExpect(status().isForbidden());
	}

	@Test
	void authenticatedUserCanRetrieveActiveJob() throws Exception {

		User recruiter = createUser("RECRUITER");
		Job job = createJob(recruiter);

		String token = createToken("CANDIDATE");

		mockMvc.perform(get("/api/jobs/" + job.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(job.getId()))
				.andExpect(jsonPath("$.title").value(job.getTitle()));
	}

	@Test
	void recruiterCanUpdateOwnJob() throws Exception {

		User recruiter = createUser("RECRUITER");
		Job job = createJob(recruiter);

		String token = jwtService.generateToken(recruiter);

		mockMvc.perform(put("/api/jobs/" + job.getId()).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(updatedJobRequest())).andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Senior Java Developer"));

		Job updatedJob = jobRepository.findById(job.getId()).orElseThrow();

		org.junit.jupiter.api.Assertions.assertEquals("Senior Java Developer", updatedJob.getTitle());
	}

	@Test
	void recruiterCannotUpdateAnotherRecruitersJob() throws Exception {

		User owner = createUser("RECRUITER");
		User anotherRecruiter = createUser("RECRUITER");

		Job job = createJob(owner);

		String token = jwtService.generateToken(anotherRecruiter);

		mockMvc.perform(put("/api/jobs/" + job.getId()).header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(updatedJobRequest()))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterCanSoftDeleteOwnJob() throws Exception {

		User recruiter = createUser("RECRUITER");
		Job job = createJob(recruiter);

		String token = jwtService.generateToken(recruiter);

		mockMvc.perform(delete("/api/jobs/" + job.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());

		Job deletedJob = jobRepository.findById(job.getId()).orElseThrow();

		org.junit.jupiter.api.Assertions.assertTrue(deletedJob.isDeleted());

		mockMvc.perform(get("/api/jobs/" + job.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void recruiterCannotDeleteAnotherRecruitersJob() throws Exception {

		User owner = createUser("RECRUITER");
		User anotherRecruiter = createUser("RECRUITER");

		Job job = createJob(owner);

		String token = jwtService.generateToken(anotherRecruiter);

		mockMvc.perform(delete("/api/jobs/" + job.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());

		org.junit.jupiter.api.Assertions.assertFalse(jobRepository.findById(job.getId()).orElseThrow().isDeleted());
	}

	@Test
	void jobSearchShouldExcludeDeletedJobs() throws Exception {

		User recruiter = createUser("RECRUITER");

		Job activeJob = createJob(recruiter);
		Job deletedJob = createJob(recruiter);

		deletedJob.setDeleted(true);
		jobRepository.saveAndFlush(deletedJob);

		String token = createToken("CANDIDATE");

		mockMvc.perform(get("/api/jobs/search").param("keyword", "Java Backend Developer").header("Authorization",
				"Bearer " + token)).andExpect(status().isOk())
				.andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.hasItem(activeJob.getId().intValue())))
				.andExpect(jsonPath("$[*].id").value(
						org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem(deletedJob.getId().intValue()))));
	}

	// Job test-data helpers

	private Job createJob(User recruiter) {

		Job job = new Job();

		job.setTitle("Java Backend Developer");
		job.setDescription("Build and maintain backend services.");
		job.setCompanyName("HireHub Test Company");
		job.setLocation("Hyderabad");
		job.setRequiredSkills("Java, Spring Boot, MySQL");
		job.setVacancies(2);
		job.setSalary(new java.math.BigDecimal("600000"));
		job.setExperienceLevel("FRESHER");
		job.setStatus(JobStatus.OPEN);
		job.setRecruiter(recruiter);
		job.setDeleted(false);

		return jobRepository.saveAndFlush(job);
	}

	private String validJobRequest() {

		return """
				{
				    "title": "Java Backend Developer",
				    "description": "Build and maintain backend services.",
				    "companyName": "HireHub Test Company",
				    "location": "Hyderabad",
				    "requiredSkills": "Java, Spring Boot, MySQL",
				    "vacancies": 2,
				    "salary": 600000,
				    "experienceLevel": "FRESHER"
				}
				""";
	}

	private String updatedJobRequest() {

		return """
				{
				    "title": "Senior Java Developer",
				    "description": "Develop and maintain scalable backend services.",
				    "companyName": "HireHub Test Company",
				    "location": "Hyderabad",
				    "requiredSkills": "Java, Spring Boot, MySQL, Docker",
				    "vacancies": 3,
				    "salary": 900000,
				    "experienceLevel": "3-5"
				}
				""";
	}

	// Application workflow integration tests

	@Test
	void candidateCanSuccessfullyApplyForOpenJob() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");
		Job job = createJob(recruiter);

		String token = jwtService.generateToken(candidate);

		mockMvc.perform(post("/api/applications/" + job.getId() + "/apply").header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated());

		List<Application> applications = applicationRepository.findByCandidateId(candidate.getId());

		org.junit.jupiter.api.Assertions.assertEquals(1, applications.size());
		org.junit.jupiter.api.Assertions.assertEquals(ApplicationStatus.APPLIED, applications.get(0).getStatus());
		org.junit.jupiter.api.Assertions.assertEquals(job.getId(), applications.get(0).getJob().getId());
	}

	@Test
	void candidateCannotApplyForSameJobTwice() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");
		Job job = createJob(recruiter);

		String token = jwtService.generateToken(candidate);

		mockMvc.perform(post("/api/applications/" + job.getId() + "/apply").header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/applications/" + job.getId() + "/apply").header("Authorization", "Bearer " + token))
				.andExpect(status().is4xxClientError());

		org.junit.jupiter.api.Assertions.assertEquals(1,
				applicationRepository.findByCandidateId(candidate.getId()).size());
	}

	@Test
	void candidateCannotApplyForClosedJob() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");
		Job job = createJob(recruiter);

		job.setStatus(JobStatus.CLOSED);
		jobRepository.saveAndFlush(job);

		String token = jwtService.generateToken(candidate);

		mockMvc.perform(post("/api/applications/" + job.getId() + "/apply").header("Authorization", "Bearer " + token))
				.andExpect(status().is4xxClientError());

		org.junit.jupiter.api.Assertions
				.assertTrue(applicationRepository.findByCandidateId(candidate.getId()).isEmpty());
	}

	@Test
	void candidateCanViewOwnApplications() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");
		Job job = createJob(recruiter);

		submitApplication(candidate, job);

		String token = jwtService.generateToken(candidate);

		mockMvc.perform(get("/api/applications/my").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$[0].jobId").value(job.getId()))
				.andExpect(jsonPath("$[0].jobTitle").value(job.getTitle()))
				.andExpect(jsonPath("$[0].status").value("APPLIED"));
	}

	@Test
	void candidateCannotViewAnotherCandidatesApplications() throws Exception {

		User recruiter = createUser("RECRUITER");
		User firstCandidate = createUser("CANDIDATE");
		User secondCandidate = createUser("CANDIDATE");

		Job job = createJob(recruiter);

		submitApplication(firstCandidate, job);

		String secondCandidateToken = jwtService.generateToken(secondCandidate);

		mockMvc.perform(get("/api/applications/my").header("Authorization", "Bearer " + secondCandidateToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(0)));
	}

	@Test
	void candidateCanWithdrawOwnApplication() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");
		Job job = createJob(recruiter);

		Application application = submitApplication(candidate, job);

		String token = jwtService.generateToken(candidate);

		mockMvc.perform(delete("/api/applications/" + application.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isOk());

		Application withdrawn = applicationRepository.findById(application.getId()).orElseThrow();

		org.junit.jupiter.api.Assertions.assertEquals(ApplicationStatus.WITHDRAWN, withdrawn.getStatus());
	}

	@Test
	void candidateCannotWithdrawAnotherCandidatesApplication() throws Exception {

		User recruiter = createUser("RECRUITER");
		User owner = createUser("CANDIDATE");
		User anotherCandidate = createUser("CANDIDATE");

		Job job = createJob(recruiter);

		Application application = submitApplication(owner, job);

		String token = jwtService.generateToken(anotherCandidate);

		mockMvc.perform(delete("/api/applications/" + application.getId()).header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());

		Application unchanged = applicationRepository.findById(application.getId()).orElseThrow();

		org.junit.jupiter.api.Assertions.assertEquals(ApplicationStatus.APPLIED, unchanged.getStatus());
	}

	@Test
	void recruiterCanViewApplicantsForOwnJob() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		Job job = createJob(recruiter);

		Application application = submitApplication(candidate, job);

		String token = jwtService.generateToken(recruiter);

		mockMvc.perform(get("/api/jobs/" + job.getId() + "/applications").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$[0].applicationId").value(application.getId()))
				.andExpect(jsonPath("$[0].status").value("APPLIED"));
	}

	@Test
	void recruiterCannotViewAnotherRecruitersApplicants() throws Exception {

		User owner = createUser("RECRUITER");
		User anotherRecruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		Job job = createJob(owner);

		submitApplication(candidate, job);

		String token = jwtService.generateToken(anotherRecruiter);

		mockMvc.perform(get("/api/jobs/" + job.getId() + "/applications").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterCanUpdateApplicationStatusToShortlisted() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		Job job = createJob(recruiter);

		Application application = submitApplication(candidate, job);

		String token = jwtService.generateToken(recruiter);

		String request = """
				{
				    "status": "SHORTLISTED"
				}
				""";

		mockMvc.perform(patch("/api/applications/" + application.getId() + "/status")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.content().string("Application status updated to SHORTLISTED"));

		Application updated = applicationRepository.findById(application.getId()).orElseThrow();

		org.junit.jupiter.api.Assertions.assertEquals(ApplicationStatus.SHORTLISTED, updated.getStatus());
	}

	@Test
	void recruiterCannotUpdateAnotherRecruitersApplication() throws Exception {

		User owner = createUser("RECRUITER");
		User anotherRecruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		Job job = createJob(owner);

		Application application = submitApplication(candidate, job);

		String token = jwtService.generateToken(anotherRecruiter);

		String request = """
				{
				    "status": "SHORTLISTED"
				}
				""";

		mockMvc.perform(patch("/api/applications/" + application.getId() + "/status")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isForbidden());

		Application unchanged = applicationRepository.findById(application.getId()).orElseThrow();

		org.junit.jupiter.api.Assertions.assertEquals(ApplicationStatus.APPLIED, unchanged.getStatus());
	}

	@Test
	void recruiterCannotMoveApplicationDirectlyFromAppliedToSelected() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		Job job = createJob(recruiter);

		Application application = submitApplication(candidate, job);

		String token = jwtService.generateToken(recruiter);

		String request = """
				{
				    "status": "SELECTED"
				}
				""";

		mockMvc.perform(patch("/api/applications/" + application.getId() + "/status")
				.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isBadRequest());

		Application unchanged = applicationRepository.findById(application.getId()).orElseThrow();

		org.junit.jupiter.api.Assertions.assertEquals(ApplicationStatus.APPLIED, unchanged.getStatus());
	}

	// Reusable application test-data helper

	private Application submitApplication(User candidate, Job job) throws Exception {

		String token = jwtService.generateToken(candidate);

		mockMvc.perform(post("/api/applications/" + job.getId() + "/apply").header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated());

		return applicationRepository.findByCandidateId(candidate.getId()).stream()
				.filter(application -> application.getJob().getId().equals(job.getId())).findFirst().orElseThrow();
	}

	private byte[] createValidPdf(String title) throws Exception {
		try (org.apache.pdfbox.pdmodel.PDDocument document = new org.apache.pdfbox.pdmodel.PDDocument();
				java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
			document.addPage(new org.apache.pdfbox.pdmodel.PDPage());
			document.getDocumentInformation().setTitle(title);
			document.save(output);
			return output.toByteArray();
		}
	}

	@Test
	void candidateShouldCreatePreferencesSuccessfully() throws Exception {

		User candidate = createUser("CANDIDATE");
		String token = jwtService.generateToken(candidate);

		String request = """
				{
				    "skills": ["Java", "Spring Boot", "SQL"],
				    "preferredLocations": ["Hyderabad", "Bangalore"],
				    "experienceLevel": "FRESHER",
				    "remotePreference": true
				}
				""";

		mockMvc.perform(post("/api/candidates/me/preferences").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(request)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").exists()).andExpect(jsonPath("$.skills").isArray())
				.andExpect(jsonPath("$.skills")
						.value(org.hamcrest.Matchers.containsInAnyOrder("Java", "Spring Boot", "SQL")))
				.andExpect(jsonPath("$.preferredLocations").isArray())
				.andExpect(jsonPath("$.experienceLevel").value("FRESHER"))
				.andExpect(jsonPath("$.remotePreference").value(true)).andExpect(jsonPath("$.createdAt").exists())
				.andExpect(jsonPath("$.updatedAt").exists());
	}

	@Test
	void candidateShouldRetrievePreferencesSuccessfully() throws Exception {

		User candidate = createUser("CANDIDATE");
		String token = jwtService.generateToken(candidate);

		String request = """
				{
				    "skills": ["Java", "MySQL"],
				    "preferredLocations": ["Hyderabad"],
				    "experienceLevel": "FRESHER",
				    "remotePreference": false
				}
				""";

		mockMvc.perform(post("/api/candidates/me/preferences").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(request)).andExpect(status().isCreated());

		mockMvc.perform(get("/api/candidates/me/preferences").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.id").exists())
				.andExpect(jsonPath("$.skills").isArray())
				.andExpect(jsonPath("$.skills").value(org.hamcrest.Matchers.containsInAnyOrder("Java", "MySQL")))
				.andExpect(jsonPath("$.preferredLocations[0]").value("Hyderabad"))
				.andExpect(jsonPath("$.experienceLevel").value("FRESHER"))
				.andExpect(jsonPath("$.remotePreference").value(false));
	}

	@Test
	void candidateShouldUpdatePreferencesSuccessfully() throws Exception {

		User candidate = createUser("CANDIDATE");
		String token = jwtService.generateToken(candidate);

		String createRequest = """
				{
				    "skills": ["Java"],
				    "preferredLocations": ["Hyderabad"],
				    "experienceLevel": "FRESHER",
				    "remotePreference": false
				}
				""";

		mockMvc.perform(post("/api/candidates/me/preferences").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(createRequest)).andExpect(status().isCreated());

		String updateRequest = """
				{
				    "skills": ["Java", "Spring Boot", "Docker"],
				    "preferredLocations": ["Bangalore", "Chennai"],
				    "experienceLevel": "0-1",
				    "remotePreference": true
				}
				""";

		mockMvc.perform(put("/api/candidates/me/preferences").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(updateRequest)).andExpect(status().isOk())
				.andExpect(jsonPath("$.skills")
						.value(org.hamcrest.Matchers.containsInAnyOrder("Java", "Spring Boot", "Docker")))
				.andExpect(jsonPath("$.preferredLocations")
						.value(org.hamcrest.Matchers.containsInAnyOrder("Bangalore", "Chennai")))
				.andExpect(jsonPath("$.experienceLevel").value("0-1"))
				.andExpect(jsonPath("$.remotePreference").value(true)).andExpect(jsonPath("$.updatedAt").exists());
	}

	@Test
	void candidateShouldNotCreateDuplicatePreferences() throws Exception {

		User candidate = createUser("CANDIDATE");
		String token = jwtService.generateToken(candidate);

		String request = """
				{
				    "skills": ["Java"],
				    "preferredLocations": ["Hyderabad"],
				    "experienceLevel": "FRESHER",
				    "remotePreference": true
				}
				""";

		mockMvc.perform(post("/api/candidates/me/preferences").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(request)).andExpect(status().isCreated());

		mockMvc.perform(post("/api/candidates/me/preferences").header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON).content(request)).andExpect(status().isConflict());
	}

	@Test
	void candidateWithoutPreferencesShouldReceive404() throws Exception {

		User candidate = createUser("CANDIDATE");
		String token = jwtService.generateToken(candidate);

		mockMvc.perform(get("/api/candidates/me/preferences").header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	// Saved Job integration tests

	@Test
	void candidateShouldSaveJobSuccessfully() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(candidate);

		Job job = createJob(recruiter);

		mockMvc.perform(post("/api/jobs/" + job.getId() + "/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated()).andExpect(content().string("Job saved successfully"));

		mockMvc.perform(get("/api/jobs/saved").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
				.andExpect(jsonPath("$[0].jobId").value(job.getId().intValue()))
				.andExpect(jsonPath("$[0].jobTitle").value("Java Backend Developer"))
				.andExpect(jsonPath("$[0].companyName").value("HireHub Test Company"))
				.andExpect(jsonPath("$[0].location").value("Hyderabad")).andExpect(jsonPath("$[0].savedAt").exists());
	}

	@Test
	void candidateShouldRetrieveSavedJobsSuccessfully() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(candidate);

		Job job = createJob(recruiter);

		mockMvc.perform(post("/api/jobs/" + job.getId() + "/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/jobs/saved").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray()).andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].jobId").value(job.getId().intValue()));
	}

	@Test
	void candidateShouldRemoveSavedJobSuccessfully() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(candidate);

		Job job = createJob(recruiter);

		mockMvc.perform(post("/api/jobs/" + job.getId() + "/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated());

		mockMvc.perform(delete("/api/jobs/" + job.getId() + "/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk()).andExpect(content().string("Saved job removed successfully"));

		mockMvc.perform(get("/api/jobs/saved").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void candidateShouldNotSaveDuplicateJob() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(candidate);

		Job job = createJob(recruiter);

		mockMvc.perform(post("/api/jobs/" + job.getId() + "/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/jobs/" + job.getId() + "/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isConflict());
	}

	@Test
	void candidateShouldReceive404WhenSavingNonexistentJob() throws Exception {

		User candidate = createUser("CANDIDATE");
		String token = jwtService.generateToken(candidate);

		mockMvc.perform(post("/api/jobs/999999/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void candidateShouldNotSaveClosedJob() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(candidate);

		Job job = createJob(recruiter);
		job.setStatus(JobStatus.CLOSED);
		jobRepository.saveAndFlush(job);

		mockMvc.perform(post("/api/jobs/" + job.getId() + "/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest());
	}

	@Test
	void candidateShouldNotSaveDeletedJob() throws Exception {

		User recruiter = createUser("RECRUITER");
		User candidate = createUser("CANDIDATE");

		String token = jwtService.generateToken(candidate);

		Job job = createJob(recruiter);
		job.setDeleted(true);
		jobRepository.saveAndFlush(job);

		mockMvc.perform(post("/api/jobs/" + job.getId() + "/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isBadRequest());
	}

	@Test
	void candidateShouldReceive404WhenRemovingUnsavedJob() throws Exception {

		User candidate = createUser("CANDIDATE");
		String token = jwtService.generateToken(candidate);

		mockMvc.perform(delete("/api/jobs/999999/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void recruiterShouldNotSaveJobs() throws Exception {

		User recruiter = createUser("RECRUITER");
		String token = jwtService.generateToken(recruiter);

		mockMvc.perform(post("/api/jobs/1/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterShouldNotViewSavedJobs() throws Exception {

		User recruiter = createUser("RECRUITER");
		String token = jwtService.generateToken(recruiter);

		mockMvc.perform(get("/api/jobs/saved").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void recruiterShouldNotRemoveSavedJobs() throws Exception {

		User recruiter = createUser("RECRUITER");
		String token = jwtService.generateToken(recruiter);

		mockMvc.perform(delete("/api/jobs/1/save").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());
	}

}
