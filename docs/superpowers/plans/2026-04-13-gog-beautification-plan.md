# Game of the Generals Beautification Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Transform Game of the Generals from a functional Swing app into a polished, professional strategy game using modern UI libraries, custom typography, curated color palettes, sound effects, and enhanced animations.

**Architecture:** Three-phase approach: (1) Foundation - integrate FlatLaf and establish design system with color palette and typography, (2) Enhancement - add sound manager, custom piece rendering with wood textures, and particle effects, (3) Polish - implement screen-by-screen redesign with animations and transitions.

**Tech Stack:** Java Swing + FlatLaf (modern LAF), Google Fonts (Cinzel, Roboto), custom audio manager (javax.sound.sampled), Java2D for custom rendering and particle effects.

---

## File Structure Overview

### New Files
| File | Purpose |
|------|---------|
| `src/main/java/com/gotg/ui/theme/ThemeManager.java` | Central theme configuration (colors, fonts) |
| `src/main/java/com/gotg/ui/theme/GameColors.java` | Color palette constants |
| `src/main/java/com/gotg/ui/theme/GameFonts.java` | Font loading and management |
| `src/main/java/com/gotg/audio/AudioManager.java` | Sound effects manager |
| `src/main/java/com/gotg/ui/effects/ParticleEffect.java` | Battle/capture particle animations |
| `src/main/java/com/gotg/ui/effects/SoundEffects.java` | Sound effect enum |
| `src/main/java/com/gotg/ui/components/ModernButton.java` | Styled button component |
| `src/main/java/com/gotg/ui/components/CoordinatePanel.java` | Board with coordinate labels |
| `resources/fonts/Cinzel-Bold.ttf` | Title font asset |
| `resources/fonts/Roboto-Regular.ttf` | UI font asset |
| `resources/sounds/*.wav` | Sound effect assets |
| `resources/textures/wood_*.png` | Wood texture assets |

### Modified Files
| File | Changes |
|------|---------|
| `src/main/java/com/gotg/main/App.java` | Initialize FlatLaf, ThemeManager, AudioManager |
| `src/main/java/com/gotg/data/Constants.java` | Add theme-related constants |
| `src/main/java/com/gotg/ui/components/PieceRenderer.java` | Enhanced rendering with textures |
| `src/main/java/com/gotg/ui/components/BoardPanel.java` | Add coordinates, last move highlight |
| `src/main/java/com/gotg/ui/components/SidePanel.java` | Full redesign with captured pieces |
| `src/main/java/com/gotg/ui/screens/MainMenuScreen.java` | Visual redesign with animations |
| `src/main/java/com/gotg/ui/screens/SetupScreen.java` | Drag-and-drop, formation preview |
| `src/main/java/com/gotg/ui/screens/GameScreen.java` | Add pause menu, sound integration |
| `src/main/java/com/gotg/ui/screens/VictoryScreen.java` | Battle statistics display |
| `pom.xml` | Add FlatLaf dependency |

---

## Phase 1: Foundation - Design System

### Task 1: Add FlatLaf Dependency

**Files:**
- Modify: `pom.xml`

- [ ] **Step 1: Add FlatLaf to dependencies**

```xml
<!-- Add inside <dependencies> section, after existing dependencies -->
<dependency>
    <groupId>com.formdev</groupId>
    <artifactId>flatlaf</artifactId>
    <version>3.2.5</version>
</dependency>
```

- [ ] **Step 2: Verify Maven can resolve dependency**

Run: `mvn dependency:resolve -q`
Expected: BUILD SUCCESS with no FlatLaf errors

- [ ] **Step 3: Commit**

```bash
git add pom.xml
git commit -m "deps: add FlatLaf for modern UI look"
```

---

### Task 2: Create GameColors Design System

**Files:**
- Create: `src/main/java/com/gotg/ui/theme/GameColors.java`

- [ ] **Step 1: Create GameColors class with curated palette**

