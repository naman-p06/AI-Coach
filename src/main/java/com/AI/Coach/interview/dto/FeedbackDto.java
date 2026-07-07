package com.AI.Coach.interview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.security.core.parameters.P;

@Data
@AllArgsConstructor
public class FeedbackDto {
    private Long questionId;
    private String aiFeedback;
    private Integer score;
    private Boolean isCorrect;
    private String question;
    private String userAnswer;
}
