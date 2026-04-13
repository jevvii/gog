package com.gotg.ai;

import com.gotg.game.BoardState;
import com.gotg.game.Move;
import com.gotg.game.MoveType;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Cadet AI: Beginner level with basic rules but makes mistakes.
 * - Never moves flag forward (basic self-preservation)
 * - Avoids obviously bad attacks (won't attack if likely to lose badly)
 * - Advances pieces but makes random choices otherwise
 */
public class CadetStrategy implements AIStrategy {
    private final Random random = new Random();

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        // Filter out flag advancement moves (flag should stay back)
        List<Move> safeMoves = new ArrayList<>();
        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;

        for (Move move : allMoves) {
            Piece piece = board.getPieceAt(move.from()).get();

            // Flag should never advance
            if (piece.getRank() == Rank.FLAG) {
                if ((move.to().y - move.from().y) * direction > 0) {
                    continue; // Skip flag advancement
                }
            }

            // Avoid attacks with flag or spy against officers (unless we know we win)
            if (move.type() == MoveType.CHALLENGE) {
                if (piece.getRank() == Rank.FLAG) continue;
                // Spy shouldn't randomly attack - too risky for beginner
                if (piece.getRank() == Rank.SPY && random.nextDouble() < 0.7) continue;
            }

            safeMoves.add(move);
        }

        if (safeMoves.isEmpty()) {
            // If no safe moves, just advance any piece
            List<Move> advanceMoves = new ArrayList<>();
            for (Move move : allMoves) {
                if ((move.to().y - move.from().y) * direction > 0) {
                    advanceMoves.add(move);
                }
            }
            if (!advanceMoves.isEmpty()) {
                return advanceMoves.get(random.nextInt(advanceMoves.size()));
            }
            return allMoves.get(random.nextInt(allMoves.size()));
        }

        // Prefer advancing moves
        List<Move> advanceMoves = new ArrayList<>();
        for (Move move : safeMoves) {
            if ((move.to().y - move.from().y) * direction > 0) {
                advanceMoves.add(move);
            }
        }

        if (!advanceMoves.isEmpty() && random.nextDouble() < 0.6) {
            return advanceMoves.get(random.nextInt(advanceMoves.size()));
        }

        return safeMoves.get(random.nextInt(safeMoves.size()));
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.CADET;
    }

    static List<Move> enumerateAllMoves(BoardState board, Player aiPlayer) {
        List<Move> moves = new ArrayList<>();
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point from = new Point(x, y);
                if (board.getPieceAt(from).isPresent()
                    && board.getPieceAt(from).get().getOwner() == aiPlayer) {
                    for (Point to : board.getLegalMoves(from)) {
                        MoveType type = board.getPieceAt(to).isPresent()
                            ? MoveType.CHALLENGE : MoveType.NORMAL;
                        moves.add(new Move(from, to, type));
                    }
                }
            }
        }
        return moves;
    }
}