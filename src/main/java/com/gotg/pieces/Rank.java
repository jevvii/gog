package com.gotg.pieces;

public enum Rank {
    SPY(0, "SPY", 2),
    FLAG(1, "FLAG", 1),
    PRIVATE(2, "PVT", 6),
    SERGEANT(3, "SGT", 1),
    SECOND_LIEUTENANT(4, "2LT", 1),
    FIRST_LIEUTENANT(5, "1LT", 1),
    CAPTAIN(6, "CPT", 1),
    MAJOR(7, "MAJ", 1),
    LIEUTENANT_COLONEL(8, "LTC", 1),
    COLONEL(9, "COL", 1),
    BRIGADIER_GENERAL(10, "BG", 1),
    MAJOR_GENERAL(11, "MG", 1),
    LIEUTENANT_GENERAL(12, "LTG", 1),
    GENERAL(13, "GEN", 1),
    GENERAL_OF_ARMY(14, "GoA", 1);

    private final int value;
    private final String symbol;
    private final int count;

    Rank(int value, String symbol, int count) {
        this.value = value;
        this.symbol = symbol;
        this.count = count;
    }

    public int getValue() { return value; }
    public String getSymbol() { return symbol; }
    public int getCount() { return count; }

    public boolean isOfficer() {
        return value >= 3;
    }

    public String getBadge() {
        return switch (this) {
            case GENERAL_OF_ARMY -> "★★★★★";
            case GENERAL -> "★★★★☆";
            case LIEUTENANT_GENERAL -> "★★★☆☆";
            case MAJOR_GENERAL -> "★★★☆☆";
            case BRIGADIER_GENERAL -> "★★☆☆☆";
            case COLONEL -> "★★☆☆☆";
            case LIEUTENANT_COLONEL -> "★★☆☆☆";
            case MAJOR -> "★☆☆☆☆";
            case CAPTAIN -> "★☆☆☆☆";
            case FIRST_LIEUTENANT -> "★☆☆☆☆";
            case SECOND_LIEUTENANT -> "★☆☆☆☆";
            case SERGEANT -> "✦✦✦";
            case PRIVATE -> "✦";
            case FLAG -> "⚑";
            case SPY -> "🕵";
        };
    }

    public String getPhilippineBadge() {
        return switch (this) {
            case GENERAL_OF_ARMY -> "★★★★★";
            case GENERAL -> "★★★★";
            case LIEUTENANT_GENERAL -> "★★★";
            case MAJOR_GENERAL -> "★★★";
            case BRIGADIER_GENERAL -> "★★";
            case COLONEL -> "**";
            case LIEUTENANT_COLONEL -> "* *";
            case MAJOR -> "*";
            case CAPTAIN -> "▲▲▲";
            case FIRST_LIEUTENANT -> "▲▲";
            case SECOND_LIEUTENANT -> "▲";
            case SERGEANT -> "︽︽";
            case PRIVATE -> "︽";
            case FLAG -> "⚑";
            case SPY -> "🕵";
        };
    }
}