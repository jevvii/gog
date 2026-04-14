package com.gotg.ui.components;

import com.gotg.audio.AudioManager;
import com.gotg.audio.SoundEffect;
import com.gotg.data.Constants;
import com.gotg.events.GameStateListener;
import com.gotg.game.*;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.ui.animation.AnimationEngine;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JPanel;

public class BoardPanel extends JPanel implements GameStateListener {
    private GameController controller;
    private AnimationEngine animator;
    private PieceRenderer pieceRenderer;
    private Point selectedPiece;
    private Set<Point> legalMoves = new HashSet<>();
    private Point hoveredSquare;
    private Point lastMoveFrom;
    private Point lastMoveTo;
    private static final int COORDINATE_SIZE = 20;

    public BoardPanel(GameController controller, AnimationEngine animator) {
        this.controller = controller;
        this.animator = animator;
        this.pieceRenderer = new PieceRenderer();
        controller.addListener(this);

        setBackground(Constants.BOARD_BG);
        setPreferredSize(new Dimension(
            COORDINATE_SIZE * 2 + Constants.CELL_SIZE * BoardState.COLS,
            COORDINATE_SIZE * 2 + Constants.CELL_SIZE * BoardState.ROWS));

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
                } else if (selectedPiece != null && !legalMoves.contains(cell)) {
                    // Clicked on an invalid destination — play illegal move sound
                    AudioManager.getInstance().play(SoundEffect.ILLEGAL_MOVE);
                    // Check if clicking on another friendly piece to reselect
                    var pieceOpt = controller.getBoardState().getPieceAt(cell);
                    if (pieceOpt.isPresent() && pieceOpt.get().getOwner() == Player.PLAYER_ONE) {
                        controller.playerSelectPiece(cell);
                        if (controller.getSelectedPosition() != null) {
                            selectedPiece = controller.getSelectedPosition();
                            legalMoves = new HashSet<>(controller.getBoardState().getLegalMoves(cell));
                        }
                    } else {
                        selectedPiece = null;
                        legalMoves.clear();
                    }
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
        int boardWidth = BoardState.COLS * Constants.CELL_SIZE;
        int boardHeight = BoardState.ROWS * Constants.CELL_SIZE;

        // Draw coordinate labels (Cinzel for colonial feel)
        g2d.setColor(GameColors.TEXT_SECONDARY);
        g2d.setFont(GameFonts.coordinateFont());

        // File labels (A-I) at bottom
        for (int col = 0; col < BoardState.COLS; col++) {
            String label = String.valueOf((char)('A' + col));
            int x = COORDINATE_SIZE + col * Constants.CELL_SIZE + Constants.CELL_SIZE / 2 - 5;
            int y = COORDINATE_SIZE + boardHeight + 15;
            g2d.drawString(label, x, y);
        }

        // Rank labels (1-8) on left
        for (int row = 0; row < BoardState.ROWS; row++) {
            String label = String.valueOf(row + 1);
            int x = 8;
            int y = COORDINATE_SIZE + row * Constants.CELL_SIZE + Constants.CELL_SIZE / 2 + 4;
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

        // Territory boundary lines — azulejo-inspired decorative band
        drawTerritoryBoundary(g2d, 3);  // after row 3 (player 1 setup zone)
        drawTerritoryBoundary(g2d, BoardState.ROWS - 3);  // after row 5 (player 2 setup zone)
    }

    private void drawTerritoryBoundary(Graphics2D g2d, int row) {
        int boardWidth = BoardState.COLS * Constants.CELL_SIZE;
        int boundaryY = COORDINATE_SIZE + row * Constants.CELL_SIZE;

        // Main gold line
        g2d.setColor(GameColors.ORO_VIEJO);
        g2d.setStroke(new BasicStroke(2f));
        g2d.drawLine(COORDINATE_SIZE, boundaryY,
                     COORDINATE_SIZE + boardWidth, boundaryY);

        // Small diamond patterns along the line (azulejo motif)
        int step = Constants.CELL_SIZE / 2;
        int ds = 3;
        g2d.setColor(GameColors.ORO_VIEJO.darker());
        g2d.setStroke(new BasicStroke(1f));
        for (int col = 0; col < BoardState.COLS * 2; col++) {
            int dx = COORDINATE_SIZE + col * step + step / 2;
            g2d.drawLine(dx - ds, boundaryY, dx, boundaryY - ds);
            g2d.drawLine(dx, boundaryY - ds, dx + ds, boundaryY);
            g2d.drawLine(dx + ds, boundaryY, dx, boundaryY + ds);
            g2d.drawLine(dx, boundaryY + ds, dx - ds, boundaryY);
        }
    }

    private void drawHighlights(Graphics2D g2d) {
        if (selectedPiece != null) {
            int x = COORDINATE_SIZE + selectedPiece.x * Constants.CELL_SIZE;
            int y = COORDINATE_SIZE + selectedPiece.y * Constants.CELL_SIZE;
            pieceRenderer.renderSelectedHighlight(g2d, x, y, Constants.CELL_SIZE);
        }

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

        for (Point move : legalMoves) {
            int x = COORDINATE_SIZE + move.x * Constants.CELL_SIZE;
            int y = COORDINATE_SIZE + move.y * Constants.CELL_SIZE;
            pieceRenderer.renderLegalMoveDot(g2d, x, y, Constants.CELL_SIZE);
        }
        if (animator.isPulsing() && animator.getPulsePosition() != null) {
            Point pos = animator.getPulsePosition();
            int x = COORDINATE_SIZE + pos.x * Constants.CELL_SIZE;
            int y = COORDINATE_SIZE + pos.y * Constants.CELL_SIZE;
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
                int x = COORDINATE_SIZE + col * Constants.CELL_SIZE;
                int y = COORDINATE_SIZE + row * Constants.CELL_SIZE;

                if (animator.isAnimating() && animator.getAnimPiece() == piece) continue;

                boolean faceUp = (piece.getOwner() == Player.PLAYER_ONE) || piece.isRevealed();
                pieceRenderer.renderPiece(g2d, piece, x, y, Constants.CELL_SIZE, faceUp);
            }
        }

        if (animator.isAnimating() && animator.getAnimPiece() != null && animator.getAnimFrom() != null) {
            float t = animator.easeOut(animator.getProgress());
            int fromX = COORDINATE_SIZE + animator.getAnimFrom().x * Constants.CELL_SIZE;
            int fromY = COORDINATE_SIZE + animator.getAnimFrom().y * Constants.CELL_SIZE;
            int toX = COORDINATE_SIZE + animator.getAnimTo().x * Constants.CELL_SIZE;
            int toY = COORDINATE_SIZE + animator.getAnimTo().y * Constants.CELL_SIZE;
            int curX = (int) (fromX + (toX - fromX) * t);
            int curY = (int) (fromY + (toY - fromY) * t);
            pieceRenderer.renderPiece(g2d, animator.getAnimPiece(), curX, curY, Constants.CELL_SIZE, true);
        }
    }

    private Point pixelToCell(Point pixel) {
        int col = (pixel.x - COORDINATE_SIZE) / Constants.CELL_SIZE;
        int row = (pixel.y - COORDINATE_SIZE) / Constants.CELL_SIZE;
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
    @Override public void onMoveMade(Point from, Point to) {
        lastMoveFrom = from;
        lastMoveTo = to;
        repaint();
    }

    @Override
    public void onChallengeStarted(Point position, Piece attacker, Piece defender, ChallengeResult result) {
        // Board panel doesn't need to do anything special - GameScreen handles the overlay
    }
}
