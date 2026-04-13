package com.gotg.ui.components;

import com.gotg.audio.AudioManager;
import com.gotg.audio.SoundEffect;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.GradientPaint;

/**
 * Colonial styled button with beveled frame border
 * Hover effects, sound on click, reduced corner radius, inner border
 */
public class ModernButton extends JButton {
    private boolean hovered = false;
    private boolean pressed = false;
    private final Color baseColor;
    private final Color hoverColor;
    private final Color pressedColor;

    public ModernButton(String text) {
        this(text, GameColors.BRASS_MID, GameColors.BRASS_LIGHT, GameColors.BRASS_DARK);
    }

    public ModernButton(String text, Color base, Color hover, Color pressed) {
        super(text);
        this.baseColor = base;
        this.hoverColor = hover;
        this.pressedColor = pressed;

        setupUI();
        addHoverListeners();
    }

    private void setupUI() {
        setFont(GameFonts.uiLarge());
        setForeground(GameColors.BG_DARKEST);
        setBackground(baseColor);
        setOpaque(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(180, 45));
    }

    private void addHoverListeners() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pressed = true;
                AudioManager.getInstance().play(SoundEffect.BUTTON_CLICK);
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Determine current color
        Color bgColor = baseColor;
        if (pressed) bgColor = pressedColor;
        else if (hovered) bgColor = hoverColor;

        // Draw button background with gradient
        int w = getWidth();
        int h = getHeight();
        int arc = 6; // reduced from 10 for colonial plaque feel

        // Bottom edge shadow (shelf shadow instead of drop shadow)
        g2d.setColor(new Color(0, 0, 0, 50));
        g2d.fillRoundRect(0, h - 5, w - 4, 4, arc, arc);

        // Main button
        GradientPaint gradient = new GradientPaint(
            0, 0, bgColor.brighter(),
            0, h, bgColor.darker()
        );
        g2d.setPaint(gradient);
        g2d.fillRoundRect(0, 0, w - 4, h - 4, arc, arc);

        // Outer border
        g2d.setColor(GameColors.ORO_VIEJO.darker());
        g2d.setStroke(new BasicStroke(2));
        g2d.drawRoundRect(0, 0, w - 4, h - 4, arc, arc);

        // Inner border (beveled frame)
        g2d.setColor(GameColors.ORO_VIEJO.darker().darker());
        g2d.setStroke(new BasicStroke(1));
        g2d.drawRoundRect(2, 2, w - 8, h - 8, arc - 1, arc - 1);

        g2d.dispose();

        // Draw text
        super.paintComponent(g);
    }
}
