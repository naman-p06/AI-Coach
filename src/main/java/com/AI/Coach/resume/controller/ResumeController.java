package com.AI.Coach.resume.controller;

import com.AI.Coach.auth.entity.User;
import com.AI.Coach.auth.repository.UserRepository;
import com.AI.Coach.auth.service.AuthHelper;
import com.AI.Coach.resume.entity.Resume;
import com.AI.Coach.resume.service.ResumeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/resume")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;
    private final UserRepository userRepository;
    private final AuthHelper authHelper;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadResume(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) throws IOException {

        User user = authHelper.getCurrentUser(authentication);
        Resume resume = resumeService.uploadResume(file, user);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Resume uploaded and skills extracted successfully");
        response.put("resumeId", resume.getId());

        return ResponseEntity.ok(response);
    }
}
