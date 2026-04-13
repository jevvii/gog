package com.gotg.ai;

import com.gotg.game.*;
import com.gotg.pieces.*;
import java.awt.Point;
import java.util.*;

/**
 * Traitor AI: "God Mode" difficulty - knows ALL enemy positions.
 * This AI was once on the player's side and defected, bringing full intel.
 *
 * Capabilities:
 * - Knows exact positions and ranks of ALL enemy pieces
 * - Makes optimal attack decisions (never loses a fight it can win)
 * - Actively hunts the enemy flag
 * - Uses Spy perfectly to assassinate high-value officers
 * - Blocks enemy flag march attempts
 * - Avoids all unfavorable engagements
 */
public class TraitorStrategy implements AIStrategy {
    private final Random random = new Random();

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        Player enemy = aiPlayer.opponent();

        // Priority 1: CAPTURE THE FLAG if adjacent
        Move flagCapture = findAndCaptureFlag(board, aiPlayer, enemy);
        if (flagCapture != null) return flagCapture;

        // Priority 2: Use Spy to assassinate high-value officers (GoA, Gen, LtG, MG, BG)
        Move spyAssassination = findSpyAssassination(board, aiPlayer, enemy);
        if (spyAssassination != null) return spyAssassination;

        // Priority 3: Capture any enemy piece we can definitely beat (higher rank = higher priority)
        Move bestCapture = findBestCapture(board, aiPlayer, enemy);
        if (bestCapture != null) return bestCapture;

        // Priority 4: March our flag to victory if path is clear
        Move flagMarch = tryFlagMarch(board, aiPlayer, enemy);
        if (flagMarch != null) return flagMarch;

        // Priority 5: Block enemy flag march if they're advancing
        Move blockMove = blockEnemyFlagMarch(board, aiPlayer, enemy);
        if (blockMove != null) return blockMove;

        // Priority 6: Advance pieces toward enemy territory
        Move advance = findBestAdvance(board, allMoves, aiPlayer, enemy);
        if (advance != null) return advance;

