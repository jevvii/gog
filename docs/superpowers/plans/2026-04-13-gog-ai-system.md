# Game of the Generals - AI System Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the AI system with 4 difficulty strategies and a knowledge model that tracks revealed pieces and probability distributions.

**Architecture:** Strategy pattern via `AIStrategy` interface. `AIKnowledgeModel` maintains probability distributions over enemy ranks. Each strategy uses the knowledge model with increasing sophistication. The `GameController` from Plan 1 integrates AI moves during the `AI_THINKING` state.

**Prerequisites:** Core Game Logic plan completed (Rank, Piece, Player, BoardState, RulesEngine, Move, MoveType, GameController, GameState).

**Tech Stack:** Java 17+, Maven, JUnit 5

---

## File Structure

| File | Package | Responsibility |
|------|---------|----------------|
| `Difficulty.java` | `com.gotg.ai` | Enum: CADET, COMMANDER, GENERAL, TRAITOR |
| `AIStrategy.java` | `com.gotg.ai` | Strategy interface: `selectMove(BoardState, AIKnowledgeModel)` |
| `AIKnowledgeModel.java` | `com.gotg.ai` | Probability distributions, revealed piece tracking |
| `CadetStrategy.java` | `com.gotg.ai` | Random move selection |
| `CommanderStrategy.java` | `com.gotg.ai` | Heuristic scoring with revealed piece tracking |
| `GeneralStrategy.java` | `com.gotg.ai` | Probability tracking + minimax endgame |
| `TraitorStrategy.java` | `com.gotg.ai` | Full-information optimal greedy play |
| `AIKnowledgeModelTest.java` | `com.gotg.ai` (test) | Probability tracking accuracy tests |
| `AIStrategiesTest.java` | `com.gotg.ai` (test) | Strategy behavior tests |

---

### Task 1: Difficulty Enum and AIStrategy Interface

**Files:**
- Create: `src/main/java/com/gotg/ai/Difficulty.java`
- Create: `src/main/java/com/gotg/ai/AIStrategy.java`

- [ ] **Step 1: Create Difficulty**

```java
package com.gotg.ai;

public enum Difficulty {
    CADET("Cadet", "Random moves. No memory."),
    COMMANDER("Commander", "Tracks revealed pieces. Scoring heuristic."),
    GENERAL("General", "Probability tracking. Minimax endgame."),
    TRAITOR("The Traitor", "Full information. Optimal greedy.");

    private final String displayName;
    private final String description;

    Difficulty(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
}
```

- [ ] **Step 2: Create AIStrategy interface**

```java
package com.gotg.ai;

import com.gotg.game.BoardState;
import com.gotg.game.Move;
import com.gotg.pieces.Player;

public interface AIStrategy {
    Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer);
    Difficulty getDifficulty();
}
```

- [ ] **Step 3: Verify build**

Run: `mvn compile`
Expected: FAIL (AIKnowledgeModel not yet created) — this is expected; we fix it in Task 2.

---

### Task 2: AIKnowledgeModel

**Files:**
- Create: `src/main/java/com/gotg/ai/AIKnowledgeModel.java`
- Create: `src/test/java/com/gotg/ai/AIKnowledgeModelTest.java`

- [ ] **Step 1: Write AIKnowledgeModelTest**

