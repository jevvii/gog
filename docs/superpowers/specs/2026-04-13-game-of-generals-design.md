# Game of the Generals - Design Document

**Date:** 2026-04-13
**Build Tool:** Maven
**Java Version:** 17+
**UI Framework:** Java Swing (javax.swing.Timer for animations)

---

## 1. Executive Summary

A complete desktop implementation of the Filipino strategy board game "Game of the Generals" with:
- Classic wooden visual theme with custom rendering
- 4 AI difficulty levels from random to omniscient
- Drag-and-drop setup with formation presets
- Card-flip challenge animations
- Interactive tutorial system
- In-game playbook overlay

---

## 2. Revised Piece Hierarchy (CORRECTED)

### Challenge Resolution Rules

| Attacker | Defender | Result | Notes |
|----------|----------|--------|-------|
| Higher rank | Lower rank (not special) | Higher wins | Standard hierarchy |
| Equal rank | Equal rank | BOTH eliminated | Draw |
| Spy (0) | Officer (3-14) | Spy wins | Spy eliminates ALL officers |
| Spy (0) | Flag (1) | Spy wins | Spy captures Flag |
| Spy (0) | Private (2) | Private wins | ONLY piece that beats Spy |
| Private (2) | Spy (0) | Private wins | Private eliminates Spy |
| Private (2) | Flag (1) | Private wins | Private captures Flag |
| Private (2) | Officer (3+) | Officer wins | Private loses to all officers |
| Any | Flag (1) | Attacker wins | Flag loses to everything |

### Full Piece Table

| Rank | Name | Symbol | Count | Special |
|------|------|--------|-------|---------|
| 14 | General of the Army | GoA | 1 | Highest officer |
| 13 | General | GEN | 1 | Officer |
| 12 | Lieutenant General | LTG | 1 | Officer |
| 11 | Major General | MG | 1 | Officer |
| 10 | Brigadier General | BG | 1 | Officer |
| 9 | Colonel | COL | 1 | Officer |
| 8 | Lieutenant Colonel | LTC | 1 | Officer |
| 7 | Major | MAJ | 1 | Officer |
| 6 | Captain | CPT | 1 | Officer |
| 5 | 1st Lieutenant | 1LT | 1 | Officer |
| 4 | 2nd Lieutenant | 2LT | 1 | Officer |
| 3 | Sergeant | SGT | 1 | Officer (lowest) |
| 2 | Private | PVT | 6 | Beats Spy and Flag only |
| 1 | Flag | FLAG | 1 | Loses to all; can move (house rule) |
| 0 | Spy | SPY | 2 | Beats officers (3-14) and Flag; loses to Private |

**Total pieces per player:** 21

---

## 3. Package Structure

```
com.gotg
├── main              → App entry point, JFrame initialization
├── data              → Constants, formations, piece registry
├── game              → Board state, rules engine, turn manager, win conditions
├── pieces            → Piece class, Rank enum, piece types
├── ai                → AI strategies and knowledge model
├── ui                → Swing screens and panels
│   ├── screens       → Main menu, game, setup, victory, tutorial
│   ├── components    → Board panel, piece renderer, side panel
│   └── animation     → Timer-based animation engine
└── events            → Observer/Listener interfaces
```

---

## 4. Core Architecture

### 4.1 Separation of Concerns

**Game Logic Layer** (testable without Swing):
- `BoardState` - pure data representation
- `RulesEngine` - challenge resolution, move validation
- `WinCondition` - victory checking
- `GameController` - state machine, turn management

**Presentation Layer** (Swing):
- Screens and panels observe GameController
- All rendering via custom `paintComponent()`
- Animation engine uses `javax.swing.Timer`

### 4.2 State Machine

