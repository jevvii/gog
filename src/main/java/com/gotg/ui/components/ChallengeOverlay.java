package com.gotg.ui.components;

import com.gotg.game.ChallengeResult;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;

public class ChallengeOverlay extends JPanel {
    private final Piece attacker;
    private final Piece defender;
    private final ChallengeResult result;
    private final Runnable onComplete;
    private float flipProgress = 0f;
    private float scaleProgress = 0f;
    private float resultAlpha = 0f;
    private int animationPhase = 0;
    private Timer animationTimer;
    private static final int FLIP_DURATION = 800;
    private static final int REVEAL_HOLD = 600;
    private static final int RESULT_DURATION = 1500;
    private static final int EXIT_DURATION = 400;
    private static final int CARD_WIDTH = 140;
    private static final int CARD_HEIGHT = 180;
    private static final int VS_SIZE = 60;
    private static final int GAP = 40;
    private final PieceRenderer pieceRenderer;
    private final Color aiDifficultyColor;
    private float shakeIntensity = 0f;
    private final boolean revealOpponentRank;
    
    public ChallengeOverlay(
        Piece attacker,
        Piece defender,
        ChallengeResult result,
        boolean revealOpponentRank,
        Color aiDifficultyColor,
        Runnable onComplete
    ) {
        this.attacker = attacker;
        this.defender = defender;
        this.result = result;
        this.revealOpponentRank = revealOpponentRank;
        this.aiDifficultyColor = aiDifficultyColor != null ? aiDifficultyColor : new Color(0x8B, 0x00, 0x00);
        this.onComplete = onComplete;
        this.pieceRenderer = new PieceRenderer();
        setOpaque(true);
        setBackground(new Color(0, 0, 0, 220));
        setLayout(null);
        startAnimation();
    }
    
    private void startAnimation() {
        animationPhase = 1;
        final long startTime = System.currentTimeMillis();
        animationTimer = new Timer(16, e -> {
            long elapsed = System.currentTimeMillis() - startTime;
            updateAnimation(elapsed);
            repaint();
        });
        animationTimer.start();
    }
    
