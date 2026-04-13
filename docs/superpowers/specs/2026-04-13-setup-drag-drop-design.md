# Setup Screen Drag-and-Drop Enhancement

## Overview

Enhance the setup phase with proper drag-and-drop interactions: inventory management with count tracking, pickup-from-board with auto-drag, and visual feedback during placement.

## Requirements

1. **Inventory tracking**: Pieces placed on board are removed from inventory. When count reaches 0, the button is hidden entirely.
2. **Board pickup**: Clicking a placed piece picks it up and enters drag mode immediately.
3. **Return to inventory**: Dragging a piece back to inventory returns it, incrementing the count and re-showing the button if needed.
4. **Visual feedback**: Red highlight on cell being cleared (200ms), green highlight on valid placement targets during drag.

## Architecture

### New Classes

#### `SetupDragController`
Manages all drag state and coordinates between panels.

```java
public class SetupDragController {
    public enum DragSource { INVENTORY, BOARD, NONE }

    private DragSource dragSource = DragSource.NONE;
    private Rank draggedRank;
    private Point originalPosition; // board position if from board
    private final List<SetupDragListener> listeners = new ArrayList<>();

    // Core methods
    void startDragFromInventory(Rank rank);
    void startDragFromBoard(int row, int col, Rank rank);
    void cancelDrag();
    boolean canPlaceAt(int row, int col);
    void placeAt(int row, int col);
    void returnToInventory();

    // State queries
    boolean isDragging();
    Rank getDraggedRank();
    DragSource getDragSource();
    Point getOriginalPosition();

    // Listener management
    void addListener(SetupDragListener listener);
    void removeListener(SetupDragListener listener);
}
```

#### `SetupDragListener` (interface)
```java
public interface SetupDragListener {
    void onDragStarted(Rank rank, SetupDragController.DragSource source);
    void onDragCancelled(Rank rank);
    void onPiecePlaced(Rank rank, int row, int col);
    void onPieceReturnedToInventory(Rank rank);
}
```

#### `PieceInventory`
Tracks remaining counts per rank.

```java
public class PieceInventory {
    private final Map<Rank, Integer> remaining = new EnumMap<>(Rank.class);

    public PieceInventory() {
        for (Rank rank : Rank.values()) {
            remaining.put(rank, rank.getCount());
        }
    }

    public int getRemaining(Rank rank);
    public boolean canPlace(Rank rank);
    public void placeOne(Rank rank); // decrement
    public void returnOne(Rank rank); // increment
    public boolean isExhausted(Rank rank);
}
```

### Modified Classes

#### `BoardSetupPanel`

- Replace `MouseAdapter` with `MouseInputListener` (from Swing)
- Add state for: red highlight position, green highlight positions
- Track cursor position during drag for rendering
- Handle press/drag/release events

**Mouse Input Handling:**

```
mousePressed:
  - If drag not active and cell has piece:
    - controller.startDragFromBoard(row, col, rank)
    - Set red highlight position
    - Schedule red highlight clear (200ms timer)
    - Remove piece from grid

mouseDragged:
  - Update cursor position for rendering
  - Recalculate valid placement cells for green highlight

mouseReleased:
  - Get mouse release point in screen coordinates
  - Convert to parent container coordinates
  - If release point is within PieceTrayPanel bounds:
    - controller.returnToInventory()
  - Else if release point is within valid board cell:
    - controller.placeAt(row, col)
  - Else:
    - controller.cancelDrag()
```

#### `PieceTrayPanel`

- Maintain `Map<Rank, JButton>` for show/hide operations
- On button click: if inventory has remaining count, start drag
- Implement `SetupDragListener` to update visibility when pieces returned

**Button Update Logic:**

```java
void updateButton(Rank rank) {
    int remaining = inventory.getRemaining(rank);
    JButton btn = buttonMap.get(rank);
    if (remaining == 0) {
        btn.setVisible(false);
    } else {
        btn.setVisible(true);
        btn.setText(rank.getBadge() + " x" + remaining);
    }
}
```

### Rendering

#### During Drag from Board

1. Original cell shows red highlight (200ms duration)
2. After 200ms, cell clears
3. Dragged piece rendered at cursor position
4. Valid placement cells show green highlight

#### During Drag from Inventory

1. Dragged piece rendered at cursor position
2. Valid placement cells show green highlight

### Interaction Flow

```
┌─────────────────────────────────────────────────────────────────┐
│  INVENTORY BUTTON CLICK                                          │
│  ─────────────────────                                           │
│  1. Check inventory.canPlace(rank)                               │
│  2. If yes: controller.startDragFromInventory(rank)             │
│  3. BoardSetupPanel renders piece at cursor                      │
│  4. On release on board: placeAt(row, col) → inventory.placeOne  │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│  BOARD PIECE PICKUP                                              │
│  ─────────────────────                                           │
│  1. mousePressed on placed piece                                 │
│  2. controller.startDragFromBoard(row, col, rank)                │
│  3. Flash red highlight on original cell (200ms)                │
│  4. Remove piece from grid                                        │
│  5. BoardSetupPanel renders piece at cursor                      │
│  6. On release: placeAt(row, col) OR returnToInventory()        │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│  DRAG CANCEL (release outside valid area)                        │
│  ─────────────────────────────────────────────                   │
│  1. controller.cancelDrag()                                      │
│  2. Restore piece to original position (if from board)           │
│  3. Clear all highlights                                         │
└─────────────────────────────────────────────────────────────────┘
```

## File Changes

| File | Change |
|------|--------|
| `SetupDragController.java` | New file |
| `SetupDragListener.java` | New file |
| `PieceInventory.java` | New file |
| `SetupScreen.java` | Integrate controller, modify inner classes |
| `BoardSetupPanel` (inner class) | Add MouseInputListener, drag rendering |
| `PieceTrayPanel` (inner class) | Track counts, hide exhausted buttons |

## Testing Considerations

- Unit tests for `PieceInventory` count management
- Unit tests for `SetupDragController` state transitions
- Visual testing of highlight timing (200ms)
- Edge cases: placing on occupied cell, dragging outside board, canceling drag

## Success Criteria

1. Placing a piece from inventory decrements count; button hides when count = 0
2. Picking up from board enters drag mode immediately
3. Dragging back to inventory returns piece and re-showows button
4. Red highlight shows for 200ms on cell being cleared
5. Green highlight shows on valid placement cells during drag
6. Canceling drag restores piece to original position