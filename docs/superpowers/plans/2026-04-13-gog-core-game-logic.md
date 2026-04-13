# Game of the Generals - Core Game Logic Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the complete game logic layer (data, rules, controller, formations) fully testable without UI dependencies.

**Architecture:** Pure Java game logic with Maven build. Observer pattern for state changes. Strict separation between game logic and presentation. All core types defined before any logic. Challenge resolution lives in `RulesEngine` as static methods — not on `Rank` — to keep the enum a pure data object.

**Tech Stack:** Java 17+, Maven, JUnit 5

---

## File Structure

| File | Package | Responsibility |
|------|---------|----------------|
| `pom.xml` | (root) | Maven build config, JUnit 5 dependency |
| `App.java` | `com.gotg.main` | Application entry point, JFrame init |
| `Constants.java` | `com.gotg.data` | All magic numbers: board dims, colors, timing |
| `FormationPreset.java` | `com.gotg.data` | Enum: FORTRESS, BLITZ, MIRAGE |
| `FormationTemplates.java` | `com.gotg.data` | Formation layouts + randomization |
| `Rank.java` | `com.gotg.pieces` | Enum of all 15 ranks with value/symbol/count |
| `Player.java` | `com.gotg.pieces` | Enum: PLAYER_ONE, PLAYER_TWO with colors |
| `Piece.java` | `com.gotg.pieces` | Rank + owner + revealed + position |
| `ChallengeResult.java` | `com.gotg.game` | Enum: ATTACKER_WINS, DEFENDER_WINS, BOTH_ELIMINATED |
| `MoveType.java` | `com.gotg.game` | Enum: NORMAL, CAPTURE, CHALLENGE |
| `Move.java` | `com.gotg.game` | Record: from, to, type |
| `BoardState.java` | `com.gotg.game` | 9x8 grid, piece operations, move validation |
| `RulesEngine.java` | `com.gotg.game` | Static: challenge resolution, move rules |
| `WinCondition.java` | `com.gotg.game` | Enum: FLAG_CAPTURED, FLAG_MARCH, RESIGNATION |
| `GameState.java` | `com.gotg.game` | Enum: all game phases |
| `GameController.java` | `com.gotg.game` | State machine, turn management, observer hub |
| `GameStateListener.java` | `com.gotg.events` | Observer interface for state changes |
| `AnimationListener.java` | `com.gotg.events` | Observer interface for animation events |
| `RulesEngineTest.java` | `com.gotg.game` (test) | All challenge resolution + move validation tests |
| `BoardStateTest.java` | `com.gotg.game` (test) | Board operations + move validation tests |
| `GameControllerTest.java` | `com.gotg.game` (test) | State machine + turn management tests |
| `FormationTest.java` | `com.gotg.data` (test) | Formation preset + randomization tests |

---

### Task 1: Maven Project Setup

**Files:**
- Create: `pom.xml`
- Create: `src/main/java/com/gotg/main/App.java`
- Create: `src/test/java/com/gotg/` (directory structure)

- [ ] **Step 1: Create pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.gotg</groupId>
    <artifactId>game-of-generals</artifactId>
    <version>1.0.0</version>
    <packaging>jar</packaging>

    <properties>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <version>5.10.2</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>3.2.5</version>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-jar-plugin</artifactId>
                <version>3.3.0</version>
                <configuration>
                    <archive>
                        <manifest>
                            <mainClass>com.gotg.main.App</mainClass>
                        </manifest>
                    </archive>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Create directory structure**

```bash
mkdir -p src/main/java/com/gotg/{main,data,game,pieces,ai,ui/{screens,components,animation},events}
mkdir -p src/test/java/com/gotg/{game,ai,data,pieces}
```

- [ ] **Step 3: Create minimal App.java**

```java
package com.gotg.main;

public class App {
    public static void main(String[] args) {
        System.out.println("Game of the Generals - starting...");
    }
}
```

- [ ] **Step 4: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 5: Commit**

```bash
git add pom.xml src/
git commit -m "chore: initialize Maven project with package structure"
```

---

### Task 2: Rank and Player Enums

**Files:**
- Create: `src/main/java/com/gotg/pieces/Rank.java`
- Create: `src/main/java/com/gotg/pieces/Player.java`
- Create: `src/test/java/com/gotg/pieces/RankTest.java`
- Create: `src/test/java/com/gotg/pieces/PlayerTest.java`

- [ ] **Step 1: Write RankTest**

```java
package com.gotg.pieces;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.junit.jupiter.api.Assertions.*;

class RankTest {

    @Test
    void rankHasCorrectValue() {
        assertEquals(0, Rank.SPY.getValue());
        assertEquals(1, Rank.FLAG.getValue());
        assertEquals(2, Rank.PRIVATE.getValue());
        assertEquals(14, Rank.GENERAL_OF_ARMY.getValue());
    }

    @Test
    void rankHasCorrectSymbol() {
        assertEquals("SPY", Rank.SPY.getSymbol());
        assertEquals("FLAG", Rank.FLAG.getSymbol());
        assertEquals("PVT", Rank.PRIVATE.getSymbol());
        assertEquals("GoA", Rank.GENERAL_OF_ARMY.getSymbol());
    }

    @Test
    void rankHasCorrectCount() {
        assertEquals(2, Rank.SPY.getCount());
        assertEquals(1, Rank.FLAG.getCount());
        assertEquals(6, Rank.PRIVATE.getCount());
        assertEquals(1, Rank.SERGEANT.getCount());
        assertEquals(1, Rank.GENERAL_OF_ARMY.getCount());
    }

    @Test
    void totalPiecesPerPlayerIs21() {
        int total = 0;
        for (Rank rank : Rank.values()) {
            total += rank.getCount();
        }
        assertEquals(21, total);
    }

    @ParameterizedTest
    @EnumSource(Rank.class)
    void allRanksHaveNonNegativeValue(Rank rank) {
        assertTrue(rank.getValue() >= 0);
    }

    @Test
    void officerRanksHaveValue3OrHigher() {
        for (Rank rank : Rank.values()) {
            if (rank != Rank.SPY && rank != Rank.FLAG && rank != Rank.PRIVATE) {
                assertTrue(rank.getValue() >= 3, rank.name() + " should be an officer with value >= 3");
            }
        }
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=RankTest -DfailIfNoTests=false`
Expected: FAIL (Rank class does not exist)

- [ ] **Step 3: Implement Rank**

```java
package com.gotg.pieces;

public enum Rank {
    SPY(0, "SPY", 2),
    FLAG(1, "FLAG", 1),
    PRIVATE(2, "PVT", 6),
    SERGEANT(3, "SGT", 1),
    SECOND_LIEUTENANT(4, "2LT", 1),
    FIRST_LIEUTENANT(5, "1LT", 1),
    CAPTAIN(6, "CPT", 1),
    MAJOR(7, "MAJ", 1),
    LIEUTENANT_COLONEL(8, "LTC", 1),
    COLONEL(9, "COL", 1),
    BRIGADIER_GENERAL(10, "BG", 1),
    MAJOR_GENERAL(11, "MG", 1),
    LIEUTENANT_GENERAL(12, "LTG", 1),
    GENERAL(13, "GEN", 1),
    GENERAL_OF_ARMY(14, "GoA", 1);

    private final int value;
    private final String symbol;
    private final int count;

    Rank(int value, String symbol, int count) {
        this.value = value;
        this.symbol = symbol;
        this.count = count;
    }

    public int getValue() { return value; }
    public String getSymbol() { return symbol; }
    public int getCount() { return count; }

    public boolean isOfficer() {
        return value >= 3;
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn test -Dtest=RankTest`
Expected: PASS (6 tests)

