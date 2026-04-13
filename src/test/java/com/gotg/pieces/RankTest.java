package com.gotg.pieces;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.junit.jupiter.api.Assertions.*;

class RankTest {

    @Test
    void rankHasCorrectValue() {
        assertEquals(0, Rank.SPY.getValue());
        assertEquals(1, Rank.FLAG.getValue());
        assertEquals(2, Rank.PRIVATE.getValue());
        assertEquals(14, Rank.GENERAL_OF_ARMY.getValue());
    }

    @Test
    void rankHasCorrectSymbol() {
        assertEquals("SPY", Rank.SPY.getSymbol());
        assertEquals("FLAG", Rank.FLAG.getSymbol());
        assertEquals("PVT", Rank.PRIVATE.getSymbol());
        assertEquals("GoA", Rank.GENERAL_OF_ARMY.getSymbol());
    }

    @Test
    void rankHasCorrectCount() {
        assertEquals(2, Rank.SPY.getCount());
        assertEquals(1, Rank.FLAG.getCount());
        assertEquals(6, Rank.PRIVATE.getCount());
        assertEquals(1, Rank.SERGEANT.getCount());
        assertEquals(1, Rank.GENERAL_OF_ARMY.getCount());
    }

    @Test
    void totalPiecesPerPlayerIs21() {
        int total = 0;
        for (Rank rank : Rank.values()) {
            total += rank.getCount();
        }
        assertEquals(21, total);
    }

    @ParameterizedTest
    @EnumSource(Rank.class)
    void allRanksHaveNonNegativeValue(Rank rank) {
        assertTrue(rank.getValue() >= 0);
    }

    @Test
    void officerRanksHaveValue3OrHigher() {
        for (Rank rank : Rank.values()) {
            if (rank != Rank.SPY && rank != Rank.FLAG && rank != Rank.PRIVATE) {
                assertTrue(rank.getValue() >= 3, rank.name() + " should be an officer with value >= 3");
            }
        }
    }
}