package com.AI.Coach.interview.service;

import com.AI.Coach.auth.entity.User;
import com.AI.Coach.interview.dto.QuestionAnswerDto;
import com.AI.Coach.interview.dto.QuestionDto;
import com.AI.Coach.interview.dto.SessionHistoryDto;
import com.AI.Coach.interview.dto.StartSessionDto;
import com.AI.Coach.interview.entity.Answer;
import com.AI.Coach.interview.entity.Difficulty;
import com.AI.Coach.interview.entity.InterviewSession;
import com.AI.Coach.interview.entity.Question;
import com.AI.Coach.interview.repository.AnswerRepository;
import com.AI.Coach.interview.repository.InterviewSessionRepository;
import com.AI.Coach.interview.repository.QuestionRepository;
import com.AI.Coach.resume.entity.Resume;
import com.AI.Coach.resume.entity.ResumeSkill;
import com.AI.Coach.resume.repository.ResumeRepository;
import com.AI.Coach.resume.repository.ResumeSkillRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InterviewService {

    private final ResumeRepository resumeRepository;
    private final InterviewSessionRepository sessionRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final ChatClient chatClient;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;

    public List<QuestionDto>  startSession(StartSessionDto request, User user){
        Resume resume=resumeRepository.findById(request.getResumeId()).orElseThrow(()->new RuntimeException("Resume not found"));
        InterviewSession session=InterviewSession.builder()
                .user(user)
                .resume(resume)
                .targetRole(request.getTargetRole())
                .build();
        sessionRepository.save(session);

        List<ResumeSkill> skills=resumeSkillRepository.findByResumeId(request.getResumeId());
        String skillList=skills.stream().map(ResumeSkill::getSkillName).collect(Collectors.joining(", "));
        String prompt = """
        You are a technical interviewer.
        I will give you a list of skills. Generate exactly 2 interview questions FOR EACH skill.
        So if there are 5 skills, return exactly 10 questions total.
        
        Target Role: %s
        Skills: %s
        
        Return ONLY a valid JSON array, no explanation, no markdown.
        Start with [ and end with ].
        Each object must have these exact fields:
        {
          "question": "question text here",
          "skill": "exact skill name from the list",
          "difficulty": "EASY or MEDIUM or HARD"
        }
        """.formatted(request.getTargetRole(), skillList);
        String aiResponse=chatClient.prompt().
                user(prompt)
                .call()
                .content();
        ObjectMapper mapper = new ObjectMapper();
        List<QuestionDto> questionDTOs = new ArrayList<>();

        try {
            JsonNode array = mapper.readTree(aiResponse);
            for (JsonNode node : array) {
                Question question = Question.builder()
                        .session(session)
                        .questionText(node.get("question").asText())
                        .skillTag(node.get("skill").asText())
                        .difficulty(Difficulty.valueOf(node.get("difficulty" ).asText()))
                        .build();
                questionRepository.save(question);

                questionDTOs.add(new QuestionDto(
                        question.getId(),
                        question.getQuestionText(),
                        question.getDifficulty().name(),
                        question.getSkillTag()
                ));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse AI response: " + e.getMessage());
        }

        return questionDTOs;
    }

    // History

    public List<SessionHistoryDto> getUserHistory(Long userId){
        List<InterviewSession>sessions=sessionRepository.findByUserId(userId);
        return sessions.stream().map(session ->{
            List<QuestionAnswerDto> questionAnswers=session.getQuestions()
                    .stream().map(question -> {
                        Answer answer=answerRepository.findByQuestionId(question.getId()).orElse(null);
                        return new QuestionAnswerDto(
                                question.getId(),
                                question.getQuestionText(),
                                question.getSkillTag(),
                                question.getDifficulty().name(),
                                answer != null ? answer.getUserAnswer() : null,
                                answer != null ? answer.getAiFeedback() : null,
                                answer != null ? answer.getIsCorrect() : null,
                                answer != null ? answer.getScore() : null
                        );
                    }).collect(Collectors.toList());
            return new SessionHistoryDto(session.getId(),session.getTargetRole(),session.getStatus().name(),session.getScore(),session.getCreatedAt(),questionAnswers);
        }).collect(Collectors.toList());
    }
    public SessionHistoryDto getSessionById(Long sessionId,Long userId){
        InterviewSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Session not found"));

        if (!session.getUser().getId().equals(userId)) {
            throw new RuntimeException("Unauthorized access to this session");
        }
        List<QuestionAnswerDto> questionAnswers = session.getQuestions()
                .stream().map(question -> {
                    Answer answer = answerRepository
                            .findByQuestionId(question.getId())
                            .orElse(null);

                    return new QuestionAnswerDto(
                            question.getId(),
                            question.getQuestionText(),
                            question.getSkillTag(),
                            question.getDifficulty().name(),
                            answer != null ? answer.getUserAnswer() : null,
                            answer != null ? answer.getAiFeedback() : null,
                            answer != null ? answer.getIsCorrect() : null,
                            answer != null ? answer.getScore() : null
                    );
                }).collect(Collectors.toList());

        return new SessionHistoryDto( session.getId(),
                session.getTargetRole(),
                session.getStatus().name(),
                session.getScore(),
                session.getCreatedAt(),
                questionAnswers);
    }
}
