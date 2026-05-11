package com.jobagent.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "search_preferences")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class SearchPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    private String keywords = "Software Developer";

    private String locations;

    @Builder.Default
    private String experienceLevel = "any";

    @Builder.Default
    private Boolean isRemoteOnly = false;

    private String techStack;

    private Integer minSalary;

    private Integer maxSalary;
}
