package com.gotg.ui.setup;

import com.gotg.pieces.Rank;
import java.util.EnumMap;
import java.util.Map;

public class PieceInventory {
    private final Map<Rank, Integer> remaining = new EnumMap<>(Rank.class);
    private final Map<Rank, Integer> initial = new EnumMap<>(Rank.class);

    public PieceInventory() {
        for (Rank rank : Rank.values()) {
            remaining.put(rank, rank.getCount());
            initial.put(rank, rank.getCount());
        }
    }

    public int getRemaining(Rank rank) {
        return remaining.get(rank);
    }

    public boolean canPlace(Rank rank) {
        return remaining.get(rank) > 0;
    }

    public void placeOne(Rank rank) {
        int current = remaining.get(rank);
        if (current > 0) {
            remaining.put(rank, current - 1);
        }
    }

    public void returnOne(Rank rank) {
        int current = remaining.get(rank);
        int max = initial.get(rank);
        if (current < max) {
            remaining.put(rank, current + 1);
        }
    }

    public boolean isExhausted(Rank rank) {
        return remaining.get(rank) == 0;
    }
}