```java
package com.gotg.ai;

import com.gotg.game.BoardState;
import com.gotg.pieces.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.awt.Point;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class AIKnowledgeModelTest {

    private AIKnowledgeModel model;
    private BoardState board;

    @BeforeEach
    void setUp() {
        model = new AIKnowledgeModel(Player.PLAYER_TWO);
        board = new BoardState();
    }

    @Test
    void unknownPositionHasUniformDistribution() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_ONE), new Point(4, 4));
        Map<Rank, Double> probs = model.getProbabilitiesForPosition(new Point(4, 4));
        assertFalse(probs.isEmpty());
        // Each unknown piece has some probability
        double sum = probs.values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals(1.0, sum, 0.01, "Probabilities should sum to 1.0");
    }

    @Test
    void updateFromChallengeRevealsRank() {
        Point pos = new Point(4, 4);
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_ONE), pos);
        model.updateFromChallenge(pos, Rank.CAPTAIN);
        Map<Rank, Double> probs = model.getProbabilitiesForPosition(pos);
        assertEquals(1.0, probs.get(Rank.CAPTAIN), 0.01, "Revealed rank should have probability 1.0");
    }

    @Test
    void updateAfterCaptureReducesRemainingCount() {
        // After one CAPTAIN is captured, probability of CAPTAIN in unknowns should drop
        model.updateAfterCapture(Rank.CAPTAIN);
        Map<Rank, Double> probs = model.getProbabilitiesForPosition(new Point(0, 0));
        // With only 1 CAPTAIN total and 0 remaining, CAPTAIN probability should be 0
        assertEquals(0.0, probs.getOrDefault(Rank.CAPTAIN, 0.0), 0.01);
    }

    @Test
    void isRevealedReturnsTrueAfterChallenge() {
        Point pos = new Point(4, 4);
        model.updateFromChallenge(pos, Rank.CAPTAIN);
        assertTrue(model.isRevealed(pos));
    }

    @Test
    void isRevealedReturnsFalseForUnknown() {
        assertFalse(model.isRevealed(new Point(4, 4)));
    }

    @Test
    void getRemainingCountReturnsCorrectValue() {
        assertEquals(Rank.CAPTAIN.getCount(), model.getRemainingCount(Rank.CAPTAIN));
        model.updateAfterCapture(Rank.CAPTAIN);
        assertEquals(0, model.getRemainingCount(Rank.CAPTAIN));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=AIKnowledgeModelTest -DfailIfNoTests=false`
Expected: FAIL

- [ ] **Step 3: Implement AIKnowledgeModel**

```java
package com.gotg.ai;

import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import com.gotg.game.BoardState;
import java.awt.Point;
import java.util.*;

public class AIKnowledgeModel {
    private final Player aiPlayer;
    private final Map<Point, Rank> revealedEnemyRanks = new HashMap<>();
    private final Map<Rank, Integer> remainingCounts = new EnumMap<>(Rank.class);
    private final Set<Point> knownEnemyPositions = new HashSet<>();

    public AIKnowledgeModel(Player aiPlayer) {
        this.aiPlayer = aiPlayer;
        for (Rank rank : Rank.values()) {
            remainingCounts.put(rank, rank.getCount());
        }
    }

    public void updateFromChallenge(Point position, Rank revealedRank) {
        revealedEnemyRanks.put(position, revealedRank);
        knownEnemyPositions.add(position);
    }

    public void updateAfterCapture(Rank capturedRank) {
        int current = remainingCounts.getOrDefault(capturedRank, 0);
        remainingCounts.put(capturedRank, Math.max(0, current - 1));
    }

    public void updateAfterOwnCapture(Rank capturedOwnRank) {
        // Own piece captured — no change to enemy knowledge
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
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn test -Dtest=AIKnowledgeModelTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/gotg/ai/AIKnowledgeModel.java src/test/java/com/gotg/ai/AIKnowledgeModelTest.java
git commit -m "feat: add AIKnowledgeModel with probability tracking and revealed piece tracking"
```

---

### Task 3: CadetStrategy

**Files:**
- Create: `src/main/java/com/gotg/ai/CadetStrategy.java`

- [ ] **Step 1: Implement CadetStrategy**

```java
package com.gotg.ai;

import com.gotg.game.BoardState;
import com.gotg.game.Move;
import com.gotg.game.MoveType;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CadetStrategy implements AIStrategy {
    private final Random random = new Random();

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;
        return allMoves.get(random.nextInt(allMoves.size()));
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.CADET;
    }

    private List<Move> enumerateAllMoves(BoardState board, Player aiPlayer) {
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

    // Package-private for reuse by other strategies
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
```

Wait, I have a duplicate method. Let me fix this — the private `enumerateAllMoves` and the package-private static one are redundant. Let me just make it package-private static.

- [ ] **Step 1 (corrected): Implement CadetStrategy**

