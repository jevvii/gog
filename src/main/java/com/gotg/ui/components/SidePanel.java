package com.gotg.ui.components;

import com.gotg.data.Constants;
import com.gotg.data.GameSettings;
import com.gotg.events.GameStateListener;
import com.gotg.game.*;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Rank;
import com.gotg.pieces.Player;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;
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

    // Captured pieces display
    private JPanel capturedPanel;
    private JPanel playerCapturesPanel;
    private JPanel aiCapturesPanel;

    public SidePanel(GameController controller) {
        this.controller = controller;
        controller.addListener(this);

        setPreferredSize(new Dimension(200, 0));
        setBackground(GameColors.BG_MID);
        setLayout(new BorderLayout(5, 5));

        // Turn label at top
        turnLabel = new JLabel("Turn: Player 1", SwingConstants.CENTER);
        turnLabel.setFont(GameFonts.uiLarge());
        turnLabel.setForeground(GameColors.TEXT_PRIMARY);
        turnLabel.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5));
        add(turnLabel, BorderLayout.NORTH);

        // Center panel with captured pieces
        capturedPanel = createCapturedPanel();
        add(capturedPanel, BorderLayout.CENTER);

        // Move log at bottom
        moveLogModel = new DefaultListModel<>();
        moveLogList = new JList<>(moveLogModel);
        moveLogList.setFont(GameFonts.uiSmall());
        moveLogList.setForeground(new Color(0x2A, 0x1A, 0x0A)); // dark text on parchment
        moveLogList.setBackground(GameColors.SEPPIA_PARCHMENT);
        moveLogList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, selected, cellHasFocus);
                setBackground(selected ? GameColors.ORO_VIEJO : GameColors.SEPPIA_PARCHMENT);
                setForeground(new Color(0x2A, 0x1A, 0x0A));
                return this;
            }
        });

        JScrollPane scrollPane = new JScrollPane(moveLogList);
        scrollPane.setBackground(GameColors.BG_MID);
        scrollPane.getViewport().setBackground(GameColors.SEPPIA_PARCHMENT);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(GameColors.ORO_VIEJO),
            "Move Log", 0, 0, GameFonts.uiSmall(), GameColors.ORO_BRILLANTE));
        scrollPane.setPreferredSize(new Dimension(180, 150));
        add(scrollPane, BorderLayout.SOUTH);
    }

    private JPanel createCapturedPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(GameColors.BG_MID);
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(GameColors.ORO_VIEJO),
            "Captured Pieces",
            0, 0,
            GameFonts.uiSmall(),
            GameColors.ORO_BRILLANTE));

        // Player 1 captures section
        JLabel p1Label = new JLabel("Your Captures");
        p1Label.setFont(GameFonts.uiSmall());
        p1Label.setForeground(GameColors.TEXT_SECONDARY);
        p1Label.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(Box.createVerticalStrut(5));
        panel.add(p1Label);

        playerCapturesPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 2));
        playerCapturesPanel.setBackground(GameColors.SEPPIA_PARCHMENT);
        playerCapturesPanel.setPreferredSize(new Dimension(180, 80));
        panel.add(playerCapturesPanel);

        // AI captures section
        JLabel aiLabel = new JLabel("AI Captures");
        aiLabel.setFont(GameFonts.uiSmall());
        aiLabel.setForeground(GameColors.TEXT_SECONDARY);
        aiLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(Box.createVerticalStrut(10));
        panel.add(aiLabel);

        aiCapturesPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 2));
        aiCapturesPanel.setBackground(GameColors.SEPPIA_PARCHMENT);
        aiCapturesPanel.setPreferredSize(new Dimension(180, 80));
        panel.add(aiCapturesPanel);

        panel.add(Box.createVerticalGlue());

        return panel;
    }

    private void updateCapturedPieces() {
        BoardState boardState = controller.getBoardState();
        if (boardState == null) return;

        boolean revealOpponent = GameSettings.getInstance().isRevealOpponentRank();

        // Update player 1 captures (enemy pieces captured by player 1)
        // Only reveal rank if setting is enabled; otherwise show face-down with "?"
        playerCapturesPanel.removeAll();
        List<Piece> p1Captures = boardState.getCapturedPieces(Player.PLAYER_ONE);
        for (Piece piece : p1Captures) {
            playerCapturesPanel.add(new CapturedPieceIcon(piece, 36, revealOpponent));
        }
        playerCapturesPanel.revalidate();
        playerCapturesPanel.repaint();

        // Update AI captures (player's own pieces captured by AI)
        // Always visible since the player knows their own pieces
        aiCapturesPanel.removeAll();
        List<Piece> aiCaptures = boardState.getCapturedPieces(Player.PLAYER_TWO);
        for (Piece piece : aiCaptures) {
            aiCapturesPanel.add(new CapturedPieceIcon(piece, 36, true));
        }
        aiCapturesPanel.revalidate();
        aiCapturesPanel.repaint();
    }

    @Override
    public void onTurnChanged(Player newPlayer) {
        turnLabel.setText("Turn: " + (newPlayer == Player.PLAYER_ONE ? "Player 1" : "AI"));
    }

    @Override
    public void onBoardChanged() {
        // Update captured pieces display when board changes
        updateCapturedPieces();
    }

    @Override
    public void onStateChanged(GameState old, GameState newState) {
        // Could update based on game state if needed
    }

    @Override
    public void onPieceRevealed(java.awt.Point pos, Piece piece) {}

    @Override
    public void onGameOver(WinCondition cond, Player winner) {
        turnLabel.setText("Game Over");
        updateCapturedPieces();
    }

    @Override
    public void onMoveMade(java.awt.Point from, java.awt.Point to) {}

    public void addMoveLogEntry(String entry) {
        moveLog.add(0, entry);
        if (moveLog.size() > MAX_LOG_ENTRIES) moveLog.remove(moveLog.size() - 1);
        moveLogModel.clear();
        for (String e : moveLog) moveLogModel.addElement(e);
    }

    @Override
    public void onChallengeStarted(Point position, Piece attacker, Piece defender, ChallengeResult result) {
        // Side panel doesn't need to handle challenges
    }


    /**
     * Clears all move log entries and captured pieces displays.
     * Should be called when starting a new game.
     */
    public void resetLogs() {
        moveLog.clear();
        moveLogModel.clear();
        playerCapturesPanel.removeAll();
        playerCapturesPanel.revalidate();
        playerCapturesPanel.repaint();
        aiCapturesPanel.removeAll();
        aiCapturesPanel.revalidate();
        aiCapturesPanel.repaint();
    }

    /**
     * A small component that displays a captured piece as a mini icon
     */
    private class CapturedPieceIcon extends JComponent {
        private final Piece piece;
        private final int size;
        private final boolean showRank;

        /**
         * @param piece the captured piece to display
         * @param size   icon size in pixels
         * @param showRank whether to reveal the piece's rank (face-up) or show it face-down
         */
        public CapturedPieceIcon(Piece piece, int size, boolean showRank) {
            this.piece = piece;
            this.size = size;
            this.showRank = showRank;
            setPreferredSize(new Dimension(size, size));
            setSize(size, size);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int margin = 2;
            int pw = size - margin * 2;
            int ph = size - margin * 2;
            int px = margin;
            int py = margin;

            if (showRank) {
                // Draw colored shield background
                Color baseColor = piece.getOwner().getColor();
                GradientPaint gradient = new GradientPaint(
                    px, py, lighten(baseColor, 20),
                    px, py + ph, darken(baseColor, 20));
                g2d.setPaint(gradient);

                // Rounded rectangle shield shape
                g2d.fillRoundRect(px, py, pw, ph, 6, 6);

                // Gold border
                g2d.setColor(GameColors.ORO_VIEJO);
                g2d.setStroke(new BasicStroke(1.5f));
                g2d.drawRoundRect(px, py, pw, ph, 6, 6);

                // Rank badge/symbol in center
                String badge = getCapturedBadge(piece.getRank());
                g2d.setColor(GameColors.TEXT_PRIMARY);
                g2d.setFont(GameFonts.uiSmall().deriveFont(Font.BOLD, size * 0.35f));
                FontMetrics fm = g2d.getFontMetrics();
                int textX = px + pw / 2 - fm.stringWidth(badge) / 2;
                int textY = py + ph / 2 + fm.getAscent() / 2;
                g2d.drawString(badge, textX, textY);
            } else {
                // Face-down: dark shield with cross seal
                g2d.setColor(new Color(0x2A, 0x1A, 0x0E));
                g2d.fillRoundRect(px, py, pw, ph, 6, 6);

                g2d.setColor(GameColors.ORO_VIEJO.darker());
                g2d.setStroke(new BasicStroke(1.2f));
                g2d.drawRoundRect(px, py, pw, ph, 6, 6);

                // Cross seal
                int cx = px + pw / 2;
                int cy = py + ph / 2;
                int arm = size / 6;
                g2d.setColor(new Color(0, 0, 0, 90));
                g2d.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2d.drawLine(cx, cy - arm, cx, cy + arm);
                g2d.drawLine(cx - arm, cy, cx + arm, cy);

                // Question mark for unknown
                g2d.setColor(new Color(0xFF, 0xD7, 0x00, 120));
                g2d.setFont(GameFonts.uiSmall().deriveFont(Font.BOLD, size * 0.35f));
                FontMetrics fm = g2d.getFontMetrics();
                g2d.drawString("?", cx - fm.stringWidth("?") / 2, cy + fm.getAscent() / 2);
            }

            g2d.dispose();
        }

        private Color lighten(Color c, int amount) {
            return new Color(
                Math.min(255, c.getRed() + amount),
                Math.min(255, c.getGreen() + amount),
                Math.min(255, c.getBlue() + amount));
        }

        private Color darken(Color c, int amount) {
            return new Color(
                Math.max(0, c.getRed() - amount),
                Math.max(0, c.getGreen() - amount),
                Math.max(0, c.getBlue() - amount));
        }

        private String getCapturedBadge(Rank rank) {
            return switch (rank) {
                case GENERAL_OF_ARMY -> "★★★★★";  // ★★★★★
                case GENERAL -> "★★★★";                  // ★★★★
                case LIEUTENANT_GENERAL -> "★★★";              // ★★★
                case MAJOR_GENERAL -> "★★";                        // ★★
                case BRIGADIER_GENERAL -> "★";                           // ★
                case COLONEL -> "★★";                               // ★★
                case LIEUTENANT_COLONEL -> "★";                          // ★
                case MAJOR -> "✦";                                       // ✦
                case CAPTAIN -> "▲▲";                               // ▲▲
                case FIRST_LIEUTENANT -> "▲";                            // ▲
                case SECOND_LIEUTENANT -> "▲";                           // ▲
                case SERGEANT -> "▼▼";                              // ▼▼
                case PRIVATE -> "▼";                                     // ▼
                case FLAG -> "⚑";                                        // ⚑
                case SPY -> "⚔";                                         // ⚔
            };
        }
    }
}