- [ ] **Step 5: Write PlayerTest**

```java
package com.gotg.pieces;

import org.junit.jupiter.api.Test;
import java.awt.Color;
import static org.junit.jupiter.api.Assertions.*;

class PlayerTest {

    @Test
    void playerOneHasNavyColor() {
        assertEquals(Color.decode("#1A2A6C"), Player.PLAYER_ONE.getColor());
    }

    @Test
    void playerTwoHasCrimsonColor() {
        assertEquals(Color.decode("#6C1A1A"), Player.PLAYER_TWO.getColor());
    }

    @Test
    void playerHasTwoValues() {
        assertEquals(2, Player.values().length);
    }

    @Test
    void opponentReturnsOtherPlayer() {
        assertEquals(Player.PLAYER_TWO, Player.PLAYER_ONE.opponent());
        assertEquals(Player.PLAYER_ONE, Player.PLAYER_TWO.opponent());
    }
}
```

- [ ] **Step 6: Run test to verify it fails**

Run: `mvn test -Dtest=PlayerTest -DfailIfNoTests=false`
Expected: FAIL

- [ ] **Step 7: Implement Player**

```java
package com.gotg.pieces;

import java.awt.Color;

public enum Player {
    PLAYER_ONE(Color.decode("#1A2A6C")),
    PLAYER_TWO(Color.decode("#6C1A1A"));

    private final Color color;

    Player(Color color) {
        this.color = color;
    }

    public Color getColor() { return color; }

    public Player opponent() {
        return this == PLAYER_ONE ? PLAYER_TWO : PLAYER_ONE;
    }
}
```

- [ ] **Step 8: Run test to verify it passes**

Run: `mvn test -Dtest=PlayerTest`
Expected: PASS (4 tests)

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/gotg/pieces/ src/test/java/com/gotg/pieces/
git commit -m "feat: add Rank and Player enums with tests"
```

---

### Task 3: Game Enums and Move Record

**Files:**
- Create: `src/main/java/com/gotg/game/ChallengeResult.java`
- Create: `src/main/java/com/gotg/game/MoveType.java`
- Create: `src/main/java/com/gotg/game/Move.java`
- Create: `src/main/java/com/gotg/game/WinCondition.java`
- Create: `src/main/java/com/gotg/game/GameState.java`

These are pure data types with no behavior. Tests are not needed for trivial enums.

- [ ] **Step 1: Create ChallengeResult**

```java
package com.gotg.game;

public enum ChallengeResult {
    ATTACKER_WINS,
    DEFENDER_WINS,
    BOTH_ELIMINATED
}
```

- [ ] **Step 2: Create MoveType**

```java
package com.gotg.game;

public enum MoveType {
    NORMAL,
    CAPTURE,
    CHALLENGE
}
```

- [ ] **Step 3: Create Move record**

```java
package com.gotg.game;

import java.awt.Point;

public record Move(Point from, Point to, MoveType type) {}
```

- [ ] **Step 4: Create WinCondition**

```java
package com.gotg.game;

public enum WinCondition {
    FLAG_CAPTURED,
    FLAG_MARCH,
    RESIGNATION
}
```

- [ ] **Step 5: Create GameState**

```java
package com.gotg.game;

public enum GameState {
    MAIN_MENU,
    SETUP_PHASE,
    PLAYER_TURN,
    AI_THINKING,
    ANIMATING,
    CHALLENGE_RESOLUTION,
    CHECK_WIN,
    GAME_OVER
}
```

- [ ] **Step 6: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/gotg/game/
git commit -m "feat: add game enums (ChallengeResult, MoveType, WinCondition, GameState) and Move record"
```

---

### Task 4: Piece Class

**Files:**
- Create: `src/main/java/com/gotg/pieces/Piece.java`
- Create: `src/test/java/com/gotg/pieces/PieceTest.java`

- [ ] **Step 1: Write PieceTest**

```java
package com.gotg.pieces;

import org.junit.jupiter.api.Test;
import java.awt.Point;
import static org.junit.jupiter.api.Assertions.*;

class PieceTest {

    @Test
    void pieceCreatedWithCorrectRankAndOwner() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        assertEquals(Rank.CAPTAIN, piece.getRank());
        assertEquals(Player.PLAYER_ONE, piece.getOwner());
    }

    @Test
    void newPieceIsNotRevealed() {
        Piece piece = new Piece(Rank.SPY, Player.PLAYER_TWO);
        assertFalse(piece.isRevealed());
    }

    @Test
    void pieceCanBeRevealed() {
        Piece piece = new Piece(Rank.GENERAL, Player.PLAYER_ONE);
        piece.setRevealed(true);
        assertTrue(piece.isRevealed());
    }

    @Test
    void piecePositionDefaultsToNull() {
        Piece piece = new Piece(Rank.PRIVATE, Player.PLAYER_ONE);
        assertNull(piece.getPosition());
    }

    @Test
    void piecePositionCanBeSet() {
        Piece piece = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        piece.setPosition(new Point(4, 0));
        assertEquals(new Point(4, 0), piece.getPosition());
    }

    @Test
    void pieceIsIdentityObject() {
        Piece p1 = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece p2 = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        assertNotSame(p1, p2); // Different instances even with same data
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=PieceTest -DfailIfNoTests=false`
Expected: FAIL

- [ ] **Step 3: Implement Piece**

```java
package com.gotg.pieces;

import java.awt.Point;

public class Piece {
    private final Rank rank;
    private final Player owner;
    private boolean revealed;
    private Point position;

    public Piece(Rank rank, Player owner) {
        this.rank = rank;
        this.owner = owner;
        this.revealed = false;
        this.position = null;
    }

    public Rank getRank() { return rank; }
    public Player getOwner() { return owner; }
    public boolean isRevealed() { return revealed; }
    public void setRevealed(boolean revealed) { this.revealed = revealed; }
    public Point getPosition() { return position; }
    public void setPosition(Point position) { this.position = position; }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn test -Dtest=PieceTest`
Expected: PASS (6 tests)

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/gotg/pieces/Piece.java src/test/java/com/gotg/pieces/PieceTest.java
git commit -m "feat: add Piece class with tests"
```

---

### Task 5: RulesEngine - Challenge Resolution

**Files:**
- Create: `src/main/java/com/gotg/game/RulesEngine.java`
- Create: `src/test/java/com/gotg/game/RulesEngineTest.java`

- [ ] **Step 1: Write RulesEngineTest**

```java
package com.gotg.game;

import com.gotg.pieces.Rank;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.awt.Point;
import static org.junit.jupiter.api.Assertions.*;

class RulesEngineTest {

    // --- Spy vs others ---

