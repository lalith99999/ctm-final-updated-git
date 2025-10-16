package com.ctm.model;

public enum MatchStatus {
    SCHEDULED("Scheduled"),
    LIVE("Live"),
    MID("Mid Innings"),
    FINISHED("Finished");

    private final String displayName;

    MatchStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
