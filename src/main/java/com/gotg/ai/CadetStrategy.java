package com.gotg.ai;

import com.gotg.game.*;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Cadet AI: fundamentalist balanced play (predictable, no specialization).
 * Uses linear 50/50 offense-defense heuristics and average assumptions for unknowns.
 */
public class CadetStrategy implements AIStrategy {
    private final Random random = new Random();

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        int bestScore = Integer.MIN_VALUE;
        List<Move> bestMoves = new ArrayList<>();
        for (Move move : allMoves) {
            int score = scoreCadetMove(move, board, knowledge, aiPlayer);
            if (score > bestScore) {
                bestScore = score;
                bestMoves.clear();
                bestMoves.add(move);
            } else if (score == bestScore) {
                bestMoves.add(move);
            }
        }
        return bestMoves.get(random.nextInt(bestMoves.size()));
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.CADET;
    }

    private int scoreCadetMove(Move move, BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        Piece piece = board.getPieceAt(move.from()).orElse(null);
        if (piece == null) return Integer.MIN_VALUE;
        Rank ourRank = piece.getRank();
        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;

        int offense = 0;
        int defense = 0;

        if (move.type() == MoveType.NORMAL && (move.to().y - move.from().y) * direction > 0) {
            offense += 18; // linear advance heuristic
        }
        if (move.to().x >= 3 && move.to().x <= 5) {
            offense += 5;
        }

        if (move.type() == MoveType.CHALLENGE) {
            Rank assumed = knowledge.getProbableRank(move.to());
            if (assumed == null) assumed = Rank.CAPTAIN; // average assumption
            ChallengeResult result = RulesEngine.resolveChallenge(ourRank, assumed);
            if (result == ChallengeResult.ATTACKER_WINS) offense += 22 + assumed.getValue() * 2;
            else if (result == ChallengeResult.BOTH_ELIMINATED) offense += 4;
            else offense -= 16;
        }

        Point ownFlag = findOwnFlag(board, aiPlayer);
        if (ownFlag != null) {
            if (isAdjacent(move.to(), ownFlag)) defense += 12;
            if (isAdjacent(move.from(), ownFlag) && !isAdjacent(move.to(), ownFlag) && ourRank != Rank.FLAG) defense -= 8;
        }
        if (ourRank == Rank.FLAG && (move.to().y - move.from().y) * direction > 0) {
            defense -= 35;
        }

        return (offense / 2) + (defense / 2);
    }

    private Point findOwnFlag(BoardState board, Player player) {
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p != null && p.getOwner() == player && p.getRank() == Rank.FLAG) {
                    return pos;
                }
            }
        }
        return null;
    }

    private boolean isAdjacent(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y) == 1;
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
