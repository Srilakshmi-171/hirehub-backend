
package com.hirehub;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.hirehub.dto.CandidateResumeResponse;
import com.hirehub.entity.Application;
import com.hirehub.entity.CandidateResume;
import com.hirehub.entity.Job;
import com.hirehub.entity.User;
import com.hirehub.exception.ForbiddenAccessException;
import com.hirehub.exception.InvalidResumeException;
import com.hirehub.exception.ResumeNotFoundException;
import com.hirehub.exception.UserNotFoundException;
import com.hirehub.repository.ApplicationRepository;
import com.hirehub.repository.CandidateResumeRepository;
import com.hirehub.repository.UserRepository;
import com.hirehub.service.CandidateResumeService;

@ExtendWith(MockitoExtension.class)
class CandidateResumeServiceTest {

    @Mock
    private CandidateResumeRepository resumeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @InjectMocks
    private CandidateResumeService resumeService;

    private User createUser(Long id, String role) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        return user;
    }

    private CandidateResume createResume(Long id, User candidate) {
        CandidateResume resume = new CandidateResume();
        resume.setId(id);
        resume.setCandidate(candidate);
        resume.setFileName("resume-test.pdf");
        resume.setContentType("application/pdf");
        resume.setFileData(new byte[] {1, 2, 3});
        resume.setUploadedAt(LocalDateTime.now());
        return resume;
    }

    private byte[] createValidPdf() throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            document.addPage(new PDPage());
            document.save(output);
            return output.toByteArray();
        }
    }

    private MockMultipartFile createValidPdfFile() throws IOException {
        return new MockMultipartFile(
                "file",
                "resume.pdf",
                "application/pdf",
                createValidPdf());
    }

    // 1. Successful resume upload
    @Test
    void uploadResumeSuccessTest() throws Exception {
        User candidate = createUser(1L, "CANDIDATE");
        MockMultipartFile file = createValidPdfFile();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        when(resumeRepository.findByCandidateId(1L))
                .thenReturn(Optional.empty());

        when(resumeRepository.save(any(CandidateResume.class)))
                .thenAnswer(invocation -> {
                    CandidateResume saved = invocation.getArgument(0);
                    saved.setId(10L);
                    return saved;
                });

        CandidateResumeResponse response =
                resumeService.uploadResume(1L, file);

        ArgumentCaptor<CandidateResume> captor =
                ArgumentCaptor.forClass(CandidateResume.class);

        verify(resumeRepository).save(captor.capture());

        CandidateResume saved = captor.getValue();

        assertEquals(10L, response.getResumeId());
        assertTrue(saved.getFileName().startsWith("resume-"));
        assertTrue(saved.getFileName().endsWith(".pdf"));
        assertEquals("application/pdf", saved.getContentType());
        assertArrayEquals(file.getBytes(), saved.getFileData());
        assertEquals(candidate, saved.getCandidate());
        assertNotNull(saved.getUploadedAt());
    }

    // 2. Existing resume is replaced
    @Test
    void uploadResumeReplaceExistingTest() throws Exception {
        User candidate = createUser(1L, "CANDIDATE");
        CandidateResume existing = createResume(5L, candidate);

        MockMultipartFile file = createValidPdfFile();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        when(resumeRepository.findByCandidateId(1L))
                .thenReturn(Optional.of(existing));

        when(resumeRepository.save(any(CandidateResume.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CandidateResumeResponse response =
                resumeService.uploadResume(1L, file);

        verify(resumeRepository).save(existing);

        assertSame(existing.getCandidate(), candidate);
        assertEquals(5L, response.getResumeId());
        assertArrayEquals(file.getBytes(), existing.getFileData());
        assertNotEquals("resume-test.pdf", existing.getFileName());
    }

    // 3. Candidate does not exist
    @Test
    void uploadResumeUserNotFoundTest() throws Exception {
        MockMultipartFile file = createValidPdfFile();

        when(userRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> resumeService.uploadResume(100L, file));

        verify(resumeRepository, never())
                .save(any(CandidateResume.class));
    }

    // 4. Non-candidate cannot upload resume
    @Test
    void uploadResumeAccessDeniedTest() throws Exception {
        User recruiter = createUser(2L, "RECRUITER");
        MockMultipartFile file = createValidPdfFile();

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(recruiter));

        assertThrows(ForbiddenAccessException.class,
                () -> resumeService.uploadResume(2L, file));

        verify(resumeRepository, never())
                .save(any(CandidateResume.class));
    }

    // 5. Null or empty file
    @Test
    void uploadResumeEmptyFileTest() {
        User candidate = createUser(1L, "CANDIDATE");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        assertThrows(InvalidResumeException.class,
                () -> resumeService.uploadResume(1L, null));

        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", new byte[0]);

        assertThrows(InvalidResumeException.class,
                () -> resumeService.uploadResume(1L, emptyFile));

        verify(resumeRepository, never())
                .save(any(CandidateResume.class));
    }

    // 6. File exceeds 5 MB
    @Test
    void uploadResumeFileTooLargeTest() {
        User candidate = createUser(1L, "CANDIDATE");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        byte[] largeData = new byte[5 * 1024 * 1024 + 1];

        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", largeData);

        assertThrows(InvalidResumeException.class,
                () -> resumeService.uploadResume(1L, file));

        verify(resumeRepository, never())
                .save(any(CandidateResume.class));
    }

    // 7. Incorrect file extension
    @Test
    void uploadResumeInvalidExtensionTest() throws Exception {
        User candidate = createUser(1L, "CANDIDATE");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.docx",
                "application/pdf",
                createValidPdf());

        assertThrows(InvalidResumeException.class,
                () -> resumeService.uploadResume(1L, file));

        verify(resumeRepository, never())
                .save(any(CandidateResume.class));
    }

    // 8. Invalid content type
    @Test
    void uploadResumeInvalidContentTypeTest() throws Exception {
        User candidate = createUser(1L, "CANDIDATE");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.pdf",
                "application/octet-stream",
                createValidPdf());

        assertThrows(InvalidResumeException.class,
                () -> resumeService.uploadResume(1L, file));

        verify(resumeRepository, never())
                .save(any(CandidateResume.class));
    }

    // 9. Invalid PDF content
    @Test
    void uploadResumeCorruptedPdfTest() {
        User candidate = createUser(1L, "CANDIDATE");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.pdf",
                "application/pdf",
                "This is not a valid PDF".getBytes());

        assertThrows(InvalidResumeException.class,
                () -> resumeService.uploadResume(1L, file));

        verify(resumeRepository, never())
                .save(any(CandidateResume.class));
    }

    // 10. PDF contains zero pages
    @Test
    void uploadResumeZeroPagePdfTest() throws Exception {
        User candidate = createUser(1L, "CANDIDATE");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(candidate));

        byte[] emptyPdf;

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            document.save(output);
            emptyPdf = output.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", emptyPdf);

        assertThrows(InvalidResumeException.class,
                () -> resumeService.uploadResume(1L, file));

        verify(resumeRepository, never())
                .save(any(CandidateResume.class));
    }

    // 11. Get resume details successfully
    @Test
    void getResumeDetailsSuccessTest() {
        User candidate = createUser(1L, "CANDIDATE");
        CandidateResume resume = createResume(10L, candidate);

        when(resumeRepository.findByCandidateId(1L))
                .thenReturn(Optional.of(resume));

        CandidateResumeResponse response =
                resumeService.getResumeDetails(1L);

        assertEquals(10L, response.getResumeId());
        assertEquals("resume-test.pdf", response.getFileName());
        assertEquals("application/pdf", response.getContentType());
        assertEquals(resume.getUploadedAt(), response.getUploadedAt());
    }

    // 12. Resume details not found
    @Test
    void getResumeDetailsNotFoundTest() {
        when(resumeRepository.findByCandidateId(1L))
                .thenReturn(Optional.empty());

        assertThrows(ResumeNotFoundException.class,
                () -> resumeService.getResumeDetails(1L));
    }

    // 13. Get resume for download successfully
    @Test
    void getResumeForDownloadSuccessTest() {
        User candidate = createUser(1L, "CANDIDATE");
        CandidateResume resume = createResume(10L, candidate);

        when(resumeRepository.findByCandidateId(1L))
                .thenReturn(Optional.of(resume));

        CandidateResume result =
                resumeService.getResumeForDownload(1L);

        assertSame(resume, result);
        assertArrayEquals(new byte[] {1, 2, 3}, result.getFileData());
    }

    // 14. Resume download when resume does not exist
    @Test
    void getResumeForDownloadNotFoundTest() {
        when(resumeRepository.findByCandidateId(1L))
                .thenReturn(Optional.empty());

        assertThrows(ResumeNotFoundException.class,
                () -> resumeService.getResumeForDownload(1L));
    }

    // 15. Delete resume successfully
    @Test
    void deleteResumeSuccessTest() {
        User candidate = createUser(1L, "CANDIDATE");
        CandidateResume resume = createResume(10L, candidate);

        when(resumeRepository.findByCandidateId(1L))
                .thenReturn(Optional.of(resume));

        resumeService.deleteResume(1L);

        verify(resumeRepository).delete(resume);
    }

    // 16. Delete resume when it does not exist
    @Test
    void deleteResumeNotFoundTest() {
        when(resumeRepository.findByCandidateId(1L))
                .thenReturn(Optional.empty());

        assertThrows(ResumeNotFoundException.class,
                () -> resumeService.deleteResume(1L));

        verify(resumeRepository, never())
                .delete(any(CandidateResume.class));
    }

    // 17. Recruiter successfully downloads candidate resume
    @Test
    void getResumeForRecruiterSuccessTest() {
        User candidate = createUser(1L, "CANDIDATE");
        User recruiter = createUser(2L, "RECRUITER");

        Job job = new Job();
        job.setRecruiter(recruiter);

        Application application = new Application();
        application.setCandidate(candidate);
        application.setJob(job);

        CandidateResume resume = createResume(10L, candidate);

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.of(application));

        when(resumeRepository.findByCandidateId(1L))
                .thenReturn(Optional.of(resume));

        CandidateResume result =
                resumeService.getResumeForRecruiter(100L, 2L);

        assertSame(resume, result);

        verify(applicationRepository).findById(100L);
        verify(resumeRepository).findByCandidateId(1L);
    }

    // 18. Application does not exist
    @Test
    void getResumeForRecruiterApplicationNotFoundTest() {
        when(applicationRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(ResumeNotFoundException.class,
                () -> resumeService.getResumeForRecruiter(100L, 2L));

        verify(resumeRepository, never())
                .findByCandidateId(any());
    }

    // 19. Unauthorized recruiter cannot access resume
    @Test
    void getResumeForRecruiterAccessDeniedTest() {
        User candidate = createUser(1L, "CANDIDATE");
        User actualRecruiter = createUser(2L, "RECRUITER");

        Job job = new Job();
        job.setRecruiter(actualRecruiter);

        Application application = new Application();
        application.setCandidate(candidate);
        application.setJob(job);

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.of(application));

        assertThrows(ForbiddenAccessException.class,
                () -> resumeService.getResumeForRecruiter(100L, 99L));

        verify(resumeRepository, never())
                .findByCandidateId(any());
    }

    // 20. Candidate has not uploaded a resume
    @Test
    void getResumeForRecruiterResumeNotFoundTest() {
        User candidate = createUser(1L, "CANDIDATE");
        User recruiter = createUser(2L, "RECRUITER");

        Job job = new Job();
        job.setRecruiter(recruiter);

        Application application = new Application();
        application.setCandidate(candidate);
        application.setJob(job);

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.of(application));

        when(resumeRepository.findByCandidateId(1L))
                .thenReturn(Optional.empty());

        assertThrows(ResumeNotFoundException.class,
                () -> resumeService.getResumeForRecruiter(100L, 2L));

        verify(resumeRepository).findByCandidateId(1L);
    }
}
