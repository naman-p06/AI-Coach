package com.AI.Coach.interview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class QuestionAnswerDto {
    private Long questionId;
    private String questionText;
    private String skillTag;
    private String difficulty;
    private String userAnswer;
    private String aiFeedback;
    private Boolean isCorrect;
    private Integer score;
}
