package com.jobagent.dto;

import com.jobagent.enums.JobSource;
import com.jobagent.enums.JobStatus;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class JobDTO {
    private Long id;
    private String title;
    private String company;
    private String location;
    private String salary;
    private String externalUrl;
    private JobSource source;
    private String description;
    private String tags;
    private Boolean isRemote;
    private LocalDate datePosted;
    private JobStatus status;
    private String companyLogo;
    private LocalDateTime createdAt;
}
