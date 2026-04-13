# Setup Screen Drag-and-Drop Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Enhance the setup phase with drag-and-drop interactions, inventory count tracking, and visual feedback during piece placement.

**Architecture:** A `SetupDragController` manages drag state between `PieceTrayPanel` (inventory) and `BoardSetupPanel` (board). `PieceInventory` tracks remaining counts per rank. Both panels observe the controller to update rendering and visibility.

**Tech Stack:** Java Swing, MouseInputListener for drag events, javax.swing.Timer for highlight animation

---

## File Structure

| File | Responsibility |
|------|-----------------|
| `SetupDragController.java` (new) | Manages drag state, source, position, coordinates listeners |
| `SetupDragListener.java` (new) | Interface for drag events |
| `PieceInventory.java` (new) | Tracks remaining count per rank |
| `SetupScreen.java` (modify) | Integrate controller, modify inner classes |
| `BoardSetupPanel` (inner class) | MouseInputListener, drag rendering, highlights |
| `PieceTrayPanel` (inner class) | Count tracking, button visibility |

---

### Task 1: Create SetupDragListener Interface

**Files:**
- Create: `src/main/java/com/gotg/ui/listeners/SetupDragListener.java`

- [ ] **Step 1: Write the failing test**

Create `src/test/java/com/gotg/ui/listeners/SetupDragListenerTest.java`:

```java
package com.gotg.ui.listeners;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SetupDragListenerTest {
    @Test
    void interfaceDefinesRequiredMethods() throws NoSuchMethodException {
        Class<SetupDragListener> iface = SetupDragListener.class;
        assertNotNull(iface.getMethod("onDragStarted", com.gotg.pieces.Rank.class, SetupDragController.DragSource.class));
        assertNotNull(iface.getMethod("onDragCancelled", com.gotg.pieces.Rank.class));
        assertNotNull(iface.getMethod("onPiecePlaced", com.gotg.pieces.Rank.class, int.class, int.class));
        assertNotNull(iface.getMethod("onPieceReturnedToInventory", com.gotg.pieces.Rank.class));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn test -Dtest=SetupDragListenerTest -q`
Expected: FAIL with "class not found" or similar

- [ ] **Step 3: Write the interface**

Create `src/main/java/com/gotg/ui/listeners/SetupDragController.java` directory first, then create `SetupDragListener.java`:

```java
package com.gotg.ui.listeners;

import com.gotg.pieces.Rank;

public interface SetupDragListener {
    void onDragStarted(Rank rank, SetupDragController.DragSource source);
    void onDragCancelled(Rank rank);
    void onPiecePlaced(Rank rank, int row, int col);
    void onPieceReturnedToInventory(Rank rank);
}
```

- [ ] **Step 4: Run test to verify it fails**

Run: `mvn test -Dtest=SetupDragListenerTest -q`
Expected: FAIL - SetupDragController class not found yet

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/gotg/ui/listeners/SetupDragListener.java src/test/java/com/gotg/ui/listeners/SetupDragListenerTest.java
git commit -m "feat: add SetupDragListener interface for drag events"
```

---

### Task 2: Create SetupDragController

**Files:**
- Create: `src/main/java/com/gotg/ui/listeners/SetupDragController.java`
- Test: `src/test/java/com/gotg/ui/listeners/SetupDragControllerTest.java`

- [ ] **Step 1: Write the failing tests**

Create `src/test/java/com/gotg/ui/listeners/SetupDragControllerTest.java`:

```java
package com.gotg.ui.listeners;

import com.gotg.pieces.Rank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.awt.Point;
import static org.junit.jupiter.api.Assertions.*;

class SetupDragControllerTest {
    private SetupDragController controller;

    @BeforeEach
    void setUp() {
        controller = new SetupDragController();
    }

    @Test
    void initiallyNotDragging() {
        assertFalse(controller.isDragging());
        assertNull(controller.getDraggedRank());
        assertEquals(SetupDragController.DragSource.NONE, controller.getDragSource());
    }

