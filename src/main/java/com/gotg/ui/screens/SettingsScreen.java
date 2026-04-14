package com.gotg.ui.screens;

import com.gotg.audio.AudioManager;
import com.gotg.data.GameSettings;
import com.gotg.ui.components.ModernButton;
import com.gotg.ui.components.ToggleSwitch;
import com.gotg.ui.components.VolumeSlider;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Settings screen with Spanish Colonial aesthetic.
 * Ornamental proclamation frame, styled setting cards,
 * custom toggle switches and volume slider.
 */
public class SettingsScreen extends JPanel {

    public SettingsScreen(Runnable onBack) {
        setLayout(new BorderLayout());
        setBackground(GameColors.BG_DARKEST);

        // --- Scrollable content area ---
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);
        contentPanel.setBorder(new EmptyBorder(30, 80, 30, 80));

        // Title section with ornamental rules
        contentPanel.add(createTitleSection());
        contentPanel.add(Box.createVerticalStrut(30));

        // Settings cards container
        JPanel cardsContainer = new JPanel();
        cardsContainer.setLayout(new BoxLayout(cardsContainer, BoxLayout.Y_AXIS));
        cardsContainer.setOpaque(false);

        // Sound Effects card
        cardsContainer.add(createSettingCard(
            "♪  Sound Effects",
            "Toggle in-game sound effects on or off",
            () -> {
                ToggleSwitch toggle = new ToggleSwitch();
                toggle.setSelected(AudioManager.getInstance().isEnabled());
                toggle.addChangeListener(() -> AudioManager.getInstance().setEnabled(toggle.isSelected()));
                return toggle;
            }
        ));
        cardsContainer.add(Box.createVerticalStrut(12));

        // Reveal Opponent Rank card
        cardsContainer.add(createSettingCard(
            "✠  Show Opponent Rank",
            "Reveal enemy piece rank during challenge animations",
            () -> {
                ToggleSwitch toggle = new ToggleSwitch();
                toggle.setSelected(GameSettings.getInstance().isRevealOpponentRank());
                toggle.addChangeListener(() -> GameSettings.getInstance().setRevealOpponentRank(toggle.isSelected()));
                return toggle;
            }
        ));
        cardsContainer.add(Box.createVerticalStrut(12));

        // Ambient Music card
        cardsContainer.add(createSettingCard(
            "♫  Ambient Music",
            "Play looping background music during gameplay",
            () -> {
                ToggleSwitch toggle = new ToggleSwitch();
                toggle.setSelected(AudioManager.getInstance().isAmbientEnabled());
                toggle.addChangeListener(() -> AudioManager.getInstance().setAmbientEnabled(toggle.isSelected()));
                return toggle;
            }
        ));
        cardsContainer.add(Box.createVerticalStrut(12));

        // Volume card (wider, with percentage label)
        cardsContainer.add(createVolumeCard());

        contentPanel.add(cardsContainer);
        contentPanel.add(Box.createVerticalStrut(30));

        // Decorative divider before buttons
        contentPanel.add(createOrnamentalDivider());
        contentPanel.add(Box.createVerticalStrut(20));

        // Back button
        ModernButton backBtn = new ModernButton("✠  BACK");
        backBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        backBtn.addActionListener(e -> onBack.run());
        contentPanel.add(backBtn);
        contentPanel.add(Box.createVerticalStrut(20));