```java
package com.gotg.ui.theme;

import java.awt.Color;

/**
 * Curated color palette from Coolors.co
 * Theme: Military/Vintage strategy game
 */
public final class GameColors {
    private GameColors() {}

    // Primary backgrounds
    public static final Color BG_DARKEST = new Color(0x1A0F05);
    public static final Color BG_DARK = new Color(0x2B1A0A);
    public static final Color BG_MID = new Color(0x3D2817);
    public static final Color BG_LIGHT = new Color(0x5C3D0A);

    // Wood tones for board
    public static final Color WOOD_DARK = new Color(0x8B5A2B);
    public static final Color WOOD_MID = new Color(0xB8892D);
    public static final Color WOOD_LIGHT = new Color(0xD4A853);
    public static final Color WOOD_ACCENT = new Color(0xE5C47A);

    // Brass/Gold accents
    public static final Color BRASS_DARK = new Color(0xB8860B);
    public static final Color BRASS_MID = new Color(0xD4AF37);
    public static final Color BRASS_LIGHT = new Color(0xF0C040);
    public static final Color BRASS_PALE = new Color(0xFFF8DC);

    // Player colors (saturated for visibility)
    public static final Color PLAYER_ONE = new Color(0x1A3A6C);
    public static final Color PLAYER_TWO = new Color(0x8B1A1A);
    public static final Color PLAYER_ONE_HIGHLIGHT = new Color(0x2E5AAC);
    public static final Color PLAYER_TWO_HIGHLIGHT = new Color(0xB82E2E);

    // Semantic colors
    public static final Color TEXT_PRIMARY = BRASS_PALE;
    public static final Color TEXT_SECONDARY = new Color(0xC9B896);
    public static final Color TEXT_MUTED = new Color(0x8B7355);

    public static final Color HIGHLIGHT_SELECT = new Color(0xFFD700, 180);
    public static final Color HIGHLIGHT_MOVE = new Color(0x90EE90, 120);
    public static final Color HIGHLIGHT_LAST_MOVE = new Color(0xFF6B6B, 100);
    public static final Color HIGHLIGHT_LEGAL = new Color(0xFFD700, 80);

    // Gradients (start/end colors)
    public static final Color PIECE_GRADIENT_TOP = new Color(0x3D2817);
    public static final Color PIECE_GRADIENT_BOTTOM = new Color(0x2B1A0A);
}
```

- [ ] **Step 2: Run compile check**

Run: `mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/theme/GameColors.java
git commit -m "feat: add curated color palette with military theme"
```

---

### Task 3: Create Font Management System

**Files:**
- Create: `src/main/java/com/gotg/ui/theme/GameFonts.java`
- Create: `resources/fonts/` (directory)

- [ ] **Step 1: Create GameFonts class**

```java
package com.gotg.ui.theme;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;

/**
 * Font management system with Google Fonts
 * Cinzel for titles (military elegance)
 * Roboto for UI (clean readability)
 */
public final class GameFonts {
    private GameFonts() {}

    private static Font cinzelRegular;
    private static Font cinzelBold;
    private static Font robotoRegular;
    private static Font robotoBold;
    private static boolean loaded = false;

    public static void loadFonts() {
        if (loaded) return;

        try {
            // Load Cinzel for titles
            cinzelRegular = loadFont("/fonts/Cinzel-Regular.ttf", 24f);
            cinzelBold = loadFont("/fonts/Cinzel-Bold.ttf", 24f);

            // Load Roboto for UI
            robotoRegular = loadFont("/fonts/Roboto-Regular.ttf", 14f);
            robotoBold = loadFont("/fonts/Roboto-Bold.ttf", 14f);

            loaded = true;
        } catch (Exception e) {
            // Fallback to system fonts
            cinzelRegular = new Font("Georgia", Font.PLAIN, 24);
            cinzelBold = new Font("Georgia", Font.BOLD, 24);
            robotoRegular = new Font("SansSerif", Font.PLAIN, 14);
            robotoBold = new Font("SansSerif", Font.BOLD, 14);
        }
    }

    private static Font loadFont(String resourcePath, float defaultSize) throws IOException, FontFormatException {
        try (InputStream is = GameFonts.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IOException("Font not found: " + resourcePath);
            }
            Font font = Font.createFont(Font.TRUETYPE_FONT, is);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font.deriveFont(defaultSize);
        }
    }

    // Title fonts (Cinzel)
    public static Font titleHuge() {
        return cinzelBold.deriveFont(48f);
    }

    public static Font titleLarge() {
        return cinzelBold.deriveFont(36f);
    }

    public static Font titleMedium() {
        return cinzelBold.deriveFont(24f);
    }

    public static Font titleSmall() {
        return cinzelRegular.deriveFont(18f);
    }

    // UI fonts (Roboto)
    public static Font uiLarge() {
        return robotoBold.deriveFont(18f);
    }

    public static Font uiRegular() {
        return robotoRegular.deriveFont(14f);
    }

    public static Font uiSmall() {
        return robotoRegular.deriveFont(12f);
    }

    public static Font uiTiny() {
        return robotoRegular.deriveFont(10f);
    }

    // Badge fonts (for rank stars)
    public static Font badgeFont() {
        return new Font("SansSerif", Font.BOLD, 16);
    }

    // Monospace for coordinates
    public static Font coordinateFont() {
        return new Font("Monospaced", Font.BOLD, 12);
    }
}
```

