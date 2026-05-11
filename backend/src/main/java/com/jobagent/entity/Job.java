package com.jobagent.entity;

import com.jobagent.enums.JobSource;
import com.jobagent.enums.JobStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "jobs", indexes = {
    @Index(name = "idx_external_url", columnList = "externalUrl", unique = true),
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_source", columnList = "source"),
    @Index(name = "idx_created_at", columnList = "createdAt")
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String company;

    private String location;

    private String salary;

    @Column(nullable = false, unique = true, length = 1024)
    private String externalUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobSource source;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String tags;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isRemote = false;

    private LocalDate datePosted;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private JobStatus status = JobStatus.NEW;

    private String companyLogo;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (updatedAt == null) updatedAt = LocalDateTime.now();
        if (status == null) status = JobStatus.NEW;
        if (isRemote == null) isRemote = false;
    }
}
