package com.jobagent.entity;

import com.jobagent.enums.JobSource;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "source_config")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class SourceConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true)
    private JobSource sourceName;

    @Builder.Default
    private Boolean enabled = true;

    private String apiKey;

    private LocalDateTime lastScrapedAt;
}