    @Test
    void startDragFromInventorySetsState() {
        controller.startDragFromInventory(Rank.CAPTAIN);
        assertTrue(controller.isDragging());
        assertEquals(Rank.CAPTAIN, controller.getDraggedRank());
        assertEquals(SetupDragController.DragSource.INVENTORY, controller.getDragSource());
    }

    @Test
    void startDragFromBoardSetsState() {
        controller.startDragFromBoard(1, 2, Rank.SERGEANT);
        assertTrue(controller.isDragging());
        assertEquals(Rank.SERGEANT, controller.getDraggedRank());
        assertEquals(SetupDragController.DragSource.BOARD, controller.getDragSource());
        assertEquals(new Point(1, 2), controller.getOriginalPosition());
    }

    @Test
    void cancelDragResetsState() {
        controller.startDragFromInventory(Rank.CAPTAIN);
        controller.cancelDrag();
        assertFalse(controller.isDragging());
        assertNull(controller.getDraggedRank());
        assertEquals(SetupDragController.DragSource.NONE, controller.getDragSource());
    }

    @Test
    void cancelDragRestoresOriginalPositionWhenFromBoard() {
        controller.startDragFromBoard(1, 2, Rank.SERGEANT);
        controller.cancelDrag();
        assertNull(controller.getOriginalPosition());
    }

    @Test
    void placeAtClearsDragState() {
        controller.startDragFromInventory(Rank.CAPTAIN);
        controller.placeAt(0, 0);
        assertFalse(controller.isDragging());
    }