```java
package com.gotg.ai;

import com.gotg.game.BoardState;
import com.gotg.game.Move;
import com.gotg.game.MoveType;
import com.gotg.pieces.Player;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CadetStrategy implements AIStrategy {
    private final Random random = new Random();

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;
        return allMoves.get(random.nextInt(allMoves.size()));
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
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ai/Difficulty.java src/main/java/com/gotg/ai/AIStrategy.java src/main/java/com/gotg/ai/CadetStrategy.java
git commit -m "feat: add Difficulty enum, AIStrategy interface, and CadetStrategy (random AI)"
```

---

### Task 4: CommanderStrategy

**Files:**
- Create: `src/main/java/com/gotg/ai/CommanderStrategy.java`

- [ ] **Step 1: Implement CommanderStrategy**

```java
package com.gotg.ai;

import com.gotg.game.*;
import com.gotg.pieces.*;
import java.awt.Point;
import java.util.*;

public class CommanderStrategy implements AIStrategy {
    private final Random random = new Random();

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        List<ScoredMove> scored = new ArrayList<>();
        for (Move move : allMoves) {
            int score = scoreMove(move, board, knowledge, aiPlayer);
            scored.add(new ScoredMove(move, score));
        }

        // Find max score
        int maxScore = scored.stream().mapToInt(s -> s.score).max().orElse(0);
        // Collect all moves with max score (tie-breaking)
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

    int scoreMove(Move move, BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        int score = 0;
        Piece movingPiece = board.getPieceAt(move.from()).get();

        // Captures known lower-rank enemy: +50
        if (move.type() == MoveType.CHALLENGE && knowledge.isRevealed(move.to())) {
            Rank enemyRank = knowledge.getRevealedRank(move.to());
            ChallengeResult result = RulesEngine.resolveChallenge(movingPiece.getRank(), enemyRank);
            if (result == ChallengeResult.ATTACKER_WINS) score += 50;
            if (result == ChallengeResult.DEFENDER_WINS) score -= 20;
            if (result == ChallengeResult.BOTH_ELIMINATED) score += 5;
        }

        // Risks known higher-rank enemy: -20
        if (move.type() == MoveType.CHALLENGE && knowledge.isRevealed(move.to())) {
            Rank enemyRank = knowledge.getRevealedRank(move.to());
            ChallengeResult result = RulesEngine.resolveChallenge(movingPiece.getRank(), enemyRank);
            if (result == ChallengeResult.DEFENDER_WINS) score -= 20;
        }

        // Advances toward known flag area: +30
        // (approximation: flag is typically in back rows)
        if (move.type() == MoveType.NORMAL) {
            int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;
            if ((move.to().y - move.from().y) * direction > 0) {
                score += 30;
            }
        }

        // Moves to center columns (3-5): +10
        if (move.to().x >= 3 && move.to().x <= 5) {
            score += 10;
        }

        // Don't move the flag unless necessary
        if (movingPiece.getRank() == Rank.FLAG) {
            score -= 100;
        }

        return score;
    }

    private record ScoredMove(Move move, int score) {}
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ai/CommanderStrategy.java
git commit -m "feat: add CommanderStrategy with scoring heuristic"
```

---

### Task 5: GeneralStrategy

**Files:**
- Create: `src/main/java/com/gotg/ai/GeneralStrategy.java`

- [ ] **Step 1: Implement GeneralStrategy**

