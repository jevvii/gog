package com.gotg.ui.components;

import com.gotg.audio.AudioManager;
import com.gotg.audio.SoundEffect;
import com.gotg.ui.theme.GameColors;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Custom toggle switch with Spanish Colonial styling.
 * Brass track, ornamental thumb with gradient and bevel.
 */
public class ToggleSwitch extends JComponent {
    private boolean selected = false;
    private boolean hovered = false;
    private float animProgress = 0f;
    private Timer animTimer;
    private final List<Runnable> changeListeners = new ArrayList<>();

    private static final int TRACK_WIDTH = 52;
    private static final int TRACK_HEIGHT = 28;
    private static final int THUMB_SIZE = 22;
    private static final int TRACK_ARC = 14;

    public ToggleSwitch() {
        setPreferredSize(new Dimension(TRACK_WIDTH, TRACK_HEIGHT));
        setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Initialize timer first so the mouse listener can reference it
        animTimer = new Timer(16, e -> {
            float target = selected ? 1f : 0f;
            float diff = target - animProgress;
            if (Math.abs(diff) < 0.05f) {
                animProgress = target;
                animTimer.stop();
            } else {
                animProgress += diff * 0.25f;
            }
            repaint();
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selected = !selected;
                AudioManager.getInstance().play(SoundEffect.BUTTON_CLICK);
                for (Runnable l : changeListeners) l.run();
                animTimer.start();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }
        });
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        this.animProgress = selected ? 1f : 0f;
        repaint();
    }

    public void addChangeListener(Runnable listener) {
        changeListeners.add(listener);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = TRACK_WIDTH;
        int h = TRACK_HEIGHT;

        Color offColor = hovered ? GameColors.BG_LIGHT : GameColors.BG_MID;
        Color onColor = GameColors.BRASS_MID;
        Color trackColor = lerpColor(offColor, onColor, animProgress);

        // Track shadow
        g2d.setColor(new Color(0, 0, 0, 40));
        g2d.fill(new RoundRectangle2D.Float(1, 2, w - 2, h - 2, TRACK_ARC, TRACK_ARC));

        // Track fill
        g2d.setColor(trackColor);
        g2d.fill(new RoundRectangle2D.Float(0, 0, w - 2, h - 2, TRACK_ARC, TRACK_ARC));

        // Track border
        g2d.setColor(GameColors.ORO_VIEJO.darker());
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.draw(new RoundRectangle2D.Float(0, 0, w - 2, h - 2, TRACK_ARC, TRACK_ARC));

        // Inner bevel
        g2d.setColor(new Color(0, 0, 0, 30));
        g2d.setStroke(new BasicStroke(0.8f));
        g2d.draw(new RoundRectangle2D.Float(2, 2, w - 6, h - 6, TRACK_ARC - 2, TRACK_ARC - 2));

        // Thumb position
        int thumbPadding = 3;
        int thumbTravel = w - 2 - THUMB_SIZE - thumbPadding * 2;
        int thumbX = thumbPadding + (int)(thumbTravel * animProgress);
        int thumbY = (h - 2 - THUMB_SIZE) / 2;

        // Thumb shadow
        g2d.setColor(new Color(0, 0, 0, 50));
        g2d.fillOval(thumbX + 1, thumbY + 2, THUMB_SIZE, THUMB_SIZE);

        // Thumb gradient
        GradientPaint thumbGrad = new GradientPaint(
            thumbX, thumbY, GameColors.BRASS_LIGHT,
            thumbX, thumbY + THUMB_SIZE, GameColors.BRASS_DARK
        );
        g2d.setPaint(thumbGrad);
        g2d.fillOval(thumbX, thumbY, THUMB_SIZE, THUMB_SIZE);

        // Thumb border
        g2d.setColor(GameColors.ORO_VIEJO);
        g2d.setStroke(new BasicStroke(1.2f));
        g2d.drawOval(thumbX, thumbY, THUMB_SIZE, THUMB_SIZE);

        // Thumb inner highlight
        g2d.setColor(new Color(255, 255, 255, 30));
        g2d.setStroke(new BasicStroke(0.6f));
        g2d.drawOval(thumbX + 2, thumbY + 2, THUMB_SIZE - 4, THUMB_SIZE - 4);

        // Thumb indicator dot
        if (animProgress > 0.5f) {
            g2d.setColor(GameColors.BG_DARKEST);
        } else {
            g2d.setColor(GameColors.TEXT_MUTED);
        }
        g2d.fillOval(thumbX + THUMB_SIZE / 2 - 2, thumbY + THUMB_SIZE / 2 - 2, 4, 4);

        g2d.dispose();
    }

    private Color lerpColor(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int)(a.getRed() + (b.getRed() - a.getRed()) * t);
        int gv = (int)(a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl = (int)(a.getBlue() + (b.getBlue() - a.getBlue()) * t);
        return new Color(r, gv, bl);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(TRACK_WIDTH, TRACK_HEIGHT);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }
}
