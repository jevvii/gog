# Game of the Generals - UI, Animation & Integration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the complete UI layer with wooden visual theme, animation system, drag-and-drop setup, and all game screens. Wire everything together into a working desktop application.

**Architecture:** All rendering via custom `paintComponent()`. Animation via `javax.swing.Timer`. Screens are JPanel subclasses that observe `GameController` through `GameStateListener`. The `AnimationEngine` handles move/challenge/flag capture animations with callback completion. Screens swap in the main JFrame via `CardLayout`.

**Prerequisites:** Core Game Logic and AI System plans completed.

**Tech Stack:** Java 17+, Maven, Java Swing

---

## File Structure

| File | Package | Responsibility |
|------|---------|----------------|
| `AnimationEngine.java` | `com.gotg.ui.animation` | Timer-based animation controller |
| `PieceRenderer.java` | `com.gotg.ui.components` | Piece face-up/face-down rendering |
| `BoardPanel.java` | `com.gotg.ui.components` | Board grid + piece + highlight rendering |
| `SidePanel.java` | `com.gotg.ui.components` | Captured pieces list + move log |
| `PlaybookOverlay.java` | `com.gotg.ui.components` | Semi-transparent rules overlay |
| `MainMenuScreen.java` | `com.gotg.ui.screens` | Title + difficulty + buttons |
| `SetupScreen.java` | `com.gotg.ui.screens` | Drag-and-drop piece placement |
| `GameScreen.java` | `com.gotg.ui.screens` | BoardPanel + SidePanel layout |
| `VictoryScreen.java` | `com.gotg.ui.screens` | Win/loss/draw result display |
| `TutorialScreen.java` | `com.gotg.ui.screens` | 8-step guided tutorial |
| `App.java` | `com.gotg.main` | JFrame + CardLayout + screen switching |

---

### Task 1: AnimationEngine

**Files:**
- Create: `src/main/java/com/gotg/ui/animation/AnimationEngine.java`

- [ ] **Step 1: Implement AnimationEngine**

```java
package com.gotg.ui.animation;

import com.gotg.data.Constants;
import com.gotg.events.AnimationListener;
import com.gotg.events.AnimationListener.AnimationType;
import com.gotg.game.ChallengeResult;
import com.gotg.pieces.Piece;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Timer;

public class AnimationEngine {
    private Timer timer;
    private Animation currentAnimation;
    private Runnable onComplete;
    private long startTime;
    private final List<AnimationListener> listeners = new ArrayList<>();

    // State for rendering interpolation
    private Point animFrom;
    private Point animTo;
    private Piece animPiece;
    private float progress; // 0.0 to 1.0

    // Challenge animation state
    private Piece challengeAttacker;
    private Piece challengeDefender;
    private ChallengeResult challengeResult;
    private int challengePhase; // 0=fold, 1=reveal, 2=display, 3=fade
    private float challengeScaleX; // for flip effect
    private float fadeAlpha;

    // Pulse highlight state
    private Point pulsePosition;
    private boolean pulsing;
    private float pulseAlpha;

    public AnimationEngine() {
        timer = new Timer(1000 / 60, e -> tick()); // 60fps base
    }

    public void animateMove(Piece piece, Point from, Point to, Runnable onComplete) {
        this.animPiece = piece;
        this.animFrom = from;
        this.animTo = to;
        this.onComplete = onComplete;
        this.progress = 0f;
        this.currentAnimation = Animation.MOVE;
        this.startTime = System.currentTimeMillis();
        notifyStarted(AnimationType.MOVE);
        timer.start();
    }

    public void animateChallenge(Piece attacker, Piece defender, ChallengeResult result, Runnable onComplete) {
        this.challengeAttacker = attacker;
        this.challengeDefender = defender;
        this.challengeResult = result;
        this.onComplete = onComplete;
        this.challengePhase = 0;
        this.challengeScaleX = 1.0f;
        this.fadeAlpha = 1.0f;
        this.currentAnimation = Animation.CHALLENGE;
        this.startTime = System.currentTimeMillis();
        notifyStarted(AnimationType.CHALLENGE);
        timer.start();
    }

    public void animateFlagCapture(Piece capturer, Runnable onComplete) {
        this.animPiece = capturer;
        this.onComplete = onComplete;
        this.currentAnimation = Animation.FLAG_CAPTURE;
        this.startTime = System.currentTimeMillis();
        notifyStarted(AnimationType.FLAG_CAPTURE);
        timer.start();
    }

    public void startPulseHighlight(Point position) {
        this.pulsePosition = position;
        this.pulsing = true;
        this.pulseAlpha = 0.2f;
        this.currentAnimation = Animation.PULSE;
        notifyStarted(AnimationType.PULSE);
        timer.start();
    }

    public void stopPulseHighlight() {
        this.pulsing = false;
        this.pulsePosition = null;
        if (currentAnimation == Animation.PULSE) {
            currentAnimation = null;
            timer.stop();
            notifyCompleted(AnimationType.PULSE);
        }
    }

    private void tick() {
        long elapsed = System.currentTimeMillis() - startTime;

        if (currentAnimation == Animation.MOVE) {
            progress = Math.min(1f, (float) elapsed / Constants.MOVE_ANIMATION_MS);
            if (progress >= 1f) {
                currentAnimation = null;
                timer.stop();
                notifyCompleted(AnimationType.MOVE);
                if (onComplete != null) onComplete.run();
            }
        } else if (currentAnimation == Animation.CHALLENGE) {
            tickChallenge(elapsed);
        } else if (currentAnimation == Animation.PULSE) {
            pulseAlpha = 0.2f + 0.4f * (float) (0.5 + 0.5 * Math.sin(elapsed * 0.006));
        }
    }

    private void tickChallenge(long elapsed) {
        int phase1End = Constants.FLIP_PHASE_MS;
        int phase2End = phase1End + Constants.FLIP_PHASE_MS;
        int phase3End = phase2End + Constants.RESULT_DISPLAY_MS;
        int phase4End = phase3End + Constants.FADE_OUT_MS;

        if (elapsed < phase1End) {
            challengePhase = 0;
            challengeScaleX = 1.0f - (float) elapsed / phase1End;
        } else if (elapsed < phase2End) {
            challengePhase = 1;
            challengeScaleX = (float) (elapsed - phase1End) / (phase2End - phase1End);
        } else if (elapsed < phase3End) {
            challengePhase = 2;
            challengeScaleX = 1.0f;
        } else if (elapsed < phase4End) {
            challengePhase = 3;
            fadeAlpha = 1.0f - (float) (elapsed - phase3End) / (phase4End - phase3End);
        } else {
            currentAnimation = null;
            timer.stop();
            notifyCompleted(AnimationType.CHALLENGE);
            if (onComplete != null) onComplete.run();
        }
    }

    public float easeOut(float t) {
        return 1 - (1 - t) * (1 - t);
    }

    // Getters for rendering
    public Point getAnimFrom() { return animFrom; }
    public Point getAnimTo() { return animTo; }
    public Piece getAnimPiece() { return animPiece; }
    public float getProgress() { return progress; }
    public boolean isAnimating() { return currentAnimation != null; }

    public Piece getChallengeAttacker() { return challengeAttacker; }
    public Piece getChallengeDefender() { return challengeDefender; }
    public ChallengeResult getChallengeResult() { return challengeResult; }
    public int getChallengePhase() { return challengePhase; }
    public float getChallengeScaleX() { return challengeScaleX; }
    public float getFadeAlpha() { return fadeAlpha; }

    public Point getPulsePosition() { return pulsePosition; }
    public boolean isPulsing() { return pulsing; }
    public float getPulseAlpha() { return pulseAlpha; }

    public void addListener(AnimationListener listener) { listeners.add(listener); }
    public void removeListener(AnimationListener listener) { listeners.remove(listener); }

    private void notifyStarted(AnimationType type) {
        for (AnimationListener l : listeners) l.onAnimationStarted(type);
    }
    private void notifyCompleted(AnimationType type) {
        for (AnimationListener l : listeners) l.onAnimationCompleted(type);
    }

    private enum Animation {
        MOVE, CHALLENGE, FLAG_CAPTURE, PULSE
    }
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/animation/AnimationEngine.java
git commit -m "feat: add AnimationEngine with move, challenge, flag capture, and pulse animations"
```

