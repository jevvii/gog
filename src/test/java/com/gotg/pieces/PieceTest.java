package com.gotg.pieces;

import org.junit.jupiter.api.Test;
import java.awt.Point;
import static org.junit.jupiter.api.Assertions.*;

class PieceTest {

    @Test
    void pieceCreatedWithCorrectRankAndOwner() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        assertEquals(Rank.CAPTAIN, piece.getRank());
        assertEquals(Player.PLAYER_ONE, piece.getOwner());
    }

    @Test
    void newPieceIsNotRevealed() {
        Piece piece = new Piece(Rank.SPY, Player.PLAYER_TWO);
        assertFalse(piece.isRevealed());
    }

    @Test
    void pieceCanBeRevealed() {
        Piece piece = new Piece(Rank.GENERAL, Player.PLAYER_ONE);
        piece.setRevealed(true);
        assertTrue(piece.isRevealed());
    }

    @Test
    void piecePositionDefaultsToNull() {
        Piece piece = new Piece(Rank.PRIVATE, Player.PLAYER_ONE);
        assertNull(piece.getPosition());
    }

    @Test
    void piecePositionCanBeSet() {
        Piece piece = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        piece.setPosition(new Point(4, 0));
        assertEquals(new Point(4, 0), piece.getPosition());
    }

    @Test
    void pieceIsIdentityObject() {
        Piece p1 = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece p2 = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        assertNotSame(p1, p2);
    }
}