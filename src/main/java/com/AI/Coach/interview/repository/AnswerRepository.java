package com.AI.Coach.interview.repository;

import com.AI.Coach.interview.entity.Answer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnswerRepository extends JpaRepository<Answer,Long> {
    Optional<Answer> findByQuestionId(Long questionId);
}
