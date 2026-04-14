package com.gotg.ui.components;

import com.gotg.ai.Difficulty;
import com.gotg.data.Constants;
import com.gotg.data.GameSettings;
import com.gotg.events.GameStateListener;
import com.gotg.game.*;
import com.gotg.pieces.Piece;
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
    private JLabel difficultyBanner;
    private JPanel turnCard;
    private JLabel turnLabel;
    private JLabel turnStatusLabel;
    private int turnNumber = 1;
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

        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setBackground(GameColors.BG_MID);

        difficultyBanner = new JLabel("", SwingConstants.CENTER);
        difficultyBanner.setFont(GameFonts.uiSmall().deriveFont(Font.BOLD, 12f));
        difficultyBanner.setOpaque(true);
        difficultyBanner.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GameColors.ORO_VIEJO, 1),
            BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        difficultyBanner.setAlignmentX(Component.CENTER_ALIGNMENT);

        turnCard = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                GradientPaint gp = new GradientPaint(
                    0, 0, new Color(0x29, 0x18, 0x0D, 230),
                    0, h, new Color(0x15, 0x0B, 0x05, 235)
                );
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
                g2.setColor(new Color(GameColors.ORO_VIEJO.getRed(), GameColors.ORO_VIEJO.getGreen(), GameColors.ORO_VIEJO.getBlue(), 170));
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        turnCard.setOpaque(false);
        turnCard.setLayout(new BoxLayout(turnCard, BoxLayout.Y_AXIS));
        turnCard.setMaximumSize(new Dimension(188, 66));
        turnCard.setPreferredSize(new Dimension(188, 66));
        turnCard.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        turnCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        turnLabel = new JLabel("", SwingConstants.CENTER);
        turnLabel.setFont(GameFonts.titleSmall());
        turnLabel.setForeground(GameColors.BRASS_PALE);
        turnLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        turnStatusLabel = new JLabel("", SwingConstants.CENTER);
        turnStatusLabel.setFont(GameFonts.uiSmall().deriveFont(Font.BOLD, 12f));
        turnStatusLabel.setForeground(GameColors.TEXT_SECONDARY);
        turnStatusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        turnCard.add(turnLabel);
        turnCard.add(Box.createVerticalStrut(2));
        turnCard.add(turnStatusLabel);

        topPanel.add(Box.createVerticalStrut(6));
        topPanel.add(difficultyBanner);
        topPanel.add(Box.createVerticalStrut(6));
        topPanel.add(turnCard);
        add(topPanel, BorderLayout.NORTH);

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

        updateDifficultyBanner();
        updateTurnIndicator();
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
        updateTurnIndicator();
    }

    @Override
    public void onBoardChanged() {
        // Update captured pieces display when board changes
        updateCapturedPieces();
    }

    @Override
    public void onStateChanged(GameState old, GameState newState) {
        updateTurnIndicator();
        if (old == GameState.SETUP_PHASE || newState == GameState.PLAYER_TURN) {
            updateDifficultyBanner();
        }
    }

    @Override
    public void onPieceRevealed(java.awt.Point pos, Piece piece) {}

    @Override
    public void onGameOver(WinCondition cond, Player winner) {
        updateTurnIndicator();
        updateCapturedPieces();
    }

    @Override
    public void onMoveMade(java.awt.Point from, java.awt.Point to) {
        turnNumber++;
        updateTurnIndicator();
    }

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
        turnNumber = 1;
        updateDifficultyBanner();
        updateTurnIndicator();
        playerCapturesPanel.removeAll();
        playerCapturesPanel.revalidate();
        playerCapturesPanel.repaint();
        aiCapturesPanel.removeAll();
        aiCapturesPanel.revalidate();
        aiCapturesPanel.repaint();
    }

    private void updateTurnIndicator() {
        GameState state = controller.getCurrentState();
        Player current = controller.getCurrentPlayer();
        String status = switch (state) {
            case CHALLENGE_RESOLUTION -> "CHALLENGE RESOLVING";
            case AI_THINKING -> "ENEMY CALCULATING";
            case GAME_OVER -> "BATTLE ENDED";
            default -> (current == Player.PLAYER_ONE ? "PLAYER COMMAND" : "ENEMY COMMAND");
        };
        Color statusColor = switch (state) {
            case CHALLENGE_RESOLUTION -> GameColors.ORO_BRILLANTE;
            case AI_THINKING -> GameColors.CARMESI;
            case GAME_OVER -> GameColors.TEXT_SECONDARY;
            default -> current == Player.PLAYER_ONE ? GameColors.AZULEJO_BLUE.brighter() : GameColors.CARMESI.brighter();
        };
        turnLabel.setText(String.format("TURN %02d", turnNumber));
        turnStatusLabel.setText(status);
        turnStatusLabel.setForeground(statusColor);
    }

    private void updateDifficultyBanner() {
        Difficulty difficulty = controller.getAIStrategy() != null
            ? controller.getAIStrategy().getDifficulty()
            : Difficulty.CADET;
        String subtitle = switch (difficulty) {
            case CADET -> "Cadet \u2022 Fundamentalist";
            case COMMANDER -> "Commander \u2022 Blitzkrieg";
            case GENERAL -> "General \u2022 Puppet Master";
            case TRAITOR -> "Traitor \u2022 Omniscient Defector";
        };
        Color bg = switch (difficulty) {
            case CADET -> GameColors.AZULEJO_BLUE.darker();
            case COMMANDER -> new Color(0xD9, 0x6A, 0x1A);
            case GENERAL -> GameColors.BG_DARK;
            case TRAITOR -> GameColors.CARMESI;
        };
        difficultyBanner.setBackground(bg);
        difficultyBanner.setForeground(GameColors.BRASS_PALE);
        difficultyBanner.setText("Difficulty: " + subtitle);
    }

    /**
     * A small component that displays a captured piece as a mini icon.
     * Face-up pieces use the same PieceRenderer as the board for identical appearance.
     * Face-down pieces show a dark shield with a question mark.
     */
    private class CapturedPieceIcon extends JComponent {
        private final Piece piece;
        private final int size;
        private final boolean showRank;
        private final PieceRenderer renderer;

        /**
         * @param piece the captured piece to display
         * @param size   icon size in pixels
         * @param showRank whether to reveal the piece's rank (face-up) or show it face-down
         */
        public CapturedPieceIcon(Piece piece, int size, boolean showRank) {
            this.piece = piece;
            this.size = size;
            this.showRank = showRank;
            this.renderer = new PieceRenderer();
            setPreferredSize(new Dimension(size, size));
            setSize(size, size);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (showRank) {
                // Use the same PieceRenderer as the board for identical appearance
                renderer.renderPiece(g2d, piece, 0, 0, size, true);
            } else {
                // Face-down: dark shield with cross seal and question mark
                int margin = 2;
                int pw = size - margin * 2;
                int ph = size - margin * 2;
                int px = margin;
                int py = margin;
                int cx = px + pw / 2;
                int cy = py + ph / 2;

                g2d.setColor(new Color(0x2A, 0x1A, 0x0E));
                g2d.fillRoundRect(px, py, pw, ph, 6, 6);

                g2d.setColor(GameColors.ORO_VIEJO.darker());
                g2d.setStroke(new BasicStroke(1.2f));
                g2d.drawRoundRect(px, py, pw, ph, 6, 6);

                // Cross seal
                int arm = size / 6;
                g2d.setColor(new Color(0, 0, 0, 90));
                g2d.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2d.drawLine(cx, cy - arm, cx, cy + arm);
                g2d.drawLine(cx - arm, cy, cx + arm, cy);

                // Question mark for unknown rank
                g2d.setColor(new Color(0xFF, 0xD7, 0x00, 120));
                g2d.setFont(GameFonts.uiSmall().deriveFont(Font.BOLD, size * 0.35f));
                FontMetrics fm = g2d.getFontMetrics();
                g2d.drawString("?", cx - fm.stringWidth("?") / 2, cy + fm.getAscent() / 2);
            }

            g2d.dispose();
        }
    }
}