    @Test
    void spyBeatsFlag() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.SPY, Rank.FLAG));
    }

    @Test
    void spyLosesToPrivate() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.SPY, Rank.PRIVATE));
    }

    @ParameterizedTest
    @EnumSource(names = {"SERGEANT", "SECOND_LIEUTENANT", "FIRST_LIEUTENANT",
        "CAPTAIN", "MAJOR", "LIEUTENANT_COLONEL", "COLONEL",
        "BRIGADIER_GENERAL", "MAJOR_GENERAL", "LIEUTENANT_GENERAL",
        "GENERAL", "GENERAL_OF_ARMY"})
    void spyBeatsAllOfficers(Rank officer) {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.SPY, officer));
    }

    @Test
    void spyVsSpyBothEliminated() {
        assertEquals(ChallengeResult.BOTH_ELIMINATED,
            RulesEngine.resolveChallenge(Rank.SPY, Rank.SPY));
    }

    // --- Private vs others ---

    @Test
    void privateBeatsSpy() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.PRIVATE, Rank.SPY));
    }

    @Test
    void privateBeatsFlag() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.PRIVATE, Rank.FLAG));
    }

    @Test
    void privateVsPrivateBothEliminated() {
        assertEquals(ChallengeResult.BOTH_ELIMINATED,
            RulesEngine.resolveChallenge(Rank.PRIVATE, Rank.PRIVATE));
    }

    @ParameterizedTest
    @EnumSource(names = {"SERGEANT", "CAPTAIN", "GENERAL", "GENERAL_OF_ARMY"})
    void privateLosesToOfficers(Rank officer) {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.PRIVATE, officer));
    }

    // --- Flag vs others ---

    @Test
    void flagLosesToPrivate() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.FLAG, Rank.PRIVATE));
    }

    @Test
    void flagLosesToSergeant() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.FLAG, Rank.SERGEANT));
    }

    @Test
    void flagLosesToSpy() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.FLAG, Rank.SPY));
    }

    @Test
    void flagVsFlagBothEliminated() {
        assertEquals(ChallengeResult.BOTH_ELIMINATED,
            RulesEngine.resolveChallenge(Rank.FLAG, Rank.FLAG));
    }

    // --- Officer vs officer ---

    @Test
    void higherRankBeatsLower() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.GENERAL_OF_ARMY, Rank.SERGEANT));
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.COLONEL, Rank.CAPTAIN));
    }

    @Test
    void lowerRankLosesToHigher() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.SERGEANT, Rank.GENERAL_OF_ARMY));
    }

    @Test
    void equalRankBothEliminated() {
        assertEquals(ChallengeResult.BOTH_ELIMINATED,
            RulesEngine.resolveChallenge(Rank.CAPTAIN, Rank.CAPTAIN));
        assertEquals(ChallengeResult.BOTH_ELIMINATED,
            RulesEngine.resolveChallenge(Rank.GENERAL, Rank.GENERAL));
    }

    // --- Officer vs Spy/Private ---

    @Test
    void officerLosesToSpyDefending() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.CAPTAIN, Rank.SPY));
    }

    @Test
    void officerBeatsPrivate() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.CAPTAIN, Rank.PRIVATE));
    }

    // --- Move validation ---

    @Test
    void orthogonalMoveIsValid() {
        assertTrue(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(3, 4)));
        assertTrue(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(3, 2)));
        assertTrue(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(4, 3)));
        assertTrue(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(2, 3)));
    }

    @Test
    void diagonalMoveIsInvalid() {
        assertFalse(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(4, 4)));
    }

    @Test
    void twoSquareMoveIsInvalid() {
        assertFalse(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(3, 5)));
    }

    @Test
    void sameSquareIsInvalid() {
        assertFalse(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(3, 3)));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=RulesEngineTest -DfailIfNoTests=false`
Expected: FAIL (RulesEngine class not found)

- [ ] **Step 3: Implement RulesEngine**

```java
package com.gotg.game;

import com.gotg.pieces.Rank;
import java.awt.Point;

public final class RulesEngine {

    private RulesEngine() {} // static utility class

    public static ChallengeResult resolveChallenge(Rank attacker, Rank defender) {
        // Flag vs Flag
        if (attacker == Rank.FLAG && defender == Rank.FLAG) {
            return ChallengeResult.BOTH_ELIMINATED;
        }

        // Flag always loses when attacking
        if (attacker == Rank.FLAG) {
            return ChallengeResult.DEFENDER_WINS;
        }

        // Anything attacking Flag wins
        if (defender == Rank.FLAG) {
            return ChallengeResult.ATTACKER_WINS;
        }

        // Spy attacking
        if (attacker == Rank.SPY) {
            if (defender == Rank.PRIVATE) {
                return ChallengeResult.DEFENDER_WINS;
            }
            if (defender == Rank.SPY) {
                return ChallengeResult.BOTH_ELIMINATED;
            }
            // Spy beats all officers (rank 3+)
            return ChallengeResult.ATTACKER_WINS;
        }

        // Private attacking
        if (attacker == Rank.PRIVATE) {
            if (defender == Rank.SPY) {
                return ChallengeResult.ATTACKER_WINS;
            }
            if (defender == Rank.PRIVATE) {
                return ChallengeResult.BOTH_ELIMINATED;
            }
            // Private loses to all officers
            return ChallengeResult.DEFENDER_WINS;
        }

        // Attacker is an officer (rank 3+)
        if (defender == Rank.SPY) {
            return ChallengeResult.DEFENDER_WINS; // Spy beats officers
        }

        if (defender == Rank.PRIVATE) {
            return ChallengeResult.ATTACKER_WINS;
        }

        // Officer vs Officer
        if (attacker.getValue() > defender.getValue()) {
            return ChallengeResult.ATTACKER_WINS;
        }
        if (attacker.getValue() == defender.getValue()) {
            return ChallengeResult.BOTH_ELIMINATED;
        }
        return ChallengeResult.DEFENDER_WINS;
    }

