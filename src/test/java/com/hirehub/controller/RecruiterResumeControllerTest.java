
package com.hirehub.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.hirehub.entity.CandidateResume;
import com.hirehub.service.CandidateResumeService;

@ExtendWith(MockitoExtension.class)
class RecruiterResumeControllerTest {

    @Mock
    private CandidateResumeService resumeService;

    @InjectMocks
    private RecruiterResumeController resumeController;

    private MockMvc mockMvc;

    private UsernamePasswordAuthenticationToken authentication;

    private final Long recruiterId = 42L;

    private final Long applicationId = 100L;

    private final byte[] fileData = "sample-pdf-content".getBytes();

    private CandidateResume resume;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(resumeController)
                .build();

        authentication = new UsernamePasswordAuthenticationToken(
                recruiterId,
                null
        );

        resume = new CandidateResume();
        resume.setFileName("candidate-resume.pdf");
        resume.setContentType("application/pdf");
        resume.setFileData(fileData);
    }

    @Test
    void downloadCandidateResume_shouldReturnPdfFile() throws Exception {

        when(resumeService.getResumeForRecruiter(
                applicationId, recruiterId))
                .thenReturn(resume);

        mockMvc.perform(get("/api/applications/{applicationId}/resume",
                applicationId)
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(fileData));

        verify(resumeService).getResumeForRecruiter(
                applicationId, recruiterId);
    }

    @Test
    void downloadCandidateResume_shouldReturnAttachmentDisposition()
            throws Exception {

        when(resumeService.getResumeForRecruiter(
                applicationId, recruiterId))
                .thenReturn(resume);

        mockMvc.perform(get("/api/applications/{applicationId}/resume",
                applicationId)
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("candidate-resume.pdf")
                                .build()
                                .toString()));

        verify(resumeService).getResumeForRecruiter(
                applicationId, recruiterId);
    }

    @Test
    void downloadCandidateResume_shouldPassApplicationIdToService()
            throws Exception {

        when(resumeService.getResumeForRecruiter(
                applicationId, recruiterId))
                .thenReturn(resume);

        mockMvc.perform(get("/api/applications/{applicationId}/resume",
                applicationId)
                .principal(authentication))
                .andExpect(status().isOk());

        verify(resumeService).getResumeForRecruiter(
                applicationId, recruiterId);
    }

    @Test
    void downloadCandidateResume_shouldPassAuthenticatedRecruiterId()
            throws Exception {

        when(resumeService.getResumeForRecruiter(
                applicationId, recruiterId))
                .thenReturn(resume);

        mockMvc.perform(get("/api/applications/{applicationId}/resume",
                applicationId)
                .principal(authentication))
                .andExpect(status().isOk());

        verify(resumeService).getResumeForRecruiter(
                applicationId, recruiterId);
    }

    @Test
    void downloadCandidateResume_shouldReturnExactFileBytes()
            throws Exception {

        when(resumeService.getResumeForRecruiter(
                applicationId, recruiterId))
                .thenReturn(resume);

        mockMvc.perform(get("/api/applications/{applicationId}/resume",
                applicationId)
                .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(content().bytes(resume.getFileData()));

        verify(resumeService).getResumeForRecruiter(
                applicationId, recruiterId);
    }

    @Test
    void downloadCandidateResume_shouldUseRequestedApplicationId()
            throws Exception {

        Long anotherApplicationId = 200L;

        when(resumeService.getResumeForRecruiter(
                anotherApplicationId, recruiterId))
                .thenReturn(resume);

        mockMvc.perform(get("/api/applications/{applicationId}/resume",
                anotherApplicationId)
                .principal(authentication))
                .andExpect(status().isOk());

        verify(resumeService).getResumeForRecruiter(
                anotherApplicationId, recruiterId);
    }
}
