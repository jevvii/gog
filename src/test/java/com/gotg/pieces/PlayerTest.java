package com.gotg.pieces;

import org.junit.jupiter.api.Test;
import java.awt.Color;
import static org.junit.jupiter.api.Assertions.*;

class PlayerTest {

    @Test
    void playerOneHasNavyColor() {
        assertEquals(Color.decode("#1A2A6C"), Player.PLAYER_ONE.getColor());
    }

    @Test
    void playerTwoHasCrimsonColor() {
        assertEquals(Color.decode("#6C1A1A"), Player.PLAYER_TWO.getColor());
    }

    @Test
    void playerHasTwoValues() {
        assertEquals(2, Player.values().length);
    }

    @Test
    void opponentReturnsOtherPlayer() {
        assertEquals(Player.PLAYER_TWO, Player.PLAYER_ONE.opponent());
        assertEquals(Player.PLAYER_ONE, Player.PLAYER_TWO.opponent());
    }
}