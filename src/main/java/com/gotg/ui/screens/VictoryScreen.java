package com.gotg.ui.screens;

import com.gotg.game.WinCondition;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.ui.components.ModernButton;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.TitledBorder;

public class VictoryScreen extends JPanel {
    // Game statistics
    private int moveCount = 0;
    private long gameDurationMs = 0;
    private int piecesCaptured = 0;
    private int challengesResolved = 0;
    // Value label references for dynamic updates
    private JLabel movesValueLabel;
    private JLabel durationValueLabel;
    private JLabel capturesValueLabel;
    private JLabel challengesValueLabel;

    public VictoryScreen(Player winner, WinCondition condition, Runnable onPlayAgain, Runnable onMainMenu) {
        setLayout(new GridBagLayout());
        setBackground(GameColors.BG_DARKEST);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(10, 20, 10, 20);

        // Proclamation-style frame
        JPanel proclamationPanel = new JPanel(new BorderLayout(10, 10));
        proclamationPanel.setOpaque(false);
        proclamationPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GameColors.ORO_VIEJO, 3),
            BorderFactory.createLineBorder(GameColors.ORO_VIEJO.darker(), 1)
        ));

        // Crown/cross symbol above title
        JLabel crownLabel = new JLabel("✠", SwingConstants.CENTER);
        crownLabel.setFont(new Font("SansSerif", Font.PLAIN, 36));
        crownLabel.setForeground(GameColors.ORO_VIEJO);
        proclamationPanel.add(crownLabel, BorderLayout.NORTH);

        // Title
        String titleText = winner == Player.PLAYER_ONE ? "VICTORY" : "DEFEAT";
        JLabel titleLabel = new JLabel(titleText, SwingConstants.CENTER);
        titleLabel.setForeground(GameColors.ORO_BRILLANTE);
        titleLabel.setFont(GameFonts.titleHuge());
        proclamationPanel.add(titleLabel, BorderLayout.CENTER);

        // Subtitle
        String reasonText = condition != null ? switch (condition) {
            case FLAG_CAPTURED -> "Flag Captured";
            case FLAG_MARCH -> "Flag March";
            case RESIGNATION -> "Opponent Resigned";
            case STALEMATE -> "3-Fold Repetition (Stalemate)";
        } : "Game Over";
        JLabel reasonLabel = new JLabel(reasonText, SwingConstants.CENTER);
        reasonLabel.setForeground(GameColors.TEXT_SECONDARY);
        reasonLabel.setFont(GameFonts.titleSmall());
        proclamationPanel.add(reasonLabel, BorderLayout.SOUTH);

        gbc.gridy = 0;
        add(proclamationPanel, gbc);

        // Statistics panel
        gbc.gridy = 1;
        gbc.insets = new Insets(20, 20, 20, 20);
        add(createStatsPanel(), gbc);

        // Buttons panel
        JPanel buttonsPanel = new JPanel();
        buttonsPanel.setLayout(new BoxLayout(buttonsPanel, BoxLayout.Y_AXIS));
        buttonsPanel.setOpaque(false);

        ModernButton playAgainBtn = new ModernButton("PLAY AGAIN");
        playAgainBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        playAgainBtn.addActionListener(e -> onPlayAgain.run());
        buttonsPanel.add(playAgainBtn);
        buttonsPanel.add(Box.createVerticalStrut(15));

        ModernButton mainMenuBtn = new ModernButton("MAIN MENU");
        mainMenuBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainMenuBtn.addActionListener(e -> onMainMenu.run());
        buttonsPanel.add(mainMenuBtn);

        gbc.gridy = 2;
        gbc.insets = new Insets(20, 20, 20, 20);
        add(buttonsPanel, gbc);
    }

    private JPanel createStatsPanel() {
        JPanel statsPanel = new JPanel(new GridLayout(2, 2, 15, 10));
        statsPanel.setOpaque(false);
        statsPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(GameColors.ORO_VIEJO),
            "BATTLE STATISTICS",
            TitledBorder.CENTER,
            TitledBorder.TOP,
            GameFonts.uiRegular(),
            GameColors.ORO_BRILLANTE
        ));
        statsPanel.setPreferredSize(new Dimension(300, 120));

        // Moves stat
        statsPanel.add(createStatLabel("Moves:", String.valueOf(moveCount), ref -> movesValueLabel = ref));
        // Duration stat
        statsPanel.add(createStatLabel("Duration:", formatDuration(gameDurationMs), ref -> durationValueLabel = ref));
        // Captures stat
        statsPanel.add(createStatLabel("Captures:", String.valueOf(piecesCaptured), ref -> capturesValueLabel = ref));
        // Challenges stat
        statsPanel.add(createStatLabel("Challenges:", String.valueOf(challengesResolved), ref -> challengesValueLabel = ref));

        return statsPanel;
    }

    private JPanel createStatLabel(String label, String value, java.util.function.Consumer<JLabel> valueRef) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        panel.setOpaque(false);

        JLabel labelComp = new JLabel(label);
        labelComp.setFont(GameFonts.uiRegular());
        labelComp.setForeground(GameColors.TEXT_SECONDARY);
        panel.add(labelComp);

        JLabel valueComp = new JLabel(value);
        valueComp.setFont(GameFonts.uiLarge());
        valueComp.setForeground(GameColors.TEXT_PRIMARY);
        panel.add(valueComp);
        valueRef.accept(valueComp);

        return panel;
    }

    private String formatDuration(long ms) {
        long seconds = ms / 1000;
        long minutes = seconds / 60;
        seconds = seconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }

    // Methods to set statistics - called when creating the screen
    public void setMoveCount(int count) {
        this.moveCount = count;
        if (movesValueLabel != null) movesValueLabel.setText(String.valueOf(count));
    }

    public void setGameDuration(long durationMs) {
        this.gameDurationMs = durationMs;
        if (durationValueLabel != null) durationValueLabel.setText(formatDuration(durationMs));
    }

    public void setPiecesCaptured(int captured) {
        this.piecesCaptured = captured;
        if (capturesValueLabel != null) capturesValueLabel.setText(String.valueOf(captured));
    }

    public void setChallengesResolved(int challenges) {
        this.challengesResolved = challenges;
        if (challengesValueLabel != null) challengesValueLabel.setText(String.valueOf(challenges));
    }

    public void setCapturedByPlayer(List<Piece> captured) {
        setPiecesCaptured(captured.size());
    }

    public void setCapturedByAI(List<Piece> captured) {
        // AI captures tracked separately; currently not displayed individually
    }
}
