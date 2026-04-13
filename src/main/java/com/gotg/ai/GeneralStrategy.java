package com.gotg.ai;

import com.gotg.game.*;
import com.gotg.pieces.*;
import java.awt.Point;
import java.util.*;

/**
 * General AI: Advanced level - probability-based decisions and minimax endgame.
 * - Uses probability model to make calculated risks
 * - Aggressive when winning, cautious when losing
 * - Minimax search in endgame
 * - Better flag protection strategies
 */
public class GeneralStrategy extends CommanderStrategy {
    private final Random random = new Random();

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        int aiPieces = countPieces(board, aiPlayer);
        int enemyPieces = countPieces(board, aiPlayer.opponent());

        // Use minimax in endgame (few pieces remaining = clearer game tree)
        if (aiPieces <= 6 && enemyPieces <= 6) {
            Move minimaxMove = minimaxRoot(board, knowledge, aiPlayer, 3);
            if (minimaxMove != null) return minimaxMove;
        }

        // Priority 1: Capture revealed flag
        Move flagCapture = tryCaptureRevealedFlag(board, knowledge, aiPlayer);
        if (flagCapture != null) return flagCapture;

        // Priority 2: Calculate best attack using probabilities
        Move bestAttack = findBestProbabilisticAttack(board, knowledge, aiPlayer);
        if (bestAttack != null) return bestAttack;

        // Priority 3: March flag if winning
        int pieceAdvantage = aiPieces - enemyPieces;
        if (pieceAdvantage >= 2) {
            Move flagMarch = tryMarchFlag(board, aiPlayer);
            if (flagMarch != null && random.nextDouble() < 0.5) return flagMarch;
        }

        // Score and select best move
        List<ScoredMove> scored = new ArrayList<>();
        for (Move move : allMoves) {
            int score = scoreMoveGeneral(move, board, knowledge, aiPlayer);
            scored.add(new ScoredMove(move, score));
        }

        int maxScore = scored.stream().mapToInt(ScoredMove::score).max().orElse(0);
        List<Move> bestMoves = scored.stream()
            .filter(s -> s.score() == maxScore)
            .map(ScoredMove::move)
            .toList();