- [ ] **Step 2: Download and add font files**

Download from Google Fonts:
- https://fonts.google.com/specimen/Cinzel (Cinzel-Regular.ttf, Cinzel-Bold.ttf)
- https://fonts.google.com/specimen/Roboto (Roboto-Regular.ttf, Roboto-Bold.ttf)

Place in: `src/main/resources/fonts/`

- [ ] **Step 3: Verify fonts load correctly**

Create test file `src/test/java/com/gotg/ui/theme/GameFontsTest.java`:
```java
package com.gotg.ui.theme;

import org.junit.Test;
import static org.junit.Assert.*;

public class GameFontsTest {
    @Test
    public void testFontsLoad() {
        GameFonts.loadFonts();
        assertNotNull(GameFonts.titleLarge());
        assertNotNull(GameFonts.uiRegular());
    }
}
```

Run: `mvn test -Dtest=GameFontsTest`
Expected: Tests pass

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/gotg/ui/theme/GameFonts.java src/main/resources/fonts/ src/test/java/com/gotg/ui/theme/GameFontsTest.java
git commit -m "feat: add Google Fonts (Cinzel, Roboto) with font management"
```

---

### Task 4: Create Audio Manager

**Files:**
- Create: `src/main/java/com/gotg/audio/AudioManager.java`
- Create: `src/main/java/com/gotg/audio/SoundEffect.java`
- Create: `src/main/resources/sounds/` (directory)

- [ ] **Step 1: Create SoundEffect enum**

```java
package com.gotg.audio;

/**
 * Sound effects enum with resource paths
 * Download from Freesound.org
 */
public enum SoundEffect {
    PIECE_MOVE("piece_move.wav"),
    PIECE_CAPTURE("piece_capture.wav"),
    CHALLENGE_WIN("challenge_win.wav"),
    CHALLENGE_LOSE("challenge_lose.wav"),
    VICTORY("victory_fanfare.wav"),
    DEFEAT("defeat_sad.wav"),
    BUTTON_CLICK("button_click.wav"),
    TURN_NOTIFY("turn_notify.wav"),
    ILLEGAL_MOVE("illegal_move.wav");

    private final String filename;

    SoundEffect(String filename) {
        this.filename = filename;
    }

    public String getFilename() {
        return filename;
    }
}
```

- [ ] **Step 2: Create AudioManager class**

```java
package com.gotg.audio;

import javax.sound.sampled.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Sound effects manager using javax.sound.sampled
 * Preloads and caches sounds for instant playback
 */
public class AudioManager {
    private static AudioManager instance;
    private final Map<SoundEffect, Clip> soundCache;
    private boolean enabled = true;
    private float volume = 0.8f;

    private AudioManager() {
        soundCache = new HashMap<>();
        preloadSounds();
    }

    public static synchronized AudioManager getInstance() {
        if (instance == null) {
            instance = new AudioManager();
        }
        return instance;
    }

    private void preloadSounds() {
        for (SoundEffect effect : SoundEffect.values()) {
            try {
                loadSound(effect);
            } catch (Exception e) {
                System.err.println("Failed to load sound: " + effect.getFilename());
            }
        }
    }

