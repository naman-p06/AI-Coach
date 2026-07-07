package com.AI.Coach.resume.repository;

import com.AI.Coach.resume.entity.ResumeSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public interface ResumeSkillRepository extends JpaRepository<ResumeSkill,Long> {
    List<ResumeSkill> findByResumeId(Long resumeId);
}