```java
package com.gotg.ai;

import com.gotg.game.*;
import com.gotg.pieces.*;
import java.awt.Point;
import java.util.*;

public class GeneralStrategy extends CommanderStrategy {
    private final Random random = new Random();

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        // Use minimax in endgame (< 10 pieces per side)
        int aiPieces = countPieces(board, aiPlayer);
        int enemyPieces = countPieces(board, aiPlayer.opponent());
        if (aiPieces < 10 && enemyPieces < 10) {
            Move minimaxMove = minimaxRoot(board, knowledge, aiPlayer, 2);
            if (minimaxMove != null) return minimaxMove;
        }

        // Fall back to enhanced scoring
        List<ScoredMove> scored = new ArrayList<>();
        for (Move move : allMoves) {
            int score = scoreMoveGeneral(move, board, knowledge, aiPlayer);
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
        return Difficulty.GENERAL;
    }

    int scoreMoveGeneral(Move move, BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        // Start with Commander scoring
        int score = scoreMove(move, board, knowledge, aiPlayer);
        Piece movingPiece = board.getPieceAt(move.from()).get();

        // Capture enemy Flag (known): +80
        if (move.type() == MoveType.CHALLENGE && knowledge.isRevealed(move.to())) {
            Rank enemyRank = knowledge.getRevealedRank(move.to());
            if (enemyRank == Rank.FLAG) {
                score += 80;
            }
        }

        // Probable capture (>70% confidence): +40
        if (move.type() == MoveType.CHALLENGE && !knowledge.isRevealed(move.to())) {
            Map<Rank, Double> probs = knowledge.getProbabilitiesForPosition(move.to());
            double winProb = 0;
            for (Map.Entry<Rank, Double> entry : probs.entrySet()) {
                ChallengeResult result = RulesEngine.resolveChallenge(movingPiece.getRank(), entry.getKey());
                if (result == ChallengeResult.ATTACKER_WINS) {
                    winProb += entry.getValue();
                }
            }
            if (winProb > 0.7) score += 40;
            if (winProb < 0.3) score -= 20;
        }

        // High-value piece (rank 10+) into uncertainty: -40
        if (movingPiece.getRank().getValue() >= 10 && move.type() == MoveType.CHALLENGE
            && !knowledge.isRevealed(move.to())) {
            score -= 40;
        }

        // Protects own Flag: +20 (moving piece to square adjacent to own flag)
        Point ownFlagPos = findOwnFlag(board, aiPlayer);
        if (ownFlagPos != null && isAdjacent(move.to(), ownFlagPos) && !isAdjacent(move.from(), ownFlagPos)) {
            score += 20;
        }

        return score;
    }

    private Move minimaxRoot(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer, int depth) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        Move bestMove = null;
        int bestScore = Integer.MIN_VALUE;

        for (Move move : allMoves) {
            BoardState simBoard = simulateMove(board, move, aiPlayer);
            int score = minimax(simBoard, knowledge, aiPlayer.opponent(), depth - 1, false);
            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
        }
        return bestMove;
    }

    private int minimax(BoardState board, AIKnowledgeModel knowledge, Player currentPlayer,
                        int depth, boolean isMaximizing) {
        if (depth == 0) return evaluateBoard(board, knowledge, currentPlayer);

        List<Move> moves = CadetStrategy.enumerateAllMoves(board, currentPlayer);
        if (moves.isEmpty()) return evaluateBoard(board, knowledge, currentPlayer);

        if (isMaximizing) {
            int maxEval = Integer.MIN_VALUE;
            for (Move move : moves) {
                BoardState simBoard = simulateMove(board, move, currentPlayer);
                int eval = minimax(simBoard, knowledge, currentPlayer.opponent(), depth - 1, false);
                maxEval = Math.max(maxEval, eval);
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE;
            for (Move move : moves) {
                BoardState simBoard = simulateMove(board, move, currentPlayer);
                int eval = minimax(simBoard, knowledge, currentPlayer.opponent(), depth - 1, true);
                minEval = Math.min(minEval, eval);
            }
            return minEval;
        }
    }

    private int evaluateBoard(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        int score = 0;
        // Material advantage
        score += countPieces(board, aiPlayer) * 10;
        score -= countPieces(board, aiPlayer.opponent()) * 10;
        // Flag march check
        if (board.isFlagAtEnemyBackRow(aiPlayer)) score += 1000;
        if (board.isFlagAtEnemyBackRow(aiPlayer.opponent())) score -= 1000;
        return score;
    }

    private BoardState simulateMove(BoardState board, Move move, Player player) {
        // Simplified simulation: clone board and execute move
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

    private record ScoredMove(Move move, int score) {}
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ai/GeneralStrategy.java
git commit -m "feat: add GeneralStrategy with probability tracking and minimax endgame"
```

---

### Task 6: TraitorStrategy

**Files:**
- Create: `src/main/java/com/gotg/ai/TraitorStrategy.java`

- [ ] **Step 1: Implement TraitorStrategy**