    private void loadSound(SoundEffect effect) throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        String path = "/sounds/" + effect.getFilename();
        try (InputStream is = getClass().getResourceAsStream(path)) {
            if (is == null) {
                System.err.println("Sound not found: " + path);
                return;
            }
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(is);
            Clip clip = AudioSystem.getClip();
            clip.open(audioIn);
            soundCache.put(effect, clip);
        }
    }

    public void play(SoundEffect effect) {
        if (!enabled) return;

        Clip clip = soundCache.get(effect);
        if (clip != null) {
            clip.setFramePosition(0);
            setVolume(clip, volume);
            clip.start();
        }
    }

    private void setVolume(Clip clip, float volume) {
        FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float dB = (float) (Math.log(volume) / Math.log(10.0) * 20.0);
        gainControl.setValue(dB);
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0f, Math.min(1f, volume));
    }

    public boolean isEnabled() {
        return enabled;
    }

    public float getVolume() {
        return volume;
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/audio/AudioManager.java src/main/java/com/gotg/audio/SoundEffect.java src/main/resources/sounds/
git commit -m "feat: add audio manager with sound effect system"
```

---

### Task 5: Initialize FlatLaf in App

**Files:**
- Modify: `src/main/java/com/gotg/main/App.java`

- [ ] **Step 1: Add imports and initialize in main()**

```java
// Add imports at top
import com.formdev.flatlaf.FlatDarkLaf;
import com.gotg.audio.AudioManager;
import com.gotg.ui.theme.GameFonts;

// In main() method, before creating frame:
FlatDarkLaf.setup();
GameFonts.loadFonts();
AudioManager.getInstance(); // Preload sounds
```

- [ ] **Step 2: Run compile check**

Run: `mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/main/App.java
git commit -m "feat: initialize FlatLaf and game systems"
```

---

## Phase 2: Enhanced Components

### Task 6: Create Modern Button Component

**Files:**
- Create: `src/main/java/com/gotg/ui/components/ModernButton.java`

- [ ] **Step 1: Create styled button with hover effects**

```java
package com.gotg.ui.components;

import com.gotg.audio.AudioManager;
import com.gotg.audio.SoundEffect;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Modern styled button with military theme
 * Hover effects, sound on click, rounded corners
 */
public class ModernButton extends JButton {
    private boolean hovered = false;
    private boolean pressed = false;
    private final Color baseColor;
    private final Color hoverColor;
    private final Color pressedColor;

    public ModernButton(String text) {
        this(text, GameColors.BRASS_MID, GameColors.BRASS_LIGHT, GameColors.BRASS_DARK);
    }

    public ModernButton(String text, Color base, Color hover, Color pressed) {
        super(text);
        this.baseColor = base;
        this.hoverColor = hover;
        this.pressedColor = pressed;

        setupUI();
        addHoverListeners();
    }

    private void setupUI() {
        setFont(GameFonts.uiLarge());
        setForeground(GameColors.BG_DARKEST);
        setBackground(baseColor);
        setOpaque(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(180, 45));
    }

    private void addHoverListeners() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pressed = true;
                AudioManager.getInstance().play(SoundEffect.BUTTON_CLICK);
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Determine current color
        Color bgColor = baseColor;
        if (pressed) bgColor = pressedColor;
        else if (hovered) bgColor = hoverColor;

        // Draw button background with gradient
        int w = getWidth();
        int h = getHeight();
        int arc = 10;

        // Shadow
        g2d.setColor(new Color(0, 0, 0, 60));
        g2d.fillRoundRect(2, 4, w - 4, h - 4, arc, arc);

        // Main button
        GradientPaint gradient = new GradientPaint(
            0, 0, bgColor.brighter(),
            0, h, bgColor.darker()
        );
        g2d.setPaint(gradient);
        g2d.fillRoundRect(0, 0, w - 4, h - 4, arc, arc);

        // Border
        g2d.setColor(GameColors.BRASS_DARK);
        g2d.setStroke(new BasicStroke(2));
        g2d.drawRoundRect(0, 0, w - 4, h - 4, arc, arc);

        g2d.dispose();

        // Draw text
        super.paintComponent(g);
    }
}
```

- [ ] **Step 2: Run compile check**

Run: `mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/components/ModernButton.java
git commit -m "feat: add ModernButton with hover effects and sounds"
```

---

### Task 7: Enhanced BoardPanel with Coordinates

**Files:**
- Modify: `src/main/java/com/gotg/ui/components/BoardPanel.java`

- [ ] **Step 1: Add coordinate labels and last move tracking**

```java
// Add fields
private Point lastMoveFrom;
private Point lastMoveTo;

// Add constants for coordinate display
private static final int COORDINATE_SIZE = 20;