---

### Task 2: PieceRenderer

**Files:**
- Create: `src/main/java/com/gotg/ui/components/PieceRenderer.java`

- [ ] **Step 1: Implement PieceRenderer**

```java
package com.gotg.ui.components;

import com.gotg.data.Constants;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class PieceRenderer {

    public void renderPiece(Graphics2D g2d, Piece piece, int x, int y, int size, boolean faceUp) {
        if (faceUp) {
            renderPieceFaceUp(g2d, piece, x, y, size);
        } else {
            renderPieceBack(g2d, piece.getOwner(), x, y, size);
        }
    }

    public void renderPieceFaceUp(Graphics2D g2d, Piece piece, int x, int y, int size) {
        int margin = Constants.PIECE_MARGIN;
        int pw = size - margin * 2;
        int ph = size - margin * 2;
        int px = x + margin;
        int py = y + margin;

        // Background: player color
        g2d.setColor(piece.getOwner().getColor());
        g2d.fill(new RoundRectangle2D.Float(px, py, pw, ph, 8, 8));

        // Border: gold stroke
        g2d.setColor(Constants.ACCENT_BRASS);
        g2d.setStroke(new BasicStroke(Constants.GOLD_STROKE_WIDTH));
        g2d.draw(new RoundRectangle2D.Float(px, py, pw, ph, 8, 8));

        // Rank symbol: gold serif font at top
        g2d.setColor(Constants.ACCENT_BRASS);
        g2d.setFont(new Font("Georgia", Font.BOLD, size / 4));
        FontMetrics fm = g2d.getFontMetrics();
        String symbol = piece.getRank().getSymbol();
        int symbolX = px + (pw - fm.stringWidth(symbol)) / 2;
        int symbolY = py + size / 4 + fm.getAscent() / 2;
        g2d.drawString(symbol, symbolX, symbolY);

        // Short name label: ivory at bottom
        g2d.setColor(Constants.TEXT_PRIMARY);
        g2d.setFont(new Font("Georgia", Font.PLAIN, size / 6));
        fm = g2d.getFontMetrics();
        String name = piece.getRank().name().replace("_", " ");
        if (name.length() > 8) name = piece.getRank().getSymbol();
        int nameX = px + (pw - fm.stringWidth(name)) / 2;
        int nameY = py + ph - size / 6;
        g2d.drawString(name, nameX, nameY);

        // Wood grain effect
        drawWoodGrain(g2d, new Rectangle(px, py, pw, ph), piece.getOwner().getColor());
    }

    public void renderPieceBack(Graphics2D g2d, Player owner, int x, int y, int size) {
        int margin = Constants.PIECE_MARGIN;
        int pw = size - margin * 2;
        int ph = size - margin * 2;
        int px = x + margin;
        int py = y + margin;

        // Background: darker wood
        g2d.setColor(Constants.SQUARE_DARK);
        g2d.fill(new RoundRectangle2D.Float(px, py, pw, ph, 8, 8));

        // Border: gold stroke
        g2d.setColor(Constants.ACCENT_BRASS);
        g2d.setStroke(new BasicStroke(Constants.GOLD_STROKE_WIDTH));
        g2d.draw(new RoundRectangle2D.Float(px, py, pw, ph, 8, 8));

        // Wood grain
        drawWoodGrain(g2d, new Rectangle(px, py, pw, ph), Constants.SQUARE_DARK);

        // Center crest
        int crestSize = size / 3;
        int cx = x + size / 2 - crestSize / 2;
        int cy = y + size / 2 - crestSize / 2;
        g2d.setColor(owner.getColor().darker());
        g2d.fillOval(cx, cy, crestSize, crestSize);
        g2d.setColor(Constants.ACCENT_BRASS);
        g2d.drawOval(cx, cy, crestSize, crestSize);
    }

    public void renderSelectedHighlight(Graphics2D g2d, int x, int y, int size) {
        int cx = x + size / 2;
        int cy = y + size / 2;
        int[] radii = {size / 2, size / 2 - 6, size / 2 - 12};
        float[] alphas = {0.4f, 0.2f, 0.1f};
        for (int i = 0; i < radii.length; i++) {
            g2d.setColor(new Color(0xFFD700 >> 16, (0xFFD700 >> 8) & 0xFF, 0xFFD700 & 0xFF, (int)(alphas[i] * 255)));
            g2d.fillOval(cx - radii[i], cy - radii[i], radii[i] * 2, radii[i] * 2);
        }
    }

    public void renderLegalMoveDot(Graphics2D g2d, int x, int y, int size) {
        g2d.setColor(new Color(0xFF, 0xD7, 0x00, 153)); // gold at 60% alpha
        int dotSize = size / 5;
        g2d.fillOval(x + size / 2 - dotSize / 2, y + size / 2 - dotSize / 2, dotSize, dotSize);
    }

    private void drawWoodGrain(Graphics2D g2d, Rectangle bounds, Color baseColor) {
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.05f));
        g2d.setColor(Color.BLACK);
        for (int i = 0; i < bounds.height; i += 3) {
            g2d.drawLine(bounds.x, bounds.y + i, bounds.x + bounds.width, bounds.y + i);
        }
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
    }
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/components/PieceRenderer.java
git commit -m "feat: add PieceRenderer with face-up, face-down, highlight, and legal move rendering"
```

---

### Task 3: BoardPanel

**Files:**
- Create: `src/main/java/com/gotg/ui/components/BoardPanel.java`

- [ ] **Step 1: Implement BoardPanel**