    @Test
    void returnToInventoryClearsDragState() {
        controller.startDragFromBoard(1, 2, Rank.SERGEANT);
        controller.returnToInventory();
        assertFalse(controller.isDragging());
        assertNull(controller.getOriginalPosition());
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn test -Dtest=SetupDragControllerTest -q`
Expected: FAIL with multiple test failures

- [ ] **Step 3: Write the controller implementation**

Create `src/main/java/com/gotg/ui/listeners/SetupDragController.java`:

```java
package com.gotg.ui.listeners;

import com.gotg.pieces.Rank;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

public class SetupDragController {
    public enum DragSource { INVENTORY, BOARD, NONE }

    private DragSource dragSource = DragSource.NONE;
    private Rank draggedRank;
    private Point originalPosition;
    private final List<SetupDragListener> listeners = new ArrayList<>();

    public void addListener(SetupDragListener listener) {
        listeners.add(listener);
    }

    public void removeListener(SetupDragListener listener) {
        listeners.remove(listener);
    }

    public void startDragFromInventory(Rank rank) {
        this.dragSource = DragSource.INVENTORY;
        this.draggedRank = rank;
        this.originalPosition = null;
        notifyDragStarted(rank, DragSource.INVENTORY);
    }

    public void startDragFromBoard(int setupRow, int col, Rank rank) {
        this.dragSource = DragSource.BOARD;
        this.draggedRank = rank;
        this.originalPosition = new Point(col, setupRow);
        notifyDragStarted(rank, DragSource.BOARD);
    }

    public void cancelDrag() {
        if (dragSource != DragSource.NONE) {
            Rank rank = draggedRank;
            this.dragSource = DragSource.NONE;
            this.draggedRank = null;
            this.originalPosition = null;
            notifyDragCancelled(rank);
        }
    }

    public void placeAt(int setupRow, int col) {
        if (dragSource != DragSource.NONE) {
            Rank rank = draggedRank;
            this.dragSource = DragSource.NONE;
            this.draggedRank = null;
            this.originalPosition = null;
            notifyPiecePlaced(rank, setupRow, col);
        }
    }

    public void returnToInventory() {
        if (dragSource != DragSource.NONE) {
            Rank rank = draggedRank;
            this.dragSource = DragSource.NONE;
            this.draggedRank = null;
            this.originalPosition = null;
            notifyPieceReturnedToInventory(rank);
        }
    }

    public boolean isDragging() {
        return dragSource != DragSource.NONE;
    }

    public Rank getDraggedRank() {
        return draggedRank;
    }

    public DragSource getDragSource() {
        return dragSource;
    }

    public Point getOriginalPosition() {
        return originalPosition;
    }

    private void notifyDragStarted(Rank rank, DragSource source) {
        for (SetupDragListener listener : listeners) {
            listener.onDragStarted(rank, source);
        }
    }

    private void notifyDragCancelled(Rank rank) {
        for (SetupDragListener listener : listeners) {
            listener.onDragCancelled(rank);
        }
    }

    private void notifyPiecePlaced(Rank rank, int row, int col) {
        for (SetupDragListener listener : listeners) {
            listener.onPiecePlaced(rank, row, col);
        }
    }

    private void notifyPieceReturnedToInventory(Rank rank) {
        for (SetupDragListener listener : listeners) {
            listener.onPieceReturnedToInventory(rank);
        }
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -Dtest=SetupDragControllerTest -q`
Expected: All tests PASS

- [ ] **Step 5: Run all tests**

Run: `mvn test -q`
Expected: All tests PASS

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/gotg/ui/listeners/SetupDragController.java src/test/java/com/gotg/ui/listeners/SetupDragControllerTest.java
git commit -m "feat: add SetupDragController for drag state management"
```

---

### Task 3: Create PieceInventory

**Files:**
- Create: `src/main/java/com/gotg/ui/setup/PieceInventory.java`
- Test: `src/test/java/com/gotg/ui/setup/PieceInventoryTest.java`

- [ ] **Step 1: Write the failing tests**

Create `src/test/java/com/gotg/ui/setup/PieceInventoryTest.java`:

```java
package com.gotg.ui.setup;

import com.gotg.pieces.Rank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PieceInventoryTest {
    private PieceInventory inventory;

    @BeforeEach
    void setUp() {
        inventory = new PieceInventory();
    }

    @Test
    void initializedWithCorrectCounts() {
        assertEquals(Rank.GENERAL_OF_ARMY.getCount(), inventory.getRemaining(Rank.GENERAL_OF_ARMY));
        assertEquals(Rank.SPY.getCount(), inventory.getRemaining(Rank.SPY));
        assertEquals(Rank.PRIVATE.getCount(), inventory.getRemaining(Rank.PRIVATE));
    }

    @Test
    void placeOneDecrementsCount() {
        int before = inventory.getRemaining(Rank.CAPTAIN);
        assertTrue(inventory.canPlace(Rank.CAPTAIN));
        inventory.placeOne(Rank.CAPTAIN);
        assertEquals(before - 1, inventory.getRemaining(Rank.CAPTAIN));
    }

    @Test
    void returnOneIncrementsCount() {
        inventory.placeOne(Rank.CAPTAIN);
        int before = inventory.getRemaining(Rank.CAPTAIN);
        inventory.returnOne(Rank.CAPTAIN);
        assertEquals(before + 1, inventory.getRemaining(Rank.CAPTAIN));
    }

    @Test
    void exhaustedWhenCountIsZero() {
        while (inventory.canPlace(Rank.CAPTAIN)) {
            inventory.placeOne(Rank.CAPTAIN);
        }
        assertTrue(inventory.isExhausted(Rank.CAPTAIN));
        assertFalse(inventory.canPlace(Rank.CAPTAIN));
    }

    @Test
    void canReturnToExhaustedRank() {
        int initial = inventory.getRemaining(Rank.MAJOR);
        while (!inventory.isExhausted(Rank.MAJOR)) {
            inventory.placeOne(Rank.MAJOR);
        }
        assertTrue(inventory.isExhausted(Rank.MAJOR));
        inventory.returnOne(Rank.MAJOR);
        assertEquals(1, inventory.getRemaining(Rank.MAJOR));
        assertFalse(inventory.isExhausted(Rank.MAJOR));
    }

    @Test
    void returnOneCannotExceedInitialCount() {
        int initial = inventory.getRemaining(Rank.COLONEL);
        inventory.returnOne(Rank.COLONEL);
        inventory.returnOne(Rank.COLONEL);
        assertEquals(initial, inventory.getRemaining(Rank.COLONEL));
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `mvn test -Dtest=PieceInventoryTest -q`
Expected: FAIL with "class not found"

- [ ] **Step 3: Write the implementation**

Create `src/main/java/com/gotg/ui/setup/PieceInventory.java`:

```java
package com.gotg.ui.setup;

import com.gotg.pieces.Rank;
import java.util.EnumMap;
import java.util.Map;

public class PieceInventory {
    private final Map<Rank, Integer> remaining = new EnumMap<>(Rank.class);
    private final Map<Rank, Integer> initial = new EnumMap<>(Rank.class);

    public PieceInventory() {
        for (Rank rank : Rank.values()) {
            remaining.put(rank, rank.getCount());
            initial.put(rank, rank.getCount());
        }
    }

    public int getRemaining(Rank rank) {
        return remaining.get(rank);
    }

    public boolean canPlace(Rank rank) {
        return remaining.get(rank) > 0;
    }

    public void placeOne(Rank rank) {
        int current = remaining.get(rank);
        if (current > 0) {
            remaining.put(rank, current - 1);
        }
    }

    public void returnOne(Rank rank) {
        int current = remaining.get(rank);
        int max = initial.get(rank);
        if (current < max) {
            remaining.put(rank, current + 1);
        }
    }

    public boolean isExhausted(Rank rank) {
        return remaining.get(rank) == 0;
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `mvn test -Dtest=PieceInventoryTest -q`
Expected: All tests PASS

- [ ] **Step 5: Run all tests**

Run: `mvn test -q`
Expected: All tests PASS

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/gotg/ui/setup/PieceInventory.java src/test/java/com/gotg/ui/setup/PieceInventoryTest.java
git commit -m "feat: add PieceInventory for tracking piece counts"
```

---

### Task 4: Integrate PieceInventory into SetupScreen

**Files:**
- Modify: `src/main/java/com/gotg/ui/screens/SetupScreen.java`

- [ ] **Step 1: Add PieceInventory field and update PieceTrayPanel**

Open `SetupScreen.java` and add the import and field at the top of the class:

```java
import com.gotg.ui.setup.PieceInventory;
// ... other imports

public class SetupScreen extends JPanel {
    private GameController controller;
    private Runnable onReady;
    private BoardSetupPanel boardSetupPanel;
    private PieceTrayPanel pieceTrayPanel;
    private PieceInventory inventory;
    private int piecesPlaced = 0;
    private static final int TOTAL_PIECES = 21;
```

Update the constructor to initialize inventory:

```java
public SetupScreen(GameController controller, Runnable onReady) {
    this.controller = controller;
    this.onReady = onReady;
    this.inventory = new PieceInventory();
    setLayout(new BorderLayout(10, 10));
    setBackground(Constants.UI_PANEL_BG);

    boardSetupPanel = new BoardSetupPanel();
    pieceTrayPanel = new PieceTrayPanel();

    add(boardSetupPanel, BorderLayout.CENTER);
    add(pieceTrayPanel, BorderLayout.EAST);
    // ... rest of constructor
}
```

- [ ] **Step 2: Update PieceTrayPanel to use inventory**

Replace the entire `PieceTrayPanel` inner class:

```java
class PieceTrayPanel extends JPanel {
    private final Map<Rank, JButton> buttonMap = new EnumMap<>(Rank.class);
    private JButton selectedButton;

    PieceTrayPanel() {
        setLayout(new GridLayout(0, 1, 5, 5));
        setBackground(Constants.UI_PANEL_BG);
        setPreferredSize(new Dimension(120, 0));
        setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Constants.ACCENT_BRASS),
            "Pieces", 0, 0, null, Constants.ACCENT_BRASS));

        for (Rank rank : Rank.values()) {
            String badge = rank.getBadge();
            String label = badge + " x" + rank.getCount();
            JButton btn = new JButton(label);
            btn.setBackground(Constants.UI_PANEL_BG);
            btn.setForeground(Constants.TEXT_PRIMARY);
            btn.setFont(new Font("SansSerif", Font.PLAIN, 12));
            btn.setFocusPainted(false);
            btn.addActionListener(e -> {
                if (inventory.canPlace(rank)) {
                    boardSetupPanel.startDragFromInventory(rank);
                    if (selectedButton != null) {
                        selectedButton.setBackground(Constants.UI_PANEL_BG);
                        selectedButton.setForeground(Constants.TEXT_PRIMARY);
                    }
                    btn.setBackground(Constants.ACCENT_BRASS);
                    btn.setForeground(Constants.UI_PANEL_BG);
                    selectedButton = btn;
                }
            });
            buttonMap.put(rank, btn);
            add(btn);
        }
    }

    void updateButton(Rank rank) {
        JButton btn = buttonMap.get(rank);
        int remaining = inventory.getRemaining(rank);
        if (remaining == 0) {
            btn.setVisible(false);
        } else {
            btn.setVisible(true);
            btn.setText(rank.getBadge() + " x" + remaining);
        }
    }

    void returnToInventory(Rank rank) {
        inventory.returnOne(rank);
        updateButton(rank);
    }

    boolean isWithinBounds(Point screenPoint) {
        SwingUtilities.convertPointFromScreen(screenPoint, this);
        return contains(screenPoint);
    }
}
```

Add the required import for EnumMap:

```java
import java.util.EnumMap;
import java.util.Map;
```

- [ ] **Step 3: Run tests to verify compilation**

Run: `mvn compile -q`
Expected: SUCCESS

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/gotg/ui/screens/SetupScreen.java
git commit -m "feat: integrate PieceInventory into SetupScreen"
```

---

### Task 5: Update BoardSetupPanel with MouseInputListener

**Files:**
- Modify: `src/main/java/com/gotg/ui/screens/SetupScreen.java`

- [ ] **Step 1: Add Swing event imports and add MouseInputListener**

Add imports at the top:

```java
import javax.swing.event.MouseInputListener;
import javax.swing.Timer;
```

Replace the `BoardSetupPanel` inner class with enhanced version supporting drag:

```java
class BoardSetupPanel extends JPanel {
    private Rank[][] setupGrid = new Rank[Constants.SETUP_ROWS][BoardState.COLS];
    private Rank selectedRank;
    private Point dragPosition;
    private Point redHighlightCell = null;
    private Point greenHighlightCell = null;
    private Timer redHighlightTimer;
    private boolean isDragging = false;

    public BoardSetupPanel() {
        setPreferredSize(new Dimension(
            Constants.CELL_SIZE * BoardState.COLS,
            Constants.CELL_SIZE * BoardState.ROWS));
        setBackground(Constants.BOARD_BG);

        MouseInputListener mouseListener = new MouseInputListener() {
            @Override
            public void mousePressed(MouseEvent e) {
                int col = e.getX() / Constants.CELL_SIZE;
                int row = e.getY() / Constants.CELL_SIZE;
                int setupRow = row - 5;

                if (col >= 0 && col < BoardState.COLS && setupRow >= 0 && setupRow < Constants.SETUP_ROWS) {
                    if (setupGrid[setupRow][col] != null && selectedRank == null) {
                        // Pickup from board
                        Rank pickedUp = setupGrid[setupRow][col];
                        startDragFromBoard(setupRow, col, pickedUp);
                    }
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (isDragging) {
                    dragPosition = e.getPoint();
                    updateGreenHighlight(e.getPoint());
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!isDragging) return;

                int col = e.getX() / Constants.CELL_SIZE;
                int row = e.getY() / Constants.CELL_SIZE;
                int setupRow = row - 5;

                // Check if released on inventory panel
                Point screenPoint = e.getLocationOnScreen();
                SwingUtilities.convertPointToScreen(e, BoardSetupPanel.this, pieceTrayPanel);
                Point trayPoint = SwingUtilities.convertPoint(BoardSetupPanel.this, e.getPoint(), pieceTrayPanel);

                if (pieceTrayPanel.contains(trayPoint)) {
                    // Return to inventory
                    pieceTrayPanel.returnToInventory(selectedRank);
                    piecesPlaced--;
                    updateCountLabel();
                } else if (col >= 0 && col < BoardState.COLS && setupRow >= 0 && setupRow < Constants.SETUP_ROWS) {
                    if (setupGrid[setupRow][col] == null) {
                        // Place on board
                        setupGrid[setupRow][col] = selectedRank;
                        piecesPlaced++;
                        updateCountLabel();
                    } else {
                        // Cell occupied - restore to original
                        restoreToOriginalPosition();
                    }
                } else {
                    // Released outside valid area - restore to original
                    restoreToOriginalPosition();
                }

                endDrag();
            }

            @Override public void mouseClicked(MouseEvent e) {}
            @Override public void mouseEntered(MouseEvent e) {}
            @Override public void mouseExited(MouseEvent e) {}
            @Override public void mouseMoved(MouseEvent e) {}
        };

        addMouseListener(mouseListener);
        addMouseMotionListener(mouseListener);
    }

    private void updateGreenHighlight(Point mousePoint) {
        int col = mousePoint.x / Constants.CELL_SIZE;
        int row = mousePoint.y / Constants.CELL_SIZE;
        int setupRow = row - 5;

        if (col >= 0 && col < BoardState.COLS && setupRow >= 0 && setupRow < Constants.SETUP_ROWS) {
            if (setupGrid[setupRow][col] == null) {
                greenHighlightCell = new Point(col, setupRow);
            } else {
                greenHighlightCell = null;
            }
        } else {
            greenHighlightCell = null;
        }
    }

    private void restoreToOriginalPosition() {
        if (selectedRank != null && redHighlightCell != null) {
            setupGrid[redHighlightCell.y][redHighlightCell.x] = selectedRank;
        }
    }

    private void updateCountLabel() {
        JLabel countLabel = findCountLabel();
        if (countLabel != null) {
            countLabel.setText("Pieces placed: " + piecesPlaced + " / " + TOTAL_PIECES);
        }
    }

    private JLabel findCountLabel() {
        Container parent = getParent();
        if (parent instanceof SetupScreen) {
            for (java.awt.Component comp : parent.getComponents()) {
                if (comp instanceof JPanel) {
                    for (java.awt.Component inner : ((JPanel) comp).getComponents()) {
                        if (inner instanceof JLabel) {
                            return (JLabel) inner;
                        }
                    }
                }
            }
        }
        return null;
    }

    void startDragFromInventory(Rank rank) {
        selectedRank = rank;
        isDragging = true;
        dragPosition = null;
        inventory.placeOne(rank);
        pieceTrayPanel.updateButton(rank);
    }

    void startDragFromBoard(int setupRow, int col, Rank rank) {
        selectedRank = rank;
        isDragging = true;
        dragPosition = null;
        redHighlightCell = new Point(col, setupRow);
        setupGrid[setupRow][col] = null;

        // Schedule red highlight clear
        redHighlightTimer = new Timer(200, e -> {
            redHighlightCell = null;
            repaint();
        });
        redHighlightTimer.setRepeats(false);
        redHighlightTimer.start();
    }

    private void endDrag() {
        isDragging = false;
        selectedRank = null;
        dragPosition = null;
        greenHighlightCell = null;
        if (redHighlightTimer != null && redHighlightTimer.isRunning()) {
            redHighlightTimer.stop();
            redHighlightCell = null;
        }
        repaint();
    }

    void setSelectedRank(Rank rank) { selectedRank = rank; }

    void applyFormation(Rank[][] formation) {
        // Reset inventory
        inventory = new PieceInventory();
        for (Rank rank : Rank.values()) {
            pieceTrayPanel.updateButton(rank);
        }

        for (int row = 0; row < Constants.SETUP_ROWS; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                if (formation[row][col] != null) {
                    inventory.placeOne(formation[row][col]);
                }
                setupGrid[row][col] = formation[row][col];
            }
        }
        piecesPlaced = TOTAL_PIECES;
        for (Rank rank : Rank.values()) {
            pieceTrayPanel.updateButton(rank);
        }
        updateCountLabel();
        repaint();
    }

    void commitToController() {
        for (int row = 0; row < Constants.SETUP_ROWS; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                if (setupGrid[row][col] != null) {
                    Piece piece = new Piece(setupGrid[row][col], Player.PLAYER_ONE);
                    controller.getBoardState().placePiece(piece, new java.awt.Point(col, row + 5));
                }
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Draw all 8 rows of the board
        for (int row = 0; row < BoardState.ROWS; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                int x = col * Constants.CELL_SIZE;
                int y = row * Constants.CELL_SIZE;
                g2d.setColor((row + col) % 2 == 0 ? Constants.SQUARE_LIGHT : Constants.SQUARE_DARK);
                g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);

                // Highlight empty player territory cells
                if (row >= 5 && row <= 7) {
                    int setupRow = row - 5;
                    if (setupGrid[setupRow][col] == null) {
                        g2d.setColor(new Color(0xFF, 0xD7, 0x00, 30));
                        g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
                    }
                }
            }
        }

        // Draw red highlight (cell being cleared)
        if (redHighlightCell != null) {
            int x = redHighlightCell.x * Constants.CELL_SIZE;
            int y = (redHighlightCell.y + 5) * Constants.CELL_SIZE;
            g2d.setColor(new Color(0xFF, 0x00, 0x00, 100));
            g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
        }

        // Draw green highlight (valid placement target)
        if (greenHighlightCell != null) {
            int x = greenHighlightCell.x * Constants.CELL_SIZE;
            int y = (greenHighlightCell.y + 5) * Constants.CELL_SIZE;
            g2d.setColor(new Color(0x00, 0xFF, 0x00, 100));
            g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
        }

        // Draw grid lines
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

        // Draw fog of war over enemy territory (rows 0-2)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                int x = col * Constants.CELL_SIZE;
                int y = row * Constants.CELL_SIZE;
                g2d.setColor(new Color(0x1A, 0x0A, 0x00, 180));
                g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
                g2d.setColor(new Color(0xFF, 0xD7, 0x00, 100));
                g2d.setFont(new Font("Georgia", Font.BOLD, Constants.CELL_SIZE / 3));
                FontMetrics fm = g2d.getFontMetrics();
                String q = "?";
                int qx = x + (Constants.CELL_SIZE - fm.stringWidth(q)) / 2;
                int qy = y + (Constants.CELL_SIZE + fm.getAscent() - fm.getDescent()) / 2;
                g2d.drawString(q, qx, qy);
            }
        }

        // Draw neutral zone label
        g2d.setColor(new Color(0xFF, 0xD7, 0x00, 60));
        g2d.setFont(new Font("SansSerif", Font.ITALIC, 12));
        FontMetrics fm = g2d.getFontMetrics();
        String neutral = "Neutral Zone";
        int nx = (Constants.CELL_SIZE * BoardState.COLS - fm.stringWidth(neutral)) / 2;
        int ny = 3 * Constants.CELL_SIZE + (2 * Constants.CELL_SIZE + fm.getAscent()) / 2;
        g2d.drawString(neutral, nx, ny);

        // Draw player's placed pieces
        PieceRenderer renderer = new PieceRenderer();
        for (int row = 0; row < Constants.SETUP_ROWS; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                if (setupGrid[row][col] != null) {
                    Piece piece = new Piece(setupGrid[row][col], Player.PLAYER_ONE);
                    renderer.renderPiece(g2d, piece,
                        col * Constants.CELL_SIZE, (row + 5) * Constants.CELL_SIZE,
                        Constants.CELL_SIZE, true);
                }
            }
        }

        // Draw dragged piece at cursor
        if (isDragging && selectedRank != null && dragPosition != null) {
            Piece piece = new Piece(selectedRank, Player.PLAYER_ONE);
            int drawX = dragPosition.x - Constants.CELL_SIZE / 2;
            int drawY = dragPosition.y - Constants.CELL_SIZE / 2;
            renderer.renderPiece(g2d, piece, drawX, drawY, Constants.CELL_SIZE, true);
        }

        // Draw territory labels
        g2d.setColor(new Color(0xFF, 0xD7, 0x00, 120));
        g2d.setFont(new Font("SansSerif", Font.BOLD, 11));
        fm = g2d.getFontMetrics();
        String enemy = "Enemy Territory";
        int ex = (Constants.CELL_SIZE * BoardState.COLS - fm.stringWidth(enemy)) / 2;
        int ey = 12;
        g2d.drawString(enemy, ex, ey);

        String yours = "Your Territory";
        int yx = (Constants.CELL_SIZE * BoardState.COLS - fm.stringWidth(yours)) / 2;
        int yy = 5 * Constants.CELL_SIZE + 12;
        g2d.drawString(yours, yx, yy);

        g2d.dispose();
    }
}
```

- [ ] **Step 2: Compile and check for errors**

Run: `mvn compile -q`
Expected: May have compilation errors - fix them

If there are issues with `updateCountLabel()` referencing components before they're added, refactor to store the count label as a field instead:

Add field at top of SetupScreen:
```java
private JLabel countLabel;
```

Update the bottom bar creation:
```java
countLabel = new JLabel("Pieces placed: 0 / " + TOTAL_PIECES);
countLabel.setForeground(Constants.TEXT_PRIMARY);
countLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
bottomBar.add(countLabel);

// ... in randomizeBtn action:
countLabel.setText("Pieces placed: " + piecesPlaced + " / " + TOTAL_PIECES);

// Remove the findCountLabel() method and replace its usage:
private void updateCountLabel() {
    countLabel.setText("Pieces placed: " + piecesPlaced + " / " + TOTAL_PIECES);
}
```

- [ ] **Step 3: Run tests**

Run: `mvn test -q`
Expected: All tests PASS

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/gotg/ui/screens/SetupScreen.java
git commit -m "feat: add drag-and-drop to BoardSetupPanel with visual feedback"
```

---

### Task 6: Manual Verification

- [ ] **Step 1: Build the application**

Run: `mvn package -DskipTests -q`
Expected: BUILD SUCCESS

- [ ] **Step 2: Run the application and verify:**

1. Start game, go to setup screen
2. Click a piece in inventory - verify drag starts
3. Place piece on board - verify count decrements, button hides when exhausted
4. Click placed piece to pick up - verify red flash, drag starts
5. Release on board - verify piece places
6. Release on inventory - verify piece returns, button reappears
7. Test canceling drag by releasing outside valid area

---

## Success Criteria

1. ✅ Placing a piece from inventory decrements count; button hides when count = 0
2. ✅ Picking up from board enters drag mode immediately
3. ✅ Dragging back to inventory returns piece and re-shows button
4. ✅ Red highlight shows for 200ms on cell being cleared
5. ✅ Green highlight shows on valid placement cells during drag
6. ✅ Canceling drag restores piece to original position