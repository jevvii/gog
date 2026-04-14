package com.gotg.ui.screens;

import com.gotg.data.Constants;
import com.gotg.data.FormationPreset;
import com.gotg.data.FormationTemplates;
import com.gotg.game.*;
import com.gotg.pieces.*;
import com.gotg.ui.components.PieceRenderer;
import com.gotg.ui.setup.PieceInventory;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameColors;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.event.MouseInputListener;

public class SetupScreen extends JPanel {
    private GameController controller;
    private Runnable onReady;
    private BoardSetupPanel boardSetupPanel;
    private PieceTrayPanel pieceTrayPanel;
    private PieceInventory inventory;
    private JLabel countLabel;
    private int piecesPlaced = 0;
    private static final int TOTAL_PIECES = 21;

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

        JPanel bottomBar = new JPanel(new FlowLayout());
        bottomBar.setBackground(Constants.UI_PANEL_BG);

        JLabel countLabel = new JLabel("Pieces placed: 0 / " + TOTAL_PIECES);
        countLabel.setForeground(Constants.TEXT_PRIMARY);
        countLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        bottomBar.add(countLabel);
        this.countLabel = countLabel;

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
                boardSetupPanel.commitToController();
                controller.placeAIPieces();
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
        private Point dragPosition;
        private Point redHighlightCell = null; // Visual flash (cleared after 200ms)
        private Point originalPosition = null; // Original position for restoration (persists during drag)
        private Point greenHighlightCell = null;
        private Point invalidHighlightCell = null; // Shows red X on invalid zones during drag
        private Timer redHighlightTimer;
        private boolean isDragging = false;
        private boolean dragFromInventory = false; // Track drag source for counter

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
                        updateHighlight(e.getPoint());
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
                    Point trayPoint = SwingUtilities.convertPoint(BoardSetupPanel.this, e.getPoint(), pieceTrayPanel);

