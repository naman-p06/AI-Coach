package com.AI.Coach.interview.service;

import com.AI.Coach.auth.entity.User;
import com.AI.Coach.interview.dto.FeedbackDto;
import com.AI.Coach.interview.dto.SubmitAnswerRequest;
import com.AI.Coach.interview.entity.Answer;
import com.AI.Coach.interview.entity.Question;
import com.AI.Coach.interview.repository.AnswerRepository;
import com.AI.Coach.interview.repository.QuestionRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnswerService {


    private final QuestionRepository questionRepository;
    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;
    private final AnswerRepository answerRepository;

    public FeedbackDto submitAnswer(SubmitAnswerRequest request, User user){

        Question question=questionRepository.findById(request.getQuestionId()).orElseThrow(()->new RuntimeException("Question not found"));

        if(!(question.getSession().getUser().getId().equals(user.getId()))){
            throw new RuntimeException("Unauthorized access to this question");
        }
        String targetRole=question.getSession().getTargetRole();

        String prompt= """
                You are Technical Interviewer taking interview of a candidate for %s role.
                Question : %s
                Candidate Answer : %s
                Return only a JSON object in this exact format , no explanation:
                {
                    "feedback":"your detailed feedback here",
                    "isCorrect": true or false,
                    "score": rate candidate's answer from 1 to 10
                }
                start with { and end with }
                """.formatted(targetRole,question.getQuestionText(),request.getUserAnswer());

        String aiResponse=chatClient.prompt().user(prompt).call().content();
        String cleaned=aiResponse.replaceAll("```json","")
                .replaceAll("```","").trim();
        int start=cleaned.indexOf("{");
        int end=cleaned.indexOf("}");
        String jsonOnly=cleaned.substring(start,end+1);
        String feedback;
        Boolean isCorrect;
        Integer score;

        try {
            JsonNode node = objectMapper.readTree(jsonOnly);
            feedback = node.get("feedback").asText();
            isCorrect = node.get("isCorrect").asBoolean();
            score = node.get("score").asInt();
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse AI feedback: " + e.getMessage());
        }

        Answer answer=Answer.builder()
                .userAnswer(request.getUserAnswer())
                .aiFeedback(feedback)
                .isCorrect(isCorrect)
                .question(question)
                .score(score)
                .build();
        answerRepository.save(answer);

        return new FeedbackDto(question.getId(),feedback,score,isCorrect, question.getQuestionText(), request.getUserAnswer());
    }

    public Integer calculateSessionScore(Long sessionId){

        List<Question> questions=questionRepository.findBySessionId(sessionId);
        List<Integer> scores=new ArrayList<>();
        for(Question q:questions){
            answerRepository.findByQuestionId(q.getId()).ifPresent(a->scores.add(a.getScore()));
        }
        if(scores.isEmpty()){
            return 0;
        }
        return scores.stream().mapToInt(Integer::intValue).sum()/scores.size();
    }
}