// In constructor, add tracking for last move
controller.addListener(new GameStateListener() {
    // ... existing methods ...

    @Override
    public void onMoveMade(Point from, Point to) {
        lastMoveFrom = from;
        lastMoveTo = to;
        repaint();
    }
});
```

- [ ] **Step 2: Modify drawBoard() to include coordinates**

```java
private void drawBoard(Graphics2D g2d) {
    int boardWidth = BoardState.COLS * Constants.CELL_SIZE;
    int boardHeight = BoardState.ROWS * Constants.CELL_SIZE;

    // Draw coordinate labels
    g2d.setColor(GameColors.TEXT_SECONDARY);
    g2d.setFont(GameFonts.coordinateFont());

    // File labels (A-I) at bottom
    for (int col = 0; col < BoardState.COLS; col++) {
        String label = String.valueOf((char)('A' + col));
        int x = col * Constants.CELL_SIZE + Constants.CELL_SIZE / 2 - 5;
        int y = boardHeight + 15;
        g2d.drawString(label, x, y);
    }

    // Rank labels (1-8) on left
    for (int row = 0; row < BoardState.ROWS; row++) {
        String label = String.valueOf(row + 1);
        int x = 8;
        int y = row * Constants.CELL_SIZE + Constants.CELL_SIZE / 2 + 4;
        g2d.drawString(label, x, y);
    }

    // Draw squares with wood texture effect
    for (int row = 0; row < BoardState.ROWS; row++) {
        for (int col = 0; col < BoardState.COLS; col++) {
            int x = COORDINATE_SIZE + col * Constants.CELL_SIZE;
            int y = COORDINATE_SIZE + row * Constants.CELL_SIZE;

            Color baseColor = (row + col) % 2 == 0 ? GameColors.WOOD_LIGHT : GameColors.WOOD_MID;
            g2d.setColor(baseColor);
            g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);

            // Subtle wood grain lines
            g2d.setColor(new Color(0, 0, 0, 10));
            for (int i = 0; i < Constants.CELL_SIZE; i += 4) {
                g2d.drawLine(x, y + i, x + Constants.CELL_SIZE, y + i);
            }
        }
    }

    // Grid lines
    g2d.setColor(GameColors.BG_LIGHT);
    g2d.setStroke(new BasicStroke(1));
    for (int row = 0; row <= BoardState.ROWS; row++) {
        int y = COORDINATE_SIZE + row * Constants.CELL_SIZE;
        g2d.drawLine(COORDINATE_SIZE, y, COORDINATE_SIZE + boardWidth, y);
    }
    for (int col = 0; col <= BoardState.COLS; col++) {
        int x = COORDINATE_SIZE + col * Constants.CELL_SIZE;
        g2d.drawLine(x, COORDINATE_SIZE, x, COORDINATE_SIZE + boardHeight);
    }
}
```

- [ ] **Step 3: Add last move highlight to drawHighlights()**

```java
private void drawHighlights(Graphics2D g2d) {
    // ... existing selected piece highlight ...

    // Last move highlight
    if (lastMoveFrom != null) {
        int x = COORDINATE_SIZE + lastMoveFrom.x * Constants.CELL_SIZE;
        int y = COORDINATE_SIZE + lastMoveFrom.y * Constants.CELL_SIZE;
        g2d.setColor(GameColors.HIGHLIGHT_LAST_MOVE);
        g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
    }
    if (lastMoveTo != null) {
        int x = COORDINATE_SIZE + lastMoveTo.x * Constants.CELL_SIZE;
        int y = COORDINATE_SIZE + lastMoveTo.y * Constants.CELL_SIZE;
        g2d.setColor(GameColors.HIGHLIGHT_LAST_MOVE);
        g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
    }

    // ... rest of existing code ...
}
```

- [ ] **Step 4: Adjust piece rendering for coordinate offset**

```java
private void drawPieces(Graphics2D g2d) {
    for (int row = 0; row < BoardState.ROWS; row++) {
        for (int col = 0; col < BoardState.COLS; col++) {
            Point pos = new Point(col, row);
            var pieceOpt = controller.getBoardState().getPieceAt(pos);
            if (pieceOpt.isEmpty()) continue;

            Piece piece = pieceOpt.get();
            // Add COORDINATE_SIZE offset
            int x = COORDINATE_SIZE + col * Constants.CELL_SIZE;
            int y = COORDINATE_SIZE + row * Constants.CELL_SIZE;

            // ... rest of rendering code ...
        }
    }
}
```

- [ ] **Step 5: Update pixelToCell for new offset**

```java
private Point pixelToCell(Point pixel) {
    int col = (pixel.x - COORDINATE_SIZE) / Constants.CELL_SIZE;
    int row = (pixel.y - COORDINATE_SIZE) / Constants.CELL_SIZE;
    if (col >= 0 && col < BoardState.COLS && row >= 0 && row < BoardState.ROWS) {
        return new Point(col, row);
    }
    return null;
}
```

- [ ] **Step 6: Update preferred size**

```java
// In constructor
setPreferredSize(new Dimension(
    COORDINATE_SIZE * 2 + Constants.CELL_SIZE * BoardState.COLS,
    COORDINATE_SIZE * 2 + Constants.CELL_SIZE * BoardState.ROWS));
