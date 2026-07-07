package com.AI.Coach.interview.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "answers")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Answer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    private String userAnswer;

    @Column(columnDefinition = "TEXT")
    private String aiFeedback;

    private Boolean isCorrect;

    private LocalDateTime answeredAt;

    private Integer score;

    @PrePersist
    public void prePersist() {
        this.answeredAt = LocalDateTime.now();
    }
}