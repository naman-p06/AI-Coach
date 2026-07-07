package com.AI.Coach.interview.dto;

import com.AI.Coach.interview.entity.Question;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class SessionHistoryDto {
    private Long sessionId;
    private String targetRole;
    private String status;
    private Integer score;
    private LocalDateTime createdAt;
    private List<QuestionAnswerDto> questions;
}