                    if (pieceTrayPanel.contains(trayPoint)) {
                        // Return to inventory
                        if (dragFromInventory) {
                            // Was from inventory, returning - just return the piece (counter unchanged)
                            inventory.returnOne(selectedRank);
                            pieceTrayPanel.updateButton(selectedRank);
                        } else {
                            // Was from board, returning to inventory - decrement counter
                            pieceTrayPanel.returnToInventory(selectedRank);
                            piecesPlaced--;
                        }
                        updateCountLabel();
                    } else if (col >= 0 && col < BoardState.COLS && setupRow >= 0 && setupRow < Constants.SETUP_ROWS) {
                        if (setupGrid[setupRow][col] == null) {
                            // Place on board
                            setupGrid[setupRow][col] = selectedRank;
                            if (dragFromInventory) {
                                // Coming from inventory - increment counter
                                piecesPlaced++;
                            }
                            // If coming from board (relocating), counter stays the same
                            updateCountLabel();
                        } else {
                            // Cell occupied - restore to original
                            restoreToOriginalPosition();
                            if (dragFromInventory) {
                                // Return inventory piece back
                                inventory.returnOne(selectedRank);
                                pieceTrayPanel.updateButton(selectedRank);
                            }
                        }
                    } else {
                        // Released outside valid area (neutral zone, enemy territory, or off-board)
                        restoreToOriginalPosition();
                        if (dragFromInventory) {
                            // Return inventory piece back
                            inventory.returnOne(selectedRank);
                            pieceTrayPanel.updateButton(selectedRank);
                        }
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

        private void updateHighlight(Point mousePoint) {
            int col = mousePoint.x / Constants.CELL_SIZE;
            int row = mousePoint.y / Constants.CELL_SIZE;
            int setupRow = row - 5;

            // Check if over valid player territory (rows 5-7)
            if (col >= 0 && col < BoardState.COLS && setupRow >= 0 && setupRow < Constants.SETUP_ROWS) {
                if (setupGrid[setupRow][col] == null) {
                    greenHighlightCell = new Point(col, setupRow);
                    invalidHighlightCell = null;
                } else {
                    // Cell is occupied - show as invalid
                    greenHighlightCell = null;
                    invalidHighlightCell = new Point(col, setupRow);
                }
            } else if (row >= 0 && row < BoardState.ROWS && col >= 0 && col < BoardState.COLS) {
                // Over board but not in valid territory (neutral zone, enemy territory)
                greenHighlightCell = null;
                invalidHighlightCell = new Point(col, row);
            } else {
                // Off board
                greenHighlightCell = null;
                invalidHighlightCell = null;
            }
        }

        private void restoreToOriginalPosition() {
            // Restore to original board position (only for board drags)
            if (selectedRank != null && originalPosition != null && !dragFromInventory) {
                setupGrid[originalPosition.y][originalPosition.x] = selectedRank;
            }
        }

        private void updateCountLabel() {
            if (countLabel != null) {
                countLabel.setText("Pieces placed: " + piecesPlaced + " / " + TOTAL_PIECES);
            }
        }

        void startDragFromInventory(Rank rank) {
            selectedRank = rank;
            isDragging = true;
            dragFromInventory = true;
            dragPosition = null;
            originalPosition = null; // No board position for inventory drags
            inventory.placeOne(rank);
            pieceTrayPanel.updateButton(rank);
        }

        void startDragFromBoard(int setupRow, int col, Rank rank) {
            selectedRank = rank;
            isDragging = true;
            dragFromInventory = false;
            dragPosition = null;
            originalPosition = new Point(col, setupRow); // Save for restoration
            redHighlightCell = new Point(col, setupRow); // Visual only
            setupGrid[setupRow][col] = null;

            // Schedule red highlight clear (visual only, originalPosition persists)
            redHighlightTimer = new Timer(200, e -> {
                redHighlightCell = null;
                repaint();
            });
            redHighlightTimer.setRepeats(false);
            redHighlightTimer.start();
        }

        private void endDrag() {
            isDragging = false;
            dragFromInventory = false;
            selectedRank = null;
            dragPosition = null;
            originalPosition = null;
            greenHighlightCell = null;
            invalidHighlightCell = null;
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

            // Draw invalid highlight (red X on invalid zones during drag)
            if (invalidHighlightCell != null && isDragging) {
                int x = invalidHighlightCell.x * Constants.CELL_SIZE;
                int y = invalidHighlightCell.y * Constants.CELL_SIZE;
                // Red overlay
                g2d.setColor(new Color(0xFF, 0x00, 0x00, 80));
                g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
                // Red X
                g2d.setColor(new Color(0xFF, 0x00, 0x00, 200));
                g2d.setStroke(new BasicStroke(3));
                int margin = Constants.CELL_SIZE / 4;
                g2d.drawLine(x + margin, y + margin,
                             x + Constants.CELL_SIZE - margin, y + Constants.CELL_SIZE - margin);
                g2d.drawLine(x + Constants.CELL_SIZE - margin, y + margin,
                             x + margin, y + Constants.CELL_SIZE - margin);
            }

            // Draw invalid highlight (red X on invalid placement zones)
            if (invalidHighlightCell != null) {
                int x = invalidHighlightCell.x * Constants.CELL_SIZE;
                int y = invalidHighlightCell.y * Constants.CELL_SIZE;
                g2d.setColor(new Color(0xFF, 0x00, 0x00, 80));
                g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
                // Draw X pattern
                g2d.setColor(new Color(0xFF, 0x00, 0x00, 200));
                g2d.setStroke(new BasicStroke(3));
                int margin = 10;
                g2d.drawLine(x + margin, y + margin, x + Constants.CELL_SIZE - margin, y + Constants.CELL_SIZE - margin);
                g2d.drawLine(x + Constants.CELL_SIZE - margin, y + margin, x + margin, y + Constants.CELL_SIZE - margin);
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

            // Draw neutral zone (rows 3-4) with prominent "off limits" visual
            for (int row = 3; row <= 4; row++) {
                for (int col = 0; col < BoardState.COLS; col++) {
                    int x = col * Constants.CELL_SIZE;
                    int y = row * Constants.CELL_SIZE;
                    // Darker overlay
                    g2d.setColor(new Color(0x40, 0x20, 0x10, 150));
                    g2d.fillRect(x, y, Constants.CELL_SIZE, Constants.CELL_SIZE);
                    // Diagonal stripes pattern
                    g2d.setColor(new Color(0x80, 0x40, 0x20, 100));
                    g2d.setStroke(new BasicStroke(2));
                    for (int i = -Constants.CELL_SIZE; i < Constants.CELL_SIZE * 2; i += 8) {
                        g2d.drawLine(x + i, y, x + i + Constants.CELL_SIZE, y + Constants.CELL_SIZE);
                    }
                }
            }

            // Draw neutral zone label (more prominent)
            g2d.setColor(new Color(0xFF, 0xD7, 0x00, 200));
            g2d.setFont(new Font("SansSerif", Font.BOLD, 14));
            FontMetrics fm = g2d.getFontMetrics();
            String neutral = "Neutral Zone - Off Limits";
            int nx = (Constants.CELL_SIZE * BoardState.COLS - fm.stringWidth(neutral)) / 2;
            int ny = 3 * Constants.CELL_SIZE + Constants.CELL_SIZE - 5;
            g2d.drawString(neutral, nx, ny);
            String subtext = "(No placement during setup)";
            g2d.setFont(new Font("SansSerif", Font.ITALIC, 10));
            fm = g2d.getFontMetrics();
            int sx = (Constants.CELL_SIZE * BoardState.COLS - fm.stringWidth(subtext)) / 2;
            g2d.drawString(subtext, sx, ny + 15);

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

    class PieceTrayPanel extends JPanel {
        private final Map<Rank, PieceCard> cardMap = new EnumMap<>(Rank.class);
        private PieceCard selectedCard;

        PieceTrayPanel() {
            setLayout(new GridLayout(0, 1, 6, 6));
            setBackground(Constants.UI_PANEL_BG);
            setPreferredSize(new Dimension(140, 0));
            setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Constants.ACCENT_BRASS),
                "Pieces", 0, 0, null, Constants.ACCENT_BRASS));

            for (Rank rank : Rank.values()) {
                PieceCard card = new PieceCard(rank);
                card.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (inventory.canPlace(rank)) {
                            boardSetupPanel.startDragFromInventory(rank);
                            if (selectedCard != null) {
                                selectedCard.setSelected(false);
                            }
                            card.setSelected(true);
                            selectedCard = card;
                        }
                    }
                });
                cardMap.put(rank, card);
                add(card);
            }
        }

        void updateButton(Rank rank) {
            PieceCard card = cardMap.get(rank);
            int remaining = inventory.getRemaining(rank);
            card.updateCount(remaining);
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

    /**
     * Visual card representation of a piece
     */
    class PieceCard extends JPanel {
        private final Rank rank;
        private int count;
        private boolean selected = false;
        private boolean hovered = false;

        PieceCard(Rank rank) {
            this.rank = rank;
            this.count = rank.getCount();
            setPreferredSize(new Dimension(120, 50));
            setBackground(Constants.UI_PANEL_BG);
            setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS, 1));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        void updateCount(int count) {
            this.count = count;
            setVisible(count > 0);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Background - warm wood tones
            if (selected) {
                g2d.setColor(GameColors.BRASS_MID);
                g2d.fillRoundRect(0, 0, w - 1, h - 1, 8, 8);
            } else if (hovered) {
                g2d.setColor(GameColors.BG_LIGHT);
                g2d.fillRoundRect(0, 0, w - 1, h - 1, 8, 8);
            } else {
                g2d.setColor(GameColors.BG_MID);
                g2d.fillRoundRect(0, 0, w - 1, h - 1, 8, 8);
            }

            // Border - brass accent
            g2d.setColor(GameColors.BRASS_MID);
            g2d.setStroke(new BasicStroke(1));
            g2d.drawRoundRect(0, 0, w - 1, h - 1, 8, 8);

            // Draw mini piece visualization
            int pieceSize = 36;
            int pieceX = 8;
            int pieceY = (h - pieceSize) / 2;

            // Piece background with subtle gradient
            GradientPaint pieceGrad = new GradientPaint(
                pieceX, pieceY, GameColors.PLAYER_ONE,
                pieceX, pieceY + pieceSize, GameColors.PLAYER_ONE.darker()
            );
            g2d.setPaint(pieceGrad);
            g2d.fillRoundRect(pieceX, pieceY, pieceSize, pieceSize, 6, 6);

            // Piece border
            g2d.setColor(GameColors.BRASS_MID);
            g2d.setStroke(new BasicStroke(1));
            g2d.drawRoundRect(pieceX, pieceY, pieceSize, pieceSize, 6, 6);

            // Draw rank icon
            Color textColor = selected ? GameColors.BG_DARKEST : GameColors.TEXT_PRIMARY;
            g2d.setColor(textColor);

            int centerX = pieceX + pieceSize / 2;
            int centerY = pieceY + pieceSize / 2;

            if (rank == Rank.FLAG) {
                // Mini flag
                g2d.setColor(new Color(180, 40, 40));
                int[] fx = {centerX - 8, centerX + 6, centerX + 6, centerX - 8};
                int[] fy = {centerY - 6, centerY - 2, centerY + 2, centerY + 2};
                g2d.fillPolygon(fx, fy, 4);
            } else if (rank == Rank.SPY) {
                // Mini spy hat
                g2d.setColor(new Color(60, 60, 70));
                g2d.fillRoundRect(centerX - 8, centerY + 2, 16, 3, 1, 1);
                g2d.fillRoundRect(centerX - 6, centerY - 6, 12, 8, 2, 2);
            } else if (rank == Rank.SERGEANT) {
                // Sergeant: double chevron
                drawMiniChevrons(g2d, centerX, centerY - 3, 2, 7);
            } else if (rank == Rank.PRIVATE) {
                // Private: single chevron
                drawMiniChevrons(g2d, centerX, centerY - 3, 1, 7);
            } else if (rank.getValue() >= 10) {
                // Generals: 5-pointed stars
                int count = getGeneralStarCount(rank);
                drawMiniStars(g2d, centerX, centerY - 3, count, iconSizeForCount(count));
            } else if (rank.getValue() >= 7) {
                // Senior officers: 6-pointed stars (asterisks)
                int count = getSeniorOfficerCount(rank);
                drawMiniAsterisks(g2d, centerX, centerY - 3, count, iconSizeForCount(count));
            } else if (rank.getValue() >= 3) {
                // Junior officers: triangles
                int count = getJuniorOfficerCount(rank);
                drawMiniTriangles(g2d, centerX, centerY - 3, count, iconSizeForCount(count));
            }
            // Rank abbreviation
            g2d.setColor(textColor);
            g2d.setFont(new Font("SansSerif", Font.BOLD, 9));
            FontMetrics fm = g2d.getFontMetrics();
            String abbr = rank.getSymbol();
            int abbrX = centerX - fm.stringWidth(abbr) / 2;
            int abbrY = pieceY + pieceSize - 4;
            g2d.drawString(abbr, abbrX, abbrY);

            // Count badge - using GameColors
            int badgeX = pieceX + pieceSize + 8;
            int badgeY = (h - 20) / 2;
            g2d.setColor(selected ? GameColors.BG_DARKEST : GameColors.BRASS_LIGHT);
            g2d.fillOval(badgeX, badgeY, 20, 20);
            g2d.setColor(selected ? GameColors.BRASS_LIGHT : GameColors.BG_DARKEST);
            g2d.setFont(new Font("SansSerif", Font.BOLD, 11));
            fm = g2d.getFontMetrics();
            String countStr = String.valueOf(count);
            int cx = badgeX + 10 - fm.stringWidth(countStr) / 2;
            int cy = badgeY + 14;
            g2d.drawString(countStr, cx, cy);

            // Rank name to the right of count
            g2d.setColor(textColor);
            g2d.setFont(new Font("SansSerif", Font.PLAIN, 10));
            String name = rank.name().replace("_", " ").toLowerCase();
            if (name.length() > 12) name = rank.getSymbol();
            fm = g2d.getFontMetrics();
            int nameX = badgeX + 25;
            int nameY = h / 2 + 4;
            g2d.drawString(name, nameX, nameY);

            g2d.dispose();
        }

        private int getGeneralStarCount(Rank rank) {
            return switch (rank) {
                case GENERAL_OF_ARMY -> 5;
                case GENERAL -> 4;
                case LIEUTENANT_GENERAL -> 3;
                case MAJOR_GENERAL -> 2;
                case BRIGADIER_GENERAL -> 1;
                default -> 0;
            };
        }

        private int iconSizeForCount(int count) {
            return switch (count) {
                case 1 -> 10;
                case 2 -> 8;
                case 3 -> 7;
                case 4 -> 6;
                case 5 -> 5;
                default -> 5;
            };
        }

        private int getSeniorOfficerCount(Rank rank) {
            return switch (rank) {
                case COLONEL -> 3;
                case LIEUTENANT_COLONEL -> 2;
                case MAJOR -> 1;
                default -> 0;
            };
        }

        private int getJuniorOfficerCount(Rank rank) {
            return switch (rank) {
                case CAPTAIN -> 3;
                case FIRST_LIEUTENANT -> 2;
                case SECOND_LIEUTENANT -> 1;
                default -> 0;
            };
        }

        private void drawMiniStars(Graphics2D g2d, int cx, int cy, int count, int size) {
            int spacing = size + 2;
            int totalWidth = count * spacing - 2;
            int startX = cx - totalWidth / 2 + size / 2;

            for (int i = 0; i < count; i++) {
                int x = startX + i * spacing;
                drawMiniStar(g2d, x, cy, size / 2);
            }
        }

        private void drawMiniStar(Graphics2D g2d, int cx, int cy, int r) {
            int[] xPoints = new int[10];
            int[] yPoints = new int[10];

            for (int i = 0; i < 10; i++) {
                double angle = Math.toRadians(-90 + i * 36);
                double radius = (i % 2 == 0) ? r : r * 0.4;
                xPoints[i] = cx + (int) (radius * Math.cos(angle));
                yPoints[i] = cy + (int) (radius * Math.sin(angle));
            }

            g2d.setColor(new Color(255, 200, 50));
            g2d.fillPolygon(xPoints, yPoints, 10);
        }
 
        private void drawMiniAsterisks(Graphics2D g2d, int cx, int cy, int count, int size) {
            int spacing = size + 2;
            int totalWidth = count * spacing - 2;
            int startX = cx - totalWidth / 2 + size / 2;
            for (int i = 0; i < count; i++) {
                drawMiniAsterisk(g2d, startX + i * spacing, cy, size / 2);
            }
        }
 
        private void drawMiniAsterisk(Graphics2D g2d, int cx, int cy, int r) {
            int[] xPoints = new int[12];
            int[] yPoints = new int[12];
            for (int i = 0; i < 12; i++) {
                double angle = Math.PI / 2 + i * Math.PI / 6;
                double radius = (i % 2 == 0) ? r : r * 0.4;
                xPoints[i] = cx + (int) (radius * Math.cos(angle));
                yPoints[i] = cy - (int) (radius * Math.sin(angle));
            }
            g2d.setColor(new Color(255, 200, 50));
            g2d.fillPolygon(xPoints, yPoints, 12);
        }

        private void drawMiniTriangles(Graphics2D g2d, int cx, int cy, int count, int size) {
            int spacing = size + 2;
            int totalWidth = count * spacing - 2;
            int startX = cx - totalWidth / 2 + size / 2;
            for (int i = 0; i < count; i++) {
                drawMiniTriangle(g2d, startX + i * spacing, cy, size / 2);
            }
        }

        private void drawMiniTriangle(Graphics2D g2d, int cx, int cy, int r) {
            int[] xPoints = {cx, cx - r, cx + r};
            int[] yPoints = {cy - r, cy + r, cy + r};
            g2d.setColor(new Color(255, 200, 50));
            g2d.fillPolygon(xPoints, yPoints, 3);
        }

        private void drawMiniChevrons(Graphics2D g2d, int cx, int cy, int count, int size) {
            g2d.setColor(new Color(255, 200, 50));
            g2d.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int chevronH = size / 2;
            for (int i = 0; i < count; i++) {
                int y = cy - i * (chevronH + 1);
                int[] xp = {cx - size, cx, cx + size};
                int[] yp = {y - chevronH, y, y - chevronH};
                g2d.drawPolyline(xp, yp, 3);
            }
        }
    }
}