        // Wrap in scroll pane (just in case window is small)
        JScrollPane scrollPane = new JScrollPane(contentPanel);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(null);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);
    }

    /**
     * Creates the ornamental title section matching the MainMenuScreen style.
     */
    private JPanel createTitleSection() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        // Top double-line rule
        panel.add(createDoubleLineRule(), BorderLayout.NORTH);

        // Title with cross symbols
        JLabel title = new JLabel("✠  SETTINGS  ✠", SwingConstants.CENTER);
        title.setFont(GameFonts.titleHuge());
        title.setForeground(GameColors.ORO_BRILLANTE);
        title.setBorder(new EmptyBorder(15, 0, 8, 0));
        panel.add(title, BorderLayout.CENTER);

        // Subtitle
        JLabel subtitle = new JLabel("Configure Your Experience", SwingConstants.CENTER);
        subtitle.setFont(GameFonts.titleSmall());
        subtitle.setForeground(GameColors.TEXT_MUTED);
        subtitle.setBorder(new EmptyBorder(0, 0, 12, 0));
        panel.add(subtitle, BorderLayout.SOUTH);

        // Bottom double-line rule
        JPanel bottomSection = new JPanel(new BorderLayout());
        bottomSection.setOpaque(false);
        bottomSection.add(createDoubleLineRule(), BorderLayout.NORTH);
        panel.add(bottomSection, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * Creates a double-line ornamental rule (matching MainMenuScreen style).
     */
    private JPanel createDoubleLineRule() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));

        JPanel line1 = new JPanel();
        line1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        line1.setBackground(GameColors.ORO_VIEJO);
        bar.add(line1, BorderLayout.NORTH);

        JPanel line2 = new JPanel();
        line2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line2.setBackground(GameColors.ORO_VIEJO.darker());
        bar.add(line2, BorderLayout.SOUTH);

        return bar;
    }

    /**
     * A centered ornamental divider with a diamond symbol.
     */
    private JPanel createOrnamentalDivider() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        panel.add(Box.createHorizontalGlue());

        // Left line
        JPanel leftLine = new JPanel();
        leftLine.setPreferredSize(new Dimension(80, 1));
        leftLine.setBackground(GameColors.ORO_VIEJO.darker());
        leftLine.setMaximumSize(new Dimension(80, 1));
        panel.add(leftLine);

        // Diamond
        JLabel diamond = new JLabel("◆");
        diamond.setFont(GameFonts.uiSmall());
        diamond.setForeground(GameColors.BRASS_MID);
        diamond.setBorder(new EmptyBorder(0, 8, 0, 8));
        panel.add(diamond);

        // Right line
        JPanel rightLine = new JPanel();
        rightLine.setPreferredSize(new Dimension(80, 1));
        rightLine.setBackground(GameColors.ORO_VIEJO.darker());
        rightLine.setMaximumSize(new Dimension(80, 1));
        panel.add(rightLine);

        panel.add(Box.createHorizontalGlue());

        return panel;
    }

    /**
     * Creates a setting card with a title, description, and control widget.
     */
    private JPanel createSettingCard(String titleText, String descriptionText, java.util.function.Supplier<JComponent> controlFactory) {
        JPanel card = new JPanel(new BorderLayout(20, 0));
        card.setOpaque(false);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Custom painted border + background
        card.setBorder(new EmptyBorder(14, 20, 14, 20));
        card.setOpaque(false);

        // Left side: title + description
        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);

        JLabel titleLabel = new JLabel(titleText);
        titleLabel.setFont(GameFonts.uiLarge());
        titleLabel.setForeground(GameColors.TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        textPanel.add(titleLabel);
        textPanel.add(Box.createVerticalStrut(4));

        JLabel descLabel = new JLabel(descriptionText);
        descLabel.setFont(GameFonts.uiSmall());
        descLabel.setForeground(GameColors.TEXT_MUTED);
        descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        textPanel.add(descLabel);

        card.add(textPanel, BorderLayout.CENTER);

        // Right side: control widget
        JComponent control = controlFactory.get();
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        controlPanel.setOpaque(false);
        controlPanel.add(control);
        card.add(controlPanel, BorderLayout.EAST);

        // Wrap in a painted card panel
        return new SettingCardPanel(card);
    }

    /**
     * Volume card with slider and percentage display.
     */
    private JPanel createVolumeCard() {
        JPanel inner = new JPanel(new BorderLayout(20, 0));
        inner.setOpaque(false);
        inner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        // Left side
        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);

        JLabel titleLabel = new JLabel("🔊  Volume");
        titleLabel.setFont(GameFonts.uiLarge());
        titleLabel.setForeground(GameColors.TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        textPanel.add(titleLabel);
        textPanel.add(Box.createVerticalStrut(4));

        JLabel descLabel = new JLabel("Adjust the master volume level");
        descLabel.setFont(GameFonts.uiSmall());
        descLabel.setForeground(GameColors.TEXT_MUTED);
        descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        textPanel.add(descLabel);

        inner.add(textPanel, BorderLayout.CENTER);

        // Right side: slider + percentage
        VolumeSlider slider = new VolumeSlider();
        slider.setValue((int)(AudioManager.getInstance().getVolume() * 100));

        JLabel percentLabel = new JLabel(slider.getValue() + "%");
        percentLabel.setFont(GameFonts.uiRegular());
        percentLabel.setForeground(GameColors.BRASS_LIGHT);
        percentLabel.setPreferredSize(new Dimension(40, 24));

        slider.addChangeListener(() -> {
            AudioManager.getInstance().setVolume(slider.getValue() / 100f);
            percentLabel.setText(slider.getValue() + "%");
        });

        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controlPanel.setOpaque(false);
        controlPanel.add(slider);
        controlPanel.add(percentLabel);

        inner.add(controlPanel, BorderLayout.EAST);

        return new SettingCardPanel(inner);
    }

    /**
     * A panel that paints a colonial-style card background with brass border.
     */
    private static class SettingCardPanel extends JPanel {
        SettingCardPanel(JPanel content) {
            setLayout(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(2, 2, 2, 2));
            add(content, BorderLayout.CENTER);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
            setAlignmentX(Component.CENTER_ALIGNMENT);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int arc = 10;

            // Card shadow
            g2d.setColor(new Color(0, 0, 0, 35));
            g2d.fillRoundRect(2, 3, w - 4, h - 4, arc, arc);

            // Card background gradient
            GradientPaint bg = new GradientPaint(
                0, 0, GameColors.BG_DARK,
                0, h, GameColors.BG_MID
            );
            g2d.setPaint(bg);
            g2d.fillRoundRect(0, 0, w - 2, h - 2, arc, arc);

            // Outer border (brass)
            g2d.setColor(GameColors.ORO_VIEJO.darker());
            g2d.setStroke(new BasicStroke(1.8f));
            g2d.drawRoundRect(0, 0, w - 2, h - 2, arc, arc);

            // Inner border (bevel)
            g2d.setColor(new Color(0, 0, 0, 25));
            g2d.setStroke(new BasicStroke(0.8f));
            g2d.drawRoundRect(3, 3, w - 8, h - 8, arc - 2, arc - 2);

            // Top-left and bottom-right corner accents (small brass L-shapes)
            g2d.setColor(GameColors.BRASS_MID);
            g2d.setStroke(new BasicStroke(1.5f));
            // Top-left
            g2d.drawLine(6, 6, 18, 6);
            g2d.drawLine(6, 6, 6, 18);
            // Top-right
            g2d.drawLine(w - 20, 6, w - 8, 6);
            g2d.drawLine(w - 8, 6, w - 8, 18);
            // Bottom-left
            g2d.drawLine(6, h - 8, 6, h - 20);
            g2d.drawLine(6, h - 8, 18, h - 8);
            // Bottom-right
            g2d.drawLine(w - 8, h - 20, w - 8, h - 8);
            g2d.drawLine(w - 20, h - 8, w - 8, h - 8);

            g2d.dispose();
            super.paintComponent(g);
        }
    }
}
