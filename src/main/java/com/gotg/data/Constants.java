package com.gotg.data;

import java.awt.Color;

public final class Constants {
    private Constants() {}

    public static final int BOARD_COLS = 9;
    public static final int BOARD_ROWS = 8;
    public static final int SETUP_ROWS = 3;

    public static final Color BOARD_BG = new Color(0x7B4B2B);
    public static final Color SQUARE_LIGHT = new Color(0xC9A055);
    public static final Color SQUARE_DARK = new Color(0x9B7040);
    public static final Color GRID_LINES = new Color(0x5A3A12);

    public static final Color UI_PANEL_BG = new Color(0x2A1608);
    public static final Color ACCENT_BRASS = new Color(0xDAB856);
    public static final Color TEXT_PRIMARY = new Color(0xFFF8E7);
    public static final Color HIGHLIGHT_GOLD = new Color(0xFFD700);

    public static final Color PLAYER_ONE_COLOR = Color.decode("#0D1B4C");
    public static final Color PLAYER_TWO_COLOR = Color.decode("#8B0000");

    public static final int MOVE_ANIMATION_MS = 200;
    public static final int FLIP_PHASE_MS = 150;
    public static final int RESULT_DISPLAY_MS = 1200;
    public static final int FADE_OUT_MS = 300;
    public static final int AI_DELAY_MIN_MS = 600;
    public static final int AI_DELAY_MAX_MS = 900;

    public static final int CELL_SIZE = 72;
    public static final int PIECE_MARGIN = 4;
    public static final int GOLD_STROKE_WIDTH = 2;
    public static final int PULSE_FPS = 30;
}
