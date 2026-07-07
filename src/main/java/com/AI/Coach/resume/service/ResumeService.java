package com.AI.Coach.resume.service;

import com.AI.Coach.auth.entity.User;
import com.AI.Coach.resume.entity.Resume;
import com.AI.Coach.resume.entity.ResumeSkill;
import com.AI.Coach.resume.repository.ResumeRepository;
import com.AI.Coach.resume.repository.ResumeSkillRepository;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ResumeService {
    private final ResumeRepository resumeRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final ChatClient chatClient;
    private final Cloudinary cloudinary;

    public Resume uploadResume(MultipartFile file, User user) throws IOException {

        Map uploadResult= cloudinary.uploader().upload(file.getBytes(),
                ObjectUtils.asMap("resource_type","raw","folder","resumes")
                );
        String fileurl=(String) uploadResult.get("secure_url");
        Resume resume=new Resume();
        resume.setS3Url(fileurl);
        resume.setUser(user);
        resumeRepository.save(resume);

        PDDocument document= Loader.loadPDF(file.getBytes());
        PDFTextStripper stripper=new PDFTextStripper();
        String pdfText=stripper.getText(document);
        document.close();

        String prompt= """
                Extract only the technical skills from this resume text.
                Return them as a comma separated list with no explanation.
                Example: Java, Spring Boot, PostgreSQL, Docker
                
                Resume:
                """ + pdfText;
        String aiResponse=chatClient.prompt()
                .user(prompt)
                .call()
                .content();
        String[]skills=aiResponse.split(",");
        for(String skill:skills){
            ResumeSkill resumeSkill=new ResumeSkill();
                    resumeSkill.setResume(resume);
                    resumeSkill.setSkillName(skill.trim());
                    resumeSkillRepository.save(resumeSkill);
        }
        return resume;
    }
    public List<ResumeSkill> getSkillsByResumeId(Long resumeId) {
        return resumeSkillRepository.findByResumeId(resumeId);
    }

    public List<Resume> getResumesByUser(Long userId) {
        return resumeRepository.findByUserId(userId);
    }
}