        return bestMoves.get(random.nextInt(bestMoves.size()));
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.GENERAL;
    }

    /**
     * Find the best attack using probability model for unknown pieces.
     */
    private Move findBestProbabilisticAttack(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        Move bestMove = null;
        double bestExpectedValue = -100;

        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);

        for (Move move : allMoves) {
            if (move.type() != MoveType.CHALLENGE) continue;

            Piece attacker = board.getPieceAt(move.from()).get();
            Point targetPos = move.to();

            double expectedValue;

            if (knowledge.isRevealed(targetPos)) {
                // Known enemy - calculate exact outcome
                Rank enemyRank = knowledge.getRevealedRank(targetPos);
                ChallengeResult result = RulesEngine.resolveChallenge(attacker.getRank(), enemyRank);
                expectedValue = switch (result) {
                    case ATTACKER_WINS -> enemyRank.getValue() * 10.0;
                    case DEFENDER_WINS -> -attacker.getRank().getValue() * 10.0;
                    case BOTH_ELIMINATED -> enemyRank.getValue() - attacker.getRank().getValue();
                };
            } else {
                // Unknown enemy - calculate expected value from probabilities
                Map<Rank, Double> probs = knowledge.getProbabilitiesForPosition(targetPos);
                expectedValue = 0;

                for (Map.Entry<Rank, Double> entry : probs.entrySet()) {
                    Rank possibleRank = entry.getKey();
                    double probability = entry.getValue();
                    ChallengeResult result = RulesEngine.resolveChallenge(attacker.getRank(), possibleRank);

                    double outcomeValue = switch (result) {
                        case ATTACKER_WINS -> possibleRank.getValue() * 10.0;
                        case DEFENDER_WINS -> -attacker.getRank().getValue() * 10.0;
                        case BOTH_ELIMINATED -> possibleRank.getValue() - attacker.getRank().getValue();
                    };
                    expectedValue += probability * outcomeValue;
                }

                // Risk penalty for attacking unknown with high-value piece
                if (attacker.getRank().getValue() >= 10) {
                    expectedValue -= 15; // Risk penalty for General+
                }
            }

            // Bonus for flag protection
            Point ownFlagPos = findOwnFlag(board, aiPlayer);
            if (ownFlagPos != null && isAdjacent(move.to(), ownFlagPos) && !isAdjacent(move.from(), ownFlagPos)) {
                expectedValue += 20;
            }

            if (expectedValue > bestExpectedValue) {
                bestExpectedValue = expectedValue;
                bestMove = move;
            }
        }

        // Only attack if expected value is positive
        if (bestExpectedValue > 5) {
            return bestMove;
        }
        return null;
    }

    int scoreMoveGeneral(Move move, BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        int score = scoreMove(move, board, knowledge, aiPlayer);
        Piece movingPiece = board.getPieceAt(move.from()).get();
        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;

        // Probability-based scoring for unknown enemies
        if (move.type() == MoveType.CHALLENGE && !knowledge.isRevealed(move.to())) {
            Map<Rank, Double> probs = knowledge.getProbabilitiesForPosition(move.to());

            double winProb = 0;
            double loseProb = 0;
            double avgEnemyValue = 0;

            for (Map.Entry<Rank, Double> entry : probs.entrySet()) {
                ChallengeResult result = RulesEngine.resolveChallenge(movingPiece.getRank(), entry.getKey());
                if (result == ChallengeResult.ATTACKER_WINS) {
                    winProb += entry.getValue();
                    avgEnemyValue += entry.getValue() * entry.getKey().getValue();
                } else if (result == ChallengeResult.DEFENDER_WINS) {
                    loseProb += entry.getValue();
                }
            }

            // Good risk: high win probability or high expected enemy value
            if (winProb > 0.6) score += 25;
            else if (winProb > 0.4) score += 10;
            else if (loseProb > 0.5) score -= 20;
        }

        // Endgame flag march consideration
        int aiPieces = countPieces(board, aiPlayer);
        int enemyPieces = countPieces(board, aiPlayer.opponent());
        if (aiPieces <= 4 && enemyPieces <= 4 && movingPiece.getRank() == Rank.FLAG) {
            // In endgame, flag march becomes viable
            if ((move.to().y - move.from().y) * direction > 0) {
                score += 40;
            }
        }

        // Protect our revealed high-value pieces
        if (knowledge.isRevealed(move.from())) {
            if (movingPiece.getRank().getValue() >= 10) {
                score -= 20; // Revealed General+ should stay safe
            }
        }

        return score;
    }

    private Move minimaxRoot(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer, int depth) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        Move bestMove = null;
        int bestScore = Integer.MIN_VALUE;

        for (Move move : allMoves) {
            BoardState simBoard = simulateMove(board, move);
            int score = minimax(simBoard, knowledge, aiPlayer.opponent(), depth - 1, false, aiPlayer);

            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
        }
        return bestMove;
    }

    private int minimax(BoardState board, AIKnowledgeModel knowledge, Player currentPlayer,
                        int depth, boolean isMaximizing, Player aiPlayer) {
        if (depth == 0) return evaluateBoard(board, aiPlayer);

        List<Move> moves = CadetStrategy.enumerateAllMoves(board, currentPlayer);
        if (moves.isEmpty()) return evaluateBoard(board, aiPlayer);

        if (isMaximizing) {
            int maxEval = Integer.MIN_VALUE;
            for (Move move : moves) {
                BoardState simBoard = simulateMove(board, move);
                int eval = minimax(simBoard, knowledge, currentPlayer.opponent(), depth - 1, false, aiPlayer);
                maxEval = Math.max(maxEval, eval);
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE;
            for (Move move : moves) {
                BoardState simBoard = simulateMove(board, move);
                int eval = minimax(simBoard, knowledge, currentPlayer.opponent(), depth - 1, true, aiPlayer);
                minEval = Math.min(minEval, eval);
            }
            return minEval;
        }
    }

    private int evaluateBoard(BoardState board, Player aiPlayer) {
        int score = 0;

        // Piece count advantage
        score += countPieces(board, aiPlayer) * 15;
        score -= countPieces(board, aiPlayer.opponent()) * 15;

        // Flag at enemy back row = victory
        if (board.isFlagAtEnemyBackRow(aiPlayer)) return 10000;
        if (board.isFlagAtEnemyBackRow(aiPlayer.opponent())) return -10000;

        // Officer advantage
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                if (board.getPieceAt(pos).isPresent()) {
                    Piece p = board.getPieceAt(pos).get();
                    if (p.getOwner() == aiPlayer) {
                        score += p.getRank().getValue() * 2;
                    } else {
                        score -= p.getRank().getValue() * 2;
                    }
                }
            }
        }

        return score;
    }

    private BoardState simulateMove(BoardState board, Move move) {
        BoardState sim = new BoardState();
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                if (board.getPieceAt(pos).isPresent()) {
                    Piece p = board.getPieceAt(pos).get();
                    Piece copy = new Piece(p.getRank(), p.getOwner());
                    copy.setRevealed(p.isRevealed());
                    sim.placePiece(copy, pos);
                }
            }
        }
        Piece attacker = sim.getPieceAt(move.from()).get();
        if (sim.getPieceAt(move.to()).isPresent()) {
            Piece defender = sim.getPieceAt(move.to()).get();
            sim.executeChallenge(attacker, defender);
        } else {
            sim.removePiece(move.from());
            sim.placePiece(attacker, move.to());
        }
        return sim;
    }

    private int countPieces(BoardState board, Player player) {
        int count = 0;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                if (board.getPieceAt(new Point(x, y)).isPresent()
                    && board.getPieceAt(new Point(x, y)).get().getOwner() == player) {
                    count++;
                }
            }
        }
        return count;
    }

    private Point findOwnFlag(BoardState board, Player player) {
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                if (board.getPieceAt(pos).isPresent()
                    && board.getPieceAt(pos).get().getRank() == Rank.FLAG
                    && board.getPieceAt(pos).get().getOwner() == player) {
                    return pos;
                }
            }
        }
        return null;
    }

    private boolean isAdjacent(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y) == 1;
    }
}