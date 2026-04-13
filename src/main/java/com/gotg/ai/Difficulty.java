package com.gotg.ai;

public enum Difficulty {
    CADET("Cadet", "Beginner. Basic rules, avoids obvious mistakes, makes random choices."),
    COMMANDER("Commander", "Intermediate. Tracks revealed pieces, uses scoring heuristics."),
    GENERAL("General", "Advanced. Probability tracking, minimax endgame, strategic positioning."),
    TRAITOR("The Traitor", "Expert (Full Intel). Knows ALL your pieces. Hunts your flag relentlessly.");

    private final String displayName;
    private final String description;

    Difficulty(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
}