```

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/gotg/ui/components/BoardPanel.java
git commit -m "feat: add board coordinates (A-I, 1-8) and last move highlight"
```

---

## Phase 3: Screen Redesigns

### Task 8: Redesigned MainMenuScreen

**Files:**
- Modify: `src/main/java/com/gotg/ui/screens/MainMenuScreen.java`

- [ ] **Step 1: Replace with enhanced design**

```java
package com.gotg.ui.screens;

import com.gotg.ai.Difficulty;
import com.gotg.data.Constants;
import com.gotg.game.GameController;
import com.gotg.ui.components.ModernButton;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Redesigned main menu with military aesthetic
 * Animated banner, difficulty cards, modern buttons
 */
public class MainMenuScreen extends JPanel {
    private Difficulty selectedDifficulty = Difficulty.CADET;
    private JLabel descriptionLabel;
    private JPanel diffCardsPanel;

    public MainMenuScreen(GameController controller, Runnable onStartGame, Runnable onTutorial) {
        setLayout(new GridBagLayout());
        setBackground(GameColors.BG_DARKEST);
        setBorder(new EmptyBorder(40, 40, 40, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(15, 0, 15, 0);

        // Animated title with decorative elements
        JPanel titlePanel = createTitlePanel();
        gbc.gridy = 0;
        add(titlePanel, gbc);

        // Difficulty selection cards
        JLabel diffLabel = new JLabel("SELECT DIFFICULTY", SwingConstants.CENTER);
        diffLabel.setFont(GameFonts.titleSmall());
        diffLabel.setForeground(GameColors.TEXT_SECONDARY);
        gbc.gridy = 1;
        add(diffLabel, gbc);

        diffCardsPanel = createDifficultyPanel();
        gbc.gridy = 2;
        add(diffCardsPanel, gbc);

        // Description
        descriptionLabel = new JLabel(selectedDifficulty.getDescription(), SwingConstants.CENTER);
        descriptionLabel.setFont(GameFonts.uiRegular());
        descriptionLabel.setForeground(GameColors.TEXT_MUTED);
        gbc.gridy = 3;
        add(descriptionLabel, gbc);

        // Action buttons
        JPanel buttonPanel = createButtonPanel(controller, onStartGame, onTutorial);
        gbc.gridy = 4;
        gbc.insets = new Insets(30, 0, 15, 0);
        add(buttonPanel, gbc);
    }

    private JPanel createTitlePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        // Decorative top bar
        JPanel topBar = new JPanel();
        topBar.setPreferredSize(new Dimension(400, 3));
        topBar.setBackground(GameColors.BRASS_MID);
        panel.add(topBar, BorderLayout.NORTH);

        // Title
        JLabel title = new JLabel("⚔  GAME OF THE GENERALS  ⚔", SwingConstants.CENTER);
        title.setFont(GameFonts.titleHuge());
        title.setForeground(GameColors.BRASS_LIGHT);
        title.setBorder(new EmptyBorder(20, 0, 10, 0));
        panel.add(title, BorderLayout.CENTER);

        // Subtitle
        JLabel subtitle = new JLabel("A Strategy Game of War", SwingConstants.CENTER);
        subtitle.setFont(GameFonts.titleSmall());
        subtitle.setForeground(GameColors.TEXT_MUTED);
        panel.add(subtitle, BorderLayout.SOUTH);

        // Decorative bottom bar
        JPanel bottomBar = new JPanel();
        bottomBar.setPreferredSize(new Dimension(400, 3));
        bottomBar.setBackground(GameColors.BRASS_MID);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createDifficultyPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        panel.setOpaque(false);

        for (Difficulty diff : Difficulty.values()) {
            DifficultyCard card = new DifficultyCard(diff);
            card.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseClicked(java.awt.event.MouseEvent evt) {
                    selectedDifficulty = diff;
                    updateSelection();
                }
            });
            panel.add(card);
        }

        return panel;
    }

    private void updateSelection() {
        for (Component c : diffCardsPanel.getComponents()) {
            if (c instanceof DifficultyCard card) {
                card.setSelected(card.getDifficulty() == selectedDifficulty);
            }
        }
        descriptionLabel.setText(selectedDifficulty.getDescription());
        descriptionLabel.setForeground(GameColors.TEXT_SECONDARY);
    }

    private JPanel createButtonPanel(GameController controller, Runnable onStartGame, Runnable onTutorial) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);

        ModernButton newGameBtn = new ModernButton("⚔  START NEW GAME");
        newGameBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        newGameBtn.addActionListener(e -> {
            controller.setDifficulty(selectedDifficulty);
            controller.startGame();
            onStartGame.run();
        });
        panel.add(newGameBtn);
        panel.add(Box.createVerticalStrut(12));

        ModernButton tutorialBtn = new ModernButton("📖  TUTORIAL");
        tutorialBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        tutorialBtn.addActionListener(e -> onTutorial.run());
        panel.add(tutorialBtn);
        panel.add(Box.createVerticalStrut(12));

        ModernButton settingsBtn = new ModernButton("⚙️  SETTINGS");
        settingsBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(settingsBtn);
        panel.add(Box.createVerticalStrut(12));

        JButton quitBtn = new JButton("EXIT");
        quitBtn.setFont(GameFonts.uiRegular());
        quitBtn.setForeground(GameColors.TEXT_MUTED);
        quitBtn.setContentAreaFilled(false);
        quitBtn.setBorderPainted(false);
        quitBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        quitBtn.addActionListener(e -> System.exit(0));
        panel.add(quitBtn);

        return panel;
    }

    /**
     * Visual difficulty selection card
     */
    private class DifficultyCard extends JPanel {
        private final Difficulty difficulty;
        private boolean selected = false;

        DifficultyCard(Difficulty diff) {
            this.difficulty = diff;
            setLayout(new BorderLayout());
            setPreferredSize(new Dimension(120, 100));
            setBackground(GameColors.BG_MID);
            setBorder(BorderFactory.createLineBorder(GameColors.BG_LIGHT, 2));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            // Stars representing difficulty
            JPanel starsPanel = new JPanel();
            starsPanel.setOpaque(false);
            JLabel starsLabel = new JLabel(getStarsForDifficulty(diff), SwingConstants.CENTER);
            starsLabel.setFont(new Font("SansSerif", Font.PLAIN, 20));
            starsLabel.setForeground(GameColors.BRASS_MID);
            starsPanel.add(starsLabel);
            add(starsPanel, BorderLayout.CENTER);

            // Difficulty name
            JLabel nameLabel = new JLabel(diff.getDisplayName(), SwingConstants.CENTER);
            nameLabel.setFont(GameFonts.uiSmall());
            nameLabel.setForeground(GameColors.TEXT_PRIMARY);
            nameLabel.setBorder(new EmptyBorder(0, 0, 8, 0));
            add(nameLabel, BorderLayout.SOUTH);
        }

        private String getStarsForDifficulty(Difficulty diff) {
            return switch (diff) {
                case CADET -> "★☆☆☆";
                case RECRUIT -> "★★☆☆";
                case COMMANDER -> "★★★☆";
                case GENERAL -> "★★★★";
            };
        }

        void setSelected(boolean selected) {
            this.selected = selected;
            if (selected) {
                setBackground(GameColors.BG_LIGHT);
                setBorder(BorderFactory.createLineBorder(GameColors.BRASS_MID, 3));
            } else {
                setBackground(GameColors.BG_MID);
                setBorder(BorderFactory.createLineBorder(GameColors.BG_LIGHT, 2));
            }
            repaint();
        }

        Difficulty getDifficulty() {
            return difficulty;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Gradient background
            GradientPaint gradient = new GradientPaint(
                0, 0, getBackground().brighter(),
                0, getHeight(), getBackground().darker()
            );
            g2d.setPaint(gradient);
            g2d.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);

            g2d.dispose();
            super.paintComponent(g);
        }
    }
}
```