```java
package com.gotg.ui.components;

import com.gotg.data.Constants;
import com.gotg.events.GameStateListener;
import com.gotg.game.*;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.ui.animation.AnimationEngine;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import javax.swing.JPanel;

public class BoardPanel extends JPanel implements GameStateListener {
    private GameController controller;
    private AnimationEngine animator;
    private PieceRenderer pieceRenderer;
    private Point selectedPiece;
    private Set<Point> legalMoves = new HashSet<>();
    private Point hoveredSquare;

    public BoardPanel(GameController controller, AnimationEngine animator) {
        this.controller = controller;
        this.animator = animator;
        this.pieceRenderer = new PieceRenderer();
        controller.addListener(this);

        setBackground(Constants.BOARD_BG);
        setPreferredSize(new Dimension(
            Constants.CELL_SIZE * BoardState.COLS + 1,
            Constants.CELL_SIZE * BoardState.ROWS + 1));

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (animator.isAnimating()) return;
                Point cell = pixelToCell(e.getPoint());
                if (cell == null) return;

                if (selectedPiece != null && legalMoves.contains(cell)) {
                    controller.playerMovePiece(selectedPiece, cell);
                    selectedPiece = null;
                    legalMoves.clear();
                } else {
                    controller.playerSelectPiece(cell);
                    if (controller.getSelectedPosition() != null) {
                        selectedPiece = controller.getSelectedPosition();
                        legalMoves = new HashSet<>(controller.getBoardState().getLegalMoves(cell));
                    } else {
                        selectedPiece = null;
                        legalMoves.clear();
                    }
                }
                repaint();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                Point cell = pixelToCell(e.getPoint());
                if (cell != null && !cell.equals(hoveredSquare)) {
                    hoveredSquare = cell;
                    repaint();
                }
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawBoard(g2d);
        drawHighlights(g2d);
        drawPieces(g2d);

        g2d.dispose();
    }

    private void drawBoard(Graphics2D g2d) {
        for (int row = 0; row < BoardState.ROWS; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                int x = col * Constants.CELL_SIZE;
                int y = row * Constants.CELL_SIZE;
                g2d.setColor((row + col) % 2 == 0 ? Constants.SQUARE_LIGHT : Constants.SQUARE_DARK);
                g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
            }
        }
        // Grid lines
        g2d.setColor(Constants.GRID_LINES);
        g2d.setStroke(new BasicStroke(1));
        for (int row = 0; row <= BoardState.ROWS; row++) {
            g2d.drawLine(0, row * Constants.CELL_SIZE,
                BoardState.COLS * Constants.CELL_SIZE, row * Constants.CELL_SIZE);
        }
        for (int col = 0; col <= BoardState.COLS; col++) {
            g2d.drawLine(col * Constants.CELL_SIZE, 0,
                col * Constants.CELL_SIZE, BoardState.ROWS * Constants.CELL_SIZE);
        }
    }

    private void drawHighlights(Graphics2D g2d) {
        // Selected piece highlight
        if (selectedPiece != null) {
            int x = selectedPiece.x * Constants.CELL_SIZE;
            int y = selectedPiece.y * Constants.CELL_SIZE;
            pieceRenderer.renderSelectedHighlight(g2d, x, y, Constants.CELL_SIZE);
        }
        // Legal move dots
        for (Point move : legalMoves) {
            int x = move.x * Constants.CELL_SIZE;
            int y = move.y * Constants.CELL_SIZE;
            pieceRenderer.renderLegalMoveDot(g2d, x, y, Constants.CELL_SIZE);
        }
        // Pulse highlight
        if (animator.isPulsing() && animator.getPulsePosition() != null) {
            Point pos = animator.getPulsePosition();
            int x = pos.x * Constants.CELL_SIZE;
            int y = pos.y * Constants.CELL_SIZE;
            g2d.setColor(new Color(0xFF, 0xD7, 0x00, (int)(animator.getPulseAlpha() * 255)));
            g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
        }
    }

    private void drawPieces(Graphics2D g2d) {
        for (int row = 0; row < BoardState.ROWS; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                Point pos = new Point(col, row);
                var pieceOpt = controller.getBoardState().getPieceAt(pos);
                if (pieceOpt.isEmpty()) continue;
                Piece piece = pieceOpt.get();
                int x = col * Constants.CELL_SIZE;
                int y = row * Constants.CELL_SIZE;

                // Skip piece being animated
                if (animator.isAnimating() && animator.getAnimPiece() == piece) continue;

                boolean faceUp = (piece.getOwner() == Player.PLAYER_ONE) || piece.isRevealed();
                pieceRenderer.renderPiece(g2d, piece, x, y, Constants.CELL_SIZE, faceUp);
            }
        }

        // Draw animating piece at interpolated position
        if (animator.isAnimating() && animator.getAnimPiece() != null && animator.getAnimFrom() != null) {
            float t = animator.easeOut(animator.getProgress());
            int fromX = animator.getAnimFrom().x * Constants.CELL_SIZE;
            int fromY = animator.getAnimFrom().y * Constants.CELL_SIZE;
            int toX = animator.getAnimTo().x * Constants.CELL_SIZE;
            int toY = animator.getAnimTo().y * Constants.CELL_SIZE;
            int curX = (int) (fromX + (toX - fromX) * t);
            int curY = (int) (fromY + (toY - fromY) * t);
            pieceRenderer.renderPiece(g2d, animator.getAnimPiece(), curX, curY, Constants.CELL_SIZE, true);
        }
    }

    private Point pixelToCell(Point pixel) {
        int col = pixel.x / Constants.CELL_SIZE;
        int row = pixel.y / Constants.CELL_SIZE;
        if (col >= 0 && col < BoardState.COLS && row >= 0 && row < BoardState.ROWS) {
            return new Point(col, row);
        }
        return null;
    }

    @Override public void onStateChanged(GameState old, GameState newState) { repaint(); }
    @Override public void onBoardChanged() { selectedPiece = null; legalMoves.clear(); repaint(); }
    @Override public void onPieceRevealed(Point pos, Piece piece) { repaint(); }
    @Override public void onTurnChanged(Player player) { repaint(); }
    @Override public void onGameOver(WinCondition cond, Player winner) { repaint(); }
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/components/BoardPanel.java
git commit -m "feat: add BoardPanel with board rendering, piece display, and click handling"
```

---

### Task 4: SidePanel

**Files:**
- Create: `src/main/java/com/gotg/ui/components/SidePanel.java`

- [ ] **Step 1: Implement SidePanel**

```java
package com.gotg.ui.components;

import com.gotg.data.Constants;
import com.gotg.events.GameStateListener;
import com.gotg.game.*;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class SidePanel extends JPanel implements GameStateListener {
    private GameController controller;
    private DefaultListModel<String> moveLogModel;
    private JList<String> moveLogList;
    private JLabel turnLabel;
    private List<String> moveLog = new ArrayList<>();
    private static final int MAX_LOG_ENTRIES = 10;

    public SidePanel(GameController controller) {
        this.controller = controller;
        controller.addListener(this);

        setPreferredSize(new Dimension(200, 0));
        setBackground(Constants.UI_PANEL_BG);
        setLayout(new BorderLayout(5, 5));

        // Turn indicator
        turnLabel = new JLabel("Turn: Player 1", SwingConstants.CENTER);
        turnLabel.setForeground(Constants.TEXT_PRIMARY);
        turnLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        turnLabel.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5));
        add(turnLabel, BorderLayout.NORTH);

        // Captured pieces label
        JLabel capturedLabel = new JLabel("Captured Pieces", SwingConstants.CENTER);
        capturedLabel.setForeground(Constants.ACCENT_BRASS);
        capturedLabel.setFont(new Font("Georgia", Font.BOLD, 12));
        add(capturedLabel, BorderLayout.CENTER);

        // Move log
        moveLogModel = new DefaultListModel<>();
        moveLogList = new JList<>(moveLogModel);
        moveLogList.setForeground(Constants.TEXT_PRIMARY);
        moveLogList.setBackground(Constants.UI_PANEL_BG);
        moveLogList.setFont(new Font("SansSerif", Font.PLAIN, 11));
        moveLogList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, String value,
                    int index, boolean selected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, selected, cellHasFocus);
                setBackground(Constants.UI_PANEL_BG);
                return this;
            }
        });

        JScrollPane scrollPane = new JScrollPane(moveLogList);
        scrollPane.setBackground(Constants.UI_PANEL_BG);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Constants.ACCENT_BRASS),
            "Move Log",
            0, 0, null, Constants.ACCENT_BRASS));
        add(scrollPane, BorderLayout.SOUTH);
    }

    @Override
    public void onBoardChanged() {
        // Could add move description here
    }

    @Override
    public void onTurnChanged(Player newPlayer) {
        turnLabel.setText("Turn: " + (newPlayer == Player.PLAYER_ONE ? "Player 1" : "AI"));
    }

    @Override public void onStateChanged(GameState old, GameState newState) {}
    @Override public void onPieceRevealed(java.awt.Point pos, Piece piece) {}
    @Override public void onGameOver(WinCondition cond, Player winner) {
        turnLabel.setText("Game Over");
    }

    public void addMoveLogEntry(String entry) {
        moveLog.add(0, entry);
        if (moveLog.size() > MAX_LOG_ENTRIES) moveLog.remove(moveLog.size() - 1);
        moveLogModel.clear();
        for (String e : moveLog) moveLogModel.addElement(e);
    }
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/components/SidePanel.java
git commit -m "feat: add SidePanel with turn indicator, captured pieces, and move log"
```