        // Fallback: random valid move
        return allMoves.get(random.nextInt(allMoves.size()));
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.TRAITOR;
    }

    /**
     * Find the enemy flag and capture it if any piece is adjacent.
     */
    private Move findAndCaptureFlag(BoardState board, Player aiPlayer, Player enemy) {
        Point flagPos = findEnemyPiece(board, enemy, Rank.FLAG);
        if (flagPos == null) return null;

        // Check if any adjacent piece can capture the flag
        for (Point adj : getAdjacentPoints(flagPos)) {
            if (board.getPieceAt(adj).isPresent()
                && board.getPieceAt(adj).get().getOwner() == aiPlayer) {
                // Any piece can capture a flag
                return new Move(adj, flagPos, MoveType.CHALLENGE);
            }
        }

        // No adjacent piece - find closest piece and move toward flag
        Move approachMove = approachTarget(board, aiPlayer, flagPos);
        if (approachMove != null) return approachMove;

        return null;
    }

    /**
     * Find Spy assassination opportunities against high-value officers.
     * Spy beats all officers (rank 3+), but loses to Private.
     */
    private Move findSpyAssassination(BoardState board, Player aiPlayer, Player enemy) {
        // Find our Spy
        Point spyPos = findOurPiece(board, aiPlayer, Rank.SPY);
        if (spyPos == null) return null;

        // Find high-value enemy officers adjacent to Spy
        for (Point adj : getAdjacentPoints(spyPos)) {
            if (board.getPieceAt(adj).isPresent()
                && board.getPieceAt(adj).get().getOwner() == enemy) {
                Piece enemyPiece = board.getPieceAt(adj).get();
                Rank enemyRank = enemyPiece.getRank();

                // Spy beats officers of rank 3+ (Sergeant and above)
                // But check if enemy is protected by a Private
                if (enemyRank.isOfficer()) {
                    // Make sure no enemy Private is protecting this officer
                    if (!isProtectedByPrivate(board, adj, enemy)) {
                        return new Move(spyPos, adj, MoveType.CHALLENGE);
                    }
                }
            }
        }
        return null;
    }

    /**
     * Find the best capture opportunity - any fight we definitely win.
     */
    private Move findBestCapture(BoardState board, Player aiPlayer, Player enemy) {
        Move bestMove = null;
        int bestValue = -1;

        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point enemyPos = new Point(x, y);
                if (board.getPieceAt(enemyPos).isPresent()
                    && board.getPieceAt(enemyPos).get().getOwner() == enemy) {

                    Piece enemyPiece = board.getPieceAt(enemyPos).get();
                    Rank enemyRank = enemyPiece.getRank();

                    for (Point adj : getAdjacentPoints(enemyPos)) {
                        if (board.getPieceAt(adj).isPresent()
                            && board.getPieceAt(adj).get().getOwner() == aiPlayer) {

                            Piece ourPiece = board.getPieceAt(adj).get();
                            ChallengeResult result = RulesEngine.resolveChallenge(
                                ourPiece.getRank(), enemyRank);

                            if (result == ChallengeResult.ATTACKER_WINS) {
                                int value = enemyRank.getValue();
                                // Prefer capturing flag, then high-value pieces
                                if (enemyRank == Rank.FLAG) value = 1000;
                                else if (enemyRank == Rank.SPY) value = 50; // Spy is valuable

                                if (value > bestValue) {
                                    bestMove = new Move(adj, enemyPos, MoveType.CHALLENGE);
                                    bestValue = value;
                                }
                            }
                        }
                    }
                }
            }
        }
        return bestMove;
    }

    /**
     * Try to march our flag toward enemy back row.
     */
    private Move tryFlagMarch(BoardState board, Player aiPlayer, Player enemy) {
        Point ourFlag = findOurPiece(board, aiPlayer, Rank.FLAG);
        if (ourFlag == null) return null;

        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;
        int enemyBackRow = (aiPlayer == Player.PLAYER_ONE) ? 0 : BoardState.ROWS - 1;

        // Only march if path is relatively clear
        Point advance = new Point(ourFlag.x, ourFlag.y + direction);
        if (advance.y >= 0 && advance.y < BoardState.ROWS
            && board.getPieceAt(advance).isEmpty()) {
            // Check if the path ahead is safe
            boolean safePath = true;
            for (Point adj : getAdjacentPoints(advance)) {
                if (board.getPieceAt(adj).isPresent()
                    && board.getPieceAt(adj).get().getOwner() == enemy) {
                    // Enemy nearby - only march if our flag is protected
                    if (!isProtectedByFriendly(board, ourFlag, aiPlayer)) {
                        safePath = false;
                    }
                }
            }
            if (safePath) {
                return new Move(ourFlag, advance, MoveType.NORMAL);
            }
        }

        return null;
    }

    /**
     * Block enemy flag from advancing.
     */
    private Move blockEnemyFlagMarch(BoardState board, Player aiPlayer, Player enemy) {
        Point enemyFlag = findEnemyPiece(board, enemy, Rank.FLAG);
        if (enemyFlag == null) return null;

        int enemyDirection = (enemy == Player.PLAYER_ONE) ? -1 : 1;
        int enemyTargetRow = (enemy == Player.PLAYER_ONE) ? BoardState.ROWS - 1 : 0;

        // Check if enemy flag is marching toward our territory
        boolean isMarching = (enemy == Player.PLAYER_ONE)
            ? enemyFlag.y > BoardState.ROWS / 2
            : enemyFlag.y < BoardState.ROWS / 2;

        if (!isMarching) return null;

        // Find the cell ahead of enemy flag
        Point blockTarget = new Point(enemyFlag.x, enemyFlag.y + enemyDirection);
        if (blockTarget.y < 0 || blockTarget.y >= BoardState.ROWS) return null;

        // Move a piece to block
        for (Point adj : getAdjacentPoints(blockTarget)) {
            if (board.getPieceAt(adj).isPresent()
                && board.getPieceAt(adj).get().getOwner() == aiPlayer
                && board.getPieceAt(adj).get().getRank() != Rank.FLAG) {
                MoveType type = board.getPieceAt(blockTarget).isPresent()
                    ? MoveType.CHALLENGE : MoveType.NORMAL;
                return new Move(adj, blockTarget, type);
            }
        }

        return null;
    }

    /**
     * Find the best advance move toward enemy territory.
     */
    private Move findBestAdvance(BoardState board, List<Move> allMoves, Player aiPlayer, Player enemy) {
        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;
        Point enemyFlag = findEnemyPiece(board, enemy, Rank.FLAG);

        List<Move> advanceMoves = new ArrayList<>();
        for (Move move : allMoves) {
            // Skip flag moves
            if (board.getPieceAt(move.from()).get().getRank() == Rank.FLAG) continue;

            // Skip challenge moves (handled elsewhere)
            if (move.type() == MoveType.CHALLENGE) continue;

            // Must advance toward enemy
            if ((move.to().y - move.from().y) * direction <= 0) continue;

            advanceMoves.add(move);
        }

        if (advanceMoves.isEmpty()) {
            // No advance moves, return any non-flag move
            for (Move move : allMoves) {
                if (board.getPieceAt(move.from()).get().getRank() != Rank.FLAG) {
                    return move;
                }
            }
            return null;
        }

        // If we know enemy flag position, move toward it
        if (enemyFlag != null) {
            Move bestMove = null;
            int bestDist = Integer.MAX_VALUE;
            for (Move move : advanceMoves) {
                int newDist = manhattanDistance(move.to(), enemyFlag);
                if (newDist < bestDist) {
                    bestDist = newDist;
                    bestMove = move;
                }
            }
            if (bestMove != null) return bestMove;
        }

        return advanceMoves.get(random.nextInt(advanceMoves.size()));
    }

    // === Helper methods ===

    private Point findEnemyPiece(BoardState board, Player enemy, Rank rank) {
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                if (board.getPieceAt(pos).isPresent()
                    && board.getPieceAt(pos).get().getOwner() == enemy
                    && board.getPieceAt(pos).get().getRank() == rank) {
                    return pos;
                }
            }
        }
        return null;
    }

    private Point findOurPiece(BoardState board, Player aiPlayer, Rank rank) {
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                if (board.getPieceAt(pos).isPresent()
                    && board.getPieceAt(pos).get().getOwner() == aiPlayer
                    && board.getPieceAt(pos).get().getRank() == rank) {
                    return pos;
                }
            }
        }
        return null;
    }

    private boolean isProtectedByPrivate(BoardState board, Point position, Player owner) {
        for (Point adj : getAdjacentPoints(position)) {
            if (board.getPieceAt(adj).isPresent()
                && board.getPieceAt(adj).get().getOwner() == owner
                && board.getPieceAt(adj).get().getRank() == Rank.PRIVATE) {
                return true;
            }
        }
        return false;
    }

    private boolean isProtectedByFriendly(BoardState board, Point position, Player owner) {
        for (Point adj : getAdjacentPoints(position)) {
            if (board.getPieceAt(adj).isPresent()
                && board.getPieceAt(adj).get().getOwner() == owner) {
                return true;
            }
        }
        return false;
    }

    private Move approachTarget(BoardState board, Player aiPlayer, Point target) {
        Move bestMove = null;
        int bestDist = Integer.MAX_VALUE;

        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        for (Move move : allMoves) {
            // Skip flag moves
            if (board.getPieceAt(move.from()).get().getRank() == Rank.FLAG) continue;

            int newDist = manhattanDistance(move.to(), target);
            int oldDist = manhattanDistance(move.from(), target);
            if (newDist < oldDist && newDist < bestDist) {
                // Don't move onto an enemy piece unless we can win
                if (move.type() == MoveType.CHALLENGE) {
                    // We'll handle captures separately
                    continue;
                }
                bestDist = newDist;
                bestMove = move;
            }
        }
        return bestMove;
    }

    private int manhattanDistance(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }

    private List<Point> getAdjacentPoints(Point pos) {
        List<Point> adjacent = new ArrayList<>();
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