package com.gotg.ui.theme;

import java.awt.Color;

/**
 * Curated color palette
 * Theme: Spanish Colonial — aged gold, mahogany, parchment, crimson
 */
public final class GameColors {
    private GameColors() {}

    // Primary backgrounds (mahogany/caoba tones)
    public static final Color BG_DARKEST = new Color(0x1A0E02);
    public static final Color BG_DARK = new Color(0x2A1608);
    public static final Color BG_MID = new Color(0x3A2212);
    public static final Color BG_LIGHT = new Color(0x5A3A12);

    // Wood tones for board (Philippine hardwood / narra)
    public static final Color WOOD_DARK = new Color(0x7B4B2B);
    public static final Color WOOD_MID = new Color(0x9B7040);
    public static final Color WOOD_LIGHT = new Color(0xC9A055);
    public static final Color WOOD_ACCENT = new Color(0xD9B56A);

    // Brass/Gold accents → Oro Viejo (aged gold)
    public static final Color BRASS_DARK = new Color(0x9A7B1E);
    public static final Color BRASS_MID = new Color(0xC5A028);
    public static final Color BRASS_LIGHT = new Color(0xDAB856);
    public static final Color BRASS_PALE = new Color(0xFFF8DC);

    // Player colors (Spanish colonial — royal blue & carmesí crimson)
    public static final Color PLAYER_ONE = new Color(0x0D1B4C);
    public static final Color PLAYER_TWO = new Color(0x8B0000);
    public static final Color PLAYER_ONE_HIGHLIGHT = new Color(0x1A3A8C);
    public static final Color PLAYER_TWO_HIGHLIGHT = new Color(0xB82020);

    // Semantic colors
    public static final Color TEXT_PRIMARY = BRASS_PALE;
    public static final Color TEXT_SECONDARY = new Color(0xC9B896);
    public static final Color TEXT_MUTED = new Color(0x8B7355);

    public static final Color HIGHLIGHT_SELECT = new Color(255, 215, 0, 180);
    public static final Color HIGHLIGHT_MOVE = new Color(144, 238, 144, 120);
    public static final Color HIGHLIGHT_LAST_MOVE = new Color(255, 107, 107, 100);
    public static final Color HIGHLIGHT_LEGAL = new Color(255, 215, 0, 80);

    // Gradients (start/end colors)
    public static final Color PIECE_GRADIENT_TOP = new Color(0x3A2212);
    public static final Color PIECE_GRADIENT_BOTTOM = new Color(0x2A1608);

    // Spanish colonial additions
    public static final Color CARMESI = new Color(0x8B0000);
    public static final Color BORGONA = new Color(0x7A1A1A);
    public static final Color AZULEJO_BLUE = new Color(0x1A5276);
    public static final Color PARCHMENT = new Color(0xF5E6C8);
    public static final Color SEPPIA_PARCHMENT = new Color(0xC4B896);
    public static final Color SELLO_DARK = new Color(0x2A1A0E);
    public static final Color ORO_VIEJO = new Color(0xC5A028);
    public static final Color ORO_BRILLANTE = new Color(0xDAB856);
}
