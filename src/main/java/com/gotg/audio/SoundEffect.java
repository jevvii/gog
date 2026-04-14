package com.gotg.audio;

/**
 * Sound effects enum with resource paths
 * Download from Freesound.org
 */
public enum SoundEffect {
    PIECE_MOVE("piece_move.wav"),
    PIECE_CAPTURE("piece_capture.wav"),
    CHALLENGE_WIN("challenge_win.wav"),
    CHALLENGE_LOSE("challenge_lose.wav"),
    CHALLENGE_DRAW("challenge_draw.wav"),
    VICTORY("victory_fanfare.wav"),
    DEFEAT("defeat_sad.wav"),
    BUTTON_CLICK("button_click.wav"),
    TURN_NOTIFY("turn_notify.wav"),
    ILLEGAL_MOVE("illegal_move.wav");

    private final String filename;

    SoundEffect(String filename) {
        this.filename = filename;
    }

    public String getFilename() {
        return filename;
    }
}
