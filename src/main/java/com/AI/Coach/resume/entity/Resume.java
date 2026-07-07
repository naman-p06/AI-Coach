package com.AI.Coach.resume.entity;

import com.AI.Coach.auth.entity.User;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "resumes")
@Data

public class Resume {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id",nullable = false)
    private User user;

    @Column(name = "s3_url", nullable = false)
    private String s3Url;

    private LocalDateTime uploadedAt;

    @OneToMany(mappedBy = "resume",cascade = CascadeType.ALL)
    private List<ResumeSkill> skills=new ArrayList<>();

    @PrePersist
    public void prePersist(){
        this.uploadedAt=LocalDateTime.now();
    }
}
