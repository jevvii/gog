package com.gotg.ai;

import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import java.awt.Point;
import java.util.*;

public class AIKnowledgeModel {
    private final Player aiPlayer;
    private final Map<Point, Rank> revealedEnemyRanks = new HashMap<>();
    private final Map<Rank, Integer> remainingCounts = new EnumMap<>(Rank.class);
    private final Set<Point> knownEnemyPositions = new HashSet<>();

    public AIKnowledgeModel(Player aiPlayer) {
        this.aiPlayer = aiPlayer;
        for (Rank rank : Rank.values()) {
            remainingCounts.put(rank, rank.getCount());
        }
    }

    public void updateFromChallenge(Point position, Rank revealedRank) {
        revealedEnemyRanks.put(position, revealedRank);
        knownEnemyPositions.add(position);
    }

    public void updateAfterCapture(Rank capturedRank) {
        int current = remainingCounts.getOrDefault(capturedRank, 0);
        remainingCounts.put(capturedRank, Math.max(0, current - 1));
    }

    public Map<Rank, Double> getProbabilitiesForPosition(Point position) {
        if (revealedEnemyRanks.containsKey(position)) {
            Map<Rank, Double> result = new EnumMap<>(Rank.class);
            result.put(revealedEnemyRanks.get(position), 1.0);
            return result;
        }

        Map<Rank, Double> probs = new EnumMap<>(Rank.class);
        int totalRemaining = 0;
        for (Rank rank : Rank.values()) {
            int remaining = remainingCounts.getOrDefault(rank, 0);
            if (remaining > 0) {
                totalRemaining += remaining;
            }
        }

        if (totalRemaining == 0) return probs;

        for (Rank rank : Rank.values()) {
            int remaining = remainingCounts.getOrDefault(rank, 0);
            if (remaining > 0) {
                probs.put(rank, (double) remaining / totalRemaining);
            }
        }
        return probs;
    }

    public boolean isRevealed(Point position) {
        return revealedEnemyRanks.containsKey(position);
    }

    public Rank getRevealedRank(Point position) {
        return revealedEnemyRanks.get(position);
    }

    public int getRemainingCount(Rank rank) {
        return remainingCounts.getOrDefault(rank, 0);
    }

    public Set<Point> getKnownEnemyPositions() {
        return Collections.unmodifiableSet(knownEnemyPositions);
    }
}