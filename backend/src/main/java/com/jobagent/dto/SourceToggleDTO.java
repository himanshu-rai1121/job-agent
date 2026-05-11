package com.jobagent.dto;

import com.jobagent.enums.JobSource;
import lombok.*;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class SourceToggleDTO {
    private JobSource sourceName;
    private Boolean enabled;
    private String apiKey;
    private String lastScrapedAt;
}
