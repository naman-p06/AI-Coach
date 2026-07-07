package com.AI.Coach.interview.controller;

import com.AI.Coach.auth.entity.User;
import com.AI.Coach.auth.repository.UserRepository;
import com.AI.Coach.auth.service.AuthHelper;
import com.AI.Coach.interview.dto.*;
import com.AI.Coach.interview.entity.InterviewSession;
import com.AI.Coach.interview.entity.SessionStatus;
import com.AI.Coach.interview.repository.InterviewSessionRepository;
import com.AI.Coach.interview.service.AnswerService;
import com.AI.Coach.interview.service.InterviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/interview")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;
    private final UserRepository userRepository;
    private final AnswerService answerService;
    private final InterviewSessionRepository interviewSessionRepository;
    private final AuthHelper authHelper;

    @PostMapping("/start")
    public ResponseEntity<List<QuestionDto>> startInterview(
            @RequestBody StartSessionDto request,Authentication authentication) {

        return ResponseEntity.ok(interviewService.startSession(request, authHelper.getCurrentUser(authentication)));
    }

    @PostMapping("/answer")
    public ResponseEntity<FeedbackDto> submitAnswer(@RequestBody SubmitAnswerRequest request,Authentication authentication){
        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(answerService.submitAnswer(request,user));
    }
    @PostMapping("/{sessionId}/complete")
    public ResponseEntity<String> completeSession(@PathVariable Long sessionId){
        Integer score=answerService.calculateSessionScore(sessionId);
        InterviewSession session=interviewSessionRepository.findById(sessionId).orElseThrow(()->new RuntimeException("Session not found"));
        session.setScore(score);
        session.setStatus(SessionStatus.COMPLETED);
        interviewSessionRepository.save(session);
        return ResponseEntity.ok("Interview Completed. Final Score : "+score+"/10");
    }

    @GetMapping("/history")
    public ResponseEntity<List<SessionHistoryDto>> getHistory(
            Authentication authentication) {
        User user = authHelper.getCurrentUser(authentication);
        return ResponseEntity.ok(interviewService.getUserHistory(user.getId()));
    }

    @GetMapping("/{sessionId}")
    public ResponseEntity<SessionHistoryDto> getSession(
            @PathVariable Long sessionId,
            Authentication authentication) {
        User user = authHelper.getCurrentUser(authentication);
        return ResponseEntity.ok(interviewService.getSessionById(sessionId, user.getId()));
    }
}