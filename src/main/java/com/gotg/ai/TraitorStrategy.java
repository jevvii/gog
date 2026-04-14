package com.gotg.ai;

import com.gotg.game.*;
import com.gotg.pieces.*;
import java.awt.Point;
import java.util.*;

/**
 * Traitor AI: omniscient villain difficulty.
 * Uses full-board intel with dynamic move scoring + pathfinding.
 */
public class TraitorStrategy implements AIStrategy {
    private static final int INSTANT_WIN_SCORE = 1_000_000;
    private static final int SUICIDE_PENALTY = -1_000_000;
    private static final int FLAG_DEFENSE_SCORE = 50_000;
    private static final int PATH_PROGRESS_SCORE = 10;
    private static final int THREAT_RADIUS = 3;

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        Player enemy = aiPlayer.opponent();
        Point ourFlag = findPiece(board, aiPlayer, Rank.FLAG);
        Point enemyFlag = findPiece(board, enemy, Rank.FLAG);
        Point enemySpy = findPiece(board, enemy, Rank.SPY);
        Point spyTarget = findSpyHuntTarget(board, enemy);
        List<Point> threats = findFlagThreats(board, aiPlayer, enemy, ourFlag);
        boolean marchMode = shouldStartFlagMarch(board, aiPlayer, enemy, ourFlag, threats);

        Move bestMove = null;
        int bestScore = Integer.MIN_VALUE;

        for (Move move : allMoves) {
            int score = scoreMove(
                move, board, aiPlayer, enemy, ourFlag, enemyFlag, enemySpy, spyTarget, threats, marchMode
            );
            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
        }