    public static boolean isValidMoveDirection(Point from, Point to) {
        int dx = Math.abs(to.x - from.x);
        int dy = Math.abs(to.y - from.y);
        return (dx + dy) == 1; // exactly one square orthogonal
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn test -Dtest=RulesEngineTest`
Expected: PASS (all tests)

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/gotg/game/RulesEngine.java src/test/java/com/gotg/game/RulesEngineTest.java
git commit -m "feat: add RulesEngine with challenge resolution and move validation"
```

---

### Task 6: BoardState

**Files:**
- Create: `src/main/java/com/gotg/game/BoardState.java`
- Create: `src/test/java/com/gotg/game/BoardStateTest.java`

- [ ] **Step 1: Write BoardStateTest**

```java
package com.gotg.game;

import com.gotg.pieces.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.awt.Point;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class BoardStateTest {

    private BoardState board;

    @BeforeEach
    void setUp() {
        board = new BoardState();
    }

    // --- Core operations ---

    @Test
    void placeAndGetPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Point pos = new Point(3, 4);
        board.placePiece(piece, pos);
        Optional<Piece> found = board.getPieceAt(pos);
        assertTrue(found.isPresent());
        assertEquals(piece, found.get());
    }

    @Test
    void getPieceAtEmptySquare() {
        assertEquals(Optional.empty(), board.getPieceAt(new Point(0, 0)));
    }

    @Test
    void placePieceSetsPositionOnPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Point pos = new Point(3, 4);
        board.placePiece(piece, pos);
        assertEquals(pos, piece.getPosition());
    }

    @Test
    void removePiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Point pos = new Point(3, 4);
        board.placePiece(piece, pos);
        Piece removed = board.removePiece(pos);
        assertEquals(piece, removed);
        assertEquals(Optional.empty(), board.getPieceAt(pos));
    }

    @Test
    void removePieceClearsPositionOnPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Point pos = new Point(3, 4);
        board.placePiece(piece, pos);
        board.removePiece(pos);
        assertNull(piece.getPosition());
    }

    @Test
    void removePieceFromEmptySquareReturnsNull() {
        assertNull(board.removePiece(new Point(0, 0)));
    }

    @Test
    void placePieceOutOfBoundsThrows() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        assertThrows(IllegalArgumentException.class,
            () -> board.placePiece(piece, new Point(-1, 0)));
        assertThrows(IllegalArgumentException.class,
            () -> board.placePiece(piece, new Point(9, 0)));
        assertThrows(IllegalArgumentException.class,
            () -> board.placePiece(piece, new Point(0, 8)));
    }

    // --- Move validation ---

    @Test
    void validOrthogonalMove() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(3, 4));
        assertTrue(board.isValidMove(new Point(3, 4), new Point(3, 5), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveOntoOwnPiece() {
        Piece p1 = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece p2 = new Piece(Rank.SERGEANT, Player.PLAYER_ONE);
        board.placePiece(p1, new Point(3, 4));
        board.placePiece(p2, new Point(3, 5));
        assertFalse(board.isValidMove(new Point(3, 4), new Point(3, 5), Player.PLAYER_ONE));
    }

    @Test
    void canMoveOntoEnemyPiece() {
        Piece p1 = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece p2 = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        board.placePiece(p1, new Point(3, 4));
        board.placePiece(p2, new Point(3, 5));
        assertTrue(board.isValidMove(new Point(3, 4), new Point(3, 5), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveDiagonally() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(3, 4));
        assertFalse(board.isValidMove(new Point(3, 4), new Point(4, 5), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveTwoSquares() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(3, 4));
        assertFalse(board.isValidMove(new Point(3, 4), new Point(3, 6), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveFromEmptySquare() {
        assertFalse(board.isValidMove(new Point(3, 4), new Point(3, 5), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveOpponentPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_TWO);
        board.placePiece(piece, new Point(3, 4));
        assertFalse(board.isValidMove(new Point(3, 4), new Point(3, 5), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveOutOfBounds() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(0, 0));
        assertFalse(board.isValidMove(new Point(0, 0), new Point(-1, 0), Player.PLAYER_ONE));
        assertFalse(board.isValidMove(new Point(0, 0), new Point(0, -1), Player.PLAYER_ONE));
    }

    // --- Legal moves ---

    @Test
    void getLegalMovesForCenterPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(4, 4));
        List<Point> moves = board.getLegalMoves(new Point(4, 4));
        assertEquals(4, moves.size());
    }

    @Test
    void getLegalMovesForCornerPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(0, 0));
        List<Point> moves = board.getLegalMoves(new Point(0, 0));
        assertEquals(2, moves.size()); // right and down only
    }

    @Test
    void getLegalMovesForEdgePiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(0, 4));
        List<Point> moves = board.getLegalMoves(new Point(0, 4));
        assertEquals(3, moves.size()); // up, down, right
    }

    @Test
    void getLegalMovesExcludesOwnPieces() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece blocker = new Piece(Rank.SERGEANT, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(4, 4));
        board.placePiece(blocker, new Point(4, 5));
        List<Point> moves = board.getLegalMoves(new Point(4, 4));
        assertFalse(moves.contains(new Point(4, 5)));
        assertEquals(3, moves.size()); // up, left, right
    }

    @Test
    void getLegalMovesIncludesEnemySquares() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece enemy = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        board.placePiece(piece, new Point(4, 4));
        board.placePiece(enemy, new Point(4, 5));
        List<Point> moves = board.getLegalMoves(new Point(4, 4));
        assertTrue(moves.contains(new Point(4, 5)));
    }

    @Test
    void getLegalMovesForEmptySquareIsEmpty() {
        List<Point> moves = board.getLegalMoves(new Point(4, 4));
        assertTrue(moves.isEmpty());
    }

    // --- Challenge execution ---

    @Test
    void executeChallengeAttackerWins() {
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        ChallengeResult result = board.executeChallenge(attacker, defender);
        assertEquals(ChallengeResult.ATTACKER_WINS, result);
        assertEquals(Optional.of(attacker), board.getPieceAt(new Point(3, 5)));
        assertEquals(Optional.empty(), board.getPieceAt(new Point(3, 4)));
    }

    @Test
    void executeChallengeDefenderWins() {
        Piece attacker = new Piece(Rank.SERGEANT, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.CAPTAIN, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        ChallengeResult result = board.executeChallenge(attacker, defender);
        assertEquals(ChallengeResult.DEFENDER_WINS, result);
        assertEquals(Optional.of(defender), board.getPieceAt(new Point(3, 5)));
        assertEquals(Optional.empty(), board.getPieceAt(new Point(3, 4)));
    }

    @Test
    void executeChallengeBothEliminated() {
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.CAPTAIN, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        ChallengeResult result = board.executeChallenge(attacker, defender);
        assertEquals(ChallengeResult.BOTH_ELIMINATED, result);
        assertEquals(Optional.empty(), board.getPieceAt(new Point(3, 4)));
        assertEquals(Optional.empty(), board.getPieceAt(new Point(3, 5)));
    }

    @Test
    void executeChallengeRevealsBothPieces() {
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        board.executeChallenge(attacker, defender);
        assertTrue(attacker.isRevealed());
        assertTrue(defender.isRevealed());
    }

    @Test
    void executeChallengeTracksCapturedPieces() {
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        board.executeChallenge(attacker, defender);
        assertTrue(board.getCapturedPieces(Player.PLAYER_ONE).contains(defender));
    }

    // --- Win detection helpers ---

    @Test
    void isFlagAtEnemyBackRowTrue() {
        // Player 1's enemy back row is row 0 (Player 2's territory)
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        board.placePiece(flag, new Point(4, 0));
        assertTrue(board.isFlagAtEnemyBackRow(Player.PLAYER_ONE));
    }

    @Test
    void isFlagAtEnemyBackRowFalse() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        board.placePiece(flag, new Point(4, 4));
        assertFalse(board.isFlagAtEnemyBackRow(Player.PLAYER_ONE));
    }

    @Test
    void isFlagAtEnemyBackRowForPlayerTwo() {
        // Player 2's enemy back row is row 7 (Player 1's territory)
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        board.placePiece(flag, new Point(4, 7));
        assertTrue(board.isFlagAtEnemyBackRow(Player.PLAYER_TWO));
    }

    @Test
    void capturedPiecesTracked() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.addCapturedPiece(piece, Player.PLAYER_TWO);
        assertTrue(board.getCapturedPieces(Player.PLAYER_TWO).contains(piece));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=BoardStateTest -DfailIfNoTests=false`
Expected: FAIL

- [ ] **Step 3: Implement BoardState**

```java
package com.gotg.game;

import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import java.awt.Point;
import java.util.*;

public class BoardState {
    public static final int COLS = 9;
    public static final int ROWS = 8;

    private final Piece[][] grid;
    private final List<Piece> capturedByP1;
    private final List<Piece> capturedByP2;

    public BoardState() {
        this.grid = new Piece[ROWS][COLS];
        this.capturedByP1 = new ArrayList<>();
        this.capturedByP2 = new ArrayList<>();
    }

    public Optional<Piece> getPieceAt(Point pos) {
        if (!isInBounds(pos)) return Optional.empty();
        return Optional.ofNullable(grid[pos.y][pos.x]);
    }

    public void placePiece(Piece piece, Point pos) {
        if (!isInBounds(pos)) {
            throw new IllegalArgumentException("Position out of bounds: " + pos);
        }
        grid[pos.y][pos.x] = piece;
        piece.setPosition(pos);
    }

    public Piece removePiece(Point pos) {
        if (!isInBounds(pos)) return null;
        Piece piece = grid[pos.y][pos.x];
        if (piece != null) {
            grid[pos.y][pos.x] = null;
            piece.setPosition(null);
        }
        return piece;
    }

    public boolean isValidMove(Point from, Point to, Player player) {
        if (!isInBounds(from) || !isInBounds(to)) return false;
        if (!RulesEngine.isValidMoveDirection(from, to)) return false;
        Optional<Piece> attackerOpt = getPieceAt(from);
        if (attackerOpt.isEmpty()) return false;
        Piece attacker = attackerOpt.get();
        if (attacker.getOwner() != player) return false;
        Optional<Piece> targetOpt = getPieceAt(to);
        if (targetOpt.isPresent() && targetOpt.get().getOwner() == player) return false;
        return true;
    }

    public List<Point> getLegalMoves(Point from) {
        Optional<Piece> pieceOpt = getPieceAt(from);
        if (pieceOpt.isEmpty()) return List.of();
        Piece piece = pieceOpt.get();
        List<Point> moves = new ArrayList<>();
        int[][] deltas = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        for (int[] d : deltas) {
            Point to = new Point(from.x + d[0], from.y + d[1]);
            if (isValidMove(from, to, piece.getOwner())) {
                moves.add(to);
            }
        }
        return moves;
    }

    public ChallengeResult executeChallenge(Piece attacker, Piece defender) {
        ChallengeResult result = RulesEngine.resolveChallenge(attacker.getRank(), defender.getRank());
        Point fromPos = attacker.getPosition();
        Point toPos = defender.getPosition();
        attacker.setRevealed(true);
        defender.setRevealed(true);

        switch (result) {
            case ATTACKER_WINS -> {
                removePiece(toPos);
                removePiece(fromPos);
                placePiece(attacker, toPos);
                addCapturedPiece(defender, attacker.getOwner());
            }
            case DEFENDER_WINS -> {
                removePiece(fromPos);
                addCapturedPiece(attacker, defender.getOwner());
            }
            case BOTH_ELIMINATED -> {
                removePiece(fromPos);
                removePiece(toPos);
                addCapturedPiece(attacker, defender.getOwner());
                addCapturedPiece(defender, attacker.getOwner());
            }
        }
        return result;
    }

    public boolean isFlagAtEnemyBackRow(Player player) {
        int enemyBackRow = (player == Player.PLAYER_ONE) ? 0 : ROWS - 1;
        for (int x = 0; x < COLS; x++) {
            Optional<Piece> pieceOpt = getPieceAt(new Point(x, enemyBackRow));
            if (pieceOpt.isPresent()
                && pieceOpt.get().getRank() == Rank.FLAG
                && pieceOpt.get().getOwner() == player) {
                return true;
            }
        }
        return false;
    }

    public void addCapturedPiece(Piece piece, Player capturedBy) {
        if (capturedBy == Player.PLAYER_ONE) {
            capturedByP1.add(piece);
        } else {
            capturedByP2.add(piece);
        }
    }

    public List<Piece> getCapturedPieces(Player capturedBy) {
        return (capturedBy == Player.PLAYER_ONE)
            ? Collections.unmodifiableList(capturedByP1)
            : Collections.unmodifiableList(capturedByP2);
    }

    private boolean isInBounds(Point pos) {
        return pos.x >= 0 && pos.x < COLS && pos.y >= 0 && pos.y < ROWS;
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn test -Dtest=BoardStateTest`
Expected: PASS (all tests)

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/gotg/game/BoardState.java src/test/java/com/gotg/game/BoardStateTest.java
git commit -m "feat: add BoardState with move validation, challenge execution, and win detection"
```

---

### Task 7: Event Interfaces

**Files:**
- Create: `src/main/java/com/gotg/events/GameStateListener.java`
- Create: `src/main/java/com/gotg/events/AnimationListener.java`

- [ ] **Step 1: Create GameStateListener**

```java
package com.gotg.events;

import com.gotg.game.GameState;
import com.gotg.game.WinCondition;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import java.awt.Point;

public interface GameStateListener {
    void onStateChanged(GameState oldState, GameState newState);
    void onBoardChanged();
    void onPieceRevealed(Point position, Piece piece);
    void onTurnChanged(Player newPlayer);
    void onGameOver(WinCondition condition, Player winner);
}
```

- [ ] **Step 2: Create AnimationListener**

```java
package com.gotg.events;

public interface AnimationListener {
    void onAnimationStarted(AnimationType type);
    void onAnimationCompleted(AnimationType type);

    enum AnimationType {
        MOVE, CHALLENGE, FLAG_CAPTURE, PULSE
    }
}
```

- [ ] **Step 3: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/gotg/events/
git commit -m "feat: add GameStateListener and AnimationListener interfaces"
```

---

### Task 8: GameController

**Files:**
- Create: `src/main/java/com/gotg/game/GameController.java`
- Create: `src/test/java/com/gotg/game/GameControllerTest.java`

- [ ] **Step 1: Write GameControllerTest**

```java
package com.gotg.game;

import com.gotg.events.GameStateListener;
import com.gotg.pieces.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class GameControllerTest {

    private GameController controller;
    private TestListener listener;

    static class TestListener implements GameStateListener {
        List<GameState> stateChanges = new ArrayList<>();
        int boardChanges = 0;
        Player lastTurn = null;
        WinCondition winCondition = null;
        Player winner = null;

        @Override public void onStateChanged(GameState old, GameState newState) { stateChanges.add(newState); }
        @Override public void onBoardChanged() { boardChanges++; }
        @Override public void onPieceRevealed(Point pos, Piece piece) {}
        @Override public void onTurnChanged(Player player) { lastTurn = player; }
        @Override public void onGameOver(WinCondition cond, Player w) { winCondition = cond; winner = w; }
    }

    @BeforeEach
    void setUp() {
        controller = new GameController();
        listener = new TestListener();
        controller.addListener(listener);
    }

    @Test
    void startsInMainMenu() {
        assertEquals(GameState.MAIN_MENU, controller.getCurrentState());
    }

    @Test
    void transitionToSetupPhase() {
        controller.transitionTo(GameState.SETUP_PHASE);
        assertEquals(GameState.SETUP_PHASE, controller.getCurrentState());
        assertTrue(listener.stateChanges.contains(GameState.SETUP_PHASE));
    }

    @Test
    void transitionToPlayerTurn() {
        controller.transitionTo(GameState.SETUP_PHASE);
        controller.transitionTo(GameState.PLAYER_TURN);
        assertEquals(GameState.PLAYER_TURN, controller.getCurrentState());
        assertEquals(Player.PLAYER_ONE, controller.getCurrentPlayer());
    }

    @Test
    void selectPieceAtPosition() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(piece, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerSelectPiece(new Point(4, 4));
        assertEquals(new Point(4, 4), controller.getSelectedPosition());
    }

    @Test
    void cannotSelectInMainMenu() {
        controller.playerSelectPiece(new Point(4, 4));
        assertNull(controller.getSelectedPosition());
    }

    @Test
    void cannotSelectEnemyPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_TWO);
        controller.getBoardState().placePiece(piece, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerSelectPiece(new Point(4, 4));
        assertNull(controller.getSelectedPosition());
    }

    @Test
    void movePieceUpdatesBoard() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(piece, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(4, 4), new Point(4, 5));
        assertTrue(controller.getBoardState().getPieceAt(new Point(4, 5)).isPresent());
        assertTrue(listener.boardChanges > 0);
    }

    @Test
    void movePieceSwitchesTurn() {
        Piece p1 = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece p2 = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        controller.getBoardState().placePiece(p1, new Point(4, 4));
        controller.getBoardState().placePiece(p2, new Point(3, 0));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(4, 4), new Point(4, 5));
        assertEquals(Player.PLAYER_TWO, controller.getCurrentPlayer());
    }

    @Test
    void flagCaptureTriggersGameOver() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece attacker = new Piece(Rank.PRIVATE, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(4, 5));
        controller.getBoardState().placePiece(attacker, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(4, 4), new Point(4, 5));
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_CAPTURED, listener.winCondition);
        assertEquals(Player.PLAYER_ONE, listener.winner);
    }

    @Test
    void flagMarchTriggersGameOver() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(4, 1));
        controller.transitionTo(GameState.PLAYER_TURN);
        // Move flag to enemy back row (row 0)
        controller.getBoardState().removePiece(new Point(4, 1));
        controller.getBoardState().placePiece(flag, new Point(4, 0));
        controller.checkWinCondition();
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_MARCH, listener.winCondition);
    }

    @Test
    void startGameResetsState() {
        controller.transitionTo(GameState.GAME_OVER);
        controller.startGame();
        assertEquals(GameState.SETUP_PHASE, controller.getCurrentState());
        assertNull(controller.getSelectedPosition());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=GameControllerTest -DfailIfNoTests=false`
Expected: FAIL

- [ ] **Step 3: Implement GameController**

```java
package com.gotg.game;

import com.gotg.events.GameStateListener;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

public class GameController {
    private GameState currentState = GameState.MAIN_MENU;
    private BoardState boardState = new BoardState();
    private Player currentPlayer = Player.PLAYER_ONE;
    private Point selectedPosition;
    private final List<GameStateListener> listeners = new ArrayList<>();

    public GameState getCurrentState() { return currentState; }
    public BoardState getBoardState() { return boardState; }
    public Player getCurrentPlayer() { return currentPlayer; }
    public Point getSelectedPosition() { return selectedPosition; }

    public void addListener(GameStateListener listener) {
        listeners.add(listener);
    }

    public void removeListener(GameStateListener listener) {
        listeners.remove(listener);
    }

    public void transitionTo(GameState newState) {
        GameState oldState = currentState;
        currentState = newState;
        notifyStateChanged(oldState, newState);
        if (newState == GameState.PLAYER_TURN) {
            notifyTurnChanged(currentPlayer);
        }
    }

    public void playerSelectPiece(Point position) {
        if (currentState != GameState.PLAYER_TURN) return;
        if (boardState.getPieceAt(position).isPresent()
            && boardState.getPieceAt(position).get().getOwner() == currentPlayer) {
            selectedPosition = position;
        }
    }

    public void playerMovePiece(Point from, Point to) {
        if (currentState != GameState.PLAYER_TURN) return;
        if (!boardState.isValidMove(from, to, currentPlayer)) return;

        Piece attacker = boardState.getPieceAt(from).get();
        Piece target = boardState.getPieceAt(to).orElse(null);

        if (target != null && target.getOwner() != currentPlayer) {
            transitionTo(GameState.CHALLENGE_RESOLUTION);
            boardState.executeChallenge(attacker, target);
            notifyBoardChanged();
            notifyPieceRevealed(to, attacker);

            if (target.getRank() == Rank.FLAG) {
                transitionTo(GameState.GAME_OVER);
                notifyGameOver(WinCondition.FLAG_CAPTURED, currentPlayer);
                return;
            }
        } else {
            boardState.removePiece(from);
            boardState.placePiece(attacker, to);
            notifyBoardChanged();
        }

        selectedPosition = null;
        checkWinCondition();
        if (currentState != GameState.GAME_OVER) {
            currentPlayer = currentPlayer.opponent();
            transitionTo(GameState.PLAYER_TURN);
        }
    }

    public void checkWinCondition() {
        if (boardState.isFlagAtEnemyBackRow(currentPlayer)) {
            transitionTo(GameState.GAME_OVER);
            notifyGameOver(WinCondition.FLAG_MARCH, currentPlayer);
        }
    }

    public void startGame() {
        boardState = new BoardState();
        currentPlayer = Player.PLAYER_ONE;
        selectedPosition = null;
        transitionTo(GameState.SETUP_PHASE);
    }

    private void notifyStateChanged(GameState oldState, GameState newState) {
        for (GameStateListener l : listeners) {
            l.onStateChanged(oldState, newState);
        }
    }

    private void notifyBoardChanged() {
        for (GameStateListener l : listeners) {
            l.onBoardChanged();
        }
    }

    private void notifyPieceRevealed(Point position, Piece piece) {
        for (GameStateListener l : listeners) {
            l.onPieceRevealed(position, piece);
        }
    }

    private void notifyTurnChanged(Player player) {
        for (GameStateListener l : listeners) {
            l.onTurnChanged(player);
        }
    }

    private void notifyGameOver(WinCondition condition, Player winner) {
        for (GameStateListener l : listeners) {
            l.onGameOver(condition, winner);
        }
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn test -Dtest=GameControllerTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/gotg/game/GameController.java src/test/java/com/gotg/game/GameControllerTest.java
git commit -m "feat: add GameController with state machine and observer pattern"
```

---

### Task 9: Constants

**Files:**
- Create: `src/main/java/com/gotg/data/Constants.java`

- [ ] **Step 1: Create Constants**

```java
package com.gotg.data;

import java.awt.Color;

public final class Constants {
    private Constants() {}

    // Board dimensions
    public static final int BOARD_COLS = 9;
    public static final int BOARD_ROWS = 8;
    public static final int SETUP_ROWS = 3;

    // Colors - Board
    public static final Color BOARD_BG = new Color(0x8B6914);
    public static final Color SQUARE_LIGHT = new Color(0xD4A853);
    public static final Color SQUARE_DARK = new Color(0xB8892D);
    public static final Color GRID_LINES = new Color(0x5C3D0A);

    // Colors - UI
    public static final Color UI_PANEL_BG = new Color(0x2B1A0A);
    public static final Color ACCENT_BRASS = new Color(0xF0C040);
    public static final Color TEXT_PRIMARY = new Color(0xFFF8E7);
    public static final Color HIGHLIGHT_GOLD = new Color(0xFFD700);

    // Colors - Players
    public static final Color PLAYER_ONE_COLOR = Color.decode("#1A2A6C");
    public static final Color PLAYER_TWO_COLOR = Color.decode("#6C1A1A");

    // Animation timing (milliseconds)
    public static final int MOVE_ANIMATION_MS = 200;
    public static final int FLIP_PHASE_MS = 150;
    public static final int RESULT_DISPLAY_MS = 1200;
    public static final int FADE_OUT_MS = 300;
    public static final int AI_DELAY_MIN_MS = 600;
    public static final int AI_DELAY_MAX_MS = 900;

    // Rendering
    public static final int CELL_SIZE = 72;
    public static final int PIECE_MARGIN = 4;
    public static final int GOLD_STROKE_WIDTH = 2;
    public static final int PULSE_FPS = 30;
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/data/Constants.java
git commit -m "feat: add Constants with board dims, colors, and animation timing"
```

---

### Task 10: Formation System

**Files:**
- Create: `src/main/java/com/gotg/data/FormationPreset.java`
- Create: `src/main/java/com/gotg/data/FormationTemplates.java`
- Create: `src/test/java/com/gotg/data/FormationTest.java`

> **Spec correction:** The design spec's Blitz and Mirage formations have only 5 PVTs (20 pieces total). The corrected formations below have 6 PVTs (21 pieces) to match the piece table.

- [ ] **Step 1: Write FormationTest**

```java
package com.gotg.data;

import com.gotg.pieces.Rank;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.junit.jupiter.api.Assertions.*;

class FormationTest {

    @ParameterizedTest
    @EnumSource(FormationPreset.class)
    void formationHas21Pieces(FormationPreset preset) {
        Rank[][] formation = FormationTemplates.getFormation(preset);
        int total = 0;
        for (Rank[] row : formation) {
            for (Rank rank : row) {
                if (rank != null) total++;
            }
        }
        assertEquals(21, total);
    }

    @ParameterizedTest
    @EnumSource(FormationPreset.class)
    void formationHasCorrectRankCounts(FormationPreset preset) {
        Rank[][] formation = FormationTemplates.getFormation(preset);
        int[] counts = new int[Rank.values().length];
        for (Rank[] row : formation) {
            for (Rank rank : row) {
                if (rank != null) counts[rank.ordinal()]++;
            }
        }
        assertEquals(2, counts[Rank.SPY.ordinal()], "SPY count");
        assertEquals(1, counts[Rank.FLAG.ordinal()], "FLAG count");
        assertEquals(6, counts[Rank.PRIVATE.ordinal()], "PVT count");
        // Each officer appears exactly once
        for (Rank rank : Rank.values()) {
            if (rank.isOfficer()) {
                assertEquals(1, counts[rank.ordinal()], rank.name() + " count");
            }
        }
    }

    @ParameterizedTest
    @EnumSource(FormationPreset.class)
    void formationHasThreeRows(FormationPreset preset) {
        Rank[][] formation = FormationTemplates.getFormation(preset);
        assertEquals(3, formation.length);
    }

    @ParameterizedTest
    @EnumSource(FormationPreset.class)
    void formationHasNineCols(FormationPreset preset) {
        Rank[][] formation = FormationTemplates.getFormation(preset);
        for (Rank[] row : formation) {
            assertEquals(9, row.length);
        }
    }

    @Test
    void randomizePreservesPieceCount() {
        for (FormationPreset preset : FormationPreset.values()) {
            Rank[][] base = FormationTemplates.getFormation(preset);
            Rank[][] randomized = FormationTemplates.randomizeFormation(base);
            int baseCount = 0, randCount = 0;
            for (Rank[] row : base) for (Rank r : row) if (r != null) baseCount++;
            for (Rank[] row : randomized) for (Rank r : row) if (r != null) randCount++;
            assertEquals(baseCount, randCount, preset.name() + " randomize preserves count");
        }
    }

    @Test
    void randomizePreservesRankCounts() {
        for (FormationPreset preset : FormationPreset.values()) {
            Rank[][] base = FormationTemplates.getFormation(preset);
            Rank[][] randomized = FormationTemplates.randomizeFormation(base);
            int[] baseCounts = new int[Rank.values().length];
            int[] randCounts = new int[Rank.values().length];
            for (Rank[] row : base) for (Rank r : row) if (r != null) baseCounts[r.ordinal()]++;
            for (Rank[] row : randomized) for (Rank r : row) if (r != null) randCounts[r.ordinal()]++;
            assertArrayEquals(baseCounts, randCounts, preset.name() + " randomize preserves rank counts");
        }
    }

    @Test
    void randomizeDoesNotModifyOriginal() {
        Rank[][] base = FormationTemplates.getFormation(FormationPreset.FORTRESS);
        Rank[][] copy = new Rank[base.length][];
        for (int i = 0; i < base.length; i++) copy[i] = base[i].clone();
        FormationTemplates.randomizeFormation(base);
        for (int i = 0; i < base.length; i++) {
            assertArrayEquals(copy[i], base[i], "Original formation should not be modified");
        }
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=FormationTest -DfailIfNoTests=false`
Expected: FAIL

- [ ] **Step 3: Create FormationPreset**

```java
package com.gotg.data;

public enum FormationPreset {
    FORTRESS,
    BLITZ,
    MIRAGE
}
```

- [ ] **Step 4: Create FormationTemplates**

```java
package com.gotg.data;

import com.gotg.pieces.Rank;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class FormationTemplates {
    private static final Random RANDOM = new Random();

    private FormationTemplates() {}

    public static Rank[][] getFormation(FormationPreset preset) {
        return switch (preset) {
            case FORTRESS -> new Rank[][] {
                { null,                    Rank.PRIVATE,             Rank.SPY,                 Rank.GENERAL_OF_ARMY,     Rank.FLAG,               Rank.SPY,                 Rank.PRIVATE,             null,                    null           },
                { Rank.GENERAL,            Rank.LIEUTENANT_GENERAL,  Rank.MAJOR_GENERAL,       Rank.BRIGADIER_GENERAL,   Rank.COLONEL,            Rank.LIEUTENANT_COLONEL,  Rank.MAJOR,               Rank.CAPTAIN,            Rank.FIRST_LIEUTENANT },
                { Rank.PRIVATE,            Rank.PRIVATE,             Rank.PRIVATE,             Rank.SECOND_LIEUTENANT,   Rank.SERGEANT,           Rank.PRIVATE,             null,                    null,                    null           }
            };
            case BLITZ -> new Rank[][] {
                { Rank.FLAG,               Rank.PRIVATE,             Rank.PRIVATE,             null,                    null,                    null,                    null,                    Rank.PRIVATE,            null           },
                { Rank.SPY,                Rank.GENERAL_OF_ARMY,     Rank.GENERAL,             Rank.LIEUTENANT_GENERAL,  Rank.MAJOR_GENERAL,      Rank.BRIGADIER_GENERAL,   Rank.COLONEL,            Rank.LIEUTENANT_COLONEL, Rank.SPY       },
                { Rank.PRIVATE,            Rank.PRIVATE,             Rank.MAJOR,               Rank.CAPTAIN,            Rank.FIRST_LIEUTENANT,   Rank.SECOND_LIEUTENANT,   Rank.SERGEANT,           Rank.PRIVATE,            null           }
            };
            case MIRAGE -> new Rank[][] {
                { null,                    null,                    Rank.PRIVATE,             Rank.PRIVATE,            Rank.FLAG,               Rank.PRIVATE,             Rank.PRIVATE,            null,                    null           },
                { Rank.SPY,                Rank.GENERAL_OF_ARMY,     Rank.GENERAL,             Rank.LIEUTENANT_GENERAL,  Rank.MAJOR_GENERAL,      Rank.BRIGADIER_GENERAL,   Rank.COLONEL,            Rank.LIEUTENANT_COLONEL, Rank.SPY       },
                { Rank.PRIVATE,            Rank.PRIVATE,             null,                    Rank.MAJOR,               Rank.CAPTAIN,            Rank.FIRST_LIEUTENANT,   Rank.SECOND_LIEUTENANT,  Rank.SERGEANT,           null           }
            };
        };
    }

    public static Rank[][] randomizeFormation(Rank[][] base) {
        Rank[][] result = deepCopy(base);
        swapFlagWithRandomPrivate(result);
        swapSpiesToRandomPositions(result);
        shufflePrivates(result);
        return result;
    }

    private static Rank[][] deepCopy(Rank[][] original) {
        Rank[][] copy = new Rank[original.length][];
        for (int i = 0; i < original.length; i++) {
            copy[i] = original[i].clone();
        }
        return copy;
    }

    private static void swapFlagWithRandomPrivate(Rank[][] formation) {
        java.awt.Point flagPos = findRank(formation, Rank.FLAG);
        if (flagPos == null) return;

        List<java.awt.Point> pvtPositions = new ArrayList<>();
        for (int x = 0; x < formation[0].length; x++) {
            if (formation[0][x] == Rank.PRIVATE) {
                pvtPositions.add(new java.awt.Point(x, 0));
            }
        }
        if (pvtPositions.isEmpty()) return;

        java.awt.Point swapTarget = pvtPositions.get(RANDOM.nextInt(pvtPositions.size()));
        Rank temp = formation[flagPos.y][flagPos.x];
        formation[flagPos.y][flagPos.x] = formation[swapTarget.y][swapTarget.x];
        formation[swapTarget.y][swapTarget.x] = temp;
    }

    private static void swapSpiesToRandomPositions(Rank[][] formation) {
        List<java.awt.Point> allPositions = new ArrayList<>();
        for (int y = 0; y < formation.length; y++) {
            for (int x = 0; x < formation[y].length; x++) {
                allPositions.add(new java.awt.Point(x, y));
            }
        }

        // Find current spy positions and remove them from swap candidates
        List<java.awt.Point> spyPositions = new ArrayList<>();
        for (int y = 0; y < formation.length; y++) {
            for (int x = 0; x < formation[y].length; x++) {
                if (formation[y][x] == Rank.SPY) {
                    spyPositions.add(new java.awt.Point(x, y));
                }
            }
        }

        // Swap each spy with a random non-spy position across all 3 rows
        for (java.awt.Point spyPos : spyPositions) {
            List<java.awt.Point> candidates = new ArrayList<>();
            for (java.awt.Point pos : allPositions) {
                if (formation[pos.y][pos.x] != Rank.SPY) {
                    candidates.add(pos);
                }
            }
            java.awt.Point target = candidates.get(RANDOM.nextInt(candidates.size()));
            Rank temp = formation[spyPos.y][spyPos.x];
            formation[spyPos.y][spyPos.x] = formation[target.y][target.x];
            formation[target.y][target.x] = temp;
        }
    }

    private static void shufflePrivates(Rank[][] formation) {
        List<java.awt.Point> pvtPositions = new ArrayList<>();
        for (int y = 0; y < formation.length; y++) {
            for (int x = 0; x < formation[y].length; x++) {
                if (formation[y][x] == Rank.PRIVATE) {
                    pvtPositions.add(new java.awt.Point(x, y));
                }
            }
        }

        // Fisher-Yates shuffle of PVT positions
        for (int i = pvtPositions.size() - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            java.awt.Point a = pvtPositions.get(i);
            java.awt.Point b = pvtPositions.get(j);
            Rank temp = formation[a.y][a.x];
            formation[a.y][a.x] = formation[b.y][b.x];
            formation[b.y][b.x] = temp;
        }
    }

    private static java.awt.Point findRank(Rank[][] formation, Rank target) {
        for (int y = 0; y < formation.length; y++) {
            for (int x = 0; x < formation[y].length; x++) {
                if (formation[y][x] == target) {
                    return new java.awt.Point(x, y);
                }
            }
        }
        return null;
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `mvn test -Dtest=FormationTest`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/gotg/data/FormationPreset.java src/main/java/com/gotg/data/FormationTemplates.java src/test/java/com/gotg/data/FormationTest.java
git commit -m "feat: add formation system with Fortress, Blitz, and Mirage presets + randomization"
```

---

### Task 11: App Entry Point

**Files:**
- Modify: `src/main/java/com/gotg/main/App.java`

- [ ] **Step 1: Update App.java to launch JFrame**

```java
package com.gotg.main;

import com.gotg.data.Constants;
import javax.swing.*;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Game of the Generals");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(900, 700);
            frame.setLocationRelativeTo(null);
            frame.getContentPane().setBackground(Constants.UI_PANEL_BG);
            frame.setVisible(true);
            System.out.println("Game of the Generals - launched");
        });
    }
}
```

- [ ] **Step 2: Verify build and run**

Run: `mvn clean package`
Expected: `BUILD SUCCESS`

Run: `java -jar target/game-of-generals-1.0.0.jar`
Expected: Window opens with dark background, console prints "Game of the Generals - launched"

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/main/App.java
git commit -m "feat: add JFrame launch in App entry point"
```

---

### Task 12: Run All Tests

- [ ] **Step 1: Run full test suite**

Run: `mvn test`
Expected: All tests pass (RulesEngineTest, BoardStateTest, GameControllerTest, RankTest, PlayerTest, PieceTest, FormationTest)

- [ ] **Step 2: Fix any failures**

If any test fails, read the failure message, fix the implementation, and re-run.

- [ ] **Step 3: Commit (only if fixes were needed)**

```bash
git add -A
git commit -m "fix: resolve test failures from full suite run"
```

---

## Self-Review Checklist

- [x] **Spec coverage:** All sections from the design spec's "File Checklist" for data, game logic, game control, and events are covered by tasks.
- [x] **Placeholder scan:** No TBD, TODO, "implement later", or vague steps found.
- [x] **Type consistency:** `Rank.getValue()`, `Rank.getSymbol()`, `Rank.getCount()`, `Rank.isOfficer()` used consistently. `Player.opponent()` used for turn switching. `ChallengeResult` enum values match test assertions. `BoardState` uses `Point(x, y)` where x=col, y=row consistently. `GameController.playerMovePiece()` uses same parameter order as `BoardState.isValidMove()`.
- [x] **Spec corrections:** Blitz formation row 0 position 2 changed from null to PVT. Mirage formation row 0 position 6 changed from null to PVT. Both formations now have 21 pieces (6 PVTs).