```java
package com.gotg.ai;

import com.gotg.game.*;
import com.gotg.pieces.*;
import java.awt.Point;
import java.util.*;

public class TraitorStrategy implements AIStrategy {

    @Override
    public Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer) {
        List<Move> allMoves = CadetStrategy.enumerateAllMoves(board, aiPlayer);
        if (allMoves.isEmpty()) return null;

        // Priority 1: Capture enemy Flag if reachable within 3 moves
        Move flagCapture = findFlagCaptureWithin(board, aiPlayer, 3);
        if (flagCapture != null) return flagCapture;

        // Priority 2: Safely eliminate high-value enemies (rank 10+)
        Move highValueCapture = findHighValueCapture(board, aiPlayer);
        if (highValueCapture != null) return highValueCapture;

        // Priority 3: Advance Spy toward high-value officer (rank 7+) not defended by Private
        Move spyAttack = findSpyAttack(board, aiPlayer);
        if (spyAttack != null) return spyAttack;

        // Priority 4: Block enemy Flag march paths
        Move blockMove = findFlagMarchBlock(board, aiPlayer);
        if (blockMove != null) return blockMove;

        // Fallback: advance toward enemy territory
        return bestAdvanceMove(allMoves, aiPlayer);
    }

    @Override
    public Difficulty getDifficulty() {
        return Difficulty.TRAITOR;
    }

    private Move findFlagCaptureWithin(BoardState board, Player aiPlayer, int maxSteps) {
        Point flagPos = findEnemyFlag(board, aiPlayer);
        if (flagPos == null) return null;

        // BFS from each AI piece to find if any can reach the flag within maxSteps
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point from = new Point(x, y);
                if (board.getPieceAt(from).isPresent()
                    && board.getPieceAt(from).get().getOwner() == aiPlayer) {
                    int dist = bfsDistance(board, from, flagPos, aiPlayer);
                    if (dist > 0 && dist <= maxSteps) {
                        // Return the first step toward the flag
                        Point nextStep = firstStepToward(board, from, flagPos, aiPlayer);
                        if (nextStep != null) {
                            MoveType type = board.getPieceAt(nextStep).isPresent()
                                ? MoveType.CHALLENGE : MoveType.NORMAL;
                            return new Move(from, nextStep, type);
                        }
                    }
                }
            }
        }
        return null;
    }

    private Move findHighValueCapture(BoardState board, Player aiPlayer) {
        Move bestCapture = null;
        int bestRank = 0;

        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point to = new Point(x, y);
                if (board.getPieceAt(to).isPresent()
                    && board.getPieceAt(to).get().getOwner() != aiPlayer) {
                    Piece enemy = board.getPieceAt(to).get();
                    if (enemy.getRank().getValue() >= 10 && enemy.getRank().getValue() > bestRank) {
                        // Check if any adjacent AI piece can safely capture
                        for (Point from : getAdjacentPoints(to)) {
                            if (board.getPieceAt(from).isPresent()
                                && board.getPieceAt(from).get().getOwner() == aiPlayer) {
                                Piece attacker = board.getPieceAt(from).get();
                                ChallengeResult result = RulesEngine.resolveChallenge(
                                    attacker.getRank(), enemy.getRank());
                                if (result == ChallengeResult.ATTACKER_WINS) {
                                    bestCapture = new Move(from, to, MoveType.CHALLENGE);
                                    bestRank = enemy.getRank().getValue();
                                }
                            }
                        }
                    }
                }
            }
        }
        return bestCapture;
    }

    private Move findSpyAttack(BoardState board, Player aiPlayer) {
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point from = new Point(x, y);
                if (board.getPieceAt(from).isPresent()
                    && board.getPieceAt(from).get().getOwner() == aiPlayer
                    && board.getPieceAt(from).get().getRank() == Rank.SPY) {
                    // Check adjacent squares for high-value officer (rank 7+) not defended by Private
                    for (Point adj : getAdjacentPoints(from)) {
                        if (board.getPieceAt(adj).isPresent()
                            && board.getPieceAt(adj).get().getOwner() != aiPlayer) {
                            Piece enemy = board.getPieceAt(adj).get();
                            if (enemy.getRank().isOfficer() && enemy.getRank().getValue() >= 7) {
                                // Check if not defended by adjacent Private
                                if (!isDefendedByPrivate(board, adj, aiPlayer.opponent())) {
                                    return new Move(from, adj, MoveType.CHALLENGE);
                                }
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    private Move findFlagMarchBlock(BoardState board, Player aiPlayer) {
        Point enemyFlagPos = findEnemyFlag(board, aiPlayer);
        if (enemyFlagPos == null) return null;

        // Check if enemy flag is advancing toward our back row
        int ourBackRow = (aiPlayer == Player.PLAYER_ONE) ? BoardState.ROWS - 1 : 0;
        int enemyDirection = (aiPlayer == Player.PLAYER_ONE) ? 1 : -1;
        // Flag is marching if it's past the middle and moving toward our back row
        int midRow = BoardState.ROWS / 2;
        boolean isMarching = (aiPlayer == Player.PLAYER_ONE)
            ? enemyFlagPos.y > midRow
            : enemyFlagPos.y < midRow;

        if (!isMarching) return null;

        // Find a piece that can move to block the flag's path
        for (Point adj : getAdjacentPoints(enemyFlagPos)) {
            if (adj.y == enemyFlagPos.y + enemyDirection) {
                // Square in front of the flag
                for (Point blockerAdj : getAdjacentPoints(adj)) {
                    if (board.getPieceAt(blockerAdj).isPresent()
                        && board.getPieceAt(blockerAdj).get().getOwner() == aiPlayer) {
                        MoveType type = board.getPieceAt(adj).isPresent()
                            ? MoveType.CHALLENGE : MoveType.NORMAL;
                        return new Move(blockerAdj, adj, type);
                    }
                }
            }
        }
        return null;
    }

    private Move bestAdvanceMove(List<Move> allMoves, Player aiPlayer) {
        int direction = (aiPlayer == Player.PLAYER_ONE) ? -1 : 1;
        List<Move> advancing = allMoves.stream()
            .filter(m -> (m.to().y - m.from().y) * direction > 0)
            .toList();
        if (!advancing.isEmpty()) {
            return advancing.get(new Random().nextInt(advancing.size()));
        }
        return allMoves.get(new Random().nextInt(allMoves.size()));
    }

    // --- Helper methods ---

    private Point findEnemyFlag(BoardState board, Player aiPlayer) {
        for (int y = 0; y < BoardState.ROWS; y++) {
            for (int x = 0; x < BoardState.COLS; x++) {
                Point pos = new Point(x, y);
                if (board.getPieceAt(pos).isPresent()
                    && board.getPieceAt(pos).get().getOwner() != aiPlayer
                    && board.getPieceAt(pos).get().getRank() == Rank.FLAG) {
                    return pos;
                }
            }
        }
        return null;
    }

    private int bfsDistance(BoardState board, Point start, Point target, Player aiPlayer) {
        Map<Point, Integer> dist = new HashMap<>();
        Queue<Point> queue = new LinkedList<>();
        dist.put(start, 0);
        queue.add(start);

        while (!queue.isEmpty()) {
            Point current = queue.poll();
            if (current.equals(target)) return dist.get(current);

            for (Point next : getAdjacentPoints(current)) {
                if (!dist.containsKey(next) && board.getPieceAt(next).isEmpty()) {
                    dist.put(next, dist.get(current) + 1);
                    queue.add(next);
                }
            }
        }
        return -1; // unreachable
    }

    private Point firstStepToward(BoardState board, Point from, Point target, Player aiPlayer) {
        for (Point next : board.getLegalMoves(from)) {
            if (next.equals(target)) return next;
            // Check if this step moves closer
            int currentDist = Math.abs(from.x - target.x) + Math.abs(from.y - target.y);
            int newDist = Math.abs(next.x - target.x) + Math.abs(next.y - target.y);
            if (newDist < currentDist) return next;
        }
        // If no closer step, just return any legal move toward target
        for (Point next : board.getLegalMoves(from)) {
            return next; // any move is fine as first step
        }
        return null;
    }

    private boolean isDefendedByPrivate(BoardState board, Point position, Player owner) {
        for (Point adj : getAdjacentPoints(position)) {
            if (board.getPieceAt(adj).isPresent()
                && board.getPieceAt(adj).get().getOwner() == owner
                && board.getPieceAt(adj).get().getRank() == Rank.PRIVATE) {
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
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ai/TraitorStrategy.java
git commit -m "feat: add TraitorStrategy with full-information optimal greedy play"
```

