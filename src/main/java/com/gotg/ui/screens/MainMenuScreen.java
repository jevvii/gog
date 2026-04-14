package com.gotg.ui.screens;

import com.gotg.ai.Difficulty;
import com.gotg.game.GameController;
import com.gotg.ui.components.ModernButton;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class MainMenuScreen extends JPanel {
    private Difficulty selectedDifficulty = Difficulty.CADET;
    private JLabel descriptionLabel;
    private JPanel diffCardsPanel;

    public MainMenuScreen(GameController controller, Runnable onStartGame, Runnable onTutorial, Runnable onSettings) {
        setLayout(new GridBagLayout());
        setBackground(GameColors.BG_DARKEST);
        setBorder(new EmptyBorder(40, 40, 40, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(15, 0, 15, 0);

        JPanel titlePanel = createTitlePanel();
        gbc.gridy = 0;
        add(titlePanel, gbc);

        JLabel diffLabel = new JLabel("SELECT DIFFICULTY", SwingConstants.CENTER);
        diffLabel.setFont(GameFonts.titleSmall());
        diffLabel.setForeground(GameColors.TEXT_SECONDARY);
        gbc.gridy = 1;
        add(diffLabel, gbc);

        diffCardsPanel = createDifficultyPanel();
        gbc.gridy = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        add(diffCardsPanel, gbc);

        descriptionLabel = new JLabel(selectedDifficulty.getDescription(), SwingConstants.CENTER);
        descriptionLabel.setFont(GameFonts.uiRegular());
        descriptionLabel.setForeground(GameColors.TEXT_MUTED);
        gbc.gridy = 3;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0.0;
        add(descriptionLabel, gbc);

        updateSelection();

        JPanel buttonPanel = createButtonPanel(controller, onStartGame, onTutorial, onSettings);
        gbc.gridy = 4;
        gbc.insets = new Insets(30, 0, 15, 0);
        add(buttonPanel, gbc);
    }

    // Convenience constructor for backward compatibility
    public MainMenuScreen(GameController controller, Runnable onStartGame, Runnable onTutorial) {
        this(controller, onStartGame, onTutorial, () -> {});
    }

    private JPanel createTitlePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        // Double-line top rule
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setPreferredSize(new Dimension(400, 4));
        topBar.setBackground(GameColors.BG_DARKEST);
        JPanel topLine1 = new JPanel();
        topLine1.setPreferredSize(new Dimension(400, 2));
        topLine1.setBackground(GameColors.ORO_VIEJO);
        topBar.add(topLine1, BorderLayout.NORTH);
        JPanel topLine2 = new JPanel();
        topLine2.setPreferredSize(new Dimension(400, 1));
        topLine2.setBackground(GameColors.ORO_VIEJO.darker());
        topBar.add(topLine2, BorderLayout.SOUTH);
        panel.add(topBar, BorderLayout.NORTH);

        // Title with Burgundian cross
        JLabel title = new JLabel("✠  GAME OF THE GENERALS  ✠", SwingConstants.CENTER);
        title.setFont(GameFonts.titleHuge());
        title.setForeground(GameColors.ORO_BRILLANTE);
        title.setBorder(new EmptyBorder(20, 0, 10, 0));
        panel.add(title, BorderLayout.CENTER);

        JLabel subtitle = new JLabel("A Strategy Game of War", SwingConstants.CENTER);
        subtitle.setFont(GameFonts.titleSmall());
        subtitle.setForeground(GameColors.TEXT_MUTED);
        panel.add(subtitle, BorderLayout.SOUTH);

        // Double-line bottom rule
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setPreferredSize(new Dimension(400, 4));
        bottomBar.setBackground(GameColors.BG_DARKEST);
        JPanel bottomLine1 = new JPanel();
        bottomLine1.setPreferredSize(new Dimension(400, 1));
        bottomLine1.setBackground(GameColors.ORO_VIEJO.darker());
        bottomBar.add(bottomLine1, BorderLayout.NORTH);
        JPanel bottomLine2 = new JPanel();
        bottomLine2.setPreferredSize(new Dimension(400, 2));
        bottomLine2.setBackground(GameColors.ORO_VIEJO);
        bottomBar.add(bottomLine2, BorderLayout.SOUTH);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createDifficultyPanel() {
        JPanel panel = new JPanel(new GridLayout(1, Difficulty.values().length, 15, 0));
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(560, 100));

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

    private JPanel createButtonPanel(GameController controller, Runnable onStartGame, Runnable onTutorial, Runnable onSettings) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);

        ModernButton newGameBtn = new ModernButton("✠  START NEW GAME");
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
        settingsBtn.addActionListener(e -> onSettings.run());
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

            JPanel starsPanel = new JPanel();
            starsPanel.setOpaque(false);
            JLabel starsLabel = new JLabel(getStarsForDifficulty(diff), SwingConstants.CENTER);
            starsLabel.setFont(new Font("SansSerif", Font.PLAIN, 20));
            starsLabel.setForeground(GameColors.ORO_VIEJO);
            starsPanel.add(starsLabel);
            add(starsPanel, BorderLayout.CENTER);

            JLabel nameLabel = new JLabel(diff.getDisplayName(), SwingConstants.CENTER);
            nameLabel.setFont(GameFonts.uiSmall());
            nameLabel.setForeground(GameColors.TEXT_PRIMARY);
            nameLabel.setBorder(new EmptyBorder(0, 0, 8, 0));
            add(nameLabel, BorderLayout.SOUTH);
        }

        private String getStarsForDifficulty(Difficulty diff) {
            return switch (diff) {
                case CADET -> "★☆☆☆";
                case COMMANDER -> "★★☆☆";
                case GENERAL -> "★★★☆";
                case TRAITOR -> "★★★★";
            };
        }

        void setSelected(boolean selected) {
            this.selected = selected;
            if (selected) {
                setBackground(GameColors.BG_LIGHT);
                setBorder(BorderFactory.createLineBorder(GameColors.ORO_VIEJO, 3));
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

            GradientPaint gradient = new GradientPaint(
                0, 0, getBackground().brighter(),
                0, getHeight(), getBackground().darker()
            );
            g2d.setPaint(gradient);
            g2d.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);

            g2d.dispose();
            super.paintComponent(g);
        }
    }
}
