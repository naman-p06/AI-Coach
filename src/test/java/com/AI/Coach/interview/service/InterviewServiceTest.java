package com.AI.Coach.interview.service;

import com.AI.Coach.auth.entity.User;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    @Mock private ResumeRepository resumeRepository;
    @Mock private InterviewSessionRepository sessionRepository;
    @Mock private ResumeSkillRepository resumeSkillRepository;
    @Mock private ChatClient chatClient;
    @Mock private QuestionRepository questionRepository;
    @Mock private AnswerRepository answerRepository;

    @Mock private ChatClient.ChatClientRequestSpec requestSpec;
    @Mock private ChatClient.CallResponseSpec callResponseSpec;

    @InjectMocks
    private InterviewService interviewService;

    private User user;
    private Resume resume;
    private StartSessionDto startSessionDto;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setEmail("naman@test.com");

        resume = new Resume();
        resume.setId(10L);

        startSessionDto = new StartSessionDto();
        startSessionDto.setResumeId(10L);
        startSessionDto.setTargetRole("Backend Developer");
    }

    private void mockAiResponse(String aiJson) {
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn(aiJson);
    }

    // ---------- startSession() ----------

    @Test
    void startSession_savesQuestionsAndReturnsDtos_onValidAiResponse() {
        when(resumeRepository.findById(10L)).thenReturn(Optional.of(resume));
        when(resumeSkillRepository.findByResumeId(10L))
                .thenReturn(List.of(skill("Java"), skill("Spring Boot")));

        String aiJson = """
                [
                  {"question": "Explain JVM memory model", "skill": "Java", "difficulty": "MEDIUM"},
                  {"question": "What is a Spring Bean?", "skill": "Spring Boot", "difficulty": "EASY"}
                ]
                """;
        mockAiResponse(aiJson);

        // questionRepository.save() just needs to return whatever it was given
        when(questionRepository.save(any(Question.class))).thenAnswer(inv -> inv.getArgument(0));

        List<QuestionDto> result = interviewService.startSession(startSessionDto, user);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getQuestionText()).isEqualTo("Explain JVM memory model");
        assertThat(result.get(0).getDifficulty()).isEqualTo("MEDIUM");
        assertThat(result.get(1).getSkillTag()).isEqualTo("Spring Boot");

        verify(sessionRepository).save(any(InterviewSession.class));
        verify(questionRepository, times(2)).save(any(Question.class));
    }

    @Test
    void startSession_throwsException_whenResumeNotFound() {
        when(resumeRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> interviewService.startSession(startSessionDto, user))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Resume not found");

        verify(questionRepository, never()).save(any());
    }

    @Test
    void startSession_throwsException_whenAiResponseIsMalformedJson() {
        when(resumeRepository.findById(10L)).thenReturn(Optional.of(resume));
        when(resumeSkillRepository.findByResumeId(10L)).thenReturn(List.of(skill("Java")));

        mockAiResponse("this is not valid json at all");

        assertThatThrownBy(() -> interviewService.startSession(startSessionDto, user))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to parse AI response");

        verify(questionRepository, never()).save(any());
    }

    // ---------- getUserHistory() ----------

    @Test
    void getUserHistory_mapsAnsweredAndUnansweredQuestions() {
        InterviewSession session = InterviewSession.builder()
                .id(100L)
                .targetRole("Backend Developer")
                .status(com.AI.Coach.interview.entity.SessionStatus.COMPLETED)
                .score(8)
                .build();

        Question answeredQ = Question.builder()
                .id(1L).session(session).questionText("Q1")
                .difficulty(Difficulty.EASY).skillTag("Java")
                .build();
        Question unansweredQ = Question.builder()
                .id(2L).session(session).questionText("Q2")
                .difficulty(Difficulty.MEDIUM).skillTag("SQL")
                .build();
        session.setQuestions(List.of(answeredQ, unansweredQ));

        Answer answer = Answer.builder()
                .userAnswer("my answer").aiFeedback("good job")
                .isCorrect(true).score(9).build();

        when(sessionRepository.findByUserId(1L)).thenReturn(List.of(session));
        when(answerRepository.findByQuestionId(1L)).thenReturn(Optional.of(answer));
        when(answerRepository.findByQuestionId(2L)).thenReturn(Optional.empty());

        List<SessionHistoryDto> history = interviewService.getUserHistory(1L);

        assertThat(history).hasSize(1);
        SessionHistoryDto dto = history.get(0);
        assertThat(dto.getQuestions()).hasSize(2);
        assertThat(dto.getQuestions().get(0).getUserAnswer()).isEqualTo("my answer");
        assertThat(dto.getQuestions().get(1).getUserAnswer()).isNull();
    }

    // ---------- getSessionById() ----------

    @Test
    void getSessionById_throwsException_whenUserIsNotOwner() {
        User owner = new User();
        owner.setId(999L);

        InterviewSession session = InterviewSession.builder()
                .id(5L).user(owner).questions(List.of()).build();

        when(sessionRepository.findById(5L)).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> interviewService.getSessionById(5L, 1L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Unauthorized access to this session");
    }

    @Test
    void getSessionById_throwsException_whenSessionNotFound() {
        when(sessionRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> interviewService.getSessionById(5L, 1L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Session not found");
    }

    private ResumeSkill skill(String name) {
        ResumeSkill skill = new ResumeSkill();
        skill.setSkillName(name);
        return skill;
    }
}