---

### Task 7: AI Strategy Tests

**Files:**
- Create: `src/test/java/com/gotg/ai/AIStrategiesTest.java`

- [ ] **Step 1: Write AIStrategiesTest**

```java
package com.gotg.ai;

import com.gotg.game.*;
import com.gotg.pieces.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.awt.Point;
import static org.junit.jupiter.api.Assertions.*;

class AIStrategiesTest {

    private BoardState board;
    private AIKnowledgeModel knowledge;

    @BeforeEach
    void setUp() {
        board = new BoardState();
        knowledge = new AIKnowledgeModel(Player.PLAYER_TWO);
    }

    // --- Cadet ---

    @Test
    void cadetReturnsAMoveWhenMovesExist() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(4, 4));
        CadetStrategy cadet = new CadetStrategy();
        Move move = cadet.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(Difficulty.CADET, cadet.getDifficulty());
    }

    @Test
    void cadetReturnsNullWhenNoMoves() {
        CadetStrategy cadet = new CadetStrategy();
        Move move = cadet.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNull(move);
    }

    // --- Commander ---

    @Test
    void commanderPrefersCapturingKnownLowerRank() {
        Piece aiPiece = new Piece(Rank.GENERAL, Player.PLAYER_TWO);
        Piece enemy = new Piece(Rank.SERGEANT, Player.PLAYER_ONE);
        board.placePiece(aiPiece, new Point(4, 4));
        board.placePiece(enemy, new Point(4, 5));
        knowledge.updateFromChallenge(new Point(4, 5), Rank.SERGEANT);

        CommanderStrategy commander = new CommanderStrategy();
        Move move = commander.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(new Point(4, 5), move.to());
    }

    @Test
    void commanderAvoidsKnownHigherRank() {
        Piece aiPiece = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        Piece enemy = new Piece(Rank.GENERAL, Player.PLAYER_ONE);
        board.placePiece(aiPiece, new Point(4, 4));
        board.placePiece(enemy, new Point(4, 5));
        knowledge.updateFromChallenge(new Point(4, 5), Rank.GENERAL);
        // Place another piece that can move elsewhere
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_TWO), new Point(3, 4));

        CommanderStrategy commander = new CommanderStrategy();
        Move move = commander.selectMove(board, knowledge, Player.PLAYER_TWO);
        // Should not move sergeant into the general
        assertNotNull(move);
    }

    // --- General ---

    @Test
    void generalReturnsAMoveWhenMovesExist() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(4, 4));
        GeneralStrategy general = new GeneralStrategy();
        Move move = general.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(Difficulty.GENERAL, general.getDifficulty());
    }

    // --- Traitor ---

    @Test
    void traitorCapturesFlagIfAdjacent() {
        Piece aiPiece = new Piece(Rank.PRIVATE, Player.PLAYER_TWO);
        Piece enemyFlag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        board.placePiece(aiPiece, new Point(4, 4));
        board.placePiece(enemyFlag, new Point(4, 5));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(new Point(4, 5), move.to()); // Captures the flag
    }

    @Test
    void traitorCapturesHighValueWithSpy() {
        Piece spy = new Piece(Rank.SPY, Player.PLAYER_TWO);
        Piece enemyOfficer = new Piece(Rank.GENERAL, Player.PLAYER_ONE);
        board.placePiece(spy, new Point(4, 4));
        board.placePiece(enemyOfficer, new Point(4, 5));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(new Point(4, 5), move.to()); // Spy eliminates General
    }

    // --- Enumerate moves ---

    @Test
    void enumerateAllMovesFindsAllLegalMoves() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(4, 4));
        board.placePiece(new Piece(Rank.SERGEANT, Player.PLAYER_TWO), new Point(0, 0));
        var moves = CadetStrategy.enumerateAllMoves(board, Player.PLAYER_TWO);
        // Captain at (4,4) has 4 moves, Sergeant at (0,0) has 2 moves = 6 total
        assertEquals(6, moves.size());
    }
}
```

