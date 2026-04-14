package com.gotg.data;

import java.util.prefs.Preferences;

public final class GameSettings {
    private static final GameSettings INSTANCE = new GameSettings();

    private static final String KEY_REVEAL_OPPONENT_RANK = "revealOpponentRank";
    private static final String KEY_SOUND_ENABLED = "soundEnabled";
    private static final String KEY_AMBIENT_ENABLED = "ambientEnabled";
    private static final String KEY_VOLUME = "volume";
    private static final String KEY_AMBIENT_VOLUME = "ambientVolume";
    private final Preferences prefs = Preferences.userNodeForPackage(GameSettings.class);

    private GameSettings() {}

    public static GameSettings getInstance() { return INSTANCE; }

    public boolean isRevealOpponentRank() {
        return prefs.getBoolean(KEY_REVEAL_OPPONENT_RANK, false);
    }

    public void setRevealOpponentRank(boolean value) {
        prefs.putBoolean(KEY_REVEAL_OPPONENT_RANK, value);
    }

    public boolean isSoundEnabled() {
        return prefs.getBoolean(KEY_SOUND_ENABLED, true);
    }

    public void setSoundEnabled(boolean value) {
        prefs.putBoolean(KEY_SOUND_ENABLED, value);
    }

    public boolean isAmbientEnabled() {
        return prefs.getBoolean(KEY_AMBIENT_ENABLED, true);
    }

    public void setAmbientEnabled(boolean value) {
        prefs.putBoolean(KEY_AMBIENT_ENABLED, value);
    }

    public float getVolume() {
        return prefs.getFloat(KEY_VOLUME, 0.8f);
    }

    public void setVolume(float value) {
        prefs.putFloat(KEY_VOLUME, value);
    }

    public float getAmbientVolume() {
        return prefs.getFloat(KEY_AMBIENT_VOLUME, 0.3f);
    }

    public void setAmbientVolume(float value) {
        prefs.putFloat(KEY_AMBIENT_VOLUME, value);
    }
}