```
                    ┌─────────────────────────────────────────────────────┐
                    │                                                     │
                    ▼                                                     │
┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┤
│MAIN_MENU │───▶│ SETUP    │───▶│ PLAYER   │───▶│ANIMATING │───▶│CHALLENGE │
└──────────┘    └──────────┘    └──────────┘    └──────────┘    │RESOLUTION│
     ▲                    │            ▲                          └────┬─────┘
     │                    │            │                               │
     │                    │            └───────────────────────────────┤
     │                    │            │          ┌──────────┐         │
     │                    │            └─────────▶│AI_THINKING│         │
     │                    │                         └────┬─────┘         │
     │                    │                              │               │
     │                    │                         ┌────▼─────┐          │
     │                    │                         │ANIMATING │◄─────────┘
     │                    │                         └────┬─────┘
     │                    │                              │
     │                    │    ┌──────────────────────────┘
     │                    │    │     ┌──────────┐
     │                    │    └────▶│CHECK_WIN │
     │                    │          └────┬─────┘
     │                    │               │ win?
     │                    │          yes ▼
     │                    │       ┌──────────┐
     │                    └──────▶│GAME_OVER │
     │                           └────┬─────┘
     │                                │
     └────────────────────────────────┘
```

**State Rules:**
- Player input blocked during ANIMATING, AI_THINKING, CHALLENGE_RESOLUTION
- All transitions logged to console
- GAME_OVER shows Victory Screen after 1s delay

---

## 5. Key Classes

### 5.1 Data Layer

```java
// Constants.java - All magic numbers here
public final class Constants {
    // Board
    public static final int BOARD_COLS = 9;
    public static final int BOARD_ROWS = 8;
    public static final int SETUP_ROWS = 3;

    // Colors (swing Color objects)
    public static final Color BOARD_BG = new Color(0x8B6914);
    public static final Color SQUARE_LIGHT = new Color(0xD4A853);
    public static final Color SQUARE_DARK = new Color(0xB8892D);
    // ... etc

    // Animation
    public static final int MOVE_ANIMATION_MS = 200;
    public static final int FLIP_PHASE_MS = 150;
    public static final int AI_DELAY_MIN_MS = 600;
    public static final int AI_DELAY_MAX_MS = 900;
}

// FormationPreset.java
public enum FormationPreset {
    FORTRESS,    // Flag center-back, Privates front, high-ranks middle
    BLITZ,       // Flag corner, high-ranks forward
    MIRAGE       // Flag edge with decoy Privates
}

// FormationTemplates.java
public class FormationTemplates {
    public static PieceType[][] getFormation(FormationPreset preset);
    public static PieceType[][] randomizeFormation(PieceType[][] base);
}
```

### 5.2 Game Logic Layer

```java
// Rank.java
public enum Rank {
    SPY(0, "SPY", 2),
    FLAG(1, "FLAG", 1),
    PRIVATE(2, "PVT", 6),
    SERGEANT(3, "SGT", 1),
    // ... through
    GENERAL_OF_ARMY(14, "GoA", 1);

    public ChallengeResult challenge(Rank defender);
}

// Piece.java
public class Piece {
    private final Rank rank;
    private final Player owner;
    private boolean revealed;
    private Point position;

    // Getters, setters
}

// Player.java
public enum Player {
    PLAYER_ONE(Color.decode("#1A2A6C")),   // Deep navy
    PLAYER_TWO(Color.decode("#6C1A1A"));  // Deep crimson

    private final Color pieceColor;
}

// BoardState.java
public class BoardState {
    private Piece[][] grid;  // 9x8
    private List<Piece> capturedPiecesP1;
    private List<Piece> capturedPiecesP2;

    public boolean isValidMove(Point from, Point to, Player player);
    public List<Point> getLegalMoves(Point position);
    public ChallengeResult executeChallenge(Piece attacker, Piece defender);
    public boolean isFlagAtEnemyBackRow(Player player);
    public Optional<Piece> getPieceAt(Point position);
    public void placePiece(Piece piece, Point position);
    public Piece removePiece(Point position);
}

// RulesEngine.java
public class RulesEngine {
    public static ChallengeResult resolveChallenge(Rank attacker, Rank defender);
    public static boolean isValidMove(BoardState board, Point from, Point to);
    public static boolean canPieceMoveTo(Piece piece, Point from, Point to);
}

// WinCondition.java
public enum WinCondition {
    FLAG_CAPTURED,
    FLAG_MARCH,
    RESIGNATION
}

// GameController.java (Observer pattern)
public class GameController {
    private GameState currentState;
    private BoardState boardState;
    private Player currentPlayer;
    private Difficulty difficulty;
    private List<GameStateListener> listeners;

    public void startGame();
    public void playerSelectPiece(Point position);
    public void playerMovePiece(Point from, Point to);
    public void transitionTo(GameState newState);
    public void checkWinCondition();

    // Observer methods
    public void addListener(GameStateListener listener);
    public void removeListener(GameStateListener listener);
    private void notifyStateChanged();
}

// GameState.java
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

### 5.3 AI Layer

```java
// AIStrategy.java
public interface AIStrategy {
    Move selectMove(BoardState board, AIKnowledgeModel knowledge);
}

