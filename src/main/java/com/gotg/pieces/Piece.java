package com.gotg.pieces;

import java.awt.Point;

public class Piece {
    private final Rank rank;
    private final Player owner;
    private boolean revealed;
    private Point position;

    public Piece(Rank rank, Player owner) {
        this.rank = rank;
        this.owner = owner;
        this.revealed = false;
        this.position = null;
    }

    public Rank getRank() { return rank; }
    public Player getOwner() { return owner; }
    public boolean isRevealed() { return revealed; }
    public void setRevealed(boolean revealed) { this.revealed = revealed; }
    public Point getPosition() { return position; }
    public void setPosition(Point position) { this.position = position; }
}