    private void updateAnimation(long elapsed) {
        int flipEnd = FLIP_DURATION;
        int revealEnd = flipEnd + REVEAL_HOLD;
        int resultEnd = revealEnd + RESULT_DURATION;
        int exitEnd = resultEnd + EXIT_DURATION;
        if (elapsed < flipEnd) {
            animationPhase = 1;
            float t = (float) elapsed / flipEnd;
            flipProgress = easeInOutCubic(t);
            scaleProgress = 1.0f + 0.3f * (float) Math.sin(t * Math.PI);
            if (t > 0.8f) {
                shakeIntensity = (t - 0.8f) * 5f;
            }
        } else if (elapsed < revealEnd) {
            animationPhase = 2;
            flipProgress = 1f;
            scaleProgress = 1.0f;
            shakeIntensity = 0f;
            resultAlpha = Math.min(1f, (elapsed - flipEnd) / 300f);
        } else if (elapsed < resultEnd) {
            animationPhase = 3;
            flipProgress = 1f;
            scaleProgress = 1.0f;
            resultAlpha = 1f;
        } else if (elapsed < exitEnd) {
            animationPhase = 4;
            float t = (float) (elapsed - resultEnd) / EXIT_DURATION;
            flipProgress = 1f - easeInCubic(t);
            resultAlpha = 1f - t;
        } else {
            animationTimer.stop();
            if (onComplete != null) {
                onComplete.run();
            }
        }
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_GASP);
        int centerX = getWidth() / 2;
        int centerY = getHeight() / 2;
        drawVignette(g2d, centerX, centerY);
        int totalWidth = CARD_WIDTH * 2 + GAP + VS_SIZE;
        int startX = centerX - totalWidth / 2;
        int cardY = centerY - CARD_HEIGHT / 2;
        int attackerX = startX + CARD_WIDTH / 2;
        int defenderX = startX + totalWidth - CARD_WIDTH / 2;
        int shakeX = (int) (Math.random() * shakeIntensity * 4 - shakeIntensity * 2);
        int shakeY = (int) (Math.random() * shakeIntensity * 4 - shakeIntensity * 2);
        if (animationPhase >= 2) {
            drawVS(g2d, centerX, centerY);
        }
        drawFlippingCard(g2d, attackerX + shakeX, cardY + shakeY, attacker, true, flipProgress, scaleProgress);
        drawFlippingCard(g2d, defenderX + shakeX, cardY + shakeY, defender, false, flipProgress, scaleProgress);
        if (animationPhase >= 2 && resultAlpha > 0) {
            drawResultBanner(g2d, centerX, centerY + CARD_HEIGHT / 2 + 60, resultAlpha);
        }
        g2d.dispose();
    }
    
    private void drawVignette(Graphics2D g2d, int cx, int cy) {
        int size = Math.max(getWidth(), getHeight());
        RadialGradientPaint vignette = new RadialGradientPaint(
            cx, cy, size * 0.8f,
            new float[] {0f, 0.5f, 1f},
            new Color[] {
                new Color(0, 0, 0, 100),
                new Color(0, 0, 0, 180),
                new Color(0, 0, 0, 240)
            }
        );
        g2d.setPaint(vignette);
        g2d.fillRect(0, 0, getWidth(), getHeight());
        RadialGradientPaint spotlight = new RadialGradientPaint(
            cx, cy, CARD_HEIGHT * 1.5f,
            new float[] {0f, 1f},
            new Color[] {
                new Color(255, 215, 0, 30),
                new Color(255, 215, 0, 0)
            }
        );
        g2d.setPaint(spotlight);
        g2d.fillRect(0, 0, getWidth(), getHeight());
    }
    
    private void drawFlippingCard(Graphics2D g2d, int cx, int cy, Piece piece, boolean isAttacker, 
                                   float flip, float scale) {
        AffineTransform original = g2d.getTransform();
        double flipScaleX = Math.cos(flip * Math.PI);
        boolean showFront = flip > 0.5f;
        int cardW = (int) (CARD_WIDTH * scale * Math.abs(flipScaleX));
        int cardH = (int) (CARD_HEIGHT * scale);
        if (cardW < 2 || cardH < 2) {
            g2d.setTransform(original);
            return;
        }
        int x = cx - cardW / 2;
        int y = cy - cardH / 2;
        if (flip > 0.1f) {
            g2d.setColor(new Color(0, 0, 0, (int)(80 * flip)));
            g2d.fillRoundRect(x + 8, y + 12, cardW, cardH, 12, 12);
        }
        RoundRectangle2D cardShape = new RoundRectangle2D.Float(x, y, cardW, cardH, 12, 12);
        if (!showFront) {
            g2d.setColor(piece.getOwner() == Player.PLAYER_ONE ? 
                new Color(0x0D, 0x1B, 0x4C) : aiDifficultyColor);
            g2d.fill(cardShape);
            g2d.setColor(new Color(255, 255, 255, 30));
            g2d.setStroke(new BasicStroke(2));
            for (int i = 10; i < cardH - 10; i += 20) {
                g2d.drawLine(x + 10, y + i, x + cardW - 10, y + i);
            }
            g2d.setColor(GameColors.ORO_VIEJO);
            g2d.setStroke(new BasicStroke(2));
            g2d.draw(cardShape);
            g2d.setColor(new Color(255, 255, 255, 150));
            g2d.fillOval(cx - 15, cy - 15, 30, 30);
        } else {
            // Removed: g2d.scale(-1, 1); g2d.translate(-2 * cx, 0);
            // These lines were causing the mirrored/reversed text bug
            g2d.setColor(GameColors.BG_MID);
            g2d.fill(cardShape);
            g2d.setColor(GameColors.ORO_VIEJO);
            g2d.setStroke(new BasicStroke(3));
            g2d.draw(cardShape);
            g2d.setStroke(new BasicStroke(1));
            g2d.setColor(GameColors.ORO_VIEJO.darker());
            RoundRectangle2D innerCard = new RoundRectangle2D.Float(x + 4, y + 4, cardW - 8, cardH - 8, 8, 8);
            g2d.draw(innerCard);
            int pieceSize = (int) (cardW * 0.65);
            int pieceX = cx - pieceSize / 2;
            int pieceY = cy - pieceSize / 2 - 10;
            boolean isOpponentPiece = piece.getOwner() != Player.PLAYER_ONE;
            if (isOpponentPiece && !revealOpponentRank) {
                drawMysteryCard(g2d, piece, cx, cy, cardW, cardH);
            } else {
                pieceRenderer.renderPieceFaceUp(g2d, piece, pieceX, pieceY, pieceSize, true);
            }
            drawCornerDecoration(g2d, x + 8, y + 8, 10);
            drawCornerDecoration(g2d, x + cardW - 18, y + 8, 10);
            drawCornerDecoration(g2d, x + 8, y + cardH - 18, 10);
            drawCornerDecoration(g2d, x + cardW - 18, y + cardH - 18, 10);
            g2d.setFont(GameFonts.uiSmall().deriveFont(Font.BOLD, 11f));
            String roleLabel = isAttacker ? "ATTACKER" : "DEFENDER";
            g2d.setColor(isAttacker ? new Color(0x81, 0xC7, 0x84) : new Color(0xE5, 0x73, 0x73));
            FontMetrics fm = g2d.getFontMetrics();
            int labelX = cx - fm.stringWidth(roleLabel) / 2;
            g2d.drawString(roleLabel, labelX, y + cardH - 15);
            
            // Draw defeat indicator if this piece lost (phases 2-3 show results)
            if (animationPhase >= 2 && animationPhase <= 3) {
                boolean isLoser = false;
                if (result == ChallengeResult.ATTACKER_WINS && !isAttacker) {
                    isLoser = true;
                } else if (result == ChallengeResult.DEFENDER_WINS && isAttacker) {
                    isLoser = true;
                } else if (result == ChallengeResult.BOTH_ELIMINATED) {
                    isLoser = true;
                }
                if (isLoser) {
                    drawDefeatIndicator(g2d, cx, cy, cardW, cardH);
                }
            }
        }
        g2d.setTransform(original);
    }
    
    private void drawDefeatIndicator(Graphics2D g2d, int cx, int cy, int cardW, int cardH) {
        int overlayAlpha = (int) (180 * resultAlpha);
        g2d.setColor(new Color(0, 0, 0, overlayAlpha));
        g2d.fillRoundRect(cx - cardW / 2, cy - cardH / 2, cardW, cardH, 12, 12);
        
        g2d.setColor(new Color(0xFF, 0x44, 0x44, (int) (255 * resultAlpha)));
        g2d.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int x1 = cx - cardW / 3;
        int y1 = cy - cardH / 3;
        int x2 = cx + cardW / 3;
        int y2 = cy + cardH / 3;
        g2d.drawLine(x1, y1, x2, y2);
        g2d.drawLine(x2, y1, x1, y2);
        
        g2d.setFont(GameFonts.titleMedium().deriveFont(Font.BOLD, 20f));
        String defeatText = "DEFEATED";
        FontMetrics fm = g2d.getFontMetrics();
        int textX = cx - fm.stringWidth(defeatText) / 2;
        int textY = cy + fm.getAscent() / 2;
        g2d.setColor(new Color(0, 0, 0, (int) (200 * resultAlpha)));
        g2d.drawString(defeatText, textX + 2, textY + 2);
        g2d.setColor(new Color(0xFF, 0x44, 0x44, (int) (255 * resultAlpha)));
        g2d.drawString(defeatText, textX, textY);
    }
    
    private void drawCornerDecoration(Graphics2D g2d, int x, int y, int size) {
        g2d.setColor(GameColors.ORO_VIEJO);
        g2d.setStroke(new BasicStroke(1.5f));
        int[] xs = {x + size/2, x + size, x + size/2, x};
        int[] ys = {y, y + size/2, y + size, y + size/2};
        g2d.drawPolygon(xs, ys, 4);
    }
    
    private void drawVS(Graphics2D g2d, int cx, int cy) {
        int vsSize = VS_SIZE;
        int vsX = cx - vsSize / 2;
        int vsY = cy - vsSize / 2;
        float glowAlpha = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() * 0.005);
        g2d.setColor(new Color(255, 215, 0, (int) (100 * glowAlpha)));
        g2d.fillOval(vsX - 10, vsY - 10, vsSize + 20, vsSize + 20);
        g2d.setColor(GameColors.BG_DARKEST);
        g2d.fillOval(vsX, vsY, vsSize, vsSize);
        g2d.setColor(GameColors.ORO_BRILLANTE);
        g2d.setStroke(new BasicStroke(3));
        g2d.drawOval(vsX, vsY, vsSize, vsSize);
        g2d.setFont(GameFonts.titleMedium().deriveFont(Font.BOLD, 24f));
        g2d.setColor(GameColors.ORO_BRILLANTE);
        FontMetrics fm = g2d.getFontMetrics();
        String vsText = "VS";
        int textX = cx - fm.stringWidth(vsText) / 2;
        int textY = cy + fm.getAscent() / 2 - 3;
        g2d.setColor(new Color(0, 0, 0, 100));
        g2d.drawString(vsText, textX + 2, textY + 2);
        g2d.setColor(GameColors.ORO_BRILLANTE);
        g2d.drawString(vsText, textX, textY);
    }
    
    private void drawResultBanner(Graphics2D g2d, int cx, int y, float alpha) {
        String resultText;
        Color resultColor;
        Color glowColor;
        if (result == ChallengeResult.ATTACKER_WINS) {
            resultText = "ATTACKER WINS!";
            resultColor = new Color(0x4C, 0xAF, 0x50);
            glowColor = new Color(0x81, 0xC7, 0x84);
        } else if (result == ChallengeResult.DEFENDER_WINS) {
            resultText = "DEFENDER WINS!";
            resultColor = new Color(0xF4, 0x43, 0x36);
            glowColor = new Color(0xE5, 0x73, 0x73);
        } else if (result == ChallengeResult.BOTH_ELIMINATED) {
            resultText = "BOTH ELIMINATED!";
            resultColor = new Color(0xFF, 0x98, 0x00);
            glowColor = new Color(0xFF, 0xC1, 0x07);
        } else {
            resultText = "?";
            resultColor = Color.GRAY;
            glowColor = Color.LIGHT_GRAY;
        }
        g2d.setFont(GameFonts.titleMedium().deriveFont(Font.BOLD, 28f));
        FontMetrics fm = g2d.getFontMetrics();
        int textWidth = fm.stringWidth(resultText);
        int textHeight = fm.getHeight();
        int bannerX = cx - textWidth / 2 - 30;
        int bannerY = y - textHeight / 2 - 10;
        int bannerW = textWidth + 60;
        int bannerH = textHeight + 20;
        int glowSize = (int) (10 * alpha);
        g2d.setColor(new Color(glowColor.getRed(), glowColor.getGreen(), glowColor.getBlue(), (int) (100 * alpha)));
        g2d.fillRoundRect(bannerX - glowSize, bannerY - glowSize, bannerW + glowSize * 2, bannerH + glowSize * 2, 20, 20);
        g2d.setColor(new Color(0x2A, 0x16, 0x08, (int) (240 * alpha)));
        g2d.fillRoundRect(bannerX, bannerY, bannerW, bannerH, 15, 15);
        g2d.setColor(new Color(resultColor.getRed(), resultColor.getGreen(), resultColor.getBlue(), (int) (255 * alpha)));
        g2d.setStroke(new BasicStroke(3));
        g2d.drawRoundRect(bannerX, bannerY, bannerW, bannerH, 15, 15);
        g2d.setColor(new Color(resultColor.getRed(), resultColor.getGreen(), resultColor.getBlue(), (int) (255 * alpha)));
        int textX = cx - textWidth / 2;
        int textY = y + fm.getAscent() / 2 - 5;
        g2d.setColor(new Color(0, 0, 0, (int) (150 * alpha)));
        g2d.drawString(resultText, textX + 3, textY + 3);
        g2d.setColor(new Color(resultColor.getRed(), resultColor.getGreen(), resultColor.getBlue(), (int) (255 * alpha)));
        g2d.drawString(resultText, textX, textY);
    }
    
    private float easeInOutCubic(float t) {
        return t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
    }
    
    private float easeInCubic(float t) {
        return t * t * t;
    }

    private void drawMysteryCard(Graphics2D g2d, Piece piece, int cx, int cy, int cardW, int cardH) {
        // Dark overlay with owner color tint
        Color ownerTint = piece.getOwner() == Player.PLAYER_ONE
            ? new Color(0x0D, 0x1B, 0x4C, 200)
            : new Color(aiDifficultyColor.getRed(), aiDifficultyColor.getGreen(), aiDifficultyColor.getBlue(), 200);
        g2d.setColor(ownerTint);
        g2d.fillRoundRect(cx - cardW / 2, cy - cardH / 2, cardW, cardH, 12, 12);

        // Wax seal circle
        int sealSize = Math.min(cardW, cardH) / 3;
        g2d.setColor(new Color(0x2A, 0x1A, 0x0E));
        g2d.fillOval(cx - sealSize, cy - sealSize - 5, sealSize * 2, sealSize * 2);
        g2d.setColor(GameColors.ORO_VIEJO.darker());
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.drawOval(cx - sealSize, cy - sealSize - 5, sealSize * 2, sealSize * 2);

        // Question mark
        g2d.setFont(GameFonts.titleMedium().deriveFont(Font.BOLD, 32f));
        FontMetrics fm = g2d.getFontMetrics();
        String mysteryText = "?";
        int textX = cx - fm.stringWidth(mysteryText) / 2;
        int textY = cy - 5 + fm.getAscent() / 2;
        g2d.setColor(new Color(0, 0, 0, 150));
        g2d.drawString(mysteryText, textX + 2, textY + 2);
        g2d.setColor(GameColors.ORO_BRILLANTE);
        g2d.drawString(mysteryText, textX, textY);
    }
    
    public void stopAnimation() {
        if (animationTimer != null) {
            animationTimer.stop();
        }
    }
}