// AIKnowledgeModel.java
public class AIKnowledgeModel {
    // Map of enemy positions to possible ranks (probability distribution)
    private Map<Point, Map<Rank, Double>> enemyProbabilities;
    private Set<Point> knownEnemyPositions;  // Revealed pieces

    public void updateFromChallenge(Point position, Rank revealedRank);
    public void updateProbabilitiesAfterCapture(Rank captured);
    public Map<Rank, Double> getProbabilitiesForPosition(Point position);
}

// Move.java
public record Move(Point from, Point to, MoveType type) {}
public enum MoveType { NORMAL, CAPTURE, CHALLENGE }

// Concrete strategies:
// - CadetStrategy.java (random moves)
// - CommanderStrategy.java (scoring heuristic + revealed tracking)
// - GeneralStrategy.java (probability + minimax)
// - TraitorStrategy.java (full info, optimal greedy)
```

### 5.4 UI Layer

```java
// AnimationEngine.java
public class AnimationEngine {
    private Timer timer;
    private Animation currentAnimation;

    public void animateMove(Piece piece, Point from, Point to, Runnable onComplete);
    public void animateChallenge(Piece attacker, Piece defender, ChallengeResult result, Runnable onComplete);
    public void animateFlagCapture(Piece capturer, Runnable onComplete);
    public void startPulseHighlight(Point position);
    public void stopPulseHighlight();

    private float easeOut(float t) { return 1 - (1 - t) * (1 - t); }
}

// BoardPanel.java
public class BoardPanel extends JPanel implements GameStateListener {
    private GameController controller;
    private AnimationEngine animator;
    private Point selectedPiece;
    private Set<Point> legalMoves;

    @Override
    protected void paintComponent(Graphics g);

    // MouseAdapter for click/drag handling
    // Renders: board, pieces, highlights, animations
}

// PieceRenderer.java
public class PieceRenderer {
    public void renderPiece(Graphics2D g2d, Piece piece, int x, int y, int size, boolean faceUp);
    public void renderPieceBack(Graphics2D g2d, Player owner, int x, int y, int size);
    private void drawWoodGrain(Graphics2D g2d, Rectangle bounds);
    private void drawGoldGlow(Graphics2D g2d, Rectangle bounds, float intensity);
}

