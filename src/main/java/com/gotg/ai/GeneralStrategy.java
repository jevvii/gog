package com.gotg.ai;

import com.gotg.data.Constants;
import com.gotg.data.FormationPreset;
import com.gotg.data.FormationTemplates;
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
    private static final int SPY_HUNT_MULTIPLIER = 3;
    private static final int COUNTER_STRIKE_BASE = 26;
    private final int[] laneCaution = new int[BoardState.COLS];
    private int lastKnownPieceCount = -1;
    private int lastMovedLane = -1;
    private Move previousChosenMove;

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        updateLaneLossMemory(board, aiPlayer);
        int aiPieces = countPieces(board, aiPlayer);
        int enemyPieces = countPieces(board, aiPlayer.opponent());
        boolean fortressReady = calculateFortressIntegrity(board, aiPlayer);
        double envoyConfidence = calculateEnvoyPathConfidence(board, knowledge, aiPlayer);
        boolean enemyFlagRevealed = isEnemyFlagRevealed(knowledge);
        boolean lethalStrike = canSwitchToLethalStrike(
            board, knowledge, aiPlayer, envoyConfidence, enemyFlagRevealed
        );
        Point overextendedOfficer = findMostOverextendedEnemyOfficer(board, aiPlayer);
        Set<Point> suspectedFlags = collectSuspectedFlags(board, knowledge, aiPlayer);
        boolean panicMode = suspectedFlags.stream().anyMatch(p -> distanceToBackRow(p, aiPlayer) <= 3);
        boolean dampenTempo = shouldDampenTempo(board, aiPlayer);
        boolean feignRetreatMode = overextendedOfficer != null && !lethalStrike;
        Move bestAttackCandidate = findBestProbabilisticAttack(board, knowledge, aiPlayer);

        // Use minimax in endgame (few pieces remaining = clearer game tree)
        if (!panicMode && aiPieces <= 6 && enemyPieces <= 6) {
            Move minimaxMove = minimaxRoot(board, knowledge, aiPlayer, 3);
            if (minimaxMove != null) return minimaxMove;
        }

        // Priority 1: Capture revealed flag
        Move flagCapture = tryCaptureRevealedFlag(board, knowledge, aiPlayer);
        if (flagCapture != null) return flagCapture;

        // Priority 2: Blind the enemy by hunting spies.
        if (!panicMode) {
            Move spyCapture = tryCaptureRevealedSpy(board, knowledge, aiPlayer);
            if (spyCapture != null) return spyCapture;
        }

        // Score and select best move
        List<ScoredMove> scored = new ArrayList<>();
        for (Move move : allMoves) {
            int score = scoreMoveGeneral(
                move, board, knowledge, aiPlayer, fortressReady, lethalStrike,
                overextendedOfficer, dampenTempo, feignRetreatMode, bestAttackCandidate, envoyConfidence,
                suspectedFlags, panicMode, enemyFlagRevealed
            );
            scored.add(new ScoredMove(move, score));
        }

        int maxScore = scored.stream().mapToInt(ScoredMove::score).max().orElse(0);
        List<Move> bestMoves = scored.stream()
            .filter(s -> s.score() == maxScore)
            .map(ScoredMove::move)
            .toList();

        Move chosen = bestMoves.get(random.nextInt(bestMoves.size()));
        lastMovedLane = chosen.to().x;
        previousChosenMove = chosen;
        return chosen;
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.GENERAL;
    }

    @Override
    public void reset() {
        super.reset();
        Arrays.fill(laneCaution, 0);
        lastKnownPieceCount = -1;
        lastMovedLane = -1;
        previousChosenMove = null;
    }

    @Override
    public void setupBoard(BoardState board, Player aiPlayer) {
        Rank[][] formation = FormationTemplates.randomizeFormation(
            FormationTemplates.getFormation(FormationPreset.FORTRESS));
        int shellX = 2;
        placeRankAt(formation, Rank.FLAG, shellX, 1); // Slightly exposed "shell game" flag.
        placeRankAt(formation, Rank.PRIVATE, shellX, 0);
        placeRankAt(formation, Rank.SERGEANT, shellX - 1, 1);
        placeRankAt(formation, Rank.PRIVATE, shellX + 1, 1);

        int falseGapLane = 6; // Looks thin from the front.
        placeRankAt(formation, Rank.SERGEANT, falseGapLane, 2);
        placeRankAt(formation, Rank.SPY, falseGapLane, 1);
        placeRankAt(formation, Rank.GENERAL_OF_ARMY, falseGapLane, 0);

        for (int row = 0; row < Constants.SETUP_ROWS; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                if (formation[row][col] != null) {
                    board.placePiece(new Piece(formation[row][col], aiPlayer), new Point(col, row));
                }
            }
        }
    }

    private boolean calculateFortressIntegrity(BoardState board, Player aiPlayer) {
        Point flag = findOwnFlag(board, aiPlayer);
        if (flag == null) return false;
        int guards = 0;
        for (Point adj : getAdjacent(flag)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == aiPlayer && p.getRank() != Rank.FLAG) guards++;
        }

        int frontLine = 0;
        for (int y = 3; y <= 4; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Piece p = board.getPieceAt(new Point(x, y)).orElse(null);
                if (p != null && p.getOwner() == aiPlayer) frontLine++;
            }
        }
        return guards >= 2 && frontLine >= 5;
    }

    private boolean canSwitchToLethalStrike(
        BoardState board,
        AIKnowledgeModel knowledge,
        Player aiPlayer,
        double envoyConfidence,
        boolean enemyFlagRevealed
    ) {
        if (enemyFlagRevealed) return true;
        return envoyConfidence >= 0.85;
    }

    private boolean isEnemyFlagRevealed(AIKnowledgeModel knowledge) {
        for (Point pos : knowledge.getKnownEnemyPositions()) {
            if (knowledge.isRevealed(pos) && knowledge.getRevealedRank(pos) == Rank.FLAG) {
                return true;
            }
        }
        return false;
    }

    private double calculateEnvoyPathConfidence(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        Point flag = findOwnFlag(board, aiPlayer);
        if (flag == null) return 0.0;
        Player enemy = aiPlayer.opponent();
        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;
        int row = flag.y + direction;
        double risk = 0.0;
        int cells = 0;
        while (row >= 0 && row < BoardState.ROWS) {
            for (int laneX = Math.max(0, flag.x - 1); laneX <= Math.min(BoardState.COLS - 1, flag.x + 1); laneX++) {
                Point p = new Point(laneX, row);
                Piece piece = board.getPieceAt(p).orElse(null);
                if (piece == null || piece.getOwner() != enemy) continue;

                boolean centerLane = laneX == flag.x;
                double spyWeight = centerLane ? 0.9 : 0.6;
                if (knowledge.isRevealed(p)) {
                    Rank revealed = knowledge.getRevealedRank(p);
                    if (revealed == Rank.SPY) {
                        risk += spyWeight;
                    } else if (revealed.getValue() > Rank.SERGEANT.getValue()) {
                        risk += 1.0;
                    }
                } else {
                    if (!knowledge.hasMoved(p)) {
                        risk += 1.0;
                        cells++;
                        continue;
                    }
                    double highProb = 0.0;
                    double spyProb = 0.0;
                    for (Map.Entry<Rank, Double> e : knowledge.getProbabilitiesForPosition(p).entrySet()) {
                        if (e.getKey() == Rank.SPY) {
                            spyProb += e.getValue();
                        } else if (e.getKey().getValue() > Rank.SERGEANT.getValue()) {
                            highProb += e.getValue();
                        }
                    }
                    risk += highProb + (spyProb * spyWeight);
                }
                cells++;
            }
            row += direction;
        }
        if (cells == 0) return 1.0;
        double avgRisk = risk / cells;
        return Math.max(0.0, 1.0 - avgRisk);
    }

    private boolean isPastThirdRow(Point pos, Player aiPlayer) {
        return aiPlayer == Player.PLAYER_TWO ? pos.y >= 3 : pos.y <= 4;
    }

    private void updateLaneLossMemory(BoardState board, Player aiPlayer) {
        int current = countPieces(board, aiPlayer);
        if (lastKnownPieceCount >= 0 && current < lastKnownPieceCount && lastMovedLane >= 0) {
            laneCaution[lastMovedLane] = Math.min(12, laneCaution[lastMovedLane] + 3);
        }
        for (int i = 0; i < laneCaution.length; i++) {
            laneCaution[i] = Math.max(0, laneCaution[i] - 1);
        }
        lastKnownPieceCount = current;
    }

    /**
     * Find the best attack using probability model for unknown pieces.
     */
    private Move findBestProbabilisticAttack(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        Move bestMove = null;
        double bestExpectedValue = -100;
        double bestWinProb = 0.0;
        Rank bestAttackerRank = null;

        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);

        for (Move move : allMoves) {
            if (move.type() != MoveType.CHALLENGE) continue;

            Piece attacker = board.getPieceAt(move.from()).get();
            Point targetPos = move.to();

            double expectedValue;
            double winProb;

            if (knowledge.isRevealed(targetPos)) {
                // Known enemy - calculate exact outcome
                Rank enemyRank = knowledge.getRevealedRank(targetPos);
                ChallengeResult result = RulesEngine.resolveChallenge(attacker.getRank(), enemyRank);
                winProb = result == ChallengeResult.ATTACKER_WINS ? 1.0 : 0.0;
                expectedValue = switch (result) {
                    case ATTACKER_WINS -> enemyRank.getValue() * 10.0;
                    case DEFENDER_WINS -> -attacker.getRank().getValue() * 10.0;
                    case BOTH_ELIMINATED -> enemyRank.getValue() - attacker.getRank().getValue();
                };
            } else {
                // Unknown enemy - calculate expected value from probabilities
                Map<Rank, Double> probs = knowledge.getProbabilitiesForPosition(targetPos);
                expectedValue = 0;
                winProb = 0;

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
                    if (result == ChallengeResult.ATTACKER_WINS) {
                        winProb += probability;
                    }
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
                bestWinProb = winProb;
                bestAttackerRank = attacker.getRank();
            }
        }

        // Wise veteran: officers only commit at high confidence.
        if (bestMove != null && bestAttackerRank != null && bestAttackerRank.getValue() >= Rank.BRIGADIER_GENERAL.getValue()) {
            if (bestWinProb < 0.75) return null;
        }
        if (bestExpectedValue > 5) {
            return bestMove;
        }
        return null;
    }

    private Move tryCaptureRevealedSpy(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        Move best = null;
        int bestAttackerValue = Integer.MAX_VALUE;
        for (Point pos : knowledge.getKnownEnemyPositions()) {
            if (!knowledge.isRevealed(pos) || knowledge.getRevealedRank(pos) != Rank.SPY) continue;
            for (Point adj : getAdjacent(pos)) {
                Piece ally = board.getPieceAt(adj).orElse(null);
                if (ally == null || ally.getOwner() != aiPlayer) continue;
                ChallengeResult result = RulesEngine.resolveChallenge(ally.getRank(), Rank.SPY);
                if (result == ChallengeResult.ATTACKER_WINS && ally.getRank().getValue() < bestAttackerValue) {
                    bestAttackerValue = ally.getRank().getValue();
                    best = new Move(adj, pos, MoveType.CHALLENGE);
                }
            }
        }
        return best;
    }

    private Point findMostOverextendedEnemyOfficer(BoardState board, Player aiPlayer) {
        Player enemy = aiPlayer.opponent();
        Point best = null;
        int bestScore = 0;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null || p.getOwner() != enemy || p.getRank().getValue() < Rank.BRIGADIER_GENERAL.getValue()) {
                    continue;
                }
                int depth = aiPlayer == Player.PLAYER_TWO ? pos.y : (BoardState.ROWS - 1 - pos.y);
                int support = countAdjacentAllies(board, pos, enemy);
                int overextension = depth * 3 - support * 4;
                if (overextension > bestScore) {
                    bestScore = overextension;
                    best = pos;
                }
            }
        }
        return best;
    }

    private boolean shouldDampenTempo(BoardState board, Player aiPlayer) {
        Player enemy = aiPlayer.opponent();
        int deepEnemyPieces = 0;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Piece p = board.getPieceAt(new Point(x, y)).orElse(null);
                if (p == null || p.getOwner() != enemy) continue;
                boolean inOurHalf = aiPlayer == Player.PLAYER_TWO ? y >= 4 : y <= 3;
                if (inOurHalf) deepEnemyPieces++;
            }
        }
        return deepEnemyPieces >= 4;
    }

    private Set<Point> collectSuspectedFlags(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        Set<Point> suspects = new HashSet<>();
        Player enemy = aiPlayer.opponent();
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null || p.getOwner() != enemy) continue;
                if (isSuspectedFlag(pos, knowledge, aiPlayer)) {
                    suspects.add(pos);
                }
            }
        }
        return suspects;
    }

    private boolean isSuspectedFlag(Point pos, AIKnowledgeModel knowledge, Player aiPlayer) {
        if (knowledge.isRevealed(pos)) return knowledge.getRevealedRank(pos) == Rank.FLAG;
        int moves = knowledge.getEnemyMoveCount(pos);
        int forwardMoves = knowledge.getEnemyForwardMoveCount(pos);
        int challenges = knowledge.getEnemyChallengeCount(pos);
        int distance = distanceToBackRow(pos, aiPlayer);
        boolean pacifistRush = forwardMoves >= 2 && challenges == 0 && distance <= 5;
        boolean deepRunner = moves >= 3 && distance <= 4;
        return pacifistRush || deepRunner;
    }

    private int distanceToBackRow(Point pos, Player aiPlayer) {
        int backRow = aiPlayer == Player.PLAYER_TWO ? 0 : BoardState.ROWS - 1;
        return Math.abs(pos.y - backRow);
    }

    private boolean isDirectlyBlocking(Point blockPos, Point threat, Player aiPlayer) {
        int enemyForward = aiPlayer == Player.PLAYER_TWO ? -1 : 1;
        Point ahead = new Point(threat.x, threat.y + enemyForward);
        if (ahead.x >= 0 && ahead.x < BoardState.COLS && ahead.y >= 0 && ahead.y < BoardState.ROWS) {
            if (blockPos.equals(ahead)) return true;
        }
        return distanceToBackRow(threat, aiPlayer) <= 2
            && blockPos.y == threat.y
            && Math.abs(blockPos.x - threat.x) == 1;
    }

    private boolean isMoveRelevantToThreat(Move move, Set<Point> suspectedFlags, Player aiPlayer) {
        for (Point threat : suspectedFlags) {
            if (move.to().equals(threat) || isAdjacent(move.to(), threat) || isDirectlyBlocking(move.to(), threat, aiPlayer)) {
                return true;
            }
        }
        return false;
    }

    private boolean isNoFlyZoneRetreat(Move move, Set<Point> suspectedFlags, Player aiPlayer) {
        for (Point threat : suspectedFlags) {
            if (Math.abs(move.from().x - threat.x) > 2) continue;
            if (!isAheadOfThreat(move.from(), threat, aiPlayer)) continue;
            int before = Math.abs(move.from().x - threat.x) + Math.abs(move.from().y - threat.y);
            int after = Math.abs(move.to().x - threat.x) + Math.abs(move.to().y - threat.y);
            boolean notAdvancing = after >= before;
            if (notAdvancing) return true;
        }
        return false;
    }

    private boolean isAheadOfThreat(Point ally, Point threat, Player aiPlayer) {
        return aiPlayer == Player.PLAYER_TWO ? ally.y < threat.y : ally.y > threat.y;
    }

    private boolean hasEnvoyShieldAhead(Point flagTarget, BoardState board, Player aiPlayer) {
        int direction = aiPlayer == Player.PLAYER_ONE ? -1 : 1;
        for (int step = 1; step <= 2; step++) {
            int y = flagTarget.y + (direction * step);
            if (y < 0 || y >= BoardState.ROWS) continue;
            for (int x = Math.max(0, flagTarget.x - 1); x <= Math.min(BoardState.COLS - 1, flagTarget.x + 1); x++) {
                Piece p = board.getPieceAt(new Point(x, y)).orElse(null);
                if (p != null && p.getOwner() == aiPlayer && p.getRank() != Rank.FLAG) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isInEnemyHalf(Point pos, Player aiPlayer) {
        if (aiPlayer == Player.PLAYER_TWO) {
            return pos.y >= BoardState.ROWS / 2;
        }
        return pos.y <= (BoardState.ROWS / 2) - 1;
    }

    private int counterStrikeScore(BoardState board, Move move, Player aiPlayer, Point targetOfficer) {
        int score = 0;
        if (isAdjacent(move.to(), targetOfficer)) {
            score += COUNTER_STRIKE_BASE;
        }
        Piece mover = board.getPieceAt(move.from()).orElse(null);
        if (mover != null && move.type() == MoveType.CHALLENGE && move.to().equals(targetOfficer)) {
            Piece enemy = board.getPieceAt(targetOfficer).orElse(null);
            if (enemy != null && RulesEngine.resolveChallenge(mover.getRank(), enemy.getRank()) == ChallengeResult.ATTACKER_WINS) {
                score += 50;
            }
        }
        return score;
    }

    private int calculateTrapPotential(Point retreatTo, BoardState board, Player aiPlayer) {
        int nearbyAllies = countAdjacentAllies(board, retreatTo, aiPlayer);
        int nearbyEnemies = countAdjacentAllies(board, retreatTo, aiPlayer.opponent());
        if (nearbyAllies >= 2 && nearbyEnemies >= 1) {
            return nearbyAllies;
        }
        return 0;
    }

    private int scoreConsistency(Move move) {
        if (previousChosenMove == null) return 0;
        if (move.from().equals(previousChosenMove.to())) {
            int prevDx = previousChosenMove.to().x - previousChosenMove.from().x;
            int prevDy = previousChosenMove.to().y - previousChosenMove.from().y;
            int dx = move.to().x - move.from().x;
            int dy = move.to().y - move.from().y;
            if (dx == prevDx && dy == prevDy) return 10;
            if (move.to().equals(previousChosenMove.from())) return -30;
        }
        return 0;
    }

    private boolean hasTrapJawSupport(Point pos, BoardState board, Player aiPlayer) {
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point allyPos = new Point(x, y);
                Piece p = board.getPieceAt(allyPos).orElse(null);
                if (p == null || p.getOwner() != aiPlayer) continue;
                if (p.getRank() == Rank.SPY || p.getRank().getValue() >= Rank.BRIGADIER_GENERAL.getValue()) {
                    int distance = Math.abs(allyPos.x - pos.x) + Math.abs(allyPos.y - pos.y);
                    if (distance <= 2) return true;
                }
            }
        }
        return false;
    }

    private boolean hasAdjacentUnknownEnemy(BoardState board, Point pos, AIKnowledgeModel knowledge, Player enemy) {
        for (Point adj : getAdjacent(pos)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == enemy && !knowledge.isRevealed(adj)) {
                return true;
            }
        }
        return false;
    }

    private boolean isFalseFlagMimicMove(Move move, Player aiPlayer) {
        int direction = aiPlayer == Player.PLAYER_ONE ? -1 : 1;
        boolean cautiousBackstep = (move.to().y - move.from().y) * direction < 0;
        boolean slightLateral = move.to().y == move.from().y && Math.abs(move.to().x - move.from().x) == 1;
        return cautiousBackstep || slightLateral;
    }

    private boolean isBackRowShuffle(Move move, Player aiPlayer) {
        int backRow = aiPlayer == Player.PLAYER_TWO ? 0 : BoardState.ROWS - 1;
        return move.from().y == backRow && move.to().y == backRow && move.from().x != move.to().x;
    }

    private boolean isMidRank(Rank rank) {
        return rank.getValue() >= Rank.CAPTAIN.getValue() && rank.getValue() <= Rank.COLONEL.getValue();
    }

    private boolean isMidOfficer(Rank rank) {
        return rank.getValue() >= Rank.MAJOR.getValue() && rank.getValue() <= Rank.MAJOR_GENERAL.getValue();
    }

    private int countAdjacentAllies(BoardState board, Point pos, Player owner) {
        int count = 0;
        for (Point adj : getAdjacent(pos)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == owner) count++;
        }
        return count;
    }

    private boolean isLikelySpy(Point pos, AIKnowledgeModel knowledge) {
        if (knowledge.isRevealed(pos)) {
            return knowledge.getRevealedRank(pos) == Rank.SPY;
        }
        return knowledge.getProbabilitiesForPosition(pos).getOrDefault(Rank.SPY, 0.0) >= 0.18;
    }

    private boolean isLikelySpyNearbyAfterMove(BoardState board, Move move, AIKnowledgeModel knowledge, Player aiPlayer) {
        Player enemy = aiPlayer.opponent();
        for (Point adj : getAdjacent(move.to())) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == enemy && isLikelySpy(adj, knowledge)) {
                int allies = countAdjacentAllies(board, adj, aiPlayer);
                if (!move.from().equals(adj)) allies++; // include the moved piece in projected box.
                if (allies >= 3) return true;
            }
        }
        return false;
    }

    int scoreMoveGeneral(
        Move move,
        BoardState board,
        AIKnowledgeModel knowledge,
        Player aiPlayer,
        boolean fortressReady,
        boolean lethalStrike,
        Point overextendedOfficer,
        boolean dampenTempo,
        boolean feignRetreatMode,
        Move bestAttackCandidate,
        double envoyConfidence,
        Set<Point> suspectedFlags,
        boolean panicMode,
        boolean enemyFlagRevealed
    ) {
        int score = 0;
        Piece movingPiece = board.getPieceAt(move.from()).get();
        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;
        Rank rank = movingPiece.getRank();
        boolean forward = (move.to().y - move.from().y) * direction > 0;
        boolean backward = (move.to().y - move.from().y) * direction < 0;
        boolean lateral = move.to().y == move.from().y && move.to().x != move.from().x;

        if (move.type() == MoveType.NORMAL && forward) {
            score += 16;
        }
        if (bestAttackCandidate != null && move.equals(bestAttackCandidate)) {
            score += 34;
        }
        if (rank == Rank.FLAG && forward) {
            boolean escorted = hasEnvoyShieldAhead(move.to(), board, aiPlayer);
            if (!escorted) {
                score -= 150;
            }
            if (lethalStrike && escorted) {
                score += 28 + (int) Math.round(envoyConfidence * 20);
            }
            boolean fullyCertain = enemyFlagRevealed || envoyConfidence >= 0.999;
            if (isInEnemyHalf(move.to(), aiPlayer) && !fullyCertain) {
                score -= 180;
            }
        }
        if (move.to().x >= 3 && move.to().x <= 5) score += 5;
        score -= laneCaution[Math.max(0, Math.min(BoardState.COLS - 1, move.to().x))] * 8;

        // Sentinel wall against suspected flag rushes.
        if (move.type() == MoveType.CHALLENGE && suspectedFlags.contains(move.to())) {
            score += 200;
            if (rank == Rank.PRIVATE || rank == Rank.SERGEANT) {
                score += 180; // Sacrificial probe to unmask/envoy-stop.
            }
        }
        for (Point threat : suspectedFlags) {
            if (isDirectlyBlocking(move.to(), threat, aiPlayer)) {
                score += 150;
            }
            if (panicMode && isAdjacent(move.to(), threat)) {
                score += 95;
            }
            if (move.to().x == threat.x && Math.abs(move.from().x - threat.x) == 1 && move.to().y == move.from().y) {
                score += 60; // Lane reinforcement from adjacent lanes.
            }
        }
        if (panicMode && !isMoveRelevantToThreat(move, suspectedFlags, aiPlayer)) {
            score -= 45;
        }
        if (panicMode && isNoFlyZoneRetreat(move, suspectedFlags, aiPlayer)) {
            score -= 140;
        }

        // Probability-based scoring for unknown enemies
        if (move.type() == MoveType.CHALLENGE) {
            Map<Rank, Double> probs = knowledge.getProbabilitiesForPosition(move.to());

            double winProb = 0;
            double loseProb = 0;
            double expected = 0;

            for (Map.Entry<Rank, Double> entry : probs.entrySet()) {
                ChallengeResult result = RulesEngine.resolveChallenge(movingPiece.getRank(), entry.getKey());
                if (result == ChallengeResult.ATTACKER_WINS) {
                    winProb += entry.getValue();
                } else if (result == ChallengeResult.DEFENDER_WINS) {
                    loseProb += entry.getValue();
                }
                expected += entry.getValue() * switch (result) {
                    case ATTACKER_WINS -> entry.getKey().getValue() * 6.0;
                    case BOTH_ELIMINATED -> entry.getKey().getValue() - movingPiece.getRank().getValue();
                    case DEFENDER_WINS -> -movingPiece.getRank().getValue() * 4.0;
                };
            }

            if (winProb > 0.75) score += 35;
            else if (winProb > 0.55) score += 16;
            else if (loseProb > 0.5) score -= 28;
            score += (int) Math.round(expected);

            if (rank.getValue() >= Rank.BRIGADIER_GENERAL.getValue() && winProb < 0.75 && !lethalStrike) {
                score -= 45;
            }
        }

        // Spy hunt priority and local box-in pressure.
        if (move.type() == MoveType.CHALLENGE && isLikelySpy(move.to(), knowledge)) {
            score += 120 * SPY_HUNT_MULTIPLIER;
        } else if (isLikelySpyNearbyAfterMove(board, move, knowledge, aiPlayer)) {
            score += 28 * SPY_HUNT_MULTIPLIER;
        }

        // Aikido: lure overextended officers deeper into kill zones.
        if (!panicMode && feignRetreatMode && isMidRank(rank) && backward) {
            int trapPotential = calculateTrapPotential(move.to(), board, aiPlayer);
            score += trapPotential * 15;
        }
        if (overextendedOfficer != null) {
            score += counterStrikeScore(board, move, aiPlayer, overextendedOfficer);
        }

        // Private's dare - invite captures to reveal identity and set the trap.
        if (rank == Rank.PRIVATE && move.type() == MoveType.NORMAL
            && hasAdjacentUnknownEnemy(board, move.to(), knowledge, aiPlayer.opponent())) {
            if (hasTrapJawSupport(move.to(), board, aiPlayer)) {
                score += 40;
            }
        }

        // "False flag" gaslight: occasionally move sergeant like a cautious flag.
        if (rank == Rank.SERGEANT && isFalseFlagMimicMove(move, aiPlayer)) {
            score += 20;
        }

        if (rank == Rank.SPY && !suspectedFlags.isEmpty()) {
            for (Point threat : suspectedFlags) {
                int before = Math.abs(move.from().x - threat.x) + Math.abs(move.from().y - threat.y);
                int after = Math.abs(move.to().x - threat.x) + Math.abs(move.to().y - threat.y);
                if (move.to().x == threat.x && after < before) {
                    score += panicMode ? 90 : 65;
                }
            }
        }

        // Rank masking: revealed high officers disengage while hidden mids rotate in.
        if (rank.getValue() >= Rank.BRIGADIER_GENERAL.getValue() && movingPiece.isRevealed()) {
            if (backward || lateral) score += 24;
            if (forward && !lethalStrike) score -= 22;
        }
        if (isMidOfficer(rank) && !movingPiece.isRevealed() && forward) {
            score += 16;
        }

        // Momentum dampening against aggressive pushes.
        if (dampenTempo && (lateral || isBackRowShuffle(move, aiPlayer))) {
            score += 24;
        }

        score += scoreConsistency(move);

        // Fortress gate: don't overextend officers before fortress is established.
        if (!fortressReady && !lethalStrike && rank.getValue() >= Rank.BRIGADIER_GENERAL.getValue()
            && isPastThirdRow(move.to(), aiPlayer)) {
            score -= 90;
        }

        // Probabilistic probes with fundamentals.
        if ((rank == Rank.PRIVATE || rank == Rank.SERGEANT) && move.type() == MoveType.NORMAL
            && forward) {
            score += 18;
            if (!knowledge.isRevealed(move.to())) score += 8;
        }

        if (rank == Rank.FLAG && !fortressReady && forward) {
            score -= 40;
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

    private List<Point> getAdjacent(Point pos) {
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

    private boolean isAdjacent(Point a, Point b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y) == 1;
    }
}