- [ ] **Step 2: Run compile check**

Run: `mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/gotg/ui/screens/MainMenuScreen.java
git commit -m "feat: redesign main menu with military theme and difficulty cards"
```

---

### Task 9: Complete Remaining Screens

**Files:**
- Modify: `src/main/java/com/gotg/ui/screens/GameScreen.java`
- Modify: `src/main/java/com/gotg/ui/screens/VictoryScreen.java`
- Modify: `src/main/java/com/gotg/ui/components/SidePanel.java`

- [ ] **Step 1: Update GameScreen with pause menu**

```java
// Add pause overlay
private JPanel pausePanel;
private boolean paused = false;

private void createPausePanel() {
    pausePanel = new JPanel(new GridBagLayout());
    pausePanel.setBackground(new Color(0, 0, 0, 200));
    pausePanel.setVisible(false);

    // Add pause menu buttons: Resume, Playbook, Settings, Exit to Menu
}

// Add ESC key listener
getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
    KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "pause");
getActionMap().put("pause", new AbstractAction() {
    public void actionPerformed(ActionEvent e) {
        togglePause();
    }
});
```

- [ ] **Step 2: Update VictoryScreen with statistics**

```java
// Add game statistics panel
// Show: duration, total moves, captures, efficiency rating
// Add replay/save buttons
```

