package com.gotg.ai;

import com.gotg.data.Constants;
import com.gotg.data.FormationPreset;
import com.gotg.data.FormationTemplates;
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
    private static final double RISK_APPETITE = 0.4;
    private final int[] laneLossPressure = new int[BoardState.COLS];
    private static final int COORDINATED_STRIKE_BONUS = 30;
    private static final int MOMENTUM_STEP = 5;
    private int lastKnownPieceCount = -1;
    private int lastMovedLane = -1;
    private int offensiveMomentum = 0;
    private int corridorPrimary = 4;
    private int corridorSecondary = 5;
    private Move previousMove;
    private int previousSpearheadLane = -1;
    private int previousLaneOfficerCount = -1;

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;
        updateLaneLossMemory(board, aiPlayer);
        int spearheadLane = determineSpearheadLane(board, aiPlayer);
        updateOffensiveMomentum(board, aiPlayer, spearheadLane);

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
            int score = scoreMove(move, board, knowledge, aiPlayer, spearheadLane);
            scored.add(new ScoredMove(move, score));
        }

        int maxScore = scored.stream().mapToInt(s -> s.score).max().orElse(0);
        List<Move> bestMoves = scored.stream()
            .filter(s -> s.score == maxScore)
            .map(s -> s.move)
            .toList();

        Move chosen = bestMoves.get(random.nextInt(bestMoves.size()));
        lastMovedLane = chosen.to().x;
        previousMove = chosen;
        previousSpearheadLane = spearheadLane;
        return chosen;
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.COMMANDER;
    }

    @Override
    public void reset() {
        Arrays.fill(laneLossPressure, 0);
        lastKnownPieceCount = -1;
        lastMovedLane = -1;
        offensiveMomentum = 0;
        corridorPrimary = 4;
        corridorSecondary = 5;
        previousMove = null;
        previousSpearheadLane = -1;
        previousLaneOfficerCount = -1;
    }

    @Override
    public void setupBoard(BoardState board, Player aiPlayer) {
        Rank[][] formation = FormationTemplates.randomizeFormation(
            FormationTemplates.getFormation(FormationPreset.BLITZ));
        int front = Constants.SETUP_ROWS - 1;
        int second = Math.max(0, front - 1);
        corridorPrimary = 4;
        corridorSecondary = Math.min(BoardState.COLS - 1, corridorPrimary + 1);
        placeRankAt(formation, Rank.GENERAL_OF_ARMY, corridorPrimary, front);
        placeRankAt(formation, Rank.GENERAL, corridorPrimary, second);
        placeRankAt(formation, Rank.SPY, corridorSecondary, front);

        for (int row = 0; row < Constants.SETUP_ROWS; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                if (formation[row][col] != null) {
                    board.placePiece(new Piece(formation[row][col], aiPlayer), new Point(col, row));
                }
            }
        }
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

    int scoreMove(Move move, BoardState board, AIKnowledgeModel knowledge, Player aiPlayer, int spearheadLane) {
        int score = 0;
        Piece movingPiece = board.getPieceAt(move.from()).get();
        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;
        boolean allIn = offensiveMomentum > 3;
        int deltaY = move.to().y - move.from().y;
        boolean forward = deltaY * direction > 0;
        boolean backward = deltaY * direction < 0;

        // Blitz momentum multiplies path pressure.
        if (move.type() == MoveType.NORMAL && forward) {
            double momentumMultiplier = 1.0 + (offensiveMomentum * 0.2);
            score += (int) Math.round(40 * momentumMultiplier);
        }

        // Spearhead lane pressure
        if (move.to().x == spearheadLane) score += 16;
        if (move.from().x != spearheadLane && move.to().x == spearheadLane) score += 10;
        if (isInsideBreachCorridor(move.to())) score += 25;
        if (isAdvancingIntoEnemyHalf(move.to(), aiPlayer)) score += 15 * offensiveMomentum;

        // "Memory of loss": commander doubles down where losses happened
        score += laneLossPressure[Math.max(0, Math.min(BoardState.COLS - 1, move.to().x))] * 4;

        // Score challenge moves based on knowledge
        if (move.type() == MoveType.CHALLENGE) {
            Rank enemyRank = knowledge.isRevealed(move.to())
                ? knowledge.getRevealedRank(move.to())
                : knowledge.getProbableRank(move.to());
            if (enemyRank == null) enemyRank = Rank.CAPTAIN;
            ChallengeResult result = RulesEngine.resolveChallenge(movingPiece.getRank(), enemyRank);

            if (result == ChallengeResult.ATTACKER_WINS) {
                score += 70 + enemyRank.getValue() * 8;
            } else if (result == ChallengeResult.DEFENDER_WINS) {
                // Gamble on officer candidates / likely flag lanes
                boolean officerCandidate = enemyRank.isOfficer() || !knowledge.hasMoved(move.to());
                if (officerCandidate && random.nextDouble() < RISK_APPETITE) {
                    score -= 8;
                } else {
                    score -= 28;
                }
            } else {
                score += 14;
            }

            // Commander sometimes ignores immediate recapture (punishable mistake)
            if (isImmediatelyRecaptured(board, move, aiPlayer) && random.nextDouble() >= RISK_APPETITE) {
                score -= 22;
            }

            // Energetic chase: overcommit against probable hidden flag lanes.
            if (!knowledge.isRevealed(move.to())
                && !knowledge.hasMoved(move.to())
                && isLikelyFlagZone(move.to(), aiPlayer)) {
                score += 30;
                if (isImmediatelyRecaptured(board, move, aiPlayer) && random.nextDouble() < RISK_APPETITE) {
                    score += 18;
                }
            }
        }
        if (isBypassPivotMove(move, board, knowledge, aiPlayer)) {
            score += 28;
        }

        // Shock and awe: force enemy into bad choices around top officers.
        if (movingPiece.getRank().isOfficer() && movingPiece.getRank().getValue() >= Rank.BRIGADIER_GENERAL.getValue()) {
            int adjacentEnemies = countAdjacentEnemies(board, move.to(), aiPlayer.opponent());
            if (adjacentEnemies >= 2) {
                score += 36;
            }
        }
        if (isHammerAndAnvil(board, move, aiPlayer, movingPiece.getRank())) {
            score += COORDINATED_STRIKE_BONUS;
        }

        // Overextension weakness: tunnel vision when momentum spikes.
        if (allIn && backward) {
            score -= 50;
        }

        // Normal flag caution only before all-in mode.
        if (!allIn && movingPiece.getRank() == Rank.FLAG) {
            if ((move.to().y - move.from().y) * direction > 0) {
                score -= 50; // Flag shouldn't advance
            }
        }

        // Prefer center control
        if (move.to().x >= 3 && move.to().x <= 5) {
            score += 8;
        }

        // Protect own revealed high-value pieces
        if (knowledge.isRevealed(move.from()) && movingPiece.getRank().getValue() >= 8) {
            score -= 15; // Keep revealed pieces safe
        }

        return score;
    }

    private boolean isImmediatelyRecaptured(BoardState board, Move move, Player aiPlayer) {
        Piece mover = board.getPieceAt(move.from()).orElse(null);
        if (mover == null) return false;
        Rank ourRank = mover.getRank();
        Player enemy = aiPlayer.opponent();
        Point finalPos = move.to();
        for (Point adj : getAdjacentPoints(finalPos)) {
            Piece enemyPiece = board.getPieceAt(adj).orElse(null);
            if (enemyPiece == null || enemyPiece.getOwner() != enemy) continue;
            if (RulesEngine.resolveChallenge(enemyPiece.getRank(), ourRank) == ChallengeResult.ATTACKER_WINS) {
                return true;
            }
        }
        return false;
    }

    private int determineSpearheadLane(BoardState board, Player aiPlayer) {
        if (hasLiveOfficerInLane(board, aiPlayer, corridorPrimary)) {
            return corridorPrimary;
        }
        int[] power = new int[BoardState.COLS];
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Piece p = board.getPieceAt(new Point(x, y)).orElse(null);
                if (p == null || p.getOwner() != aiPlayer) continue;
                power[x] += p.getRank().isOfficer() ? p.getRank().getValue() * 2 : p.getRank().getValue();
            }
        }
        int bestLane = 0;
        for (int x = 1; x < BoardState.COLS; x++) {
            if (power[x] > power[bestLane]) bestLane = x;
        }
        corridorPrimary = bestLane;
        corridorSecondary = Math.min(BoardState.COLS - 1, bestLane + 1);
        return bestLane;
    }

    private boolean isLikelyFlagZone(Point pos, Player aiPlayer) {
        int enemyBackRow = aiPlayer == Player.PLAYER_ONE ? 0 : BoardState.ROWS - 1;
        return Math.abs(pos.y - enemyBackRow) <= 1;
    }

    private void updateLaneLossMemory(BoardState board, Player aiPlayer) {
        int pieceCount = board.countPieces(aiPlayer);
        if (lastKnownPieceCount >= 0 && pieceCount < lastKnownPieceCount && lastMovedLane >= 0) {
            laneLossPressure[lastMovedLane] = Math.min(12, laneLossPressure[lastMovedLane] + 2);
        }
        for (int i = 0; i < laneLossPressure.length; i++) {
            laneLossPressure[i] = Math.max(0, laneLossPressure[i] - 1);
        }
        lastKnownPieceCount = pieceCount;
    }

    private void updateOffensiveMomentum(BoardState board, Player aiPlayer, int spearheadLane) {
        if (previousMove != null
            && previousMove.type() == MoveType.CHALLENGE
            && previousMove.to().x == previousSpearheadLane) {
            Piece survivor = board.getPieceAt(previousMove.to()).orElse(null);
            if (survivor != null && survivor.getOwner() == aiPlayer) {
                offensiveMomentum = Math.min(25, offensiveMomentum + MOMENTUM_STEP);
            }
        }

        int laneOfficers = countLaneOfficers(board, aiPlayer, spearheadLane);
        if (previousLaneOfficerCount >= 0 && laneOfficers < previousLaneOfficerCount) {
            offensiveMomentum /= 2;
        }
        previousLaneOfficerCount = laneOfficers;
    }

    private int countLaneOfficers(BoardState board, Player aiPlayer, int lane) {
        int officers = 0;
        for (int y = 0; y < BoardState.ROWS; y++) {
            Piece p = board.getPieceAt(new Point(lane, y)).orElse(null);
            if (p != null && p.getOwner() == aiPlayer && p.getRank().isOfficer()) {
                officers++;
            }
        }
        return officers;
    }

    private boolean isInsideBreachCorridor(Point p) {
        return p.x == corridorPrimary || p.x == corridorSecondary;
    }

    private boolean isAdvancingIntoEnemyHalf(Point p, Player aiPlayer) {
        if (aiPlayer == Player.PLAYER_TWO) {
            return p.y >= BoardState.ROWS / 2;
        }
        return p.y <= (BoardState.ROWS / 2) - 1;
    }

    private int countAdjacentEnemies(BoardState board, Point center, Player enemy) {
        int count = 0;
        for (Point adj : getAdjacentPoints(center)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == enemy) count++;
        }
        return count;
    }

    private boolean isBypassPivotMove(Move move, BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        if (move.type() != MoveType.NORMAL) return false;
        Piece mover = board.getPieceAt(move.from()).orElse(null);
        if (mover == null) return false;
        int direction = aiPlayer == Player.PLAYER_ONE ? -1 : 1;
        Point forward = new Point(move.from().x, move.from().y + direction);
        if (forward.y < 0 || forward.y >= BoardState.ROWS) return false;

        Piece blocker = board.getPieceAt(forward).orElse(null);
        if (blocker == null || blocker.getOwner() != aiPlayer.opponent()) return false;
        if (!isLikelyDangerousBlocker(forward, knowledge)) return false;

        // Game rules are orthogonal movement only; approximate diagonal bypass with lateral pivot.
        boolean lateralMove = move.to().y == move.from().y && Math.abs(move.to().x - move.from().x) == 1;
        return lateralMove && board.getPieceAt(move.to()).isEmpty();
    }

    private boolean isLikelyDangerousBlocker(Point pos, AIKnowledgeModel knowledge) {
        if (knowledge.isRevealed(pos)) {
            Rank rank = knowledge.getRevealedRank(pos);
            return rank == Rank.SPY || rank.getValue() >= Rank.BRIGADIER_GENERAL.getValue();
        }
        Map<Rank, Double> probs = knowledge.getProbabilitiesForPosition(pos);
        double dangerousProb = probs.getOrDefault(Rank.SPY, 0.0);
        for (Map.Entry<Rank, Double> e : probs.entrySet()) {
            if (e.getKey().getValue() >= Rank.BRIGADIER_GENERAL.getValue()) {
                dangerousProb += e.getValue();
            }
        }
        return dangerousProb >= 0.45;
    }

    private boolean isHammerAndAnvil(BoardState board, Move move, Player aiPlayer, Rank movingRank) {
        if (movingRank != Rank.GENERAL && movingRank != Rank.GENERAL_OF_ARMY) return false;
        Player enemy = aiPlayer.opponent();
        for (Point enemyPos : getAdjacentPoints(move.to())) {
            Piece enemyPiece = board.getPieceAt(enemyPos).orElse(null);
            if (enemyPiece == null || enemyPiece.getOwner() != enemy) continue;
            for (Point around : getAdjacentPoints(enemyPos)) {
                if (around.equals(move.to())) continue;
                Piece ally = board.getPieceAt(around).orElse(null);
                if (ally != null && ally.getOwner() == aiPlayer && ally.getRank() == Rank.PRIVATE) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasLiveOfficerInLane(BoardState board, Player aiPlayer, int lane) {
        for (int y = 0; y < BoardState.ROWS; y++) {
            Piece p = board.getPieceAt(new Point(lane, y)).orElse(null);
            if (p != null && p.getOwner() == aiPlayer
                && (p.getRank() == Rank.GENERAL || p.getRank() == Rank.GENERAL_OF_ARMY)) {
                return true;
            }
        }
        return false;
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

    private void placeRankAt(Rank[][] formation, Rank rank, int col, int row) {
        int srcR = -1;
        int srcC = -1;
        for (int r = 0; r < formation.length; r++) {
            for (int c = 0; c < formation[r].length; c++) {
                if (formation[r][c] == rank) {
                    srcR = r;
                    srcC = c;
                    break;
                }
            }
            if (srcR != -1) break;
        }
        if (srcR == -1) return;
        Rank tmp = formation[row][col];
        formation[row][col] = rank;
        formation[srcR][srcC] = tmp;
    }

    protected record ScoredMove(Move move, int score) {}
}
