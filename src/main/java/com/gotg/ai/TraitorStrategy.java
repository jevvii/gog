package com.gotg.ai;

import com.gotg.data.Constants;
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
    private static final int SPY_LOCK_DISTANCE = 2;
    private static final int SPY_DIRECTION_REWARD = 2_200;
    private static final int SPY_DIRECTION_PENALTY = 3_000;
    private static final int RL_FEATURE_COUNT = 10;
    private static final int RL_INFLUENCE_START = 24;
    private static final int RL_BONUS_SCALE = 2_500;
    private static final int LETHAL_INTEL_REWARD = 26_000;

    private Point committedSpyTarget;
    private Point lastMoveFrom;
    private Point lastMoveTo;
    private final ReinforcementModel reinforcementModel = new ReinforcementModel(
        RL_FEATURE_COUNT, 0.035, 0.92
    );
    private double[] previousActionFeatures;
    private int previousPostActionEval;
    private double previousActionShapingReward;

    private enum ObjectiveType {
        ASSAULT_FLAG,
        BREACH_BLOCKER,
        SCREEN_OFFICER,
        INTERCEPT_THREAT,
        STAGE_CHAIN,
        HUNT_OFFICER,
        HOLD_GUARD
    }

    private record PieceObjective(ObjectiveType type, Point target, int urgency) {}
    private record TurnDistanceMaps(
        int[][] aiPrivateToEnemySpy,
        int[][] aiPrivateToFlagGuard,
        int[][] enemySpyToOurFlag
    ) {}
    private record PathNode(Point point, int cost, int priority) {}

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        Player enemy = aiPlayer.opponent();
        Point ourFlag = findPiece(board, aiPlayer, Rank.FLAG);
        Point enemyFlag = findPiece(board, enemy, Rank.FLAG);
        Point enemySpy = findPiece(board, enemy, Rank.SPY);
        Point ourSpy = findPiece(board, aiPlayer, Rank.SPY);
        Point spyTarget = resolveSpyTarget(board, aiPlayer, enemy, ourSpy);
        List<Point> threats = findFlagThreats(board, aiPlayer, enemy, ourFlag);
        boolean marchMode = shouldStartFlagMarch(board, aiPlayer, enemy, ourFlag, threats);
        int weakLaneColumn = detectWeakLaneColumn(board, aiPlayer, enemy, ourFlag);
        Point assaultLeader = findAssaultLeader(board, aiPlayer, enemy, enemySpy, enemyFlag);
        Point stagingPoint = findStagingPoint(board, aiPlayer, assaultLeader, enemyFlag);
        TurnDistanceMaps distanceMaps = buildTurnDistanceMaps(board, aiPlayer, enemy, ourFlag, enemySpy);
        int[] laneIntegrity = buildLaneIntegrityMap(board, aiPlayer, enemy);
        int bestTargetLane = bestLaneIndex(laneIntegrity);
        int currentEval = evaluateBoardState(board, aiPlayer, enemy);

        Move bestMove = null;
        int bestScore = Integer.MIN_VALUE;
        double bestPredictedQ = Double.NEGATIVE_INFINITY;
        double[] bestFeatures = null;
        int bestHeuristic = Integer.MIN_VALUE;

        for (Move move : allMoves) {
            int heuristicScore = scoreMove(
                move, board, aiPlayer, enemy, ourFlag, enemyFlag, enemySpy, spyTarget, threats, marchMode,
                assaultLeader, stagingPoint, distanceMaps, weakLaneColumn, laneIntegrity, bestTargetLane
            );
            double[] features = extractRlFeatures(
                board, move, aiPlayer, enemy, ourFlag, enemyFlag, threats, heuristicScore
            );
            double predictedQ = reinforcementModel.predict(features);
            bestPredictedQ = Math.max(bestPredictedQ, predictedQ);

            int score = heuristicScore;
            if (reinforcementModel.getTransitions() >= RL_INFLUENCE_START) {
                score += (int) Math.round(predictedQ * RL_BONUS_SCALE);
            }

            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
                bestFeatures = features;
                bestHeuristic = heuristicScore;
            }
        }

        if (previousActionFeatures != null) {
            double reward = (currentEval - previousPostActionEval) / 8_000.0 + previousActionShapingReward;
            reinforcementModel.update(previousActionFeatures, reward, bestPredictedQ);
        }

        Move chosen = bestMove != null ? bestMove : allMoves.get(0);
        lastMoveFrom = new Point(chosen.from());
        lastMoveTo = new Point(chosen.to());

        BoardState afterBoard = simulateMove(board, chosen);
        previousPostActionEval = evaluateBoardState(afterBoard, aiPlayer, enemy);
        previousActionShapingReward = computeActionShapingReward(
            board, afterBoard, chosen, aiPlayer, enemy, ourFlag, enemyFlag
        );
        if (bestMove != null && bestFeatures != null) {
            previousActionFeatures = bestFeatures;
        } else {
            previousActionFeatures = extractRlFeatures(
                board, chosen, aiPlayer, enemy, ourFlag, enemyFlag, threats, bestHeuristic
            );
        }
        return chosen;
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.TRAITOR;
    }

    @Override
    public void reset() {
        committedSpyTarget = null;
        lastMoveFrom = null;
        lastMoveTo = null;
        previousActionFeatures = null;
        previousPostActionEval = 0;
        previousActionShapingReward = 0.0;
    }

    @Override
    public void setupBoard(BoardState board, Player aiPlayer) {
        Player enemy = aiPlayer.opponent();
        Point enemyFlag = null;
        Point enemySpy = null;
        Point enemyGoA = null;

        // Intel Scan: Scan player territory (Rows 5-7)
        for (int y = BoardState.ROWS - Constants.SETUP_ROWS; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point p = new Point(x, y);
                Optional<Piece> opt = board.getPieceAt(p);
                if (opt.isPresent() && opt.get().getOwner() == enemy) {
                    Rank r = opt.get().getRank();
                    if (r == Rank.FLAG) enemyFlag = p;
                    if (r == Rank.SPY && enemySpy == null) enemySpy = p;
                    if (r == Rank.GENERAL_OF_ARMY) enemyGoA = p;
                }
            }
        }

        Rank[][] myFormation = new Rank[Constants.SETUP_ROWS][BoardState.COLS];
        List<Rank> inventory = new ArrayList<>();
        for (Rank r : Rank.values()) {
            for (int i = 0; i < r.getCount(); i++) {
                inventory.add(r);
            }
        }

        // 1. Counter-Spy: Place Privates directly opposite player Spy
        if (enemySpy != null) {
            placePieceInFormation(myFormation, inventory, Rank.PRIVATE, enemySpy.x, 2);
            placePieceInFormation(myFormation, inventory, Rank.PRIVATE, enemySpy.x, 1);
        }

        // 2. The Assassin: Place Spy opposite player's highest officer
        Point highOfficer = enemyGoA != null ? enemyGoA : findHighOfficer(board, enemy);
        if (highOfficer != null) {
            placePieceInFormation(myFormation, inventory, Rank.SPY, highOfficer.x, 2);
        }

        // 3. The Spearhead: Mass breach pieces opposite player Flag
        if (enemyFlag != null) {
            placePieceInFormation(myFormation, inventory, Rank.GENERAL_OF_ARMY, enemyFlag.x, 2);
            placePieceInFormation(myFormation, inventory, Rank.GENERAL, enemyFlag.x, 1);
            placePieceInFormation(myFormation, inventory, Rank.LIEUTENANT_GENERAL, (enemyFlag.x + 1) % BoardState.COLS, 2);
        }

        // 4. Impenetrable Flag: Far from player Spy/Officers
        int flagX = (enemySpy != null && enemySpy.x < 4) ? 8 : 0;
        placePieceInFormation(myFormation, inventory, Rank.FLAG, flagX, 0);
        // Escort for Flag
        placePieceInFormation(myFormation, inventory, Rank.PRIVATE, flagX, 1);
        placePieceInFormation(myFormation, inventory, Rank.PRIVATE, flagX == 0 ? 1 : 7, 0);

        // 5. General Utility & Defense
        placePieceInFormation(myFormation, inventory, Rank.SPY, (flagX == 0 ? 8 : 0), 2); // Secondary spy

        // 6. Fill remaining randomly
        Collections.shuffle(inventory);
        for (int r = 0; r < Constants.SETUP_ROWS; r++) {
            for (int c = 0; c < BoardState.COLS; c++) {
                if (myFormation[r][c] == null && !inventory.isEmpty()) {
                    myFormation[r][c] = inventory.remove(0);
                }
            }
        }

        // Finalize: Place pieces on board
        for (int r = 0; r < Constants.SETUP_ROWS; r++) {
            for (int c = 0; c < BoardState.COLS; c++) {
                if (myFormation[r][c] != null) {
                    board.placePiece(new Piece(myFormation[r][c], aiPlayer), new Point(c, r));
                }
            }
        }
    }

    private void placePieceInFormation(Rank[][] f, List<Rank> inv, Rank r, int x, int y) {
        if (inv.remove(r)) {
            if (f[y][x] == null) {
                f[y][x] = r;
            } else {
                // find nearby
                for (int dy = 0; dy < Constants.SETUP_ROWS; dy++) {
                    for (int dx = 0; dx < BoardState.COLS; dx++) {
                        int ny = (y + dy) % Constants.SETUP_ROWS;
                        int nx = (x + dx) % BoardState.COLS;
                        if (f[ny][nx] == null) {
                            f[ny][nx] = r;
                            return;
                        }
                    }
                }
            }
        }
    }

    private Point findHighOfficer(BoardState board, Player owner) {
        for (Rank r : new Rank[]{Rank.GENERAL, Rank.LIEUTENANT_GENERAL, Rank.MAJOR_GENERAL}) {
            Point p = findPiece(board, owner, r);
            if (p != null) return p;
        }
        return null;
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
        boolean marchMode,
        Point assaultLeader,
        Point stagingPoint,
        TurnDistanceMaps distanceMaps,
        int weakLaneColumn,
        int[] laneIntegrity,
        int bestTargetLane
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
                move, board, aiPlayer, enemy, ourFlag, threats, movingRank, targetRank, duelResult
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
        score += scoreFlagSpyShield(
            move, board, afterBoard, aiPlayer, enemy, movingRank, targetRank, duelResult, resultingPos,
            ourFlag, enemySpy, distanceMaps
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
        score += scoreTempoAndOpportunity(
            move, board, afterBoard, aiPlayer, enemy, movingRank, resultingPos, threats, ourFlag
        );
        score += scoreAntiOscillation(move, movingRank, threats, ourFlag);
        score += scoreObjectiveAlignment(
            move, board, afterBoard, aiPlayer, enemy, movingRank, targetRank, duelResult, resultingPos,
            ourFlag, enemyFlag, enemySpy, spyTarget, threats, marchMode, assaultLeader, stagingPoint
        );
        score += scoreDiversifiedExecution(move, movingRank, targetRank, duelResult, spyTarget);
        score += scoreFlagTrap(
            move, board, afterBoard, aiPlayer, enemyFlag, movingRank, targetRank, duelResult, resultingPos
        );
        score += scoreFlagEnvoy(
            move, board, afterBoard, aiPlayer, enemy, ourFlag, movingRank, resultingPos, marchMode, weakLaneColumn
        );
        score += scoreSpyOfficerSynergy(
            move, board, afterBoard, aiPlayer, enemy, movingRank, targetRank, duelResult, resultingPos
        );
        score += scoreLethalIntel(
            afterBoard, aiPlayer, enemy, movingRank, targetRank, duelResult, resultingPos
        );
        score += scoreBaiting(
            move, board, afterBoard, aiPlayer, enemy, movingRank, resultingPos, enemyFlag
        );
        score += scoreHvaProtection(
            move, board, afterBoard, aiPlayer, enemy, movingRank, targetRank, duelResult, resultingPos, assaultLeader
        );
        score += scoreTacticalBaiting(
            move, board, afterBoard, aiPlayer, enemy, movingRank, targetRank, duelResult, resultingPos
        );
        score += scoreLanePivot(
            move, board, afterBoard, aiPlayer, enemy, movingRank, resultingPos, laneIntegrity, bestTargetLane
        );

        int globalHvaPenalty = calculateGlobalHvaPenalty(afterBoard, aiPlayer, enemy, assaultLeader);
        double ruthlessness = calculateRuthlessnessMultiplier(board, aiPlayer, enemy);
        score -= (int) Math.round(globalHvaPenalty * ruthlessness);

        int riskPenalty = computeRiskPenalty(afterBoard, aiPlayer, enemy, movingRank, resultingPos);
        score -= riskPenalty;

        return score;
    }

    private int scoreFlagTrap(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Point enemyFlag,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult,
        Point resultingPos
    ) {
        if (enemyFlag == null || resultingPos == null) return 0;
        Player enemy = aiPlayer.opponent();

        Set<Point> beforeEscapes = getEnemyFlagSafeEscapes(board, aiPlayer, enemyFlag);
        int beforeCount = beforeEscapes.size();

        Point enemyFlagAfter = findPiece(afterBoard, enemy, Rank.FLAG);
        if (enemyFlagAfter == null) return 0;
        Set<Point> afterEscapes = getEnemyFlagSafeEscapes(afterBoard, aiPlayer, enemyFlagAfter);
        int afterCount = afterEscapes.size();

        int score = 0;
        if (afterCount == 0 && beforeCount > 0) {
            score += 220_000;
        } else if (afterCount < beforeCount) {
            score += (beforeCount - afterCount) * 48_000;
        } else if (afterCount > beforeCount) {
            score -= (afterCount - beforeCount) * 30_000;
        }

        if (beforeEscapes.contains(resultingPos)) {
            score += 35_000;
        }

        boolean distractingCapture = move.type() == MoveType.CHALLENGE
            && targetRank != null
            && targetRank != Rank.FLAG
            && duelResult == ChallengeResult.ATTACKER_WINS
            && beforeCount > 0
            && afterCount == beforeCount
            && manhattanDistance(move.to(), enemyFlag) <= 2;
        if (distractingCapture) {
            score -= 28_000;
        }

        if (movingRank == Rank.PRIVATE && beforeEscapes.size() == 1 && beforeEscapes.contains(resultingPos)) {
            score += 24_000;
        }

        return score;
    }

    private int scoreFlagEnvoy(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Point ourFlag,
        Rank movingRank,
        Point resultingPos,
        boolean marchMode,
        int weakLaneColumn
    ) {
        if (!marchMode || movingRank != Rank.FLAG || ourFlag == null || resultingPos == null) return 0;

        int score = 0;
        int targetRow = enemyBackRow(aiPlayer);
        int beforeSteps = Math.abs(targetRow - move.from().y);
        int afterSteps = Math.abs(targetRow - resultingPos.y);
        if (afterSteps < beforeSteps) {
            int proximity = Math.max(0, 7 - afterSteps);
            score += (1 << Math.min(8, proximity)) * 180;
        } else if (afterSteps > beforeSteps) {
            score -= 18_000;
        }

        if (weakLaneColumn >= 0 && resultingPos.x == weakLaneColumn) {
            score += 22_000;
        }

        if (hasEnvoyShield(afterBoard, aiPlayer, enemy, resultingPos)) {
            score += 18_000;
        } else {
            score -= 8_000;
        }
        return score;
    }

    private int scoreSpyOfficerSynergy(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult,
        Point resultingPos
    ) {
        Point topOfficer = findHighestEnemyOfficer(board, enemy);
        if (topOfficer == null || resultingPos == null) return 0;
        int score = 0;

        if (movingRank == Rank.SPY) {
            int before = shortestPathDistance(board, move.from(), topOfficer, aiPlayer, Rank.SPY, enemy);
            int after = shortestPathDistance(afterBoard, resultingPos, topOfficer, aiPlayer, Rank.SPY, enemy);
            if (before >= 0 && after >= 0 && after < before && after <= 2) {
                score += 20_000 + (2 - after) * 6_000;
            }
        } else if (movingRank.getValue() >= Rank.SERGEANT.getValue()
            && movingRank.getValue() <= Rank.COLONEL.getValue()) {
            Point ourSpy = findPiece(afterBoard, aiPlayer, Rank.SPY);
            if (ourSpy != null && manhattanDistance(ourSpy, topOfficer) <= 2) {
                int before = shortestPathDistance(board, move.from(), topOfficer, aiPlayer, movingRank, enemy);
                int after = shortestPathDistance(afterBoard, resultingPos, topOfficer, aiPlayer, movingRank, enemy);
                if (before >= 0 && after >= 0 && after < before) {
                    score += 11_000;
                }
            }
        }

        if (move.type() == MoveType.CHALLENGE
            && movingRank == Rank.SPY
            && targetRank != null
            && targetRank.isOfficer()
            && duelResult == ChallengeResult.ATTACKER_WINS) {
            score += 12_000;
        }

        return score;
    }

    private int scoreLethalIntel(
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult,
        Point resultingPos
    ) {
        if (targetRank == null || duelResult != ChallengeResult.ATTACKER_WINS || resultingPos == null) return 0;

        boolean lethalCombo = (movingRank == Rank.PRIVATE && targetRank == Rank.SPY)
            || (movingRank == Rank.SPY
                && (targetRank == Rank.GENERAL
                    || targetRank == Rank.GENERAL_OF_ARMY
                    || targetRank == Rank.LIEUTENANT_GENERAL));
        if (!lethalCombo) return 0;
        if (isImmediatelyRecaptured(afterBoard, resultingPos, aiPlayer, enemy, movingRank)) return -10_000;
        return LETHAL_INTEL_REWARD;
    }

    private int scoreBaiting(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Point resultingPos,
        Point enemyFlag
    ) {
        if (enemyFlag == null || resultingPos == null || !movingRank.isOfficer()) return 0;
        if (movingRank.getValue() < Rank.BRIGADIER_GENERAL.getValue()) return 0;

        Point guard = nearestEnemyGuard(board, enemy, enemyFlag);
        if (guard == null) return 0;

        int score = 0;
        if (isAdjacent(resultingPos, guard)
            && RulesEngine.resolveChallenge(rankAt(board, guard), movingRank) != ChallengeResult.ATTACKER_WINS) {
            score += 7_000;
            int beforeGap = bestAssassinPath(board, aiPlayer, enemy, enemyFlag);
            int afterGap = bestAssassinPath(afterBoard, aiPlayer, enemy, enemyFlag);
            if (beforeGap >= 0 && afterGap >= 0 && afterGap < beforeGap) {
                score += 9_000;
            }
        }
        return score;
    }

    private int scoreHvaProtection(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult,
        Point resultingPos,
        Point assaultLeader
    ) {
        if (!isHighValueAsset(movingRank)) return 0;
        List<Point> threats = getImmediateThreats(move.from(), board, aiPlayer, enemy);
        if (threats.isEmpty()) return 0;

        if (resultingPos == null) {
            return SUICIDE_PENALTY;
        }

        Point mainThreat = nearestPoint(move.from(), threats);
        int beforeDist = manhattanDistance(move.from(), mainThreat);
        int afterDist = manhattanDistance(resultingPos, mainThreat);
        int counterDist = distanceToNearestCounterer(board, aiPlayer, enemy, mainThreat);
        int score = 0;
        double retreatMultiplier = 1.0;
        if (movingRank == Rank.GENERAL_OF_ARMY
            && assaultLeader != null
            && move.from().equals(assaultLeader)) {
            retreatMultiplier = 0.45; // Vanguard accepts risk to keep pressure.
        }

        if (counterDist > 1) {
            if (afterDist > beforeDist) {
                score += (int) Math.round((30_000 + (afterDist - beforeDist) * 6_000) * retreatMultiplier);
            } else if (afterDist < beforeDist) {
                score -= (int) Math.round(20_000 * retreatMultiplier);
            }
        } else if (counterDist == 1) {
            if (afterDist >= beforeDist) {
                score += 10_000;
            }
            if (isThreatInCounterZone(afterBoard, aiPlayer, enemy, mainThreat)) {
                score += 14_000;
            }
        }
        return score;
    }

    private int scoreTacticalBaiting(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult,
        Point resultingPos
    ) {
        if (resultingPos == null || movingRank != Rank.SPY) return 0;
        List<Point> threats = getImmediateThreats(move.from(), board, aiPlayer, enemy);
        if (threats.isEmpty()) return 0;

        int score = 0;
        for (Point threat : threats) {
            Rank threatRank = rankAt(board, threat);
            if (threatRank == null || !threatRank.isOfficer()) continue;
            if (distanceToNearestFriendlyRank(afterBoard, aiPlayer, Rank.PRIVATE, threat) <= 1
                && manhattanDistance(resultingPos, threat) <= 2) {
                score += 18_000;
            }
        }

        if (move.type() == MoveType.CHALLENGE
            && targetRank != null
            && targetRank.isOfficer()
            && duelResult == ChallengeResult.ATTACKER_WINS) {
            score += 10_000;
        }

        return score;
    }

    private int scoreLanePivot(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Point resultingPos,
        int[] laneIntegrity,
        int bestTargetLane
    ) {
        if (resultingPos == null || laneIntegrity == null || bestTargetLane < 0) return 0;
        int score = 0;
        int fromLaneCost = laneIntegrity[Math.max(0, Math.min(BoardState.COLS - 1, move.from().x))];
        int toLaneCost = laneIntegrity[Math.max(0, Math.min(BoardState.COLS - 1, resultingPos.x))];
        score += (fromLaneCost - toLaneCost) * 320;

        boolean reshufflePressure = fromLaneCost - laneIntegrity[bestTargetLane] > 16;
        boolean lateral = move.to().y == move.from().y && move.to().x != move.from().x;
        if (reshufflePressure && lateral) {
            score += 8_000;
        }
        if (reshufflePressure && movingRank != Rank.FLAG && !lateral && move.to().x == move.from().x) {
            score -= 5_000;
            if (isHighValueAsset(movingRank) && isHvaThreatened(resultingPos, afterBoard, aiPlayer, enemy)) {
                score -= 14_000;
            }
        }
        return score;
    }

    private int calculateGlobalHvaPenalty(
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Point assaultLeader
    ) {
        int total = 0;
        int highestThreatened = 0;
        int threatenedCount = 0;

        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = afterBoard.getPieceAt(pos).orElse(null);
                if (p == null || p.getOwner() != aiPlayer || !isHighValueAsset(p.getRank())) continue;
                if (!isHvaThreatened(pos, afterBoard, aiPlayer, enemy)) continue;

                int penalty = effectiveRankValue(p.getRank()) * 12_000;
                if (p.getRank() == Rank.GENERAL_OF_ARMY
                    && assaultLeader != null
                    && pos.equals(assaultLeader)) {
                    penalty = (int) Math.round(penalty * 0.65);
                }
                total += penalty;
                threatenedCount++;
                highestThreatened = Math.max(highestThreatened, effectiveRankValue(p.getRank()));
            }
        }

        if (threatenedCount > 1 && highestThreatened > 0) {
            total += highestThreatened * 6_000;
        }
        return total;
    }

    private double calculateRuthlessnessMultiplier(BoardState board, Player aiPlayer, Player enemy) {
        Point ourFlag = findPiece(board, aiPlayer, Rank.FLAG);
        Point enemyFlag = findPiece(board, enemy, Rank.FLAG);

        if (enemyFlag != null) {
            for (int y = 0; y < BoardState.ROWS; y++) {
                for (int x = 0; x < BoardState.COLS; x++) {
                    Point pos = new Point(x, y);
                    Piece p = board.getPieceAt(pos).orElse(null);
                    if (p == null || p.getOwner() != aiPlayer || p.getRank() == Rank.FLAG) continue;
                    int dist = shortestPathDistance(board, pos, enemyFlag, aiPlayer, p.getRank(), enemy);
                    if (dist >= 0 && dist <= 2) return 0.1;
                }
            }
        }

        if (ourFlag != null) {
            int flagToBack = Math.abs(enemyBackRow(aiPlayer) - ourFlag.y);
            if (flagToBack <= 3) return 0.1;
        }

        int aiPieces = board.countPieces(aiPlayer);
        int enemyPieces = board.countPieces(enemy);
        if (aiPieces > enemyPieces + 5) return 0.3;

        if (enemyFlag != null) {
            int enemyToBack = Math.abs(enemyBackRow(enemy) - enemyFlag.y);
            if (enemyToBack <= 1) return 0.0;
        }

        return 1.0;
    }

    private int scoreFlagSpyShield(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult,
        Point resultingPos,
        Point ourFlag,
        Point enemySpy,
        TurnDistanceMaps distanceMaps
    ) {
        if (ourFlag == null || enemySpy == null) return 0;
        int score = 0;

        int spyPath = distanceFromMap(distanceMaps.enemySpyToOurFlag(), enemySpy);
        boolean spyAlert = spyPath >= 0 && spyPath <= 4;
        if (!spyAlert) return 0;

        int beforeFlagPrivates = countAdjacentRank(board, ourFlag, aiPlayer, Rank.PRIVATE);
        int afterFlagPrivates = countAdjacentRank(afterBoard, ourFlag, aiPlayer, Rank.PRIVATE);

        if (movingRank == Rank.PRIVATE && resultingPos != null && isAdjacent(resultingPos, ourFlag)) {
            score += 28_000;
        }

        if (beforeFlagPrivates > 0 && afterFlagPrivates < beforeFlagPrivates) {
            score -= 55_000;
        }
        if (afterFlagPrivates == 0) {
            score -= 80_000;
        } else if (afterFlagPrivates >= 2) {
            score += 8_000;
        }

        int beforeInterceptors = countPrivateInterceptors(board, aiPlayer, distanceMaps);
        int afterInterceptors = estimateAfterInterceptors(
            board, move, resultingPos, aiPlayer, movingRank, beforeInterceptors, distanceMaps
        );
        if (afterInterceptors > beforeInterceptors) {
            score += 18_000;
        } else if (afterInterceptors == 0) {
            score -= 25_000;
        }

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
        Player enemy,
        Point ourFlag,
        List<Point> threats,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult
    ) {
        if (duelResult == ChallengeResult.ATTACKER_WINS) {
            int targetVal = effectiveRankValue(targetRank);
            int score = targetVal * 100;
            
            // Universal Spy assassination bonus - Traitor doesn't let your spies live
            if (targetRank == Rank.SPY) {
                score += 85_000;
            }
            
            score += scoreEfficientBreacher(board, move, aiPlayer, movingRank, targetRank);
            return score;
        }

        if (duelResult == ChallengeResult.BOTH_ELIMINATED) {
            int targetVal = effectiveRankValue(targetRank);
            int movingVal = effectiveRankValue(movingRank);
            int trade = targetVal - movingVal;
            if (trade > 0) return trade * 50;
            int materialAdvantage = board.countPieces(aiPlayer) - board.countPieces(enemy);
            if (trade == 0 && materialAdvantage > 2) {
                return 800;
            }
            return -500;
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
        Rank committedRank = spyTarget != null ? rankAt(board, spyTarget) : null;

        if (move.type() == MoveType.CHALLENGE
            && targetRank != null
            && duelResult == ChallengeResult.ATTACKER_WINS
            && targetRank.isOfficer()) {
            score += 60_000 + targetRank.getValue() * 200;

            boolean isCommittedHit = spyTarget != null && move.to().equals(spyTarget);
            if (isCommittedHit) {
                score += 28_000;
            } else if (committedRank != null) {
                int valueGap = Math.max(0, committedRank.getValue() - targetRank.getValue());
                score -= 12_000 + valueGap * 5_000;
                int beforeCommitted = safeSpyDistance(board, move.from(), spyTarget, aiPlayer, enemy);
                if (beforeCommitted >= 0 && beforeCommitted <= SPY_LOCK_DISTANCE) {
                    score -= 45_000;
                }
            }
        }

        if (spyTarget != null && resultingPos != null) {
            int before = safeSpyDistance(board, move.from(), spyTarget, aiPlayer, enemy);
            int after = safeSpyDistance(afterBoard, resultingPos, spyTarget, aiPlayer, enemy);
            if (before >= 0 && after >= 0 && after < before) {
                score += 2_500 + (before - after) * 500;
            } else if (before >= 0 && after >= 0 && after > before) {
                score -= 12_000 + (after - before) * 3_000;
            } else if (before >= 0 && after < 0) {
                score -= 40_000;
            } else if (before >= 0 && after >= 0 && before <= SPY_LOCK_DISTANCE && after == before) {
                score -= 8_000;
            }
        }

        if (resultingPos != null && isAdjacentToEnemyPrivate(afterBoard, resultingPos, enemy)) {
            int exposurePenalty = 50_000;
            if (move.type() == MoveType.CHALLENGE
                && targetRank != null
                && targetRank.getValue() >= Rank.GENERAL.getValue()) {
                exposurePenalty = 15_000;
            }
            score -= exposurePenalty;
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
            if (beforeDist < 0 || afterDist < 0) return 0;
            int delta = beforeDist - afterDist;
            if (delta > 0) return delta * SPY_DIRECTION_REWARD;
            if (delta < 0) return delta * SPY_DIRECTION_PENALTY;
            return 0;
        } else if (movingRank == Rank.FLAG && marchMode) {
            beforeDist = weightedDistanceToBackRow(board, move.from(), aiPlayer, movingRank, enemy);
            afterDist = weightedDistanceToBackRow(afterBoard, resultingPos, aiPlayer, movingRank, enemy);
        } else if (enemyFlag != null) {
            beforeDist = weightedDistanceToTarget(board, move.from(), enemyFlag, aiPlayer, movingRank, enemy);
            afterDist = weightedDistanceToTarget(afterBoard, resultingPos, enemyFlag, aiPlayer, movingRank, enemy);
        } else {
            beforeDist = weightedDistanceToBackRow(board, move.from(), aiPlayer, movingRank, enemy);
            afterDist = weightedDistanceToBackRow(afterBoard, resultingPos, aiPlayer, movingRank, enemy);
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

    private int scoreTempoAndOpportunity(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Point resultingPos,
        List<Point> threats,
        Point ourFlag
    ) {
        if (movingRank == Rank.FLAG || resultingPos == null) return 0;

        int score = 0;
        int direction = forwardDirection(aiPlayer);
        int forwardDelta = (move.to().y - move.from().y) * direction;
        int ownBack = ownBackRow(aiPlayer);

        if (forwardDelta > 0) {
            score += 1_200;
        } else if (forwardDelta < 0) {
            score -= 1_800;
        } else if (movingRank != Rank.SPY) {
            score -= 250;
        }

        boolean defendingFlag = ourFlag != null
            && !threats.isEmpty()
            && (isAdjacent(move.from(), ourFlag) || isAdjacent(move.to(), ourFlag));

        if (move.from().y == ownBack && move.to().y == ownBack && !defendingFlag) {
            score -= 5_000;
        }
        if (move.from().y == ownBack && move.to().y != ownBack) {
            score += 7_000;
        }

        if (isInEnemyHalf(resultingPos, aiPlayer)) {
            score += 1_300;
        } else if (movingRank != Rank.SPY && !defendingFlag) {
            score -= 400;
        }

        if (resultingPos.x >= 3 && resultingPos.x <= 5) {
            score += 500;
        }

        int winningThreats = 0;
        int threatValue = 0;
        for (Point adj : getAdjacentPoints(resultingPos)) {
            Piece enemyPiece = afterBoard.getPieceAt(adj).orElse(null);
            if (enemyPiece == null || enemyPiece.getOwner() != enemy) continue;
            ChallengeResult ourAttack = RulesEngine.resolveChallenge(movingRank, enemyPiece.getRank());
            if (ourAttack == ChallengeResult.ATTACKER_WINS) {
                winningThreats++;
                threatValue += effectiveRankValue(enemyPiece.getRank());
            }
        }

        if (move.type() == MoveType.NORMAL && winningThreats > 0) {
            score += 2_500 + winningThreats * 1_000 + threatValue * 120;
        }

        int twoStepPressure = countWinningChallengesFrom(afterBoard, aiPlayer, enemy, resultingPos);
        if (move.type() == MoveType.NORMAL && twoStepPressure > 0) {
            score += twoStepPressure * 900;
        }

        return score;
    }

    private int scoreAntiOscillation(
        Move move,
        Rank movingRank,
        List<Point> threats,
        Point ourFlag
    ) {
        if (lastMoveFrom == null || lastMoveTo == null) return 0;
        boolean reversing = move.from().equals(lastMoveTo) && move.to().equals(lastMoveFrom);
        if (!reversing) return 0;

        boolean defensiveShuffle = ourFlag != null
            && !threats.isEmpty()
            && (isAdjacent(move.from(), ourFlag) || isAdjacent(move.to(), ourFlag));
        if (defensiveShuffle) return -3_000;
        if (movingRank == Rank.FLAG) return -40_000;
        return -28_000;
    }

    private int scoreObjectiveAlignment(
        Move move,
        BoardState board,
        BoardState afterBoard,
        Player aiPlayer,
        Player enemy,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult,
        Point resultingPos,
        Point ourFlag,
        Point enemyFlag,
        Point enemySpy,
        Point spyTarget,
        List<Point> threats,
        boolean marchMode,
        Point assaultLeader,
        Point stagingPoint
    ) {
        PieceObjective objective = deriveObjective(
            board, aiPlayer, enemy, move.from(), movingRank, ourFlag, enemyFlag, enemySpy, spyTarget,
            threats, marchMode, assaultLeader, stagingPoint
        );
        if (objective == null || objective.target() == null) return 0;

        int score = 0;
        if (resultingPos == null) {
            if (move.type() == MoveType.CHALLENGE
                && duelResult == ChallengeResult.ATTACKER_WINS
                && move.to().equals(objective.target())) {
                return objective.urgency() * 4_000;
            }
            return -objective.urgency() * 500;
        }

        int before = shortestPathDistance(board, move.from(), objective.target(), aiPlayer, movingRank, enemy);
        int after = shortestPathDistance(afterBoard, resultingPos, objective.target(), aiPlayer, movingRank, enemy);
        if (before >= 0 && after >= 0) {
            int delta = before - after;
            if (delta > 0) {
                score += objective.urgency() * 300 + delta * objective.urgency() * 120;
                if (objective.type() == ObjectiveType.ASSAULT_FLAG) {
                    if (after == 1) score += 85_000;
                    else if (after == 2) score += 45_000;
                    else if (after == 3) score += 20_000;
                    else score += 10_000;
                }
            } else if (delta < 0) {
                score += delta * objective.urgency() * 140;
                if (objective.type() == ObjectiveType.ASSAULT_FLAG) {
                    score -= 30_000;
                }
            }
        }

        if (enemyFlag != null
            && (objective.type() == ObjectiveType.ASSAULT_FLAG || objective.type() == ObjectiveType.BREACH_BLOCKER)) {
            int beforeFlag = shortestPathDistance(board, move.from(), enemyFlag, aiPlayer, movingRank, enemy);
            int afterFlag = shortestPathDistance(afterBoard, resultingPos, enemyFlag, aiPlayer, movingRank, enemy);
            if (beforeFlag >= 0 && afterFlag >= 0) {
                if (afterFlag < beforeFlag) {
                    if (afterFlag == 1) score += 85_000;
                    else if (afterFlag == 2) score += 45_000;
                    else if (afterFlag == 3) score += 20_000;
                    else score += 10_000;
                } else if (afterFlag > beforeFlag && beforeFlag <= 3) {
                    score -= 30_000;
                }
            }
        }

        if (resultingPos.equals(objective.target())) {
            score += objective.urgency() * 2_000;
        }

        if (objective.type() == ObjectiveType.SCREEN_OFFICER
            && movingRank == Rank.PRIVATE
            && isAdjacent(resultingPos, objective.target())) {
            score += 12_000;
        }

        if (objective.type() == ObjectiveType.STAGE_CHAIN) {
            int supports = countAdjacentFriendlies(afterBoard, resultingPos, aiPlayer);
            if (supports == 1 || supports == 2) {
                score += 6_000;
            }
        }

        if (objective.type() == ObjectiveType.BREACH_BLOCKER
            && move.type() == MoveType.CHALLENGE
            && targetRank != null
            && duelResult == ChallengeResult.ATTACKER_WINS) {
            int tVal = effectiveRankValue(targetRank);
            score += 9_000 + tVal * 300;
        }

        if (objective.type() == ObjectiveType.HUNT_OFFICER
            && move.type() == MoveType.CHALLENGE
            && targetRank != null
            && targetRank.isOfficer()
            && duelResult == ChallengeResult.ATTACKER_WINS) {
            score += 8_000;
        }

        return score;
    }

    private int scoreDiversifiedExecution(
        Move move,
        Rank movingRank,
        Rank targetRank,
        ChallengeResult duelResult,
        Point spyTarget
    ) {
        if (lastMoveTo == null) return 0;
        if (!move.from().equals(lastMoveTo)) return 0;

        boolean tacticalContinuation = move.type() == MoveType.CHALLENGE
            && duelResult == ChallengeResult.ATTACKER_WINS
            && targetRank != null
            && (targetRank.getValue() >= Rank.LIEUTENANT_COLONEL.getValue() || targetRank == Rank.FLAG);
        if (movingRank == Rank.SPY && spyTarget != null && move.to().equals(spyTarget)) {
            tacticalContinuation = true;
        }
        if (tacticalContinuation) return 0;

        if (movingRank == Rank.SPY) return -9_000;
        return -4_500;
    }

    private double[] extractRlFeatures(
        BoardState board,
        Move move,
        Player aiPlayer,
        Player enemy,
        Point ourFlag,
        Point enemyFlag,
        List<Point> threats,
        int heuristicScore
    ) {
        double[] f = new double[RL_FEATURE_COUNT];
        f[0] = 1.0; // bias
        f[1] = clamp(heuristicScore / 120_000.0, -2.0, 2.0);

        Piece mover = board.getPieceAt(move.from()).orElse(null);
        Rank moverRank = mover != null ? mover.getRank() : Rank.PRIVATE;
        Rank targetRank = move.type() == MoveType.CHALLENGE
            ? rankAt(board, move.to())
            : null;

        f[2] = move.type() == MoveType.CHALLENGE ? 1.0 : 0.0;
        f[3] = moverRank.getValue() / 14.0;
        f[4] = targetRank != null ? targetRank.getValue() / 14.0 : 0.0;
        f[5] = normalizeForwardDelta(move, aiPlayer);
        f[6] = enemyFlag != null ? clamp((7 - manhattanDistance(move.to(), enemyFlag)) / 7.0, 0.0, 1.0) : 0.0;
        f[7] = (ourFlag != null && isAdjacent(move.to(), ourFlag)) ? 1.0 : 0.0;
        f[8] = (threats != null && !threats.isEmpty()) ? 1.0 : 0.0;
        f[9] = move.to().x >= 3 && move.to().x <= 5 ? 1.0 : 0.0;
        return f;
    }

    private int evaluateBoardState(BoardState board, Player aiPlayer, Player enemy) {
        int score = 0;
        Point aiFlag = null;
        Point enemyFlag = null;

        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null) continue;

                int pieceValue = (p.getRank().getValue() + 1) * 100;
                if (p.getRank() == Rank.FLAG) pieceValue = 3_000;
                if (p.getRank() == Rank.SPY) pieceValue = 1_100;

                if (p.getOwner() == aiPlayer) {
                    score += pieceValue;
                    if (p.getRank() == Rank.FLAG) aiFlag = pos;
                } else if (p.getOwner() == enemy) {
                    score -= pieceValue;
                    if (p.getRank() == Rank.FLAG) enemyFlag = pos;
                }
            }
        }

        if (enemyFlag == null) score += 80_000;
        if (aiFlag == null) score -= 80_000;
        if (board.isFlagAtEnemyBackRow(aiPlayer)) score += 120_000;
        if (board.isFlagAtEnemyBackRow(enemy)) score -= 120_000;

        if (enemyFlag != null) {
            Point ourLeader = findAssaultLeader(board, aiPlayer, enemy, findPiece(board, enemy, Rank.SPY), enemyFlag);
            if (ourLeader != null) {
                score += (14 - Math.min(14, manhattanDistance(ourLeader, enemyFlag))) * 180;
            }
        }
        return score;
    }

    private double computeActionShapingReward(
        BoardState beforeBoard,
        BoardState afterBoard,
        Move move,
        Player aiPlayer,
        Player enemy,
        Point ourFlagBefore,
        Point enemyFlagBefore
    ) {
        Piece mover = beforeBoard.getPieceAt(move.from()).orElse(null);
        if (mover == null) return 0.0;

        double reward = 0.0;
        Rank moverRank = mover.getRank();
        Rank targetRank = move.type() == MoveType.CHALLENGE ? rankAt(beforeBoard, move.to()) : null;
        ChallengeResult result = targetRank != null
            ? RulesEngine.resolveChallenge(moverRank, targetRank)
            : null;

        if (move.type() == MoveType.CHALLENGE && result == ChallengeResult.ATTACKER_WINS) {
            reward += 0.06 + (targetRank.getValue() / 14.0) * 0.05;
        } else if (move.type() == MoveType.CHALLENGE && result == ChallengeResult.DEFENDER_WINS) {
            reward -= 0.07;
        }

        if (enemyFlagBefore != null) {
            int before = manhattanDistance(move.from(), enemyFlagBefore);
            int after = manhattanDistance(move.to(), enemyFlagBefore);
            if (after < before) reward += 0.015;
        }

        if (ourFlagBefore != null && moverRank == Rank.FLAG) {
            int direction = forwardDirection(aiPlayer);
            if ((move.to().y - move.from().y) * direction > 0) {
                reward += 0.025;
            }
        }

        Point resultingPos = resolveResultingPosition(move, result);
        if (resultingPos != null) {
            int pressure = countWinningChallengesFrom(afterBoard, aiPlayer, enemy, resultingPos);
            reward += Math.min(pressure, 2) * 0.01;
        }

        return reward;
    }

    private double normalizeForwardDelta(Move move, Player aiPlayer) {
        int delta = (move.to().y - move.from().y) * forwardDirection(aiPlayer);
        if (delta > 0) return 1.0;
        if (delta < 0) return -1.0;
        return 0.0;
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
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

            if (movingRank == Rank.SPY) {
                if (enemyPiece.getRank() == Rank.PRIVATE) {
                    penalty += 80_000;
                } else if (enemyPiece.getRank() == Rank.SPY) {
                    penalty += 6_000;
                }
                continue;
            }

            ChallengeResult enemyAttack = RulesEngine.resolveChallenge(enemyPiece.getRank(), movingRank);
            if (enemyAttack == ChallengeResult.ATTACKER_WINS) {
                int exposure = 2_500 + movingRank.getValue() * 220;
                if (!hasCounterCoverage(afterBoard, resultingPos, adj, aiPlayer, enemy)) {
                    exposure += 35_000;
                } else {
                    exposure -= 1_800;
                }
                penalty += Math.max(0, exposure);
                if (movingRank == Rank.GENERAL || movingRank == Rank.GENERAL_OF_ARMY) {
                    penalty += 8_000;
                }
            }
        }

        if (movingRank == Rank.FLAG && hasEnemyAdjacent(afterBoard, enemy, resultingPos)) {
            penalty += 50_000;
        }

        return penalty;
    }

    private boolean hasCounterCoverage(
        BoardState board,
        Point vulnerablePos,
        Point enemyAttackerPos,
        Player aiPlayer,
        Player enemy
    ) {
        Piece enemyAttacker = board.getPieceAt(enemyAttackerPos).orElse(null);
        if (enemyAttacker == null || enemyAttacker.getOwner() != enemy) return false;
        Rank enemyRank = enemyAttacker.getRank();

        for (Point adj : getAdjacentPoints(enemyAttackerPos)) {
            if (adj.equals(vulnerablePos)) continue;
            Piece friendly = board.getPieceAt(adj).orElse(null);
            if (friendly == null || friendly.getOwner() != aiPlayer) continue;
            if (RulesEngine.resolveChallenge(friendly.getRank(), enemyRank) == ChallengeResult.ATTACKER_WINS) {
                return true;
            }
        }
        return false;
    }

    private boolean isImmediatelyRecaptured(
        BoardState board,
        Point ourPos,
        Player aiPlayer,
        Player enemy,
        Rank ourRank
    ) {
        for (Point adj : getAdjacentPoints(ourPos)) {
            Piece enemyPiece = board.getPieceAt(adj).orElse(null);
            if (enemyPiece == null || enemyPiece.getOwner() != enemy) continue;
            if (RulesEngine.resolveChallenge(enemyPiece.getRank(), ourRank) == ChallengeResult.ATTACKER_WINS) {
                return true;
            }
        }
        return false;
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
        int weakLaneColumn = detectWeakLaneColumn(board, aiPlayer, enemy, ourFlag);

        int ourPieces = board.countPieces(aiPlayer);
        int enemyPieces = board.countPieces(enemy);
        if (ourPieces + 1 < enemyPieces && weakLaneColumn < 0) return false;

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

        return weakLaneColumn >= 0 || threats.size() <= 1 || (ourPieces - enemyPieces) >= 3;
    }

    private int detectWeakLaneColumn(BoardState board, Player aiPlayer, Player enemy, Point ourFlag) {
        if (ourFlag == null) return -1;
        Rank escortRank = strongestAdjacentEscortRank(board, aiPlayer, ourFlag);
        int bestCol = -1;
        int bestScore = Integer.MIN_VALUE;
        int startRow = ourFlag.y;
        int targetRow = enemyBackRow(aiPlayer);
        int direction = Integer.compare(targetRow, startRow);

        for (int col = 0; col < BoardState.COLS; col++) {
            int row = startRow + direction;
            int blockers = 0;
            int unsafe = 0;
            while (row >= 0 && row < BoardState.ROWS) {
                Piece p = board.getPieceAt(new Point(col, row)).orElse(null);
                if (p != null && p.getOwner() == enemy) {
                    if (p.getRank().getValue() > Rank.SERGEANT.getValue()) blockers++;
                    if (RulesEngine.resolveChallenge(escortRank, p.getRank()) != ChallengeResult.ATTACKER_WINS) {
                        unsafe++;
                    }
                }
                row += direction;
            }
            int laneScore = 100 - blockers * 20 - unsafe * 35 - Math.abs(col - ourFlag.x) * 6;
            if (laneScore > bestScore) {
                bestScore = laneScore;
                bestCol = col;
            }
        }
        return bestScore >= 40 ? bestCol : -1;
    }

    private Rank strongestAdjacentEscortRank(BoardState board, Player aiPlayer, Point ourFlag) {
        Rank best = Rank.PRIVATE;
        for (Point adj : getAdjacentPoints(ourFlag)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p == null || p.getOwner() != aiPlayer || p.getRank() == Rank.FLAG) continue;
            if (p.getRank().getValue() > best.getValue()) {
                best = p.getRank();
            }
        }
        return best;
    }

    private boolean hasEnvoyShield(BoardState board, Player aiPlayer, Player enemy, Point flagPos) {
        Point nearestThreat = nearestEnemyThreat(board, enemy, flagPos);
        if (nearestThreat == null) return true;
        Rank threatRank = rankAt(board, nearestThreat);
        if (threatRank == null) return false;

        for (Point adj : getAdjacentPoints(flagPos)) {
            Piece escort = board.getPieceAt(adj).orElse(null);
            if (escort == null || escort.getOwner() != aiPlayer || escort.getRank() == Rank.FLAG) continue;
            if (RulesEngine.resolveChallenge(escort.getRank(), threatRank) == ChallengeResult.ATTACKER_WINS) {
                return true;
            }
        }
        return false;
    }

    private Point nearestEnemyThreat(BoardState board, Player enemy, Point center) {
        Point best = null;
        int bestDist = Integer.MAX_VALUE;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point p = new Point(x, y);
                Piece piece = board.getPieceAt(p).orElse(null);
                if (piece == null || piece.getOwner() != enemy) continue;
                int dist = manhattanDistance(p, center);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = p;
                }
            }
        }
        return best;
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

    private Point resolveSpyTarget(BoardState board, Player aiPlayer, Player enemy, Point spyPos) {
        if (spyPos == null) {
            committedSpyTarget = null;
            return null;
        }

        Point bestTarget = findBestSpyHuntTarget(board, aiPlayer, enemy, spyPos);
        Point lockedTarget = committedSpyTarget;

        if (!isOfficerTarget(board, lockedTarget, enemy)
            || safeSpyDistance(board, spyPos, lockedTarget, aiPlayer, enemy) < 0) {
            lockedTarget = null;
        }

        if (lockedTarget == null) {
            committedSpyTarget = bestTarget;
            return committedSpyTarget;
        }

        Rank lockedRank = rankAt(board, lockedTarget);
        int lockedDistance = safeSpyDistance(board, spyPos, lockedTarget, aiPlayer, enemy);
        if (bestTarget == null) {
            committedSpyTarget = lockedTarget;
            return committedSpyTarget;
        }

        Rank bestRank = rankAt(board, bestTarget);
        int bestDistance = safeSpyDistance(board, spyPos, bestTarget, aiPlayer, enemy);
        boolean nearLocked = lockedDistance >= 0 && lockedDistance <= SPY_LOCK_DISTANCE;
        boolean lockedStillTopTier = bestRank.getValue() <= lockedRank.getValue() + 1;
        boolean bestIsMuchBetter = bestRank.getValue() >= lockedRank.getValue() + 2
            && (bestDistance >= 0 && (lockedDistance < 0 || bestDistance <= lockedDistance + 1));

        if (nearLocked || (lockedStillTopTier && !bestIsMuchBetter)) {
            committedSpyTarget = lockedTarget;
            return committedSpyTarget;
        }

        committedSpyTarget = bestTarget;
        return committedSpyTarget;
    }

    private PieceObjective deriveObjective(
        BoardState board,
        Player aiPlayer,
        Player enemy,
        Point from,
        Rank rank,
        Point ourFlag,
        Point enemyFlag,
        Point enemySpy,
        Point spyTarget,
        List<Point> threats,
        boolean marchMode,
        Point assaultLeader,
        Point stagingPoint
    ) {
        if (rank == Rank.FLAG) {
            if (marchMode && enemyFlag != null) {
                return new PieceObjective(ObjectiveType.ASSAULT_FLAG, enemyFlag, 12);
            }
            return new PieceObjective(ObjectiveType.HOLD_GUARD, ourFlag, 10);
        }

        if (rank == Rank.SPY && spyTarget != null) {
            return new PieceObjective(ObjectiveType.HUNT_OFFICER, spyTarget, 15);
        }
        if (rank == Rank.SPY && ourFlag != null) {
            return new PieceObjective(ObjectiveType.HOLD_GUARD, ourFlag, 8);
        }

        Point nearestThreat = nearestThreatToFlag(threats, ourFlag);
        if (nearestThreat != null) {
            Rank threatRank = rankAt(board, nearestThreat);
            if (threatRank != null
                && RulesEngine.resolveChallenge(rank, threatRank) == ChallengeResult.ATTACKER_WINS
                && ourFlag != null
                && manhattanDistance(from, ourFlag) <= THREAT_RADIUS + 1) {
                return new PieceObjective(ObjectiveType.INTERCEPT_THREAT, nearestThreat, 13);
            }
        }

        if (rank == Rank.PRIVATE) {
            Point vulnerableOfficer = findVulnerableOfficer(board, aiPlayer, enemySpy);
            if (vulnerableOfficer != null) {
                return new PieceObjective(ObjectiveType.SCREEN_OFFICER, vulnerableOfficer, 11);
            }
            if (assaultLeader != null) {
                return new PieceObjective(ObjectiveType.STAGE_CHAIN, assaultLeader, 9);
            }
        }

        if (rank.isOfficer()) {
            Point breachTarget = findBreachTarget(board, aiPlayer, enemy, rank, enemyFlag);
            if (breachTarget != null) {
                return new PieceObjective(ObjectiveType.BREACH_BLOCKER, breachTarget, 12);
            }
            Point choke = findFlagChokePoint(board, aiPlayer, enemy, enemyFlag, from);
            if (choke != null) {
                return new PieceObjective(ObjectiveType.ASSAULT_FLAG, choke, 14);
            }
            if (stagingPoint != null) {
                return new PieceObjective(ObjectiveType.STAGE_CHAIN, stagingPoint, 10);
            }
        }

        if (enemyFlag != null) {
            int distToFlag = shortestPathDistance(board, from, enemyFlag, aiPlayer, rank, enemy);
            int urgency = (distToFlag >= 0 && distToFlag <= 4) ? 15 : 8;
            Point choke = findFlagChokePoint(board, aiPlayer, enemy, enemyFlag, from);
            return new PieceObjective(ObjectiveType.ASSAULT_FLAG, choke != null ? choke : enemyFlag, urgency);
        }
        return null;
    }

    private Point findBestSpyHuntTarget(BoardState board, Player aiPlayer, Player enemy, Point spyPos) {
        Point best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null || p.getOwner() != enemy) continue;
                Rank rank = p.getRank();
                if (!rank.isOfficer()) continue;

                int distance = safeSpyDistance(board, spyPos, pos, aiPlayer, enemy);
                if (distance < 0) continue;

                int score = rank.getValue() * 1_000 - distance * 80;
                if (committedSpyTarget != null && committedSpyTarget.equals(pos)) {
                    score += 400;
                }

                if (score > bestScore) {
                    bestScore = score;
                    best = pos;
                }
            }
        }
        if (best == null) {
            Point enemyFlag = findPiece(board, enemy, Rank.FLAG);
            if (enemyFlag != null && safeSpyDistance(board, spyPos, enemyFlag, aiPlayer, enemy) >= 0) {
                return enemyFlag;
            }
        }
        return best;
    }

    private Point findHighestEnemyOfficer(BoardState board, Player enemy) {
        Point best = null;
        int bestValue = -1;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null || p.getOwner() != enemy) continue;
                if (!p.getRank().isOfficer()) continue;
                if (p.getRank().getValue() > bestValue) {
                    bestValue = p.getRank().getValue();
                    best = pos;
                }
            }
        }
        return best;
    }

    private Point findAssaultLeader(
        BoardState board, Player aiPlayer, Player enemy, Point enemySpy, Point enemyFlag
    ) {
        Point best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece piece = board.getPieceAt(pos).orElse(null);
                if (piece == null || piece.getOwner() != aiPlayer) continue;
                Rank rank = piece.getRank();
                if (!rank.isOfficer()) continue;

                int score = rank.getValue() * 500;
                if (enemyFlag != null) {
                    int path = shortestPathDistance(board, pos, enemyFlag, aiPlayer, rank, enemy);
                    if (path >= 0) score -= path * 120;
                }
                if (enemySpy != null && isAdjacent(pos, enemySpy)) {
                    score -= 20_000;
                }
                if (hasAdjacentRank(board, pos, aiPlayer, Rank.PRIVATE)) {
                    score += 4_000;
                }
                if (score > bestScore) {
                    bestScore = score;
                    best = pos;
                }
            }
        }
        return best;
    }

    private Point nearestEnemyGuard(BoardState board, Player enemy, Point enemyFlag) {
        Point best = null;
        int bestValue = Integer.MAX_VALUE;
        for (Point adj : getAdjacentPoints(enemyFlag)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p == null || p.getOwner() != enemy || p.getRank() == Rank.FLAG) continue;
            int value = effectiveRankValue(p.getRank());
            if (value < bestValue) {
                bestValue = value;
                best = adj;
            }
        }
        return best;
    }

    private int bestAssassinPath(BoardState board, Player aiPlayer, Player enemy, Point enemyFlag) {
        int best = Integer.MAX_VALUE;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null || p.getOwner() != aiPlayer) continue;
                Rank r = p.getRank();
                if (r != Rank.SPY && r != Rank.PRIVATE && !r.isOfficer()) continue;
                int dist = shortestPathDistance(board, pos, enemyFlag, aiPlayer, r, enemy);
                if (dist >= 0) {
                    best = Math.min(best, dist);
                }
            }
        }
        return best == Integer.MAX_VALUE ? -1 : best;
    }

    private Point findStagingPoint(
        BoardState board, Player aiPlayer, Point assaultLeader, Point enemyFlag
    ) {
        if (assaultLeader != null) {
            int backward = -forwardDirection(aiPlayer);
            Point behind = new Point(assaultLeader.x, assaultLeader.y + backward);
            if (isInsideBoard(behind) && board.getPieceAt(behind).isEmpty()) {
                return behind;
            }
            for (Point adj : getAdjacentPoints(assaultLeader)) {
                if (board.getPieceAt(adj).isEmpty()) {
                    return adj;
                }
            }
        }
        if (enemyFlag != null) {
            int midpoint = BoardState.ROWS / 2;
            int y = aiPlayer == Player.PLAYER_ONE ? midpoint + 1 : midpoint - 1;
            y = Math.max(0, Math.min(BoardState.ROWS - 1, y));
            return new Point(enemyFlag.x, y);
        }
        return null;
    }

    private Point nearestThreatToFlag(List<Point> threats, Point ourFlag) {
        if (ourFlag == null || threats == null || threats.isEmpty()) return null;
        Point best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Point threat : threats) {
            int dist = manhattanDistance(threat, ourFlag);
            if (dist < bestDist) {
                bestDist = dist;
                best = threat;
            }
        }
        return best;
    }

    private Point findVulnerableOfficer(BoardState board, Player aiPlayer, Point enemySpy) {
        if (enemySpy == null) return null;
        Point best = null;
        int bestValue = -1;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null || p.getOwner() != aiPlayer) continue;
                Rank rank = p.getRank();
                if (!rank.isOfficer()) continue;
                if (!isAdjacent(pos, enemySpy)) continue;
                if (hasAdjacentRank(board, pos, aiPlayer, Rank.PRIVATE)) continue;
                if (rank.getValue() > bestValue) {
                    bestValue = rank.getValue();
                    best = pos;
                }
            }
        }
        return best;
    }

    private Point findBreachTarget(
        BoardState board, Player aiPlayer, Player enemy, Rank attackerRank, Point enemyFlag
    ) {
        Point best = null;
        int bestScore = Integer.MIN_VALUE;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece enemyPiece = board.getPieceAt(pos).orElse(null);
                if (enemyPiece == null || enemyPiece.getOwner() != enemy) continue;
                Rank enemyRank = enemyPiece.getRank();
                if (RulesEngine.resolveChallenge(attackerRank, enemyRank) != ChallengeResult.ATTACKER_WINS) continue;

                int enemyVal = effectiveRankValue(enemyRank);
                int score = enemyVal * 400;
                if (enemyFlag != null) {
                    score -= manhattanDistance(pos, enemyFlag) * 60;
                }
                if (score > bestScore) {
                    bestScore = score;
                    best = pos;
                }
            }
        }
        return best;
    }

    private Point findFlagChokePoint(
        BoardState board,
        Player aiPlayer,
        Player enemy,
        Point enemyFlag,
        Point from
    ) {
        if (enemyFlag == null || from == null) return null;
        Set<Point> escapes = getEnemyFlagSafeEscapes(board, aiPlayer, enemyFlag);
        if (escapes.isEmpty()) return null;
        Rank moverRank = rankAt(board, from);
        if (moverRank == null) return null;

        Point best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Point escape : escapes) {
            int dist = shortestPathDistance(board, from, escape, aiPlayer, moverRank, enemy);
            if (dist >= 0 && dist < bestDist) {
                bestDist = dist;
                best = escape;
            }
        }
        return best;
    }

    private boolean isOfficerTarget(BoardState board, Point target, Player enemy) {
        if (target == null) return false;
        Piece p = board.getPieceAt(target).orElse(null);
        return p != null && p.getOwner() == enemy && p.getRank().isOfficer();
    }

    private Rank rankAt(BoardState board, Point pos) {
        Piece p = board.getPieceAt(pos).orElse(null);
        return p != null ? p.getRank() : null;
    }

    private int effectiveRankValue(Rank rank) {
        if (rank == null) return 0;
        return rank == Rank.SPY ? 12 : rank.getValue();
    }

    private boolean isInsideBoard(Point p) {
        return p.x >= 0 && p.x < BoardState.COLS && p.y >= 0 && p.y < BoardState.ROWS;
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

    private int weightedDistanceToTarget(
        BoardState board,
        Point start,
        Point goal,
        Player mover,
        Rank moverRank,
        Player opponent
    ) {
        if (start.equals(goal)) return 0;
        int[][] dist = initDistanceGrid();
        for (int y = 0; y < BoardState.ROWS; y++) {
            Arrays.fill(dist[y], Integer.MAX_VALUE);
        }

        PriorityQueue<PathNode> open = new PriorityQueue<>(Comparator.comparingInt(PathNode::priority));
        dist[start.y][start.x] = 0;
        open.add(new PathNode(start, 0, manhattanDistance(start, goal)));

        while (!open.isEmpty()) {
            PathNode current = open.poll();
            Point pos = current.point();
            if (current.cost() > dist[pos.y][pos.x]) continue;
            if (pos.equals(goal)) return current.cost();

            for (Point next : getAdjacentPoints(pos)) {
                if (!isPassableFor(board, next, mover, moverRank, opponent)) continue;
                int step = 1 + threatWeight(board, next, mover, moverRank, opponent);
                int nextCost = current.cost() + step;
                if (nextCost < dist[next.y][next.x]) {
                    dist[next.y][next.x] = nextCost;
                    int priority = nextCost + manhattanDistance(next, goal);
                    open.add(new PathNode(next, nextCost, priority));
                }
            }
        }
        return -1;
    }

    private int weightedDistanceToBackRow(
        BoardState board,
        Point start,
        Player mover,
        Rank moverRank,
        Player opponent
    ) {
        int targetRow = enemyBackRow(mover);
        if (start.y == targetRow) return 0;
        int best = Integer.MAX_VALUE;
        for (int x = 0; x < BoardState.COLS; x++) {
            Point goal = new Point(x, targetRow);
            int dist = weightedDistanceToTarget(board, start, goal, mover, moverRank, opponent);
            if (dist >= 0) best = Math.min(best, dist);
        }
        return best == Integer.MAX_VALUE ? -1 : best;
    }

    private int threatWeight(BoardState board, Point cell, Player mover, Rank moverRank, Player opponent) {
        int weight = 0;
        for (Point adj : getAdjacentPoints(cell)) {
            Piece enemy = board.getPieceAt(adj).orElse(null);
            if (enemy == null || enemy.getOwner() != opponent) continue;
            if (RulesEngine.resolveChallenge(enemy.getRank(), moverRank) == ChallengeResult.ATTACKER_WINS) {
                weight += Math.max(1, effectiveRankValue(enemy.getRank()) / 2);
            }
        }
        return weight;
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

    private Set<Point> getEnemyFlagSafeEscapes(
        BoardState board,
        Player aiPlayer,
        Point enemyFlag
    ) {
        Set<Point> escapes = new HashSet<>();
        for (Point adj : getAdjacentPoints(enemyFlag)) {
            if (board.getPieceAt(adj).isPresent()) continue;
            if (isCellUnderAiCaptureControl(board, adj, aiPlayer, enemyFlag)) continue;
            escapes.add(adj);
        }
        return escapes;
    }

    private boolean isCellUnderAiCaptureControl(
        BoardState board,
        Point cell,
        Player aiPlayer,
        Point enemyFlagPos
    ) {
        for (Point adj : getAdjacentPoints(cell)) {
            if (enemyFlagPos != null && adj.equals(enemyFlagPos)) continue;
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == aiPlayer) {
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

    private int countAdjacentRank(BoardState board, Point pos, Player owner, Rank rank) {
        int count = 0;
        for (Point adj : getAdjacentPoints(pos)) {
            Piece p = board.getPieceAt(adj).orElse(null);
            if (p != null && p.getOwner() == owner && p.getRank() == rank) {
                count++;
            }
        }
        return count;
    }

    private boolean isHighValueAsset(Rank rank) {
        return rank == Rank.SPY || rank == Rank.GENERAL_OF_ARMY;
    }

    private List<Point> getImmediateThreats(Point p, BoardState board, Player aiPlayer, Player enemy) {
        Rank targetRank = rankAt(board, p);
        if (targetRank == null) return List.of();
        List<Point> threats = new ArrayList<>();

        int minX = Math.max(0, p.x - 2);
        int maxX = Math.min(BoardState.COLS - 1, p.x + 2);
        int minY = Math.max(0, p.y - 2);
        int maxY = Math.min(BoardState.ROWS - 1, p.y + 2);

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                Point enemyPos = new Point(x, y);
                Piece enemyPiece = board.getPieceAt(enemyPos).orElse(null);
                if (enemyPiece == null || enemyPiece.getOwner() != enemy) continue;
                if (RulesEngine.resolveChallenge(enemyPiece.getRank(), targetRank) != ChallengeResult.ATTACKER_WINS) {
                    continue;
                }
                int dist = manhattanDistance(enemyPos, p);
                if (dist <= 1) {
                    threats.add(enemyPos);
                    continue;
                }
                if (dist == 2) {
                    for (Point mid : getAdjacentPoints(enemyPos)) {
                        if (mid.equals(p)) continue;
                        if (manhattanDistance(mid, p) == 1 && board.getPieceAt(mid).isEmpty()) {
                            threats.add(enemyPos);
                            break;
                        }
                    }
                }
            }
        }
        return threats;
    }

    private boolean isHvaThreatened(Point position, BoardState board, Player aiPlayer, Player enemy) {
        Rank r = rankAt(board, position);
        if (!isHighValueAsset(r)) return false;
        return !getImmediateThreats(position, board, aiPlayer, enemy).isEmpty();
    }

    private int distanceToNearestCounterer(BoardState board, Player aiPlayer, Player enemy, Point threatPos) {
        Rank threatRank = rankAt(board, threatPos);
        if (threatRank == null) return Integer.MAX_VALUE;
        int best = Integer.MAX_VALUE;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece piece = board.getPieceAt(pos).orElse(null);
                if (piece == null || piece.getOwner() != aiPlayer) continue;
                if (RulesEngine.resolveChallenge(piece.getRank(), threatRank) != ChallengeResult.ATTACKER_WINS) {
                    continue;
                }
                int dist = shortestPathDistance(board, pos, threatPos, aiPlayer, piece.getRank(), enemy);
                if (dist >= 0) best = Math.min(best, dist);
            }
        }
        return best;
    }

    private boolean isThreatInCounterZone(BoardState board, Player aiPlayer, Player enemy, Point threatPos) {
        Rank threatRank = rankAt(board, threatPos);
        if (threatRank == null) return false;
        for (Point adj : getAdjacentPoints(threatPos)) {
            Piece friendly = board.getPieceAt(adj).orElse(null);
            if (friendly == null || friendly.getOwner() != aiPlayer) continue;
            if (RulesEngine.resolveChallenge(friendly.getRank(), threatRank) == ChallengeResult.ATTACKER_WINS) {
                return true;
            }
        }
        return false;
    }

    private int distanceToNearestFriendlyRank(BoardState board, Player owner, Rank rank, Point target) {
        int best = Integer.MAX_VALUE;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point p = new Point(x, y);
                Piece piece = board.getPieceAt(p).orElse(null);
                if (piece == null || piece.getOwner() != owner || piece.getRank() != rank) continue;
                best = Math.min(best, manhattanDistance(p, target));
            }
        }
        return best;
    }

    private Point nearestPoint(Point from, List<Point> points) {
        Point best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Point p : points) {
            int d = manhattanDistance(from, p);
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best != null ? best : from;
    }

    private int evaluateLaneVulnerability(BoardState board, Player aiPlayer, Player enemy, int col) {
        int enemyPower = 0;
        int breakthrough = 0;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = Math.max(0, col - 1); x <= Math.min(BoardState.COLS - 1, col + 1); x++) {
                Piece p = board.getPieceAt(new Point(x, y)).orElse(null);
                if (p == null) continue;
                int val = effectiveRankValue(p.getRank());
                if (p.getOwner() == enemy) {
                    enemyPower += (x == col ? val * 2 : val);
                } else if (p.getOwner() == aiPlayer) {
                    breakthrough += (x == col ? val * 2 : val);
                }
            }
        }
        return enemyPower - breakthrough;
    }

    private int[] buildLaneIntegrityMap(BoardState board, Player aiPlayer, Player enemy) {
        int[] map = new int[BoardState.COLS];
        for (int col = 0; col < BoardState.COLS; col++) {
            map[col] = evaluateLaneVulnerability(board, aiPlayer, enemy, col);
        }
        return map;
    }

    private int bestLaneIndex(int[] laneIntegrity) {
        if (laneIntegrity == null || laneIntegrity.length == 0) return -1;
        int bestIdx = 0;
        int bestVal = laneIntegrity[0];
        for (int i = 1; i < laneIntegrity.length; i++) {
            if (laneIntegrity[i] < bestVal) {
                bestVal = laneIntegrity[i];
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    private TurnDistanceMaps buildTurnDistanceMaps(
        BoardState board, Player aiPlayer, Player enemy, Point ourFlag, Point enemySpy
    ) {
        int[][] aiPrivateToEnemySpy = enemySpy != null
            ? calculateDistanceMap(board, List.of(enemySpy), aiPlayer, Rank.PRIVATE, enemy)
            : null;

        int[][] aiPrivateToFlagGuard = null;
        if (ourFlag != null) {
            List<Point> guardRing = getAdjacentPoints(ourFlag);
            aiPrivateToFlagGuard = calculateDistanceMap(board, guardRing, aiPlayer, Rank.PRIVATE, enemy);
        }

        int[][] enemySpyToOurFlag = ourFlag != null
            ? calculateDistanceMap(board, List.of(ourFlag), enemy, Rank.SPY, aiPlayer)
            : null;

        return new TurnDistanceMaps(aiPrivateToEnemySpy, aiPrivateToFlagGuard, enemySpyToOurFlag);
    }

    private int[][] calculateDistanceMap(
        BoardState board,
        Collection<Point> targets,
        Player mover,
        Rank moverRank,
        Player opponent
    ) {
        int[][] dist = initDistanceGrid();
        ArrayDeque<Point> queue = new ArrayDeque<>();

        for (Point target : targets) {
            if (!isInsideBoard(target)) continue;
            if (dist[target.y][target.x] != 0) {
                dist[target.y][target.x] = 0;
                queue.add(new Point(target));
            }
        }

        while (!queue.isEmpty()) {
            Point current = queue.poll();
            for (Point previous : getAdjacentPoints(current)) {
                if (dist[previous.y][previous.x] != -1) continue;
                if (!canStep(board, previous, current, mover, moverRank, opponent)) continue;
                dist[previous.y][previous.x] = dist[current.y][current.x] + 1;
                queue.add(previous);
            }
        }

        return dist;
    }

    private boolean canStep(
        BoardState board,
        Point from,
        Point to,
        Player mover,
        Rank moverRank,
        Player opponent
    ) {
        Piece dest = board.getPieceAt(to).orElse(null);
        if (dest == null) return true;
        if (dest.getOwner() == mover) return false;
        if (dest.getOwner() != opponent) return false;
        return RulesEngine.resolveChallenge(moverRank, dest.getRank()) == ChallengeResult.ATTACKER_WINS;
    }

    private int distanceFromMap(int[][] map, Point pos) {
        if (map == null || pos == null || !isInsideBoard(pos)) return -1;
        return map[pos.y][pos.x];
    }

    private int countPrivateInterceptors(
        BoardState board,
        Player aiPlayer,
        TurnDistanceMaps distanceMaps
    ) {
        int[][] toSpy = distanceMaps.aiPrivateToEnemySpy();
        int[][] toFlagGuard = distanceMaps.aiPrivateToFlagGuard();
        if (toSpy == null || toFlagGuard == null) return 0;

        int count = 0;
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                Piece p = board.getPieceAt(pos).orElse(null);
                if (p == null || p.getOwner() != aiPlayer || p.getRank() != Rank.PRIVATE) continue;
                int toSpyDist = distanceFromMap(toSpy, pos);
                int toFlagDist = distanceFromMap(toFlagGuard, pos);
                if (toSpyDist >= 0 && toFlagDist >= 0 && toSpyDist <= 2 && toFlagDist <= 3) {
                    count++;
                }
            }
        }
        return count;
    }

    private int estimateAfterInterceptors(
        BoardState board,
        Move move,
        Point resultingPos,
        Player aiPlayer,
        Rank movingRank,
        int beforeInterceptors,
        TurnDistanceMaps distanceMaps
    ) {
        if (movingRank != Rank.PRIVATE) return beforeInterceptors;

        Piece movingPiece = board.getPieceAt(move.from()).orElse(null);
        if (movingPiece == null || movingPiece.getOwner() != aiPlayer) return beforeInterceptors;

        int[][] toSpy = distanceMaps.aiPrivateToEnemySpy();
        int[][] toFlagGuard = distanceMaps.aiPrivateToFlagGuard();
        if (toSpy == null || toFlagGuard == null) return beforeInterceptors;

        boolean before = isInterceptorCell(move.from(), toSpy, toFlagGuard);
        boolean after = resultingPos != null && isInterceptorCell(resultingPos, toSpy, toFlagGuard);
        int delta = (after ? 1 : 0) - (before ? 1 : 0);
        return Math.max(0, beforeInterceptors + delta);
    }

    private boolean isInterceptorCell(Point pos, int[][] toSpy, int[][] toFlagGuard) {
        int toSpyDist = distanceFromMap(toSpy, pos);
        int toFlagDist = distanceFromMap(toFlagGuard, pos);
        return toSpyDist >= 0 && toFlagDist >= 0 && toSpyDist <= 2 && toFlagDist <= 3;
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

    private int ownBackRow(Player player) {
        return player == Player.PLAYER_ONE ? BoardState.ROWS - 1 : 0;
    }

    private boolean isInEnemyHalf(Point pos, Player aiPlayer) {
        int midpoint = BoardState.ROWS / 2;
        return aiPlayer == Player.PLAYER_ONE ? pos.y < midpoint : pos.y >= midpoint;
    }

    private int countWinningChallengesFrom(
        BoardState board, Player aiPlayer, Player enemy, Point from
    ) {
        Piece ourPiece = board.getPieceAt(from).orElse(null);
        if (ourPiece == null || ourPiece.getOwner() != aiPlayer) return 0;
        int wins = 0;
        for (Point adj : getAdjacentPoints(from)) {
            Piece enemyPiece = board.getPieceAt(adj).orElse(null);
            if (enemyPiece == null || enemyPiece.getOwner() != enemy) continue;
            ChallengeResult result = RulesEngine.resolveChallenge(ourPiece.getRank(), enemyPiece.getRank());
            if (result == ChallengeResult.ATTACKER_WINS) {
                wins++;
            }
        }
        return wins;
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