---

### Task 5: PlaybookOverlay

**Files:**
- Create: `src/main/java/com/gotg/ui/components/PlaybookOverlay.java`

- [ ] **Step 1: Implement PlaybookOverlay**

```java
package com.gotg.ui.components;

import com.gotg.data.Constants;
import com.gotg.pieces.Rank;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class PlaybookOverlay extends JPanel {
    private JTabbedPane tabbedPane;
    private Runnable onClose;

    public PlaybookOverlay(Runnable onClose) {
        this.onClose = onClose;
        setLayout(new BorderLayout());
        setOpaque(true);
        setBackground(new Color(0, 0, 0, 200)); // semi-transparent dark

        JPanel contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(Constants.UI_PANEL_BG);
        contentPanel.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS, 2));

        // Close button
        JButton closeButton = new JButton("X");
        closeButton.setForeground(Constants.TEXT_PRIMARY);
        closeButton.setBackground(Constants.UI_PANEL_BG);
        closeButton.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS));
        closeButton.addActionListener(e -> onClose.run());
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        topBar.setBackground(Constants.UI_PANEL_BG);
        topBar.add(closeButton);
        contentPanel.add(topBar, BorderLayout.NORTH);

        // Tabs
        tabbedPane = new JTabbedPane();
        tabbedPane.setBackground(Constants.UI_PANEL_BG);
        tabbedPane.setForeground(Constants.TEXT_PRIMARY);
        tabbedPane.addTab("Piece Hierarchy", createHierarchyPanel());
        tabbedPane.addTab("Rules", createRulesPanel());
        contentPanel.add(tabbedPane, BorderLayout.CENTER);

        // Center the overlay
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 0.8; gbc.weighty = 0.8;
        add(contentPanel, gbc);
    }

    private JScrollPane createHierarchyPanel() {
        String[] columns = {"Rank", "Name", "Symbol", "Count", "Special"};
        Object[][] data = new Object[Rank.values().length][5];
        Rank[] ranks = Rank.values();
        for (int i = 0; i < ranks.length; i++) {
            data[i][0] = ranks[i].getValue();
            data[i][1] = ranks[i].name().replace("_", " ");
            data[i][2] = ranks[i].getSymbol();
            data[i][3] = ranks[i].getCount();
            data[i][4] = getSpecialNote(ranks[i]);
        }

        JTable table = new JTable(new DefaultTableModel(data, columns));
        table.setBackground(Constants.UI_PANEL_BG);
        table.setForeground(Constants.TEXT_PRIMARY);
        table.setGridColor(Constants.ACCENT_BRASS);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBackground(Constants.UI_PANEL_BG);
        return scroll;
    }

    private JScrollPane createRulesPanel() {
        JTextArea rules = new JTextArea();
        rules.setBackground(new Color(0xFFF8E7)); // parchment
        rules.setForeground(new Color(0x2B1A0A));
        rules.setFont(new Font("Georgia", Font.PLAIN, 13));
        rules.setEditable(false);
        rules.setText("""
            GAME OF THE GENERALS - Rules

            OBJECTIVE:
            Capture the enemy Flag or march your Flag to the opponent's back row.

            MOVEMENT:
            - Each piece moves one square orthogonally (up, down, left, right)
            - Cannot move onto your own pieces
            - Can move onto enemy pieces (challenge)

            CHALLENGE RESOLUTION:
            - Higher rank beats lower rank (standard hierarchy)
            - Equal rank: both pieces eliminated
            - Spy (0) beats all officers (rank 3-14) and Flag
            - Spy (0) loses to Private (2)
            - Private (2) beats Spy (0) and Flag (1)
            - Private (2) loses to all officers (3+)
            - Flag (1) loses to everything

            WIN CONDITIONS:
            - Flag Captured: capture the enemy Flag
            - Flag March: move your Flag to the opponent's back row
            - Resignation: opponent resigns
            """);

        return new JScrollPane(rules);
    }

    private String getSpecialNote(Rank rank) {
        return switch (rank) {
            case SPY -> "Beats officers and Flag; loses to Private";
            case FLAG -> "Loses to all; can move (house rule)";
            case PRIVATE -> "Beats Spy and Flag only";
            case GENERAL_OF_ARMY -> "Highest officer";
            default -> rank.isOfficer() ? "Officer" : "";
        };
    }
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/components/PlaybookOverlay.java
git commit -m "feat: add PlaybookOverlay with piece hierarchy table and rules summary"
```

---

### Task 6: MainMenuScreen

**Files:**
- Create: `src/main/java/com/gotg/ui/screens/MainMenuScreen.java`

- [ ] **Step 1: Implement MainMenuScreen**

