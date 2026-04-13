package com.gotg.ai;

import com.gotg.game.*;
import com.gotg.pieces.*;
import java.awt.Point;
import java.util.*;

/**
 * Commander AI: Intermediate level - uses revealed information intelligently.
 * - Tracks revealed enemy pieces perfectly
 * - Makes good attack decisions based on known information
 * - Advances pieces strategically
 * - Protects high-value pieces
 */
public class CommanderStrategy implements AIStrategy {
    private final Random random = new Random();

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        // Priority 1: Capture revealed flag
        Move flagCapture = tryCaptureRevealedFlag(board, knowledge, aiPlayer);
        if (flagCapture != null) return flagCapture;

        // Priority 2: Attack revealed piece if we win
        Move winningAttack = findWinningAttack(board, knowledge, aiPlayer);
        if (winningAttack != null) return winningAttack;

        // Priority 3: March flag toward victory if path is clear
        Move flagMarch = tryMarchFlag(board, aiPlayer);
        if (flagMarch != null && random.nextDouble() < 0.7) return flagMarch;

        // Priority 4: Advance pieces
        List<ScoredMove> scored = new ArrayList<>();
        for (Move move : allMoves) {
            int score = scoreMove(move, board, knowledge, aiPlayer);
            scored.add(new ScoredMove(move, score));
        }

        int maxScore = scored.stream().mapToInt(s -> s.score).max().orElse(0);
        List<Move> bestMoves = scored.stream()
            .filter(s -> s.score == maxScore)
            .map(s -> s.move)
            .toList();

        return bestMoves.get(random.nextInt(bestMoves.size()));
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.COMMANDER;
    }

    protected Move tryCaptureRevealedFlag(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        // Find revealed enemy flag
        for (Point pos : knowledge.getKnownEnemyPositions()) {
            if (knowledge.getRevealedRank(pos) == Rank.FLAG) {
                // Find adjacent AI piece that can capture
                for (Point adj : getAdjacentPoints(pos)) {
                    if (board.getPieceAt(adj).isPresent()
                        && board.getPieceAt(adj).get().getOwner() == aiPlayer) {
                        return new Move(adj, pos, MoveType.CHALLENGE);
                    }
                }
            }
        }
        return null;
    }

    private Move findWinningAttack(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        Move bestAttack = null;
        int bestValue = 0;

        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point to = new Point(x, y);
                if (board.getPieceAt(to).isPresent()
                    && board.getPieceAt(to).get().getOwner() != aiPlayer
                    && knowledge.isRevealed(to)) {

                    Rank enemyRank = knowledge.getRevealedRank(to);

                    for (Point from : getAdjacentPoints(to)) {
                        if (board.getPieceAt(from).isPresent()
                            && board.getPieceAt(from).get().getOwner() == aiPlayer) {

                            Piece attacker = board.getPieceAt(from).get();
                            ChallengeResult result = RulesEngine.resolveChallenge(
                                attacker.getRank(), enemyRank);

                            if (result == ChallengeResult.ATTACKER_WINS) {
                                int value = enemyRank.getValue();
                                // Prefer capturing high-value targets
                                if (value > bestValue) {
                                    bestAttack = new Move(from, to, MoveType.CHALLENGE);
                                    bestValue = value;
                                }
                            }
                        }
                    }
                }
            }
        }
        return bestAttack;
    }

    protected Move tryMarchFlag(BoardState board, Player aiPlayer) {
        // Find our flag
        Point flagPos = null;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                if (board.getPieceAt(pos).isPresent()
                    && board.getPieceAt(pos).get().getOwner() == aiPlayer
                    && board.getPieceAt(pos).get().getRank() == Rank.FLAG) {
                    flagPos = pos;
                    break;
                }
            }
            if (flagPos != null) break;
        }

        if (flagPos == null) return null;

        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;
        int targetRow = (aiPlayer == Player.PLAYER_ONE) ? 0 : BoardState.ROWS - 1;

        // Check if flag can advance
        Point advance = new Point(flagPos.x, flagPos.y + direction);
        if (board.getPieceAt(advance).isEmpty() && advance.y >= 0 && advance.y < BoardState.ROWS) {
            return new Move(flagPos, advance, MoveType.NORMAL);
        }

        return null;
    }

    int scoreMove(Move move, BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        int score = 0;
        Piece movingPiece = board.getPieceAt(move.from()).get();
        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;

        // Prefer advancing toward enemy territory
        if (move.type() == MoveType.NORMAL) {
            if ((move.to().y - move.from().y) * direction > 0) {
                score += 20;
            }
        }

        // Score challenge moves based on knowledge
        if (move.type() == MoveType.CHALLENGE && knowledge.isRevealed(move.to())) {
            Rank enemyRank = knowledge.getRevealedRank(move.to());
            ChallengeResult result = RulesEngine.resolveChallenge(movingPiece.getRank(), enemyRank);

            if (result == ChallengeResult.ATTACKER_WINS) {
                score += 50 + enemyRank.getValue() * 5;
            } else if (result == ChallengeResult.DEFENDER_WINS) {
                score -= 30;
            } else {
                score += 10; // Both eliminated - situational
            }
        }

        // Avoid attacking unknown pieces with high-value officers
        if (move.type() == MoveType.CHALLENGE && !knowledge.isRevealed(move.to())) {
            if (movingPiece.getRank().getValue() >= 10) {
                score -= 25; // Risky to attack unknown with general+
            }
            if (movingPiece.getRank() == Rank.SPY) {
                score -= 10; // Spy is valuable
            }
        }

        // Protect flag - don't move it forward unless necessary
        if (movingPiece.getRank() == Rank.FLAG) {
            if ((move.to().y - move.from().y) * direction > 0) {
                score -= 50; // Flag shouldn't advance
            }
        }

        // Prefer center control
        if (move.to().x >= 3 && move.to().x <= 5) {
            score += 5;
        }

        // Protect own revealed high-value pieces
        if (knowledge.isRevealed(move.from()) && movingPiece.getRank().getValue() >= 8) {
            score -= 15; // Keep revealed pieces safe
        }

        return score;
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

    protected record ScoredMove(Move move, int score) {}
}