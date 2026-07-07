package com.AI.Coach.interview.dto;

import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@RequiredArgsConstructor
public class StartSessionDto {
    private Long resumeId;
    private String targetRole;
}
