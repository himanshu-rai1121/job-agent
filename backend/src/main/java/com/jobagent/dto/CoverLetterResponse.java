package com.jobagent.dto;

import lombok.*;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class CoverLetterResponse {
    private String coverLetter;
    private String jobTitle;
    private String company;
}
