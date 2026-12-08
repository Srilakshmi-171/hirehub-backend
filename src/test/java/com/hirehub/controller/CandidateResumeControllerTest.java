
package com.hirehub.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;

import com.hirehub.dto.CandidateResumeResponse;
import com.hirehub.entity.CandidateResume;
import com.hirehub.service.CandidateResumeService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class CandidateResumeControllerTest {

    @Mock
    private CandidateResumeService resumeService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private CandidateResumeController candidateResumeController;

    private MockMvc mockMvc;

    private static final String BASE_URL =
            "/api/candidates/me/resume";

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(candidateResumeController)
                .build();
    }

    private CandidateResumeResponse createResumeResponse() {
        CandidateResumeResponse response =
                new CandidateResumeResponse();

        response.setResumeId(10L);
        response.setFileName("resume.pdf");
        response.setContentType("application/pdf");
        response.setUploadedAt(
                LocalDateTime.of(2026, 12, 8, 10, 30));

        return response;
    }

    @Test
    void uploadResume_shouldReturnCreatedResponse() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.pdf",
                "application/pdf",
                "Sample PDF content".getBytes()
        );

        CandidateResumeResponse response = createResumeResponse();

        when(authentication.getPrincipal()).thenReturn(42L);

        when(resumeService.uploadResume(
                eq(42L), any(MultipartFile.class)))
                .thenReturn(response);

        mockMvc.perform(multipart(BASE_URL)
                        .file(file)
                        .principal(authentication))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resumeId").value(10))
                .andExpect(jsonPath("$.fileName").value("resume.pdf"))
                .andExpect(jsonPath("$.contentType")
                        .value("application/pdf"));

        verify(resumeService).uploadResume(
                eq(42L), any(MultipartFile.class));
    }

    @Test
    void uploadResume_shouldPassCorrectCandidateIdAndFile()
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "my-resume.pdf",
                "application/pdf",
                "Resume data".getBytes()
        );

        when(authentication.getPrincipal()).thenReturn(75L);

        when(resumeService.uploadResume(
                eq(75L), any(MultipartFile.class)))
                .thenReturn(createResumeResponse());

        mockMvc.perform(multipart(BASE_URL)
                        .file(file)
                        .principal(authentication))
                .andExpect(status().isCreated());

        ArgumentCaptor<MultipartFile> fileCaptor =
                ArgumentCaptor.forClass(MultipartFile.class);

        verify(resumeService).uploadResume(
                eq(75L), fileCaptor.capture());

        assertEquals(
                "my-resume.pdf",
                fileCaptor.getValue().getOriginalFilename());

        assertEquals(
                "Resume data",
                new String(fileCaptor.getValue().getBytes()));
    }

    @Test
    void getResume_shouldReturnResumeDetails() throws Exception {

        CandidateResumeResponse response = createResumeResponse();

        when(authentication.getPrincipal()).thenReturn(42L);

        when(resumeService.getResumeDetails(42L))
                .thenReturn(response);

        mockMvc.perform(get(BASE_URL)
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resumeId").value(10))
                .andExpect(jsonPath("$.fileName").value("resume.pdf"))
                .andExpect(jsonPath("$.contentType")
                        .value("application/pdf"));

        verify(resumeService).getResumeDetails(42L);
    }

    @Test
    void getResume_shouldPassCorrectCandidateId() throws Exception {

        when(authentication.getPrincipal()).thenReturn(99L);

        when(resumeService.getResumeDetails(99L))
                .thenReturn(createResumeResponse());

        mockMvc.perform(get(BASE_URL)
                        .principal(authentication))
                .andExpect(status().isOk());

        verify(resumeService).getResumeDetails(99L);
    }

    @Test
    void downloadResume_shouldReturnPdfFileData() throws Exception {

        byte[] fileData = "Sample PDF content".getBytes();

        CandidateResume resume = new CandidateResume();
        resume.setFileName("resume.pdf");
        resume.setContentType("application/pdf");
        resume.setFileData(fileData);

        when(authentication.getPrincipal()).thenReturn(42L);

        when(resumeService.getResumeForDownload(42L))
                .thenReturn(resume);

        mockMvc.perform(get(BASE_URL + "/download")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().bytes(fileData));

        verify(resumeService).getResumeForDownload(42L);
    }

    @Test
    void downloadResume_shouldSetPdfHeadersAndAttachmentFilename()
            throws Exception {

        CandidateResume resume = new CandidateResume();
        resume.setFileName("candidate-resume.pdf");
        resume.setContentType("application/pdf");
        resume.setFileData("PDF data".getBytes());

        when(authentication.getPrincipal()).thenReturn(75L);

        when(resumeService.getResumeForDownload(75L))
                .thenReturn(resume);

        mockMvc.perform(get(BASE_URL + "/download")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString(
                                "filename=\"candidate-resume.pdf\"")));

        verify(resumeService).getResumeForDownload(75L);
    }

    @Test
    void deleteResume_shouldReturnSuccessMessage() throws Exception {

        when(authentication.getPrincipal()).thenReturn(42L);

        mockMvc.perform(delete(BASE_URL)
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "Resume deleted successfully"));

        verify(resumeService).deleteResume(42L);
    }

    @Test
    void deleteResume_shouldPassCorrectCandidateId() throws Exception {

        when(authentication.getPrincipal()).thenReturn(99L);

        mockMvc.perform(delete(BASE_URL)
                        .principal(authentication))
                .andExpect(status().isOk());

        verify(resumeService).deleteResume(99L);
    }
}
