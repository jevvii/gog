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

    public TutorialScreen(Runnable onBack) {
        setLayout(new BorderLayout(10, 10));
        setBackground(Constants.UI_PANEL_BG);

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
        g2d.fillRect(155, 105, 50, 50);
        g2d.setColor(new Color(0xFF, 0xD7, 0x00, 100));
        g2d.fillRect(155, 40, 50, 60);
        g2d.fillRect(155, 165, 50, 60);
        g2d.fillRect(85, 105, 60, 50);
        g2d.fillRect(215, 105, 60, 50);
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