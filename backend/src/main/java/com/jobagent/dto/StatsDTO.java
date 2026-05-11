package com.jobagent.dto;

import lombok.*;
import java.util.Map;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class StatsDTO {
    private long totalJobs;
    private long savedJobs;
    private long appliedJobs;
    private long newJobsToday;
    private Map<String, Long> jobsBySource;
}