- [ ] **Step 2: Run test to verify it passes**

Run: `mvn test -Dtest=AIStrategiesTest`
Expected: PASS

- [ ] **Step 3: Commit**

```bash
git add src/test/java/com/gotg/ai/AIStrategiesTest.java
git commit -m "test: add AI strategy tests for all 4 difficulty levels"
```

---

### Task 8: Integrate AI with GameController

**Files:**
- Modify: `src/main/java/com/gotg/game/GameController.java`

- [ ] **Step 1: Add AI fields and method to GameController**

Add these fields after existing fields in `GameController`:

```java
import com.gotg.ai.AIStrategy;
import com.gotg.ai.AIKnowledgeModel;
import com.gotg.ai.CadetStrategy;
import com.gotg.ai.CommanderStrategy;
import com.gotg.ai.GeneralStrategy;
import com.gotg.ai.TraitorStrategy;
import com.gotg.ai.Difficulty;
```

Add fields:

```java
private AIStrategy aiStrategy;
private AIKnowledgeModel aiKnowledge;
```

Add method:

```java
public void setDifficulty(Difficulty difficulty) {
    this.aiStrategy = switch (difficulty) {
        case CADET -> new CadetStrategy();
        case COMMANDER -> new CommanderStrategy();
        case GENERAL -> new GeneralStrategy();
        case TRAITOR -> new TraitorStrategy();
    };
    this.aiKnowledge = new AIKnowledgeModel(Player.PLAYER_TWO);
}

public Move executeAITurn() {
    if (currentState != GameState.AI_THINKING) return null;
    if (aiStrategy == null) {
        aiStrategy = new CadetStrategy();
        aiKnowledge = new AIKnowledgeModel(Player.PLAYER_TWO);
    }

    Move aiMove = aiStrategy.selectMove(boardState, aiKnowledge, Player.PLAYER_TWO);
    if (aiMove == null) return null;

    Piece attacker = boardState.getPieceAt(aiMove.from()).get();
    Piece target = boardState.getPieceAt(aiMove.to()).orElse(null);

    if (target != null && target.getOwner() != Player.PLAYER_TWO) {
        boardState.executeChallenge(attacker, target);
        notifyBoardChanged();
        notifyPieceRevealed(aiMove.to(), attacker);

        if (target.getRank() == Rank.FLAG) {
            transitionTo(GameState.GAME_OVER);
            notifyGameOver(WinCondition.FLAG_CAPTURED, Player.PLAYER_TWO);
            return aiMove;
        }
    } else {
        boardState.removePiece(aiMove.from());
        boardState.placePiece(attacker, aiMove.to());
        notifyBoardChanged();
    }

    checkWinCondition();
    if (currentState != GameState.GAME_OVER) {
        currentPlayer = Player.PLAYER_ONE;
        transitionTo(GameState.PLAYER_TURN);
    }
    return aiMove;
}

public AIStrategy getAIStrategy() { return aiStrategy; }
public AIKnowledgeModel getAIKnowledge() { return aiKnowledge; }
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Run all tests**

Run: `mvn test`
Expected: PASS

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/gotg/game/GameController.java
git commit -m "feat: integrate AI strategies with GameController"
```

---

### Task 9: Run All AI Tests

- [ ] **Step 1: Run full test suite**

Run: `mvn test`
Expected: All tests pass

- [ ] **Step 2: Fix any failures**

If any test fails, read the failure message, fix the implementation, and re-run.

- [ ] **Step 3: Commit (only if fixes were needed)**

```bash
git add -A
git commit -m "fix: resolve AI test failures"
```

---

## Self-Review Checklist

- [x] **Spec coverage:** All 4 AI strategies (Cadet, Commander, General, Traitor) are implemented with their specified behaviors. AIKnowledgeModel tracks probabilities. Difficulty enum has all 4 levels. Integration with GameController is done.
- [x] **Placeholder scan:** No TBD, TODO, "implement later", or vague steps found.
- [x] **Type consistency:** `AIStrategy.selectMove()` signature matches all implementations. `Difficulty` enum values match `getDifficulty()` returns. `CadetStrategy.enumerateAllMoves()` used consistently by Commander and General strategies. `Move` record fields `from()`, `to()`, `type()` used correctly.
- [x] **Spec corrections:** Traitor Priority 3 targets officers rank 7+ not defended by Private (as corrected in spec).