// Screens (all extend JPanel):
// - MainMenuScreen.java
// - SetupScreen.java (drag-drop piece placement)
// - GameScreen.java (main game with BoardPanel + SidePanel)
// - VictoryScreen.java
// - TutorialScreen.java
```

---

## 6. Animation System Design

### 6.1 Piece Move Animation
- Duration: 200ms
- Easing: ease-out `progress = 1 - (1 - t)²`
- Interpolate pixel position from source to destination center
- Block input during animation

### 6.2 Card Flip Challenge Animation
1. **Phase 1 (150ms):** Scale X from 1.0 → 0.0 (folding)
2. **Phase 2 (150ms):** Scale X from 0.0 → 1.0 (revealing face-up)
3. **Result Display (1200ms):** Show "WINNER: [name]" or "DRAW" in gold text
4. **Fade Out (300ms):** Loser(s) fade alpha 1.0 → 0.0

### 6.3 Flag Capture Animation
1. Capturing piece glides to flag position (300ms)
2. Board flash gold overlay (alpha 0→0.4→0, 600ms)
3. Transition to Victory Screen

### 6.4 Gold Pulse Highlight
- Loop at 30fps
- Alpha cycle: 0.2 → 0.6 → 0.2
- Used for: tutorial highlights, selected piece, valid moves

---

## 7. AI Strategy Details

### 7.1 CadetStrategy
- Enumerate all legal AI moves
- Select uniformly at random
- No memory, no evaluation

### 7.2 CommanderStrategy
**Knowledge Model:** Track revealed enemy pieces

**Scoring Heuristic:**
| Condition | Score |
|-----------|-------|
| Captures known lower-rank enemy | +50 |
| Advances toward known flag area | +30 |
| Risks known higher-rank enemy | -20 |
| Moves to center (cols 3-5) | +10 |

Tie-breaking: random

### 7.3 GeneralStrategy
Extends Commander with:

**Probability Tracking:**
- Start with uniform distribution over possible ranks for each hidden enemy
- Update after each challenge based on: known captures, revealed pieces
- Formation analysis: weight by typical formations

**Additional Scoring:**
| Condition | Score |
|-----------|-------|
| Captures enemy Flag (known) | +80 |
| Probable capture (>70% confidence) | +40 |
| High-value piece (rank 10+) into uncertainty | -40 |
| Protects own Flag | +20 |

**Minimax:** Activate depth-2 search when <10 pieces per side remain

### 7.4 TraitorStrategy
**Full Information:** Access to all piece identities

**Priority Queue:**
1. Capture enemy Flag if reachable within 3 moves (BFS pathfinding)
2. Safely eliminate high-value enemies (rank 10+)
3. Advance Spy toward any known high-value enemy officer (rank 7+) that is not defended by a Private
4. Block enemy Flag march paths (BFS to enemy back row)

---

## 8. Formation Presets

### 8.1 Formation A: "Fortress"
```
Row 0: [   ][PVT][SPY][GoA][FLAG][SPY][PVT][   ][   ]
Row 1: [GEN][LTG][MG ][BG ][COL][LTC][MAJ][CPT][1LT]
Row 2: [PVT][PVT][PVT][2LT][SGT][PVT][   ][   ][   ]
```
**Count:** 6 PVT, 2 SPY, 1 FLAG, 1 each officer = 21 pieces (6 empty)

### 8.2 Formation B: "Blitz"
```
Row 0: [FLAG][PVT][   ][   ][   ][   ][   ][PVT][   ]
Row 1: [SPY][GoA][GEN][LTG][MG ][BG ][COL][LTC][SPY]
Row 2: [PVT][PVT][MAJ][CPT][1LT][2LT][SGT][PVT][   ]
```
**Count:** 6 PVT, 2 SPY, 1 FLAG, 1 each officer = 21 pieces (6 empty)

### 8.3 Formation C: "Mirage"
```
Row 0: [   ][   ][PVT][PVT][FLAG][PVT][   ][   ][   ]
Row 1: [SPY][GoA][GEN][LTG][MG ][BG ][COL][LTC][SPY]
Row 2: [PVT][PVT][   ][MAJ][CPT][1LT][2LT][SGT][   ]
```
**Count:** 6 PVT, 2 SPY, 1 FLAG, 1 each officer = 21 pieces (6 empty)

### 8.4 Randomization Algorithm
1. Select base formation (A, B, or C) randomly
2. Swap Flag with random Private in row 0
3. Swap both Spies to random positions across all 3 rows (0-2)
4. Shuffle all 6 Privates among themselves

---

## 9. Visual Design

### 9.1 Color Palette
| Element | Color | Hex |
|---------|-------|-----|
| Board background | Dark walnut | #8B6914 |
| Square light | Warm oak | #D4A853 |
| Square dark | Aged wood | #B8892D |
| Grid lines | Deep brown | #5C3D0A |
| UI panel bg | Near-black wood | #2B1A0A |
| Accent/trim | Brass | #F0C040 |
| Player 1 pieces | Deep navy | #1A2A6C |
| Player 2 pieces | Deep crimson | #6C1A1A |
| Text primary | Parchment | #FFF8E7 |
| Highlight | Gold (60% alpha) | #FFD70099 |

### 9.2 Typography
- Piece labels: Georgia or fallback serif
- Title: Large serif with drop shadow
- UI text: Sans-serif, parchment color

### 9.3 Wood Grain Effect
Paint alternating thin horizontal lines (1px, 5% opacity black) on board squares in `paintComponent`.

### 9.4 Piece Rendering
- Rounded rectangle background (player color)
- Top: rank symbol in gold serif font
- Bottom: short name label in ivory
- Border: 2px gold stroke with rounded corners
- Face-down: wood-grain texture with center crest
- Selected: 3 concentric gold glow rings (alpha 0.4, 0.2, 0.1)

---

## 10. Screen Specifications

### 10.1 Main Menu Screen
- Full-screen wooden background
- Title with drop shadow in gold serif
- Buttons: [New Game] [Tutorial] [Quit] (carved plank style)
- Difficulty selector: Cadet | Commander | General | The Traitor
- Tooltip descriptions per difficulty

### 10.2 Setup Phase Screen
- Split panel: left board (rows 0-2), right piece tray
- Drag-and-drop placement via MouseAdapter
- Counter: "Pieces placed: X / 21"
- Buttons: [Randomize] [Ready]
- Valid drop squares highlighted gold

### 10.3 Game Board Screen
- BorderLayout: CENTER=BoardPanel, EAST=SidePanel, NORTH=MenuBar
- Book icon top-right for Playbook overlay
- Enemy pieces face-down (revealed from challenges stay face-up)
- Gold highlight on selection, gold dots on legal moves
- Move log (last 10) in SidePanel

### 10.4 Playbook Overlay
- Semi-transparent dark panel overlay
- Tab 1: Piece hierarchy table (scrollable)
- Tab 2: Rules summary (parchment background)
- Close button (X) top-right
- Does NOT pause game state

### 10.5 Tutorial Screen
- 8 guided steps with fixed board states
- Navigation: [← Back] [Next →]
- Narration text box (parchment)
- Gold pulse animation on relevant squares

### 10.6 Victory Screen
- Full-screen overlay
- "VICTORY"/"DEFEAT"/"DRAW" in large serif gold
- Win reason: "Flag Captured" / "Flag March" / "Opponent Resigned"
- Buttons: [Play Again] [Main Menu]

---

## 11. Event/Observer Pattern

```java
// GameStateListener.java
public interface GameStateListener {
    void onStateChanged(GameState oldState, GameState newState);
    void onBoardChanged();  // Pieces moved/captured
    void onPieceRevealed(Point position, Piece piece);
    void onTurnChanged(Player newPlayer);
    void onGameOver(WinCondition condition, Player winner);
}

