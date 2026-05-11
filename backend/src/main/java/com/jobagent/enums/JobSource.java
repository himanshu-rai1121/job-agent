package com.jobagent.enums;

public enum JobSource {
    REMOTEOK("RemoteOK"),
    ARBEITNOW("Arbeitnow"),
    JSEARCH("JSearch"),
    LINKEDIN("LinkedIn"),
    INDEED("Indeed"),
    GLASSDOOR("Glassdoor");

    private final String displayName;

    JobSource(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
