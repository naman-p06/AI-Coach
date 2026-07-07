package com.AI.Coach.interview.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "questions")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private InterviewSession session;

    private String questionText;

    @Enumerated(EnumType.STRING)
    private Difficulty difficulty;

    private String skillTag;

    @OneToOne(mappedBy = "question", cascade = CascadeType.ALL)
    private Answer answer;
}