        return bestMove != null ? bestMove : allMoves.get(0);
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.TRAITOR;
    }

    private int scoreMove(
        Move move,
        BoardState board,
        Player aiPlayer,
        Player enemy,
        Point ourFlag,
        Point enemyFlag,
        Point enemySpy,
        Point spyTarget,
        List<Point> threats,
        boolean marchMode
    ) {
        Piece movingPiece = board.getPieceAt(move.from()).orElse(null);
        if (movingPiece == null) return Integer.MIN_VALUE;
        Rank movingRank = movingPiece.getRank();

        Piece targetPiece = move.type() == MoveType.CHALLENGE
            ? board.getPieceAt(move.to()).orElse(null)
            : null;
        Rank targetRank = targetPiece != null ? targetPiece.getRank() : null;
        ChallengeResult duelResult = targetRank != null
            ? RulesEngine.resolveChallenge(movingRank, targetRank)
            : null;

        if (isInstantWin(move, movingRank, targetRank, aiPlayer)) {
            return INSTANT_WIN_SCORE;
        }

        int score = 0;

        if (move.type() == MoveType.CHALLENGE && targetRank != null) {
            score += scoreChallenge(
                move, board, aiPlayer, ourFlag, threats, movingRank, targetRank, duelResult
            );
            if (score <= SUICIDE_PENALTY) {
                return score;
            }
        }

        BoardState afterBoard = simulateMove(board, move);
        Point resultingPos = resolveResultingPosition(move, duelResult);

        score += scoreFlagDefense(
            move, board, aiPlayer, enemy, ourFlag, threats, movingRank, duelResult, resultingPos
        );
        score += scoreSpyOperations(
            move, board, afterBoard, aiPlayer, enemy, movingRank, targetRank, duelResult, resultingPos, spyTarget
        );
        score += scoreSpyAwareness(
            move, afterBoard, aiPlayer, movingRank, resultingPos, enemySpy
        );
        score += scorePathProgression(
            move, board, afterBoard, aiPlayer, enemy, movingRank, resultingPos, enemyFlag, spyTarget, marchMode
        );
        score += scoreFlagMarchAndEscort(
            move, afterBoard, aiPlayer, movingRank, resultingPos, marchMode
        );
        score += scoreFormationDiscipline(afterBoard, aiPlayer, movingRank, resultingPos);

        int riskPenalty = computeRiskPenalty(afterBoard, aiPlayer, enemy, movingRank, resultingPos);
        score -= riskPenalty;

        return score;
    }

    private boolean isInstantWin(Move move, Rank movingRank, Rank targetRank, Player aiPlayer) {
        if (move.type() == MoveType.CHALLENGE && targetRank == Rank.FLAG) {
            return true;
        }
        return movingRank == Rank.FLAG && isEnemyBackRow(move.to(), aiPlayer);
    }

    private int scoreChallenge(
        Move move,
        BoardState board,
        Player aiPlayer,
        Point ourFlag,
        List<Point> threats,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult
    ) {
        if (duelResult == ChallengeResult.ATTACKER_WINS) {
            int score = targetRank.getValue() * 100;
            score += scoreEfficientBreacher(board, move, aiPlayer, movingRank, targetRank);
            return score;
        }

        if (duelResult == ChallengeResult.BOTH_ELIMINATED) {
            int trade = targetRank.getValue() - movingRank.getValue();
            return trade > 0 ? trade * 50 : -500;
        }

        if (isCalculatedSacrifice(move, movingRank, targetRank, ourFlag, threats)) {
            return -3000;
        }
        if (movingRank.isOfficer() || movingRank == Rank.SPY || movingRank == Rank.FLAG) {
            return SUICIDE_PENALTY;
        }
        return -250_000;
    }

    private int scoreFlagDefense(
        Move move,
        BoardState board,
        Player aiPlayer,
        Player enemy,
        Point ourFlag,
        List<Point> threats,
        Rank movingRank,
        ChallengeResult duelResult,
        Point resultingPos
    ) {
        if (ourFlag == null) return 0;

        int score = 0;
        boolean defended = false;

        for (Point threatPos : threats) {
            Piece threatPiece = board.getPieceAt(threatPos).orElse(null);
            if (threatPiece == null) continue;

            if (move.type() == MoveType.CHALLENGE
                && move.to().equals(threatPos)
                && duelResult == ChallengeResult.ATTACKER_WINS) {
                score += FLAG_DEFENSE_SCORE;
                defended = true;
            }

            if (resultingPos != null && isAdjacent(resultingPos, ourFlag)) {
                Rank threatRank = threatPiece.getRank();
                if (isOnInterceptLane(threatPos, resultingPos, ourFlag)) {
                    score += canHoldAgainst(threatRank, movingRank)
                        ? FLAG_DEFENSE_SCORE / 2
                        : FLAG_DEFENSE_SCORE / 5;
                    defended = true;
                }
            }
        }

        boolean immediateThreat = hasEnemyAdjacent(board, enemy, ourFlag);
        if (immediateThreat && !defended) {
            score -= FLAG_DEFENSE_SCORE;
        }

        if (!threats.isEmpty()
            && isAdjacent(move.from(), ourFlag)
            && (resultingPos == null || !isAdjacent(resultingPos, ourFlag))
            && movingRank != Rank.FLAG) {
            score -= FLAG_DEFENSE_SCORE / 2;
        }

        return score;
    }

    private int scoreSpyOperations(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult,
        Point resultingPos,
        Point spyTarget
    ) {
        if (movingRank != Rank.SPY) return 0;

        int score = 0;
        if (move.type() == MoveType.CHALLENGE
            && targetRank != null
            && duelResult == ChallengeResult.ATTACKER_WINS
            && targetRank.isOfficer()) {
            score += 60_000 + targetRank.getValue() * 200;
        }

        if (spyTarget != null && resultingPos != null) {
            int before = safeSpyDistance(board, move.from(), spyTarget, aiPlayer, enemy);
            int after = safeSpyDistance(afterBoard, resultingPos, spyTarget, aiPlayer, enemy);
            if (before >= 0 && after >= 0 && after < before) {
                score += 300 + (before - after) * 40;
            }
        }

        if (resultingPos != null && isAdjacentToEnemyPrivate(afterBoard, resultingPos, enemy)) {
            score -= 25_000;
        }

        return score;
    }

    private int scoreSpyAwareness(
        Move move,
        BoardState afterBoard,
        Player aiPlayer,
        Rank movingRank,
        Point resultingPos,
        Point enemySpy
    ) {
        if (enemySpy == null) return 0;
        int score = 0;

        if (movingRank == Rank.GENERAL || movingRank == Rank.GENERAL_OF_ARMY) {
            boolean beforeAdj = isAdjacent(move.from(), enemySpy);
            boolean afterAdj = resultingPos != null && isAdjacent(resultingPos, enemySpy);
            boolean privateCover = afterAdj && hasAdjacentRank(afterBoard, resultingPos, aiPlayer, Rank.PRIVATE);
            if (afterAdj && !privateCover) {
                score -= 80_000;
            }
            if (beforeAdj && (!afterAdj || privateCover)) {
                score += 15_000;
            }
        }

        if (movingRank == Rank.PRIVATE && resultingPos != null) {
            for (Point officerPos : findFriendlyHighOfficers(afterBoard, aiPlayer)) {
                if (isAdjacent(officerPos, enemySpy) && isAdjacent(resultingPos, officerPos)) {
                    score += 6_000;
                }
            }
        }

        return score;
    }

    private int scorePathProgression(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Point resultingPos,
        Point enemyFlag,
        Point spyTarget,
        boolean marchMode
    ) {
        if (resultingPos == null) return 0;
        int beforeDist;
        int afterDist;

        if (movingRank == Rank.SPY && spyTarget != null) {
            beforeDist = safeSpyDistance(board, move.from(), spyTarget, aiPlayer, enemy);
            afterDist = safeSpyDistance(afterBoard, resultingPos, spyTarget, aiPlayer, enemy);
        } else if (movingRank == Rank.FLAG && marchMode) {
            beforeDist = shortestDistanceToBackRow(board, move.from(), aiPlayer, movingRank, enemy);
            afterDist = shortestDistanceToBackRow(afterBoard, resultingPos, aiPlayer, movingRank, enemy);
        } else if (enemyFlag != null) {
            beforeDist = shortestPathDistance(board, move.from(), enemyFlag, aiPlayer, movingRank, enemy);
            afterDist = shortestPathDistance(afterBoard, resultingPos, enemyFlag, aiPlayer, movingRank, enemy);
        } else {
            beforeDist = shortestDistanceToBackRow(board, move.from(), aiPlayer, movingRank, enemy);
            afterDist = shortestDistanceToBackRow(afterBoard, resultingPos, aiPlayer, movingRank, enemy);
        }

        if (beforeDist < 0 || afterDist < 0) return 0;
        int delta = beforeDist - afterDist;
        if (delta > 0) return delta * PATH_PROGRESS_SCORE;
        if (delta < 0) return delta * 6;
        return 0;
    }

    private int scoreFlagMarchAndEscort(
        Move move,
        BoardState afterBoard,
        Player aiPlayer,
        Rank movingRank,
        Point resultingPos,
        boolean marchMode
    ) {
        int direction = forwardDirection(aiPlayer);
        Point ourFlagAfter = findPiece(afterBoard, aiPlayer, Rank.FLAG);
        int score = 0;

        if (movingRank == Rank.FLAG) {
            if (!marchMode) {
                return -45_000;
            }
            if ((move.to().y - move.from().y) * direction > 0) {
                score += 12_000;
            } else {
                score -= 3_000;
            }
            if (resultingPos != null && hasFlagEscort(afterBoard, aiPlayer, resultingPos)) {
                score += 6_000;
            }
            return score;
        }

        if (!marchMode || resultingPos == null || ourFlagAfter == null) {
            return 0;
        }

        if (isAdjacent(resultingPos, ourFlagAfter)) {
            if (movingRank == Rank.PRIVATE) {
                score += 5_000;
            }
            if (movingRank.isOfficer() && isAheadOfFlag(resultingPos, ourFlagAfter, direction)) {
                score += 7_000;
            }
        }
        return score;
    }

    private int scoreFormationDiscipline(
        BoardState afterBoard,
        Player aiPlayer,
        Rank movingRank,
        Point resultingPos
    ) {
        if (resultingPos == null || movingRank == Rank.FLAG) return 0;

        int adjacentFriendlies = countAdjacentFriendlies(afterBoard, resultingPos, aiPlayer);
        int score = 0;
        if (adjacentFriendlies >= 3) {
            score -= (adjacentFriendlies - 2) * 900;
        }
        if (movingRank.isOfficer() && adjacentFriendlies == 0) {
            score -= 200;
        }
        return score;
    }

    private int computeRiskPenalty(
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Point resultingPos
    ) {
        if (resultingPos == null) return 0;
        int penalty = 0;

        for (Point adj : getAdjacentPoints(resultingPos)) {
            Piece enemyPiece = afterBoard.getPieceAt(adj).orElse(null);
            if (enemyPiece == null || enemyPiece.getOwner() != enemy) continue;
            ChallengeResult enemyAttack = RulesEngine.resolveChallenge(enemyPiece.getRank(), movingRank);
            if (enemyAttack == ChallengeResult.ATTACKER_WINS) {
                penalty += 250 + movingRank.getValue() * 40;
                if (movingRank == Rank.GENERAL || movingRank == Rank.GENERAL_OF_ARMY) {
                    penalty += 4_000;
                }
            }
        }

        if (movingRank == Rank.FLAG && hasEnemyAdjacent(afterBoard, enemy, resultingPos)) {
            penalty += 50_000;
        }

        return penalty;
    }

    private int scoreEfficientBreacher(
        BoardState board,
        Move move,
        Player aiPlayer,
        Rank attackerRank,
        Rank defenderRank
    ) {
        if (defenderRank == Rank.FLAG) return 0;

        int lowestWinner = Integer.MAX_VALUE;
        for (Point adj : getAdjacentPoints(move.to())) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p == null || p.getOwner() != aiPlayer) continue;
            Rank r = p.getRank();
            if (RulesEngine.resolveChallenge(r, defenderRank) == ChallengeResult.ATTACKER_WINS) {
                lowestWinner = Math.min(lowestWinner, r.getValue());
            }
        }
        if (lowestWinner == Integer.MAX_VALUE) return 0;
        if (attackerRank.getValue() == lowestWinner) return 1_200;
        return -Math.max(0, attackerRank.getValue() - lowestWinner) * 120;
    }

    private boolean isCalculatedSacrifice(
        Move move,
        Rank attackerRank,
        Rank defenderRank,
        Point ourFlag,
        List<Point> threats
    ) {
        if (attackerRank != Rank.PRIVATE && attackerRank != Rank.SPY) return false;
        if (defenderRank.getValue() < Rank.LIEUTENANT_GENERAL.getValue()) return false;
        if (ourFlag == null) return false;
        return threats.contains(move.to()) || manhattanDistance(move.to(), ourFlag) <= THREAT_RADIUS;
    }

    private boolean shouldStartFlagMarch(
        BoardState board,
        Player aiPlayer,
        Player enemy,
        Point ourFlag,
        List<Point> threats
    ) {
        if (ourFlag == null) return false;

        int ourPieces = board.countPieces(aiPlayer);
        int enemyPieces = board.countPieces(enemy);
        if (ourPieces + 1 < enemyPieces) return false;

        int flagPath = shortestDistanceToBackRow(board, ourFlag, aiPlayer, Rank.FLAG, enemy);
        if (flagPath < 0) return false;

        boolean hasPrivate = false;
        boolean hasOfficer = false;
        int escorts = 0;
        for (Point adj : getAdjacentPoints(ourFlag)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p == null || p.getOwner() != aiPlayer || p.getRank() == Rank.FLAG) continue;
            escorts++;
            if (p.getRank() == Rank.PRIVATE) hasPrivate = true;
            if (p.getRank().isOfficer()) hasOfficer = true;
        }
        if (escorts < 2 || !hasPrivate || !hasOfficer) return false;

        return threats.size() <= 1 || (ourPieces - enemyPieces) >= 3;
    }

    private List<Point> findFlagThreats(
        BoardState board,
        Player aiPlayer,
        Player enemy,
        Point ourFlag
    ) {
        if (ourFlag == null) return List.of();
        List<Point> threats = new ArrayList<>();

        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece piece = board.getPieceAt(pos).orElse(null);
                if (piece == null || piece.getOwner() != enemy) continue;
                int manhattan = manhattanDistance(pos, ourFlag);
                if (manhattan <= THREAT_RADIUS) {
                    threats.add(pos);
                    continue;
                }
                int path = shortestPathDistance(board, pos, ourFlag, enemy, piece.getRank(), aiPlayer);
                if (path >= 0 && path <= THREAT_RADIUS + 1) {
                    threats.add(pos);
                }
            }
        }
        return threats;
    }

    private Point findSpyHuntTarget(BoardState board, Player enemy) {
        Point best = null;
        int bestValue = -1;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null || p.getOwner() != enemy) continue;
                Rank rank = p.getRank();
                if (!rank.isOfficer()) continue;
                if (rank.getValue() > bestValue) {
                    bestValue = rank.getValue();
                    best = pos;
                }
            }
        }
        return best;
    }

    private List<Point> findFriendlyHighOfficers(BoardState board, Player owner) {
        List<Point> officers = new ArrayList<>();
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null || p.getOwner() != owner) continue;
                Rank rank = p.getRank();
                if (rank == Rank.GENERAL || rank == Rank.GENERAL_OF_ARMY) {
                    officers.add(pos);
                }
            }
        }
        return officers;
    }

    private int safeSpyDistance(
        BoardState board, Point start, Point goal, Player aiPlayer, Player enemy
    ) {
        if (start.equals(goal)) return 0;

        int[][] dist = initDistanceGrid();
        ArrayDeque<Point> queue = new ArrayDeque<>();
        dist[start.y][start.x] = 0;
        queue.add(start);

        while (!queue.isEmpty()) {
            Point current = queue.poll();
            for (Point next : getAdjacentPoints(current)) {
                if (dist[next.y][next.x] != -1) continue;
                if (!isSafeSpyStep(board, next, goal, aiPlayer, enemy)) continue;
                dist[next.y][next.x] = dist[current.y][current.x] + 1;
                if (next.equals(goal)) return dist[next.y][next.x];
                queue.add(next);
            }
        }
        return -1;
    }

    private boolean isSafeSpyStep(
        BoardState board, Point next, Point goal, Player aiPlayer, Player enemy
    ) {
        Piece occupant = board.getPieceAt(next).orElse(null);
        if (occupant != null) {
            if (occupant.getOwner() == aiPlayer) return false;
            if (!next.equals(goal)) return false;
            return RulesEngine.resolveChallenge(Rank.SPY, occupant.getRank()) == ChallengeResult.ATTACKER_WINS;
        }
        if (next.equals(goal)) return true;
        return !isAdjacentToEnemyPrivate(board, next, enemy);
    }

    private int shortestPathDistance(
        BoardState board,
        Point start,
        Point goal,
        Player mover,
        Rank moverRank,
        Player opponent
    ) {
        if (start.equals(goal)) return 0;

        int[][] dist = initDistanceGrid();
        ArrayDeque<Point> queue = new ArrayDeque<>();
        dist[start.y][start.x] = 0;
        queue.add(start);

        while (!queue.isEmpty()) {
            Point current = queue.poll();
            for (Point next : getAdjacentPoints(current)) {
                if (dist[next.y][next.x] != -1) continue;
                if (!isPassableFor(board, next, mover, moverRank, opponent)) continue;
                dist[next.y][next.x] = dist[current.y][current.x] + 1;
                if (next.equals(goal)) return dist[next.y][next.x];
                queue.add(next);
            }
        }
        return -1;
    }

    private int shortestDistanceToBackRow(
        BoardState board, Point start, Player mover, Rank moverRank, Player opponent
    ) {
        int targetRow = enemyBackRow(mover);
        if (start.y == targetRow) return 0;

        int[][] dist = initDistanceGrid();
        ArrayDeque<Point> queue = new ArrayDeque<>();
        dist[start.y][start.x] = 0;
        queue.add(start);

        while (!queue.isEmpty()) {
            Point current = queue.poll();
            for (Point next : getAdjacentPoints(current)) {
                if (dist[next.y][next.x] != -1) continue;
                if (!isPassableFor(board, next, mover, moverRank, opponent)) continue;
                dist[next.y][next.x] = dist[current.y][current.x] + 1;
                if (next.y == targetRow) return dist[next.y][next.x];
                queue.add(next);
            }
        }
        return -1;
    }

    private boolean isPassableFor(
        BoardState board, Point cell, Player mover, Rank moverRank, Player opponent
    ) {
        Piece occupant = board.getPieceAt(cell).orElse(null);
        if (occupant == null) return true;
        if (occupant.getOwner() == mover) return false;
        if (occupant.getOwner() != opponent) return false;
        return RulesEngine.resolveChallenge(moverRank, occupant.getRank()) == ChallengeResult.ATTACKER_WINS;
    }

    private BoardState simulateMove(BoardState board, Move move) {
        BoardState copy = copyBoard(board);
        Piece attacker = copy.getPieceAt(move.from()).orElse(null);
        if (attacker == null) return copy;

        Piece defender = copy.getPieceAt(move.to()).orElse(null);
        if (defender != null) {
            copy.executeChallenge(attacker, defender);
        } else {
            copy.removePiece(move.from());
            copy.placePiece(attacker, new Point(move.to()));
        }
        return copy;
    }

    private BoardState copyBoard(BoardState board) {
        BoardState copy = new BoardState();
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null) continue;
                Piece cloned = new Piece(p.getRank(), p.getOwner());
                cloned.setRevealed(p.isRevealed());
                copy.placePiece(cloned, new Point(x, y));
            }
        }
        return copy;
    }

    private int[][] initDistanceGrid() {
        int[][] dist = new int[BoardState.ROWS][BoardState.COLS];
        for (int y = 0; y < BoardState.ROWS; y++) {
            Arrays.fill(dist[y], -1);
        }
        return dist;
    }

    private Point resolveResultingPosition(Move move, ChallengeResult duelResult) {
        if (move.type() == MoveType.NORMAL) return move.to();
        if (duelResult == ChallengeResult.ATTACKER_WINS) return move.to();
        return null;
    }

    private Point findPiece(BoardState board, Player owner, Rank rank) {
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p != null && p.getOwner() == owner && p.getRank() == rank) {
                    return pos;
                }
            }
        }
        return null;
    }

    private boolean hasEnemyAdjacent(BoardState board, Player enemy, Point center) {
        for (Point adj : getAdjacentPoints(center)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == enemy) return true;
        }
        return false;
    }

    private boolean hasFlagEscort(BoardState board, Player aiPlayer, Point flagPos) {
        boolean hasPrivate = false;
        boolean hasOfficer = false;
        for (Point adj : getAdjacentPoints(flagPos)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p == null || p.getOwner() != aiPlayer || p.getRank() == Rank.FLAG) continue;
            if (p.getRank() == Rank.PRIVATE) hasPrivate = true;
            if (p.getRank().isOfficer()) hasOfficer = true;
        }
        return hasPrivate && hasOfficer;
    }

    private boolean isAdjacentToEnemyPrivate(BoardState board, Point pos, Player enemy) {
        for (Point adj : getAdjacentPoints(pos)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == enemy && p.getRank() == Rank.PRIVATE) {
                return true;
            }
        }
        return false;
    }

    private boolean hasAdjacentRank(BoardState board, Point pos, Player owner, Rank rank) {
        for (Point adj : getAdjacentPoints(pos)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == owner && p.getRank() == rank) {
                return true;
            }
        }
        return false;
    }

    private int countAdjacentFriendlies(BoardState board, Point pos, Player owner) {
        int count = 0;
        for (Point adj : getAdjacentPoints(pos)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == owner) {
                count++;
            }
        }
        return count;
    }

    private boolean canHoldAgainst(Rank attackerRank, Rank defenderRank) {
        return RulesEngine.resolveChallenge(attackerRank, defenderRank) != ChallengeResult.ATTACKER_WINS;
    }

    private boolean isOnInterceptLane(Point threat, Point blocker, Point flag) {
        int direct = manhattanDistance(threat, flag);
        int viaBlocker = manhattanDistance(threat, blocker) + manhattanDistance(blocker, flag);
        return viaBlocker <= direct + 1;
    }

    private boolean isAheadOfFlag(Point piecePos, Point flagPos, int direction) {
        return (piecePos.y - flagPos.y) * direction > 0 && Math.abs(piecePos.x - flagPos.x) <= 1;
    }

    private boolean isEnemyBackRow(Point pos, Player aiPlayer) {
        return pos.y == enemyBackRow(aiPlayer);
    }

    private int enemyBackRow(Player aiPlayer) {
        return aiPlayer == Player.PLAYER_ONE ? 0 : BoardState.ROWS - 1;
    }

    private int forwardDirection(Player player) {
        return player == Player.PLAYER_ONE ? -1 : 1;
    }

    private int manhattanDistance(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }

    private boolean isAdjacent(Point a, Point b) {
        return manhattanDistance(a, b) == 1;
    }

    private List<Point> getAdjacentPoints(Point pos) {
        List<Point> adjacent = new ArrayList<>(4);
        int[][] deltas = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        for (int[] d : deltas) {
            Point p = new Point(pos.x + d[0], pos.y + d[1]);
            if (p.x >= 0 && p.x < BoardState.COLS && p.y >= 0 && p.y < BoardState.ROWS) {
                adjacent.add(p);
            }
        }
        return adjacent;
    }
}
