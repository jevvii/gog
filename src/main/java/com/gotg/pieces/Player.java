package com.gotg.pieces;

import java.awt.Color;

public enum Player {
    PLAYER_ONE(Color.decode("#1A2A6C")),
    PLAYER_TWO(Color.decode("#6C1A1A"));

    private final Color color;

    Player(Color color) {
        this.color = color;
    }

    public Color getColor() { return color; }

    public Player opponent() {
        return this == PLAYER_ONE ? PLAYER_TWO : PLAYER_ONE;
    }
}