package com.AI.Coach.interview.repository;

import com.AI.Coach.interview.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question,Long> {
    List<Question> findBySessionId(Long sessionId);
}
