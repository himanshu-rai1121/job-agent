package com.jobagent.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_profile")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String email;

    private String phone;

    private String linkedinUrl;

    private String resumePath;

    @Column(columnDefinition = "TEXT")
    private String resumeText;

    @Builder.Default
    private String coverLetterTone = "formal";
}
