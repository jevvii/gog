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
    private final Map<Point, Integer> enemyMoveCounts = new HashMap<>();
    private final Map<Point, Integer> enemyForwardMoveCounts = new HashMap<>();
    private final Map<Point, Integer> enemyChallengeCounts = new HashMap<>();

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
        int previousMoves = enemyMoveCounts.getOrDefault(fromCopy, 0);
        enemyMoveCounts.remove(fromCopy);
        enemyMoveCounts.put(toCopy, previousMoves + 1);
        int previousForwardMoves = enemyForwardMoveCounts.getOrDefault(fromCopy, 0);
        enemyForwardMoveCounts.remove(fromCopy);
        int enemyForwardDirection = (aiPlayer == Player.PLAYER_TWO) ? -1 : 1;
        if ((toCopy.y - fromCopy.y) * enemyForwardDirection > 0) {
            previousForwardMoves++;
        }
        enemyForwardMoveCounts.put(toCopy, previousForwardMoves);
        int previousChallenges = enemyChallengeCounts.getOrDefault(fromCopy, 0);
        enemyChallengeCounts.remove(fromCopy);
        enemyChallengeCounts.put(toCopy, previousChallenges);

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
        enemyMoveCounts.remove(copy);
        enemyForwardMoveCounts.remove(copy);
        enemyChallengeCounts.remove(copy);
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

    public int getEnemyMoveCount(Point position) {
        return enemyMoveCounts.getOrDefault(position, 0);
    }

    public int getEnemyForwardMoveCount(Point position) {
        return enemyForwardMoveCounts.getOrDefault(position, 0);
    }

    public int getEnemyChallengeCount(Point position) {
        return enemyChallengeCounts.getOrDefault(position, 0);
    }

    public void incrementEnemyChallengeAt(Point position) {
        Point copy = new Point(position);
        enemyChallengeCounts.put(copy, enemyChallengeCounts.getOrDefault(copy, 0) + 1);
    }

    public Map<Rank, Integer> getEliminationLog() {
        return Collections.unmodifiableMap(eliminationLog);
    }
}
