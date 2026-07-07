package com.AI.Coach.Resume.service;

import com.AI.Coach.auth.entity.User;
import com.AI.Coach.resume.entity.Resume;
import com.AI.Coach.resume.entity.ResumeSkill;
import com.AI.Coach.resume.repository.ResumeRepository;
import com.AI.Coach.resume.repository.ResumeSkillRepository;
import com.AI.Coach.resume.service.ResumeService;
import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeServiceTest {

    @Mock
    private ResumeRepository resumeRepository;

    @Mock
    private ResumeSkillRepository resumeSkillRepository;

    @Mock
    private ChatClient chatClient;

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    // Mocks for the ChatClient fluent chain: chatClient.prompt().user(prompt).call().content()
    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec callResponseSpec;

    @InjectMocks
    private ResumeService resumeService;

    private User user;
    private MultipartFile pdfFile;

    @BeforeEach
    void setUp() throws Exception {
        user = new User();
        user.setEmail("naman@test.com");
        user.setName("Naman");

        // Build a REAL, valid tiny PDF in memory so Loader.loadPDF() (a static
        // PDFBox call inside the service) has something real to parse.
        // We don't mock PDFBox — we just feed it a real file.
        pdfFile = new MockMultipartFile(
                "file",
                "resume.pdf",
                "application/pdf",
                createSamplePdfBytes("Java, Spring Boot, PostgreSQL")
        );
    }

    private byte[] createSamplePdfBytes(String text) throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 700);
                stream.showText(text);
                stream.endText();
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        }
    }

    @Test
    void uploadResume_savesResumeAndExtractsSkills() throws Exception {
        // given: cloudinary upload succeeds
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap()))
                .thenReturn(Map.of("secure_url", "https://cloudinary.com/fake-resume-url"));

        // given: ChatClient fluent chain returns a fake comma-separated skill list
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("Java, Spring Boot, PostgreSQL");

        // when
        Resume result = resumeService.uploadResume(pdfFile, user);

        // then
        assertThat(result.getS3Url()).isEqualTo("https://cloudinary.com/fake-resume-url");
        assertThat(result.getUser()).isEqualTo(user);

        verify(resumeRepository, times(1)).save(any(Resume.class));

        // 3 skills returned by the (fake) AI -> 3 ResumeSkill rows saved
        verify(resumeSkillRepository, times(3)).save(any(ResumeSkill.class));
    }

    @Test
    void getSkillsByResumeId_delegatesToRepository() {
        Long resumeId = 1L;
        List<ResumeSkill> expected = List.of(new ResumeSkill());
        when(resumeSkillRepository.findByResumeId(resumeId)).thenReturn(expected);

        List<ResumeSkill> result = resumeService.getSkillsByResumeId(resumeId);

        assertThat(result).isEqualTo(expected);
        verify(resumeSkillRepository).findByResumeId(resumeId);
    }

    @Test
    void getResumesByUser_delegatesToRepository() {
        Long userId = 1L;
        List<Resume> expected = List.of(new Resume());
        when(resumeRepository.findByUserId(userId)).thenReturn(expected);

        List<Resume> result = resumeService.getResumesByUser(userId);

        assertThat(result).isEqualTo(expected);
        verify(resumeRepository).findByUserId(userId);
    }
}