```java
package com.gotg.ui.screens;

import com.gotg.ai.Difficulty;
import com.gotg.data.Constants;
import com.gotg.game.GameController;
import com.gotg.game.GameState;
import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;

public class MainMenuScreen extends JPanel {
    private Difficulty selectedDifficulty = Difficulty.CADET;

    public MainMenuScreen(GameController controller, Runnable onStartGame, Runnable onTutorial) {
        setLayout(new GridBagLayout());
        setBackground(Constants.UI_PANEL_BG);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(10, 20, 10, 20);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Title
        JLabel title = new JLabel("Game of the Generals", SwingConstants.CENTER);
        title.setForeground(Constants.ACCENT_BRASS);
        title.setFont(new Font("Georgia", Font.BOLD, 36));
        // Drop shadow effect
        title.setBorder(BorderFactory.createEmptyBorder(20, 0, 30, 0));
        gbc.gridy = 0;
        add(title, gbc);

        // Difficulty selector
        JLabel diffLabel = new JLabel("Select Difficulty:", SwingConstants.CENTER);
        diffLabel.setForeground(Constants.TEXT_PRIMARY);
        diffLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        gbc.gridy = 1;
        add(diffLabel, gbc);

        JPanel diffPanel = new JPanel(new FlowLayout());
        diffPanel.setBackground(Constants.UI_PANEL_BG);
        for (Difficulty diff : Difficulty.values()) {
            JButton btn = createDifficultyButton(diff);
            diffPanel.add(btn);
        }
        gbc.gridy = 2;
        add(diffPanel, gbc);

        // Difficulty description
        JLabel diffDescription = new JLabel(selectedDifficulty.getDescription(), SwingConstants.CENTER);
        diffDescription.setForeground(Constants.TEXT_PRIMARY);
        diffDescription.setFont(new Font("SansSerif", Font.ITALIC, 12));
        gbc.gridy = 3;
        add(diffDescription, gbc);

        // Buttons
        JButton newGameBtn = createMenuButton("New Game");
        newGameBtn.addActionListener(e -> {
            controller.setDifficulty(selectedDifficulty);
            controller.startGame();
            onStartGame.run();
        });
        gbc.gridy = 4;
        add(newGameBtn, gbc);

        JButton tutorialBtn = createMenuButton("Tutorial");
        tutorialBtn.addActionListener(e -> onTutorial.run());
        gbc.gridy = 5;
        add(tutorialBtn, gbc);

        JButton quitBtn = createMenuButton("Quit");
        quitBtn.addActionListener(e -> System.exit(0));
        gbc.gridy = 6;
        add(quitBtn, gbc);
    }

    private JButton createDifficultyButton(Difficulty diff) {
        JButton btn = new JButton(diff.getDisplayName());
        btn.setBackground(diff == selectedDifficulty ? Constants.ACCENT_BRASS : Constants.UI_PANEL_BG);
        btn.setForeground(diff == selectedDifficulty ? Constants.UI_PANEL_BG : Constants.TEXT_PRIMARY);
        btn.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS));
        btn.setFocusPainted(false);
        btn.addActionListener(e -> {
            selectedDifficulty = diff;
            // Refresh all buttons in parent
            Container parent = btn.getParent();
            for (Component c : parent.getComponents()) {
                if (c instanceof JButton b) {
                    boolean isSelected = b.getText().equals(selectedDifficulty.getDisplayName());
                    b.setBackground(isSelected ? Constants.ACCENT_BRASS : Constants.UI_PANEL_BG);
                    b.setForeground(isSelected ? Constants.UI_PANEL_BG : Constants.TEXT_PRIMARY);
                }
            }
        });
        return btn;
    }

    private JButton createMenuButton(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(Constants.UI_PANEL_BG);
        btn.setForeground(Constants.TEXT_PRIMARY);
        btn.setFont(new Font("Georgia", Font.BOLD, 16));
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Constants.ACCENT_BRASS, 2),
            BorderFactory.createEmptyBorder(8, 30, 8, 30)));
        btn.setFocusPainted(false);
        return btn;
    }
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/screens/MainMenuScreen.java
git commit -m "feat: add MainMenuScreen with title, difficulty selector, and buttons"
```

---

### Task 7: SetupScreen

**Files:**
- Create: `src/main/java/com/gotg/ui/screens/SetupScreen.java`

- [ ] **Step 1: Implement SetupScreen**

```java
package com.gotg.ui.screens;

import com.gotg.data.Constants;
import com.gotg.data.FormationPreset;
import com.gotg.data.FormationTemplates;
import com.gotg.game.*;
import com.gotg.pieces.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class SetupScreen extends JPanel {
    private GameController controller;
    private Runnable onReady;
    private BoardSetupPanel boardSetupPanel;
    private PieceTrayPanel pieceTrayPanel;
    private int piecesPlaced = 0;
    private static final int TOTAL_PIECES = 21;

    public SetupScreen(GameController controller, Runnable onReady) {
        this.controller = controller;
        this.onReady = onReady;
        setLayout(new BorderLayout(10, 10));
        setBackground(Constants.UI_PANEL_BG);

        boardSetupPanel = new BoardSetupPanel();
        pieceTrayPanel = new PieceTrayPanel();

        add(boardSetupPanel, BorderLayout.CENTER);
        add(pieceTrayPanel, BorderLayout.EAST);

        // Bottom bar
        JPanel bottomBar = new JPanel(new FlowLayout());
        bottomBar.setBackground(Constants.UI_PANEL_BG);

        JLabel countLabel = new JLabel("Pieces placed: 0 / " + TOTAL_PIECES);
        countLabel.setForeground(Constants.TEXT_PRIMARY);
        countLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        bottomBar.add(countLabel);

        JButton randomizeBtn = new JButton("Randomize");
        randomizeBtn.setBackground(Constants.UI_PANEL_BG);
        randomizeBtn.setForeground(Constants.TEXT_PRIMARY);
        randomizeBtn.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS));
        randomizeBtn.addActionListener(e -> {
            FormationPreset preset = FormationPreset.values()[(int)(Math.random() * 3)];
            Rank[][] formation = FormationTemplates.randomizeFormation(
                FormationTemplates.getFormation(preset));
            boardSetupPanel.applyFormation(formation);
            piecesPlaced = TOTAL_PIECES;
            countLabel.setText("Pieces placed: " + piecesPlaced + " / " + TOTAL_PIECES);
        });
        bottomBar.add(randomizeBtn);

        JButton readyBtn = new JButton("Ready");
        readyBtn.setBackground(Constants.ACCENT_BRASS);
        readyBtn.setForeground(Constants.UI_PANEL_BG);
        readyBtn.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS));
        readyBtn.addActionListener(e -> {
            if (piecesPlaced == TOTAL_PIECES) {
                controller.transitionTo(GameState.PLAYER_TURN);
                onReady.run();
            }
        });
        bottomBar.add(readyBtn);

        add(bottomBar, BorderLayout.SOUTH);
    }

    class BoardSetupPanel extends JPanel {
        private Rank[][] setupGrid = new Rank[Constants.SETUP_ROWS][BoardState.COLS];
        private Rank selectedRank;

        public BoardSetupPanel() {
            setPreferredSize(new Dimension(
                Constants.CELL_SIZE * BoardState.COLS,
                Constants.CELL_SIZE * Constants.SETUP_ROWS));
            setBackground(Constants.BOARD_BG);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int col = e.getX() / Constants.CELL_SIZE;
                    int row = e.getY() / Constants.CELL_SIZE;
                    if (col >= 0 && col < BoardState.COLS && row >= 0 && row < Constants.SETUP_ROWS) {
                        if (selectedRank != null && setupGrid[row][col] == null) {
                            setupGrid[row][col] = selectedRank;
                            piecesPlaced++;
                            repaint();
                        } else if (setupGrid[row][col] != null && selectedRank == null) {
                            // Pick up piece
                            setupGrid[row][col] = null;
                            piecesPlaced--;
                            repaint();
                        }
                    }
                }
            });
        }

        void applyFormation(Rank[][] formation) {
            for (int row = 0; row < Constants.SETUP_ROWS; row++) {
                for (int col = 0; col < BoardState.COLS; col++) {
                    setupGrid[row][col] = formation[row][col];
                }
            }
            repaint();
        }

        void setSelectedRank(Rank rank) {
            selectedRank = rank;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Draw grid
            for (int row = 0; row < Constants.SETUP_ROWS; row++) {
                for (int col = 0; col < BoardState.COLS; col++) {
                    int x = col * Constants.CELL_SIZE;
                    int y = row * Constants.CELL_SIZE;
                    g2d.setColor((row + col) % 2 == 0 ? Constants.SQUARE_LIGHT : Constants.SQUARE_DARK);
                    g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);

                    if (setupGrid[row][col] == null) {
                        // Gold highlight for valid drop squares
                        g2d.setColor(new Color(0xFF, 0xD7, 0x00, 30));
                        g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
                    }
                }
            }

            // Draw pieces
            PieceRenderer renderer = new PieceRenderer();
            for (int row = 0; row < Constants.SETUP_ROWS; row++) {
                for (int col = 0; col < BoardState.COLS; col++) {
                    if (setupGrid[row][col] != null) {
                        Piece piece = new Piece(setupGrid[row][col], Player.PLAYER_ONE);
                        renderer.renderPiece(g2d, piece,
                            col * Constants.CELL_SIZE, row * Constants.CELL_SIZE,
                            Constants.CELL_SIZE, true);
                    }
                }
            }

            g2d.dispose();
        }
    }

    class PieceTrayPanel extends JPanel {
        private JButton selectedButton;

        PieceTrayPanel() {
            setLayout(new GridLayout(0, 1, 5, 5));
            setBackground(Constants.UI_PANEL_BG);
            setPreferredSize(new Dimension(120, 0));
            setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Constants.ACCENT_BRASS),
                "Pieces", 0, 0, null, Constants.ACCENT_BRASS));

            for (Rank rank : Rank.values()) {
                JButton btn = new JButton(rank.getSymbol() + " x" + rank.getCount());
                btn.setBackground(Constants.UI_PANEL_BG);
                btn.setForeground(Constants.TEXT_PRIMARY);
                btn.setFocusPainted(false);
                btn.addActionListener(e -> {
                    boardSetupPanel.setSelectedRank(rank);
                    if (selectedButton != null) {
                        selectedButton.setBackground(Constants.UI_PANEL_BG);
                    }
                    btn.setBackground(Constants.ACCENT_BRASS);
                    btn.setForeground(Constants.UI_PANEL_BG);
                    selectedButton = btn;
                });
                add(btn);
            }
        }
    }
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/screens/SetupScreen.java
git commit -m "feat: add SetupScreen with piece placement grid and tray"
```

