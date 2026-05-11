package com.jobagent.dto;

import lombok.*;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class SearchRequest {
    private String keyword;
    private String location;
    private Boolean remote;
    private String source;
}