// AnimationListener.java
public interface AnimationListener {
    void onAnimationStarted(AnimationType type);
    void onAnimationCompleted(AnimationType type);
}
```

---

## 12. Testing Strategy

### 12.1 Unit Tests (JUnit 5)
- `RulesEngineTest` - all challenge resolution combinations
- `BoardStateTest` - move validation, placement, captures
- `AIKnowledgeModelTest` - probability tracking accuracy
- `FormationTest` - randomization preserves piece counts

### 12.2 Test Coverage Goals
- 100% of game logic (no Swing dependencies)
- Challenge resolution edge cases (Spy vs all, Private vs all)
- Win condition detection
- AI knowledge model updates

---

## 13. Build Configuration

### 13.1 Maven pom.xml
- Group: `com.gotg`
- Artifact: `game-of-generals`
- Version: `1.0.0`
- Packaging: `jar`
- Main class: `com.gotg.main.App`

### 13.2 Dependencies
- None for runtime (pure Java Swing)
- JUnit 5 + Mockito for testing (test scope)

### 13.3 Build Command
```bash
mvn clean package
java -jar target/game-of-generals-1.0.0.jar
```

---

## 14. File Checklist

### Data Layer (1-3)
- [ ] Constants.java
- [ ] FormationPreset.java
- [ ] FormationTemplates.java

### Game Logic (4-9)
- [ ] Rank.java
- [ ] Piece.java
- [ ] Player.java
- [ ] BoardState.java
- [ ] RulesEngine.java
- [ ] WinCondition.java

### Game Control (10-12)
- [ ] GameState.java
- [ ] GameController.java
- [ ] GameStateListener.java

### AI (13-19)
- [ ] AIStrategy.java
- [ ] AIKnowledgeModel.java
- [ ] Move.java
- [ ] MoveType.java
- [ ] CadetStrategy.java
- [ ] CommanderStrategy.java
- [ ] GeneralStrategy.java
- [ ] TraitorStrategy.java

### Animation (20-21)
- [ ] AnimationEngine.java
- [ ] AnimationListener.java

### UI Components (22-27)
- [ ] PieceRenderer.java
- [ ] BoardPanel.java
- [ ] SidePanel.java
- [ ] PlaybookOverlay.java

### UI Screens (28-33)
- [ ] MainMenuScreen.java
- [ ] SetupScreen.java
- [ ] GameScreen.java
- [ ] VictoryScreen.java
- [ ] TutorialScreen.java

### Main (34)
- [ ] App.java

### Tests
- [ ] RulesEngineTest.java
- [ ] BoardStateTest.java
- [ ] AIKnowledgeModelTest.java

---

## 15. Implementation Order

1. **Data Layer** - Constants, formations, piece registry
2. **Game Logic Core** - Rank, Piece, BoardState, RulesEngine
3. **Game Controller** - State machine, turn management
4. **AI Foundation** - AIStrategy interface, knowledge model
5. **AI Implementations** - All 4 strategies
6. **Animation Engine** - Timer-based animations
7. **UI Rendering** - PieceRenderer, BoardPanel
8. **UI Screens** - All screen implementations
9. **Integration** - Wiring everything together
10. **Tests** - Unit tests for game logic

---

## 16. Revision History

| Date | Author | Change |
|------|--------|--------|
| 2026-04-13 | Claude | Initial design document |
| 2026-04-13 | Claude | **CORRECTION:** Spy rules updated to official: Spy defeats officers (3-14) and Flag; Private defeats Spy and Flag |
| 2026-04-13 | Claude | **CORRECTION:** Formation piece counts fixed to exactly 6 PVT per formation |
| 2026-04-13 | Claude | **CORRECTION:** Spy randomization allows rows 0-2 (was 0-1) |
| 2026-04-13 | Claude | **CORRECTION:** Traitor AI Priority 3 targets any rank 7+ officer not defended by Private |
| 2026-04-13 | Claude | **CORRECTION:** Added MoveType.java to file checklist |
| 2026-04-13 | Claude | **CORRECTIONS:** Formation piece counts fixed to exactly 6 PVT; Spies randomize across all 3 rows; Traitor Priority 3 updated; MoveType.java added to checklist |

---

## Approval

Design approved by: _________________
Date: _________________