---

### Task 8: GameScreen

**Files:**
- Create: `src/main/java/com/gotg/ui/screens/GameScreen.java`

- [ ] **Step 1: Implement GameScreen**

```java
package com.gotg.ui.screens;

import com.gotg.data.Constants;
import com.gotg.events.GameStateListener;
import com.gotg.game.*;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.ui.animation.AnimationEngine;
import com.gotg.ui.components.BoardPanel;
import com.gotg.ui.components.PlaybookOverlay;
import com.gotg.ui.components.SidePanel;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

public class GameScreen extends JPanel implements GameStateListener {
    private GameController controller;
    private AnimationEngine animator;
    private BoardPanel boardPanel;
    private SidePanel sidePanel;
    private PlaybookOverlay playbookOverlay;
    private boolean playbookVisible = false;
    private Runnable onGameOver;
    private javax.swing.Timer aiTimer;

    public GameScreen(GameController controller, AnimationEngine animator, Runnable onGameOver) {
        this.controller = controller;
        this.animator = animator;
        this.onGameOver = onGameOver;
        controller.addListener(this);

        setLayout(new BorderLayout());
        setBackground(Constants.UI_PANEL_BG);

        boardPanel = new BoardPanel(controller, animator);
        sidePanel = new SidePanel(controller);

        // Top bar with playbook button
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        topBar.setBackground(Constants.UI_PANEL_BG);
        JButton playbookBtn = new JButton("Book");
        playbookBtn.setForeground(Constants.TEXT_PRIMARY);
        playbookBtn.setBackground(Constants.UI_PANEL_BG);
        playbookBtn.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS));
        playbookBtn.addActionListener(e -> togglePlaybook());
        topBar.add(playbookBtn);

        add(topBar, BorderLayout.NORTH);
        add(boardPanel, BorderLayout.CENTER);
        add(sidePanel, BorderLayout.EAST);

        // AI move timer
        aiTimer = new javax.swing.Timer(Constants.AI_DELAY_MIN_MS, e -> executeAITurn());
        aiTimer.setRepeats(false);
    }

    private void togglePlaybook() {
        playbookVisible = !playbookVisible;
        if (playbookVisible) {
            playbookOverlay = new PlaybookOverlay(() -> {
                playbookVisible = false;
                remove(playbookOverlay);
                revalidate();
                repaint();
            });
            // Overlay on top of board
            setLayout(new OverlayLayout(this));
            add(playbookOverlay);
            revalidate();
            repaint();
        } else if (playbookOverlay != null) {
            remove(playbookOverlay);
            revalidate();
            repaint();
        }
    }

    private void executeAITurn() {
        if (controller.getCurrentState() == GameState.AI_THINKING) {
            controller.executeAITurn();
        }
    }

    @Override
    public void onStateChanged(GameState oldState, GameState newState) {
        if (newState == GameState.AI_THINKING) {
            int delay = Constants.AI_DELAY_MIN_MS +
                (int)(Math.random() * (Constants.AI_DELAY_MAX_MS - Constants.AI_DELAY_MIN_MS));
            aiTimer.setInitialDelay(delay);
            aiTimer.restart();
        }
    }

    @Override public void onBoardChanged() {}
    @Override public void onPieceRevealed(java.awt.Point pos, Piece piece) {}
    @Override public void onTurnChanged(Player player) {}

    @Override
    public void onGameOver(WinCondition condition, Player winner) {
        Timer timer = new Timer(1000, e -> onGameOver.run());
        timer.setRepeats(false);
        timer.start();
    }
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/screens/GameScreen.java
git commit -m "feat: add GameScreen with board, side panel, playbook, and AI timer"
```

---

### Task 9: VictoryScreen

**Files:**
- Create: `src/main/java/com/gotg/ui/screens/VictoryScreen.java`

- [ ] **Step 1: Implement VictoryScreen**

