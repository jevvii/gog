package com.gotg.ui.components;

import com.gotg.audio.AudioManager;
import com.gotg.audio.SoundEffect;
import com.gotg.ui.theme.GameColors;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.List;

/**
 * Custom volume slider with Spanish Colonial styling.
 * Brass track, ornamental thumb, tick marks.
 */
public class VolumeSlider extends JComponent {
    private int value = 80;
    private int maxValue = 100;
    private boolean hovered = false;
    private boolean dragging = false;
    private final List<Runnable> changeListeners = new ArrayList<>();

    private static final int SLIDER_WIDTH = 220;
    private static final int SLIDER_HEIGHT = 32;
    private static final int TRACK_HEIGHT = 6;
    private static final int THUMB_SIZE = 18;

    public VolumeSlider() {
        setPreferredSize(new Dimension(SLIDER_WIDTH, SLIDER_HEIGHT));
        setCursor(new Cursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragging = true;
                updateValueFromMouse(e.getX());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
                repaint();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                if (!dragging) repaint();
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragging) {
                    updateValueFromMouse(e.getX());
                }
            }
        });
    }

    private void updateValueFromMouse(int mouseX) {
        int trackStart = THUMB_SIZE / 2;
        int trackEnd = SLIDER_WIDTH - THUMB_SIZE / 2;
        int trackWidth = trackEnd - trackStart;

        double ratio = (double)(mouseX - trackStart) / trackWidth;
        ratio = Math.max(0, Math.min(1, ratio));

        int newValue = (int)(ratio * maxValue);
        if (newValue != value) {
            value = newValue;
            for (Runnable l : changeListeners) l.run();
            repaint();
        }
    }

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        this.value = Math.max(0, Math.min(maxValue, value));
        repaint();
    }

    public void addChangeListener(Runnable listener) {
        changeListeners.add(listener);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = SLIDER_WIDTH;
        int h = SLIDER_HEIGHT;
        int trackY = h / 2 - TRACK_HEIGHT / 2;
        int trackStart = THUMB_SIZE / 2;
        int trackEnd = w - THUMB_SIZE / 2;
        int trackWidth = trackEnd - trackStart;

        // Track background (unfilled portion)
        g2d.setColor(GameColors.BG_MID);
        g2d.fillRoundRect(trackStart, trackY, trackWidth, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT);

        // Filled portion
        int fillWidth = (int)(trackWidth * (value / (double)maxValue));
        if (fillWidth > 0) {
            GradientPaint fillGrad = new GradientPaint(
                trackStart, trackY, GameColors.BRASS_LIGHT,
                trackStart + fillWidth, trackY, GameColors.BRASS_MID
            );
            g2d.setPaint(fillGrad);
            g2d.fillRoundRect(trackStart, trackY, fillWidth, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT);
        }

        // Track border
        g2d.setColor(GameColors.ORO_VIEJO.darker());
        g2d.setStroke(new BasicStroke(1f));
        g2d.drawRoundRect(trackStart, trackY, trackWidth, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT);

        // Tick marks (at 25%, 50%, 75%)
        g2d.setColor(GameColors.TEXT_MUTED);
        for (int tick = 25; tick <= 75; tick += 25) {
            int tickX = trackStart + (int)(trackWidth * tick / 100.0);
            g2d.setStroke(new BasicStroke(0.8f));
            g2d.drawLine(tickX, trackY + TRACK_HEIGHT + 2, tickX, trackY + TRACK_HEIGHT + 5);
        }

        // Thumb position
        double ratio = value / (double)maxValue;
        int thumbX = trackStart + (int)(trackWidth * ratio);
        int thumbY = h / 2;

        // Thumb shadow
        g2d.setColor(new Color(0, 0, 0, 50));
        g2d.fillOval(thumbX - THUMB_SIZE / 2 + 1, thumbY - THUMB_SIZE / 2 + 2, THUMB_SIZE, THUMB_SIZE);

        // Thumb gradient
        GradientPaint thumbGrad = new GradientPaint(
            thumbX - THUMB_SIZE / 2, thumbY - THUMB_SIZE / 2,
            hovered || dragging ? GameColors.BRASS_PALE : GameColors.BRASS_LIGHT,
            thumbX - THUMB_SIZE / 2, thumbY + THUMB_SIZE / 2,
            GameColors.BRASS_DARK
        );
        g2d.setPaint(thumbGrad);
        g2d.fillOval(thumbX - THUMB_SIZE / 2, thumbY - THUMB_SIZE / 2, THUMB_SIZE, THUMB_SIZE);

        // Thumb border
        g2d.setColor(GameColors.ORO_VIEJO);
        g2d.setStroke(new BasicStroke(1.2f));
        g2d.drawOval(thumbX - THUMB_SIZE / 2, thumbY - THUMB_SIZE / 2, THUMB_SIZE, THUMB_SIZE);

        // Thumb inner highlight
        g2d.setColor(new Color(255, 255, 255, 35));
        g2d.setStroke(new BasicStroke(0.6f));
        g2d.drawOval(thumbX - THUMB_SIZE / 2 + 2, thumbY - THUMB_SIZE / 2 + 2, THUMB_SIZE - 4, THUMB_SIZE - 4);

        // Thumb center dot
        g2d.setColor(GameColors.BG_DARKEST);
        g2d.fillOval(thumbX - 2, thumbY - 2, 4, 4);

        g2d.dispose();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(SLIDER_WIDTH, SLIDER_HEIGHT);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }
}
