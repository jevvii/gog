package com.gotg.ui.screens;

import com.gotg.audio.AudioManager;
import com.gotg.data.GameSettings;
import com.gotg.ui.components.ModernButton;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class SettingsScreen extends JPanel {
    private JSlider volumeSlider;
    private JCheckBox soundCheckBox;

    public SettingsScreen(Runnable onBack) {
        setLayout(new BorderLayout(10, 10));
        setBackground(GameColors.BG_DARKEST);
        setBorder(new EmptyBorder(40, 60, 40, 60));

        // Title
        JLabel titleLabel = new JLabel("SETTINGS", SwingConstants.CENTER);
        titleLabel.setFont(GameFonts.titleLarge());
        titleLabel.setForeground(GameColors.BRASS_LIGHT);
        add(titleLabel, BorderLayout.NORTH);

        // Settings panel
        JPanel settingsPanel = new JPanel();
        settingsPanel.setLayout(new BoxLayout(settingsPanel, BoxLayout.Y_AXIS));
        settingsPanel.setOpaque(false);

        // Sound toggle
        JPanel soundPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        soundPanel.setOpaque(false);
        JLabel soundLabel = new JLabel("Sound Effects:");
        soundLabel.setFont(GameFonts.uiRegular());
        soundLabel.setForeground(GameColors.TEXT_PRIMARY);
        soundPanel.add(soundLabel);

        soundCheckBox = new JCheckBox("Enabled", AudioManager.getInstance().isEnabled());
        soundCheckBox.setFont(GameFonts.uiRegular());
        soundCheckBox.setForeground(GameColors.TEXT_PRIMARY);
        soundCheckBox.setBackground(GameColors.BG_DARKEST);
        soundCheckBox.setFocusPainted(false);
        soundCheckBox.addActionListener(e -> {
            AudioManager.getInstance().setEnabled(soundCheckBox.isSelected());
        });
        soundPanel.add(soundCheckBox);
        settingsPanel.add(soundPanel);
        settingsPanel.add(Box.createVerticalStrut(20));

        // Reveal opponent rank toggle
        JPanel revealRankPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        revealRankPanel.setOpaque(false);
        JLabel revealRankLabel = new JLabel("Show Opponent Rank:");
        revealRankLabel.setFont(GameFonts.uiRegular());
        revealRankLabel.setForeground(GameColors.TEXT_PRIMARY);
        revealRankPanel.add(revealRankLabel);

        JCheckBox revealRankCheckBox = new JCheckBox("Enabled", GameSettings.getInstance().isRevealOpponentRank());
        revealRankCheckBox.setFont(GameFonts.uiRegular());
        revealRankCheckBox.setForeground(GameColors.TEXT_PRIMARY);
        revealRankCheckBox.setBackground(GameColors.BG_DARKEST);
        revealRankCheckBox.setFocusPainted(false);
        revealRankCheckBox.setToolTipText("When off, opponent piece rank stays hidden during challenge animations");
        revealRankCheckBox.addActionListener(e -> {
            GameSettings.getInstance().setRevealOpponentRank(revealRankCheckBox.isSelected());
        });
        revealRankPanel.add(revealRankCheckBox);
        settingsPanel.add(revealRankPanel);
        settingsPanel.add(Box.createVerticalStrut(20));

        // Volume slider
        JPanel volumePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        volumePanel.setOpaque(false);
        JLabel volumeLabel = new JLabel("Volume:");
        volumeLabel.setFont(GameFonts.uiRegular());
        volumeLabel.setForeground(GameColors.TEXT_PRIMARY);
        volumePanel.add(volumeLabel);

        volumeSlider = new JSlider(0, 100, (int)(AudioManager.getInstance().getVolume() * 100));
        volumeSlider.setFont(GameFonts.uiRegular());
        volumeSlider.setForeground(GameColors.TEXT_PRIMARY);
        volumeSlider.setBackground(GameColors.BG_DARKEST);
        volumeSlider.addChangeListener(e -> {
            AudioManager.getInstance().setVolume(volumeSlider.getValue() / 100f);
        });
        volumePanel.add(volumeSlider);

        JLabel volumePercent = new JLabel(volumeSlider.getValue() + "%");
        volumePercent.setFont(GameFonts.uiRegular());
        volumePercent.setForeground(GameColors.TEXT_SECONDARY);
        volumeSlider.addChangeListener(e -> volumePercent.setText(volumeSlider.getValue() + "%"));
        volumePanel.add(volumePercent);
        settingsPanel.add(volumePanel);
        settingsPanel.add(Box.createVerticalStrut(30));

        // Back button
        ModernButton backBtn = new ModernButton("BACK");
        backBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        backBtn.addActionListener(e -> onBack.run());
        settingsPanel.add(backBtn);

        add(settingsPanel, BorderLayout.CENTER);
    }
}
