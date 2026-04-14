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
    private final Set<Point> movedEnemyPositions = new HashSet<>();
    private final Map<Rank, Integer> eliminationLog = new EnumMap<>(Rank.class);

    public AIKnowledgeModel(Player aiPlayer) {
        this.aiPlayer = aiPlayer;
        for (Rank rank : Rank.values()) {
            remainingCounts.put(rank, rank.getCount());
            eliminationLog.put(rank, 0);
        }
    }

    public void updateFromChallenge(Point position, Rank revealedRank) {
        revealedEnemyRanks.put(position, revealedRank);
        knownEnemyPositions.add(position);
    }

    public void updateAfterCapture(Rank capturedRank) {
        int current = remainingCounts.getOrDefault(capturedRank, 0);
        remainingCounts.put(capturedRank, Math.max(0, current - 1));
        eliminationLog.put(capturedRank, eliminationLog.getOrDefault(capturedRank, 0) + 1);
    }

    public void observeEnemyMove(Point from, Point to) {
        Point fromCopy = new Point(from);
        Point toCopy = new Point(to);
        movedEnemyPositions.add(fromCopy);
        movedEnemyPositions.add(toCopy);
        knownEnemyPositions.remove(fromCopy);
        knownEnemyPositions.add(toCopy);

        Rank revealed = revealedEnemyRanks.remove(fromCopy);
        if (revealed != null) {
            revealedEnemyRanks.put(toCopy, revealed);
        }
    }

    public void removeEnemyAt(Point position) {
        Point copy = new Point(position);
        knownEnemyPositions.remove(copy);
        movedEnemyPositions.remove(copy);
        revealedEnemyRanks.remove(copy);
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

    public Map<Rank, Double> getRankProbabilityMap(Point position) {
        return getProbabilitiesForPosition(position);
    }

    public Rank getProbableRank(Point position) {
        if (isRevealed(position)) return getRevealedRank(position);
        Map<Rank, Double> probs = getProbabilitiesForPosition(position);
        Rank best = null;
        double bestProb = -1;
        for (Map.Entry<Rank, Double> e : probs.entrySet()) {
            if (e.getValue() > bestProb) {
                bestProb = e.getValue();
                best = e.getKey();
            }
        }
        return best;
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

    public boolean hasMoved(Point position) {
        return movedEnemyPositions.contains(position);
    }

    public Map<Rank, Integer> getEliminationLog() {
        return Collections.unmodifiableMap(eliminationLog);
    }
}