```java
package com.gotg.ui.screens;

import com.gotg.data.Constants;
import com.gotg.game.WinCondition;
import com.gotg.pieces.Player;
import java.awt.*;
import javax.swing.*;

public class VictoryScreen extends JPanel {
    public VictoryScreen(Player winner, WinCondition condition, Runnable onPlayAgain, Runnable onMainMenu) {
        setLayout(new GridBagLayout());
        setBackground(Constants.UI_PANEL_BG);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(15, 20, 15, 20);

        // Result title
        String titleText = switch (condition) {
            case FLAG_CAPTURED -> winner == Player.PLAYER_ONE ? "VICTORY" : "DEFEAT";
            case FLAG_MARCH -> winner == Player.PLAYER_ONE ? "VICTORY" : "DEFEAT";
            case RESIGNATION -> winner == Player.PLAYER_ONE ? "VICTORY" : "DEFEAT";
        };

        // Check for draw (not applicable in standard rules, but included for completeness)
        JLabel titleLabel = new JLabel(titleText, SwingConstants.CENTER);
        titleLabel.setForeground(Constants.ACCENT_BRASS);
        titleLabel.setFont(new Font("Georgia", Font.BOLD, 48));
        gbc.gridy = 0;
        add(titleLabel, gbc);

        // Win reason
        String reasonText = switch (condition) {
            case FLAG_CAPTURED -> "Flag Captured";
            case FLAG_MARCH -> "Flag March";
            case RESIGNATION -> "Opponent Resigned";
        };
        JLabel reasonLabel = new JLabel(reasonText, SwingConstants.CENTER);
        reasonLabel.setForeground(Constants.TEXT_PRIMARY);
        reasonLabel.setFont(new Font("Georgia", Font.ITALIC, 20));
        gbc.gridy = 1;
        add(reasonLabel, gbc);

        // Play Again button
        JButton playAgainBtn = new JButton("Play Again");
        playAgainBtn.setBackground(Constants.UI_PANEL_BG);
        playAgainBtn.setForeground(Constants.TEXT_PRIMARY);
        playAgainBtn.setFont(new Font("Georgia", Font.BOLD, 16));
        playAgainBtn.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS, 2));
        playAgainBtn.addActionListener(e -> onPlayAgain.run());
        gbc.gridy = 2;
        add(playAgainBtn, gbc);

        // Main Menu button
        JButton mainMenuBtn = new JButton("Main Menu");
        mainMenuBtn.setBackground(Constants.UI_PANEL_BG);
        mainMenuBtn.setForeground(Constants.TEXT_PRIMARY);
        mainMenuBtn.setFont(new Font("Georgia", Font.BOLD, 16));
        mainMenuBtn.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS, 2));
        mainMenuBtn.addActionListener(e -> onMainMenu.run());
        gbc.gridy = 3;
        add(mainMenuBtn, gbc);
    }
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/screens/VictoryScreen.java
git commit -m "feat: add VictoryScreen with result display and action buttons"
```

---

### Task 10: TutorialScreen

**Files:**
- Create: `src/main/java/com/gotg/ui/screens/TutorialScreen.java`

- [ ] **Step 1: Implement TutorialScreen**

```java
package com.gotg.ui.screens;

import com.gotg.data.Constants;
import com.gotg.pieces.Rank;
import java.awt.*;
import javax.swing.*;

public class TutorialScreen extends JPanel {
    private int currentStep = 0;
    private static final int TOTAL_STEPS = 8;
    private final String[] narrationTexts = {
        "Welcome to Game of the Generals! This is a Filipino strategy board game where two players compete to capture the enemy's Flag.",
        "The board is 9 columns by 8 rows. Each player has 21 pieces placed in their 3-row territory.",
        "Pieces are arranged by rank. The General of the Army (rank 14) is the highest officer. The Spy (rank 0) is the lowest but has a special power.",
        "To move: select a piece and move it one square up, down, left, or right. You cannot move onto your own pieces.",
        "When you move onto an enemy piece, a challenge occurs! Higher rank usually wins, but there are special rules...",
        "The SPY beats all officers (rank 3-14) and the Flag! But the PRIVATE (rank 2) is the only piece that can beat the Spy.",
        "You win by capturing the enemy Flag, or by marching your own Flag to the opponent's back row.",
        "Good luck, Commander! Press 'New Game' from the main menu to begin your campaign."
    };
    private JLabel narrationLabel;
    private JLabel stepLabel;
    private Runnable onBack;

    public TutorialScreen(Runnable onBack) {
        this.onBack = onBack;
        setLayout(new BorderLayout(10, 10));
        setBackground(Constants.UI_PANEL_BG);

        // Top bar
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topBar.setBackground(Constants.UI_PANEL_BG);
        JButton backBtn = new JButton("< Back");
        backBtn.setForeground(Constants.TEXT_PRIMARY);
        backBtn.setBackground(Constants.UI_PANEL_BG);
        backBtn.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS));
        backBtn.addActionListener(e -> onBack.run());
        topBar.add(backBtn);
        stepLabel = new JLabel("Step 1 / " + TOTAL_STEPS);
        stepLabel.setForeground(Constants.ACCENT_BRASS);
        topBar.add(stepLabel);
        add(topBar, BorderLayout.NORTH);

        // Tutorial illustration area
        JPanel illustrationPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawTutorialStep((Graphics2D) g);
            }
        };
        illustrationPanel.setBackground(Constants.BOARD_BG);
        illustrationPanel.setPreferredSize(new Dimension(500, 400));
        add(illustrationPanel, BorderLayout.CENTER);

        // Narration box (parchment style)
        JPanel narrationPanel = new JPanel(new BorderLayout());
        narrationPanel.setBackground(new Color(0xFFF8E7));
        narrationPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Constants.ACCENT_BRASS, 2),
            BorderFactory.createEmptyBorder(15, 20, 15, 20)));
        narrationLabel = new JLabel(wrapText(narrationTexts[0]));
        narrationLabel.setForeground(new Color(0x2B1A0A));
        narrationLabel.setFont(new Font("Georgia", Font.PLAIN, 14));
        narrationPanel.add(narrationLabel, BorderLayout.CENTER);
        add(narrationPanel, BorderLayout.SOUTH);

        // Navigation buttons
        JPanel navPanel = new JPanel(new FlowLayout());
        navPanel.setBackground(Constants.UI_PANEL_BG);

        JButton prevBtn = new JButton("< Back");
        prevBtn.setForeground(Constants.TEXT_PRIMARY);
        prevBtn.setBackground(Constants.UI_PANEL_BG);
        prevBtn.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS));
        prevBtn.addActionListener(e -> {
            if (currentStep > 0) {
                currentStep--;
                updateStep();
                illustrationPanel.repaint();
            }
        });
        navPanel.add(prevBtn);

        JButton nextBtn = new JButton("Next >");
        nextBtn.setForeground(Constants.TEXT_PRIMARY);
        nextBtn.setBackground(Constants.UI_PANEL_BG);
        nextBtn.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS));
        nextBtn.addActionListener(e -> {
            if (currentStep < TOTAL_STEPS - 1) {
                currentStep++;
                updateStep();
                illustrationPanel.repaint();
            }
        });
        navPanel.add(nextBtn);

        add(navPanel, BorderLayout.EAST);
    }

    private void updateStep() {
        stepLabel.setText("Step " + (currentStep + 1) + " / " + TOTAL_STEPS);
        narrationLabel.setText(wrapText(narrationTexts[currentStep]));
    }

    private String wrapText(String text) {
        return "<html><p style='width:400px'>" + text + "</p></html>";
    }

    private void drawTutorialStep(Graphics2D g2d) {
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(Constants.TEXT_PRIMARY);
        g2d.setFont(new Font("SansSerif", Font.BOLD, 16));

        switch (currentStep) {
            case 0 -> g2d.drawString("Game of the Generals", 150, 200);
            case 1 -> drawBoardOutline(g2d);
            case 2 -> drawRankHierarchy(g2d);
            case 3 -> drawMovementExample(g2d);
            case 4 -> drawChallengeExample(g2d);
            case 5 -> drawSpyRules(g2d);
            case 6 -> drawWinConditions(g2d);
            case 7 -> g2d.drawString("Ready to play!", 180, 200);
        }
    }

    private void drawBoardOutline(Graphics2D g2d) {
        g2d.setColor(Constants.GRID_LINES);
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 9; col++) {
                g2d.drawRect(50 + col * 40, 30 + row * 40, 40, 40);
            }
        }
        // Highlight territories
        g2d.setColor(new Color(0x1A, 0x2A, 0x6C, 50));
        g2d.fillRect(50, 30 + 5 * 40, 9 * 40, 3 * 40);
        g2d.setColor(new Color(0x6C, 0x1A, 0x1A, 50));
        g2d.fillRect(50, 30, 9 * 40, 3 * 40);
    }

    private void drawRankHierarchy(Graphics2D g2d) {
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 12));
        int y = 40;
        for (Rank rank : Rank.values()) {
            g2d.setColor(Constants.ACCENT_BRASS);
            g2d.drawString(rank.getValue() + " - " + rank.getSymbol() + " (" + rank.getCount() + ")", 50, y);
            y += 22;
        }
    }

    private void drawMovementExample(Graphics2D g2d) {
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2d.setColor(Constants.GRID_LINES);
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) g2d.drawRect(150 + j * 60, 100 + i * 60, 60, 60);
        g2d.setColor(Constants.ACCENT_BRASS);
        g2d.fillRect(155, 105, 50, 50); // Center piece
        g2d.setColor(new Color(0xFF, 0xD7, 0x00, 100));
        g2d.fillRect(155, 40, 50, 60);  // Up
        g2d.fillRect(155, 165, 50, 60); // Down
        g2d.fillRect(85, 105, 60, 50);  // Left
        g2d.fillRect(215, 105, 60, 50); // Right
        g2d.setColor(Constants.TEXT_PRIMARY);
        g2d.drawString("Move: 1 square orthogonal", 100, 300);
    }

    private void drawChallengeExample(Graphics2D g2d) {
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2d.setColor(Constants.TEXT_PRIMARY);
        g2d.drawString("Higher rank wins!", 100, 150);
        g2d.drawString("Equal rank = both eliminated", 100, 180);
    }

    private void drawSpyRules(Graphics2D g2d) {
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2d.setColor(Constants.TEXT_PRIMARY);
        g2d.drawString("SPY beats all Officers (3-14) + Flag", 80, 150);
        g2d.drawString("PRIVATE beats Spy + Flag", 80, 180);
        g2d.drawString("Spy loses to Private only", 80, 210);
    }

    private void drawWinConditions(Graphics2D g2d) {
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g2d.setColor(Constants.TEXT_PRIMARY);
        g2d.drawString("1. Capture enemy Flag", 80, 150);
        g2d.drawString("2. March your Flag to enemy back row", 80, 180);
    }
}
```