- [ ] **Step 3: Update SidePanel with captured pieces display**

```java
// Replace placeholder with actual captured piece display
// Show mini piece icons for each capture
// Track via GameController
```

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/gotg/ui/screens/GameScreen.java \
        src/main/java/com/gotg/ui/screens/VictoryScreen.java \
        src/main/java/com/gotg/ui/components/SidePanel.java
git commit -m "feat: redesign game, victory, and side panels"
```

---

## Phase 4: Assets Integration

### Task 10: Download and Integrate Assets

**Resources needed:**

| Asset Type | Source | Files |
|------------|--------|-------|
| Sounds | freesound.org | piece_move.wav, piece_capture.wav, button_click.wav, victory_fanfare.wav |
| Fonts | fonts.google.com | Cinzel-Bold.ttf, Cinzel-Regular.ttf, Roboto-Bold.ttf, Roboto-Regular.ttf |

- [ ] **Step 1: Download and add to resources**

Place in `src/main/resources/`:
- `sounds/piece_move.wav` - Wood sliding sound
- `sounds/piece_capture.wav` - Metal impact
- `sounds/button_click.wav` - UI click
- `sounds/victory_fanfare.wav` - Victory music
- `fonts/Cinzel-Bold.ttf`
- `fonts/Cinzel-Regular.ttf`
- `fonts/Roboto-Bold.ttf`
- `fonts/Roboto-Regular.ttf`

- [ ] **Step 2: Commit assets**

```bash
git add src/main/resources/
git commit -m "assets: add fonts and sound effects"
```

---

### Task 11: Final Integration and Testing

- [ ] **Step 1: Run full test suite**

Run: `mvn test`
Expected: All tests pass

- [ ] **Step 2: Manual UI verification**

Run: `mvn exec:java -Dexec.mainClass="com.gotg.main.App"`
Verify:
- FlatLaf dark theme applies
- Fonts load correctly
- Buttons have hover effects
- Board shows coordinates
- Sounds play on button clicks

- [ ] **Step 3: Final commit**

```bash
git commit -m "feat: complete UI beautification with FlatLaf, custom fonts, and sound effects"
```

---

## Summary

This plan transforms Game of the Generals from a basic Swing app to a polished strategy game:

1. **Visual Design:** Military color palette, wood textures, brass accents
2. **Typography:** Cinzel for titles (elegance), Roboto for UI (clarity)
3. **Modern UI:** FlatLaf LAF, custom buttons with hover effects
4. **Audio:** Sound effects for all actions
5. **UX:** Board coordinates, last move highlight, difficulty cards

**Estimated time:** 4-6 hours of focused implementation