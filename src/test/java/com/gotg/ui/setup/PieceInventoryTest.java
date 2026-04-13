package com.gotg.ui.setup;

import com.gotg.pieces.Rank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PieceInventoryTest {
    private PieceInventory inventory;

    @BeforeEach
    void setUp() {
        inventory = new PieceInventory();
    }

    @Test
    void initializedWithCorrectCounts() {
        assertEquals(Rank.GENERAL_OF_ARMY.getCount(), inventory.getRemaining(Rank.GENERAL_OF_ARMY));
        assertEquals(Rank.SPY.getCount(), inventory.getRemaining(Rank.SPY));
        assertEquals(Rank.PRIVATE.getCount(), inventory.getRemaining(Rank.PRIVATE));
    }

    @Test
    void placeOneDecrementsCount() {
        int before = inventory.getRemaining(Rank.CAPTAIN);
        assertTrue(inventory.canPlace(Rank.CAPTAIN));
        inventory.placeOne(Rank.CAPTAIN);
        assertEquals(before - 1, inventory.getRemaining(Rank.CAPTAIN));
    }

    @Test
    void returnOneIncrementsCount() {
        inventory.placeOne(Rank.CAPTAIN);
        int before = inventory.getRemaining(Rank.CAPTAIN);
        inventory.returnOne(Rank.CAPTAIN);
        assertEquals(before + 1, inventory.getRemaining(Rank.CAPTAIN));
    }

    @Test
    void exhaustedWhenCountIsZero() {
        while (inventory.canPlace(Rank.CAPTAIN)) {
            inventory.placeOne(Rank.CAPTAIN);
        }
        assertTrue(inventory.isExhausted(Rank.CAPTAIN));
        assertFalse(inventory.canPlace(Rank.CAPTAIN));
    }

    @Test
    void canReturnToExhaustedRank() {
        int initial = inventory.getRemaining(Rank.MAJOR);
        while (!inventory.isExhausted(Rank.MAJOR)) {
            inventory.placeOne(Rank.MAJOR);
        }
        assertTrue(inventory.isExhausted(Rank.MAJOR));
        inventory.returnOne(Rank.MAJOR);
        assertEquals(1, inventory.getRemaining(Rank.MAJOR));
        assertFalse(inventory.isExhausted(Rank.MAJOR));
    }

    @Test
    void returnOneCannotExceedInitialCount() {
        int initial = inventory.getRemaining(Rank.COLONEL);
        inventory.returnOne(Rank.COLONEL);
        inventory.returnOne(Rank.COLONEL);
        assertEquals(initial, inventory.getRemaining(Rank.COLONEL));
    }
}