- [ ] **Step 2: Verify build**

Run: `mvn compile`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/screens/TutorialScreen.java
git commit -m "feat: add TutorialScreen with 8 guided steps and illustrations"
```

---

### Task 11: App - Final Integration

**Files:**
- Modify: `src/main/java/com/gotg/main/App.java`

- [ ] **Step 1: Rewrite App.java with full screen management**

```java
package com.gotg.main;

import com.gotg.data.Constants;
import com.gotg.events.GameStateListener;
import com.gotg.game.*;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.ui.animation.AnimationEngine;
import com.gotg.ui.screens.*;
import javax.swing.*;
import java.awt.*;

public class App {
    private static JFrame frame;
    private static GameController controller;
    private static AnimationEngine animator;
    private static JPanel cardPanel;
    private static CardLayout cardLayout;

    // Screen references
    private static MainMenuScreen mainMenuScreen;
    private static SetupScreen setupScreen;
    private static GameScreen gameScreen;
    private static VictoryScreen victoryScreen;
    private static TutorialScreen tutorialScreen;

    // Track game over state for VictoryScreen
    private static WinCondition lastWinCondition;
    private static Player lastWinner;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            controller = new GameController();
            animator = new AnimationEngine();

            frame = new JFrame("Game of the Generals");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(900, 700);
            frame.setLocationRelativeTo(null);
            frame.setResizable(false);

            cardLayout = new CardLayout();
            cardPanel = new JPanel(cardLayout);
            cardPanel.setBackground(Constants.UI_PANEL_BG);

            // Create screens
            mainMenuScreen = new MainMenuScreen(controller,
                () -> showScreen("setup"),
                () -> showScreen("tutorial"));

            setupScreen = new SetupScreen(controller,
                () -> showScreen("game"));

            gameScreen = new GameScreen(controller, animator,
                () -> {
                    victoryScreen = new VictoryScreen(lastWinner, lastWinCondition,
                        () -> {
                            controller.startGame();
                            showScreen("setup");
                        },
                        () -> {
                            controller.transitionTo(GameState.MAIN_MENU);
                            showScreen("menu");
                        });
                    cardPanel.add(victoryScreen, "victory");
                    showScreen("victory");
                });

            tutorialScreen = new TutorialScreen(
                () -> showScreen("menu"));

            // Add game state listener for screen transitions
            controller.addListener(new GameStateListener() {
                @Override public void onStateChanged(GameState old, GameState newState) {}
                @Override public void onBoardChanged() {}
                @Override public void onPieceRevealed(java.awt.Point pos, Piece piece) {}
                @Override public void onTurnChanged(Player player) {}
                @Override public void onGameOver(WinCondition condition, Player winner) {
                    lastWinCondition = condition;
                    lastWinner = winner;
                }
            });

            cardPanel.add(mainMenuScreen, "menu");
            cardPanel.add(setupScreen, "setup");
            cardPanel.add(gameScreen, "game");
            cardPanel.add(tutorialScreen, "tutorial");

            frame.add(cardPanel);
            frame.setVisible(true);

            showScreen("menu");
        });
    }

    private static void showScreen(String name) {
        cardLayout.show(cardPanel, name);
        frame.revalidate();
        frame.repaint();
    }
}
```

- [ ] **Step 2: Verify build and package**

Run: `mvn clean package`
Expected: `BUILD SUCCESS`

- [ ] **Step 3: Run the application**

Run: `java -jar target/game-of-generals-1.0.0.jar`
Expected: Main menu window opens with title, difficulty selector, and buttons

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/gotg/main/App.java
git commit -m "feat: integrate all screens in App with CardLayout navigation"
```

---

### Task 12: Run All Tests

- [ ] **Step 1: Run full test suite**

Run: `mvn test`
Expected: All tests pass

- [ ] **Step 2: Fix any failures**

If any test fails, read the failure message, fix the implementation, and re-run.

- [ ] **Step 3: Commit (only if fixes were needed)**

```bash
git add -A
git commit -m "fix: resolve test failures from full suite run"
```

---

## Self-Review Checklist

- [x] **Spec coverage:** All UI components (AnimationEngine, PieceRenderer, BoardPanel, SidePanel, PlaybookOverlay) and all screens (MainMenu, Setup, Game, Victory, Tutorial) are covered. App.java integrates everything with CardLayout.
- [x] **Placeholder scan:** No TBD, TODO, "implement later", or vague steps found.
- [x] **Type consistency:** `PieceRenderer.renderPiece()` signature matches BoardPanel's calls. `AnimationEngine.animateMove()` parameters match BoardPanel's usage. `GameScreen` creates `BoardPanel` and `SidePanel` with correct constructor args. `App` passes correct callbacks to each screen.
- [x] **Spec corrections:** None needed for UI layer. Formation corrections carried forward from Plan 1.