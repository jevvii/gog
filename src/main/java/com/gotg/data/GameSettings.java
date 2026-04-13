package com.gotg.data;

import java.util.prefs.Preferences;

public final class GameSettings {
    private static final GameSettings INSTANCE = new GameSettings();

    private static final String KEY_REVEAL_OPPONENT_RANK = "revealOpponentRank";
    private final Preferences prefs = Preferences.userNodeForPackage(GameSettings.class);

    private GameSettings() {}

    public static GameSettings getInstance() { return INSTANCE; }

    public boolean isRevealOpponentRank() {
        return prefs.getBoolean(KEY_REVEAL_OPPONENT_RANK, false);
    }

    public void setRevealOpponentRank(boolean value) {
        prefs.putBoolean(KEY_REVEAL_OPPONENT_RANK, value);
    }
}
