package com.gotg.ui.components;

import com.gotg.data.Constants;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;
import java.awt.*;
import java.awt.geom.*;

public class PieceRenderer {
    private static final int CORNER_RADIUS = 6;

    public void renderPiece(Graphics2D g2d, Piece piece, int x, int y, int size, boolean faceUp) {
        if (faceUp) {
            renderPieceFaceUp(g2d, piece, x, y, size);
        } else {
            renderPieceBack(g2d, piece.getOwner(), x, y, size);
        }
    }

    public void renderPieceFaceUp(Graphics2D g2d, Piece piece, int x, int y, int size, boolean usePhilippineStyle) {
        int margin = Constants.PIECE_MARGIN;
        int pw = size - margin * 2;
        int ph = size - margin * 2;
        int px = x + margin;
        int py = y + margin;

        Shape shield = createEscutcheon(px, py, pw, ph);

        // Subtle elevation with soft shadow
        drawShadow(g2d, px + 2, py + 2, pw, ph);

        // Gradient fill with player color
        drawPieceBody(g2d, shield, px, py, pw, ph, piece.getOwner().getColor());

        // Tiered border based on rank
        drawTierBorder(g2d, shield, piece.getRank(), px, py, pw, ph);

        // Draw rank content - pass style flag to determine icons
        Rank rank = piece.getRank();
        if (rank == Rank.FLAG) {
            drawFlagIcon(g2d, px + pw / 2, py + ph / 2, Math.min(pw, ph) / 2, usePhilippineStyle);
        } else if (rank == Rank.SPY) {
            drawDaggerIcon(g2d, px + pw / 2, py + ph / 2, Math.min(pw, ph) / 2);
        } else {
            drawRankContent(g2d, rank, piece.getOwner(), px, py, pw, ph, usePhilippineStyle);
        }
    }

    public void renderPieceFaceUp(Graphics2D g2d, Piece piece, int x, int y, int size) {
        renderPieceFaceUp(g2d, piece, x, y, size, piece.getOwner() == Player.PLAYER_ONE);
    }

    // -- Escutcheon (heraldic shield) shape --

    private Shape createEscutcheon(int x, int y, int w, int h) {
        int cx = x + w / 2;
        Path2D path = new Path2D.Double();
        path.moveTo(x, y);
        path.lineTo(x + w, y);
        path.lineTo(x + w, y + h * 0.60);
        path.quadTo(cx + w * 0.15, y + h * 0.75, cx, y + h);
        path.quadTo(cx - w * 0.15, y + h * 0.75, x, y + h * 0.60);
        path.closePath();
        return path;
    }

    private Shape createEscutcheonInset(int x, int y, int w, int h, int inset) {
        return createEscutcheon(x + inset, y + inset, w - inset * 2, h - inset * 2);
    }

    // -- Shadow --

    private void drawShadow(Graphics2D g2d, int x, int y, int w, int h) {
        Shape shadow = createEscutcheon(x, y, w, h);
        g2d.setColor(new Color(0, 0, 0, 40));
        g2d.fill(shadow);
    }

    // -- Body fill with gradient --

    private void drawPieceBody(Graphics2D g2d, Shape shield, int x, int y, int w, int h, Color baseColor) {
        // Subtle vertical gradient for depth
        GradientPaint gradient = new GradientPaint(
            x, y, lighten(baseColor, 15),
            x, y + h, darken(baseColor, 15)
        );
        g2d.setPaint(gradient);
        g2d.fill(shield);

        // Subtle top highlight
        g2d.setColor(new Color(255, 255, 255, 25));
        g2d.setStroke(new BasicStroke(1));
        Shape topHighlight = createEscutcheonInset(x, y, w, h / 3, 1);
        g2d.draw(topHighlight);
    }

    // -- Tiered borders --

    private void drawTierBorder(Graphics2D g2d, Shape shield, Rank rank, int px, int py, int pw, int ph) {
        int value = rank.getValue();
        if (value >= 10) {
            // ALTO_MANDO: double border with fleurons
            drawFleuronBorder(g2d, shield, px, py, pw, ph);
        } else if (value >= 7) {
            // OFICIAL_SUPERIOR: single border with corner dots
            drawDottedBorder(g2d, shield, px, py, pw, ph);
        } else {
            // All others: simple gold border
            drawSimpleBorder(g2d, shield);
        }
    }

    private void drawFleuronBorder(Graphics2D g2d, Shape shield, int px, int py, int pw, int ph) {
        // Outer gold border
        g2d.setColor(GameColors.ORO_VIEJO);
        g2d.setStroke(new BasicStroke(2.5f));
        g2d.draw(shield);

        // Inner border
        Shape inner = createEscutcheonInset(px, py, pw, ph, 3);
        g2d.setColor(GameColors.ORO_VIEJO.darker());
        g2d.setStroke(new BasicStroke(0.8f));
        g2d.draw(inner);

        // Corner fleurons -- small ornamental curves at top corners
        int fleuronSize = pw / 6;
        g2d.setColor(GameColors.ORO_VIEJO);
        g2d.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // Top-left
        g2d.drawArc(px + 3, py + 3, fleuronSize, fleuronSize, 0, 90);
        // Top-right
        g2d.drawArc(px + pw - fleuronSize - 3, py + 3, fleuronSize, fleuronSize, 90, 90);
    }

    private void drawDottedBorder(Graphics2D g2d, Shape shield, int px, int py, int pw, int ph) {
        // Single gold border
        g2d.setColor(GameColors.ORO_VIEJO);
        g2d.setStroke(new BasicStroke(1.8f));
        g2d.draw(shield);

        // Corner accent dots
        g2d.setColor(GameColors.ORO_VIEJO);
        int dotR = 2;
        g2d.fillOval(px + 4, py + 4, dotR, dotR);
        g2d.fillOval(px + pw - 4 - dotR, py + 4, dotR, dotR);
    }

    private void drawSimpleBorder(Graphics2D g2d, Shape shield) {
        g2d.setColor(GameColors.ORO_VIEJO);
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.draw(shield);
    }

    // -- Rank content dispatch --

    private void drawRankContent(Graphics2D g2d, Rank rank, Player owner, int px, int py, int pw, int ph, boolean usePhilippineStyle) {
        int centerX = px + pw / 2;
        int insigniaSize = pw / 5;
        int value = rank.getValue();

        boolean isPhilippineStyle = usePhilippineStyle;

        // Draw insignia based on rank tier and style
        if (value >= 10) {
            // ALTO_MANDO: Stars (Philippine) or Burgundian crosses (Spanish)
            if (isPhilippineStyle) {
                int starCount = getStarCountForGeneral(rank);
                drawPhilippineStarRow(g2d, centerX, py + ph / 3, starCount, insigniaSize);
            } else {
                int crossCount = getBurgundianCrossCount(rank);
                drawBurgundianCrossRow(g2d, centerX, py + ph / 3, crossCount, insigniaSize);
            }
        } else if (value >= 7) {
            // OFICIAL_SUPERIOR: Asterisks (Philippine) or Chevrons (Spanish)
            if (isPhilippineStyle) {
                drawPhilippineOfficerSymbols(g2d, rank, centerX, py + ph / 3, insigniaSize);
            } else {
                int chevronCount = getChevronCount(rank);
                drawChevrons(g2d, centerX, py + ph / 3, chevronCount, insigniaSize);
            }
        } else if (value >= 3) {
            // OFICIALES_JUNIOR: Triangles (Philippine) or Chevrons (Spanish)
            if (isPhilippineStyle) {
                drawPhilippineJuniorOfficerSymbols(g2d, rank, centerX, py + ph / 3, insigniaSize);
            } else {
                int chevronCount = getChevronCount(rank);
                drawChevrons(g2d, centerX, py + ph / 3, chevronCount, insigniaSize);
            }
        } else {
            // TROPA: Chevron bars (Philippine) or single chevron/pica (Spanish)
            if (isPhilippineStyle) {
                drawPhilippineEnlistedSymbols(g2d, rank, centerX, py + ph / 3, insigniaSize);
            } else {
                if (rank == Rank.SERGEANT) {
                    drawThreeChevrons(g2d, centerX, py + ph / 3, insigniaSize);
                } else if (rank == Rank.PRIVATE) {
                    drawPica(g2d, centerX, py + ph / 3, insigniaSize);
                }
            }
        }

        // Draw rank abbreviation below insignia
        drawRankAbbreviation(g2d, rank, owner, centerX, py + (int)(ph * 0.75), insigniaSize, usePhilippineStyle);
    }

    // -- Philippine Style Insignia --

    private int getStarCountForGeneral(Rank rank) {
        return switch (rank) {
            case GENERAL_OF_ARMY -> 5;
            case GENERAL -> 4;
            case LIEUTENANT_GENERAL -> 3;
            case MAJOR_GENERAL -> 2;
            case BRIGADIER_GENERAL -> 1;
            default -> 1;
        };
    }

    private void drawPhilippineStarRow(Graphics2D g2d, int centerX, int y, int count, int size) {
        g2d.setColor(new Color(0xFFD700)); // Gold stars
        int spacing = size + 2;
        int startX = centerX - (count - 1) * spacing / 2;
        for (int i = 0; i < count; i++) {
            drawStar(g2d, startX + i * spacing, y, size / 2);
        }
    }

    private void drawStar(Graphics2D g2d, int cx, int cy, int radius) {
        int[] xPoints = new int[10];
        int[] yPoints = new int[10];
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI / 2 + i * Math.PI / 5;
            double r = (i % 2 == 0) ? radius : radius / 2;
            xPoints[i] = cx + (int) (r * Math.cos(angle));
            yPoints[i] = cy - (int) (r * Math.sin(angle));
        }
        g2d.fillPolygon(xPoints, yPoints, 10);
    }

    private void drawPhilippineOfficerSymbols(Graphics2D g2d, Rank rank, int centerX, int y, int size) {
        int count = switch (rank) {
            case COLONEL -> 3;
            case LIEUTENANT_COLONEL -> 2;
            case MAJOR -> 1;
            default -> 1;
        };
        drawAsteriskRow(g2d, centerX, y, count, size);
    }

    private void drawAsteriskRow(Graphics2D g2d, int centerX, int y, int count, int size) {
        g2d.setColor(GameColors.ORO_VIEJO);
        int spacing = size + 2;
        int startX = centerX - (count - 1) * spacing / 2;
        for (int i = 0; i < count; i++) {
            drawSixPointedStar(g2d, startX + i * spacing, y, size / 2);
        }
    }

    private void drawSixPointedStar(Graphics2D g2d, int cx, int cy, int radius) {
        int[] xPoints = new int[12];
        int[] yPoints = new int[12];
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI / 2 + i * Math.PI / 6;
            double r = (i % 2 == 0) ? radius : radius * 0.4;
            xPoints[i] = cx + (int) (r * Math.cos(angle));
            yPoints[i] = cy - (int) (r * Math.sin(angle));
        }
        g2d.fillPolygon(xPoints, yPoints, 12);
    }

    private void drawPhilippineJuniorOfficerSymbols(Graphics2D g2d, Rank rank, int centerX, int y, int size) {
        // Triangles for junior officers
        int count = switch (rank) {
            case CAPTAIN -> 3;
            case FIRST_LIEUTENANT -> 2;
            case SECOND_LIEUTENANT -> 1;
            default -> 1;
        };
        int spacing = size + 2;
        int startX = centerX - (count - 1) * spacing / 2;
        g2d.setColor(new Color(0xD4AF37)); // Gold triangles
        for (int i = 0; i < count; i++) {
            drawTriangle(g2d, startX + i * spacing, y, size / 2);
        }
    }

    private void drawTriangle(Graphics2D g2d, int cx, int cy, int size) {
        int[] xPoints = {cx, cx - size, cx + size};
        int[] yPoints = {cy - size, cy + size, cy + size};
        g2d.fillPolygon(xPoints, yPoints, 3);
    }

    private void drawPhilippineEnlistedSymbols(Graphics2D g2d, Rank rank, int centerX, int y, int size) {
        g2d.setColor(GameColors.ORO_VIEJO);
        int count = (rank == Rank.SERGEANT) ? 2 : 1;
        int spacing = size + 4;
        int startX = centerX - (count - 1) * spacing / 2;
        for (int i = 0; i < count; i++) {
            drawChevronBar(g2d, startX + i * spacing, y, size);
        }
    }

    private void drawChevronBar(Graphics2D g2d, int cx, int cy, int size) {
        // Draw a horizontal bar with chevron ends (style)
        int barWidth = size;
        int barHeight = size / 3;
        g2d.fillRect(cx - barWidth / 2, cy - barHeight / 2, barWidth, barHeight);
        // Chevron ends
        int[] leftX = {cx - barWidth / 2 - 3, cx - barWidth / 2, cx - barWidth / 2 - 3};
        int[] leftY = {cy - barHeight, cy, cy + barHeight};
        g2d.fillPolygon(leftX, leftY, 3);
        int[] rightX = {cx + barWidth / 2 + 3, cx + barWidth / 2, cx + barWidth / 2 + 3};
        int[] rightY = {cy - barHeight, cy, cy + barHeight};
        g2d.fillPolygon(rightX, rightY, 3);
    }

    // -- Spanish Style Insignia (existing methods) --

    private int getBurgundianCrossCount(Rank rank) {
        return switch (rank) {
            case GENERAL_OF_ARMY -> 5;
            case GENERAL -> 4;
            case LIEUTENANT_GENERAL -> 3;
            case MAJOR_GENERAL -> 2;
            case BRIGADIER_GENERAL -> 1;
            default -> 1;
        };
    }

    private void drawBurgundianCrossRow(Graphics2D g2d, int centerX, int y, int count, int size) {
        int spacing = size + 2;
        int startX = centerX - (count - 1) * spacing / 2;
        for (int i = 0; i < count; i++) {
            drawBurgundianCross(g2d, startX + i * spacing, y, size / 2);
        }
    }

    private void drawBurgundianCross(Graphics2D g2d, int cx, int cy, int size) {
        g2d.setColor(new Color(0x8B, 0x00, 0x00)); // Carmesi
        g2d.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int arm = size;
        // X shape
        g2d.drawLine(cx - arm, cy - arm, cx + arm, cy + arm);
        g2d.drawLine(cx + arm, cy - arm, cx - arm, cy + arm);
        // Small knots at ends
        g2d.fillOval(cx - arm - 1, cy - arm - 1, 3, 3);
        g2d.fillOval(cx + arm - 1, cy - arm - 1, 3, 3);
        g2d.fillOval(cx - arm - 1, cy + arm - 1, 3, 3);
        g2d.fillOval(cx + arm - 1, cy + arm - 1, 3, 3);
    }

    private int getChevronCount(Rank rank) {
        return switch (rank) {
            case COLONEL -> 3;
            case LIEUTENANT_COLONEL -> 2;
            case MAJOR -> 1;
            case CAPTAIN, FIRST_LIEUTENANT, SECOND_LIEUTENANT -> 1;
            default -> 1;
        };
    }

    private void drawChevrons(Graphics2D g2d, int cx, int baseY, int count, int size) {
        g2d.setColor(GameColors.BRASS_MID);
        int chevronHeight = size / 2;
        for (int i = 0; i < count; i++) {
            int y = baseY - i * (chevronHeight + 2);
            // Chevron shape (V)
            int[] xPoints = {cx - size, cx, cx + size};
            int[] yPoints = {y - chevronHeight, y, y - chevronHeight};
            g2d.drawPolyline(xPoints, yPoints, 3);
        }
    }

    private void drawThreeChevrons(Graphics2D g2d, int cx, int y, int size) {
        drawChevrons(g2d, cx, y, 3, size);
    }

    // -- Rank abbreviation --

    private void drawRankAbbreviation(Graphics2D g2d, Rank rank, Player owner, int cx, int y, int size, boolean usePhilippineStyle) {
        g2d.setColor(GameColors.TEXT_PRIMARY);
        g2d.setFont(GameFonts.pieceLabel());
        FontMetrics fm = g2d.getFontMetrics();
        String abbr = usePhilippineStyle ? getPhilippineAbbreviation(rank) : rank.getSymbol();
        int x = cx - fm.stringWidth(abbr) / 2;
        g2d.drawString(abbr, x, y);
    }

    private boolean isPhilippineAbbreviation(Player owner) {
        return owner == Player.PLAYER_ONE;
    }

    private String getPhilippineAbbreviation(Rank rank) {
        return switch (rank) {
            case GENERAL_OF_ARMY -> "5*";
            case GENERAL -> "4*";
            case LIEUTENANT_GENERAL -> "3*";
            case MAJOR_GENERAL -> "2*";
            case BRIGADIER_GENERAL -> "1*";
            case COLONEL -> "COL";
            case LIEUTENANT_COLONEL -> "LTC";
            case MAJOR -> "MAJ";
            case CAPTAIN -> "CPT";
            case FIRST_LIEUTENANT -> "1LT";
            case SECOND_LIEUTENANT -> "2LT";
            case SERGEANT -> "SGT";
            case PRIVATE -> "PVT";
            case FLAG -> "FLG";
            case SPY -> "SPY";
        };
    }

    // -- Pica (pilum/spear for Private) --

    private void drawPica(Graphics2D g2d, int cx, int cy, int size) {
        g2d.setColor(new Color(0x80, 0x68, 0x78)); // aged bronze
        int shaftLen = size * 3 / 4;
        // Shaft
        g2d.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2d.drawLine(cx, cy - shaftLen / 2, cx, cy + shaftLen / 2);
        // Spearhead
        int headW = size / 5;
        int headH = size / 4;
        int[] xp = {cx, cx - headW, cx, cx + headW};
        int[] yp = {cy - shaftLen / 2 - headH, cy - shaftLen / 2, cy - shaftLen / 2 + 3, cy - shaftLen / 2};
        g2d.fillPolygon(xp, yp, 4);
    }

    // -- Dagger (Spy icon) --

    private void drawDaggerIcon(Graphics2D g2d, int cx, int cy, int size) {
        int bladeLen = size * 2 / 3;
        int bladeW = Math.max(size / 7, 2);

        // Blade (silver)
        g2d.setColor(new Color(0xD0, 0xD0, 0xD8));
        int[] blade = {cx, cx - bladeW / 2, cx, cx + bladeW / 2};
        int[] bladeY = {cy - bladeLen / 2, cy + bladeLen / 4, cy + bladeLen / 2, cy + bladeLen / 4};
        g2d.fillPolygon(blade, bladeY, 4);

        // Guard (gold)
        g2d.setColor(GameColors.ORO_VIEJO);
        g2d.fillRect(cx - size / 4, cy + bladeLen / 2 - 1, size / 2, 3);

        // Grip (dark wood)
        g2d.setColor(new Color(0x4A, 0x2A, 0x0A));
        g2d.fillRect(cx - bladeW / 2 - 1, cy + bladeLen / 2 + 2, bladeW + 2, size / 4);

        // Rank abbreviation
        g2d.setColor(GameColors.TEXT_PRIMARY);
        g2d.setFont(GameFonts.pieceLabel());
        FontMetrics fm = g2d.getFontMetrics();
        String abbr = "SPY";
        int abbrX = cx - fm.stringWidth(abbr) / 2;
        int abbrY = cy + size - 2;
        g2d.drawString(abbr, abbrX, abbrY);
    }

    // -- Bandera (Colonial flag icon) --

    private void drawBanderaIcon(Graphics2D g2d, int cx, int cy, int size) {
        // Pole (dark mahogany)
        g2d.setColor(new Color(0x4A, 0x2A, 0x0A));
        g2d.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2d.drawLine(cx - size / 3, cy + size / 2, cx - size / 3, cy - size / 3);

        // White field
        g2d.setColor(new Color(0xF5, 0xF0, 0xE0));
        g2d.fillRect(cx - size / 3, cy - size / 3, size * 2 / 3, size / 2);

        // Red Burgundian cross on the flag
        g2d.setColor(GameColors.BORGONA);
        g2d.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int fs = size / 5;
        int fcx = cx + size / 6;
        int fcy = cy - size / 10;
        g2d.drawLine(fcx - fs, fcy - fs, fcx + fs, fcy + fs);
        g2d.drawLine(fcx + fs, fcy - fs, fcx - fs, fcy + fs);

        // Rank abbreviation
        g2d.setColor(GameColors.TEXT_PRIMARY);
        g2d.setFont(GameFonts.pieceLabel());
        FontMetrics fm = g2d.getFontMetrics();
        String abbr = "FLAG";
        int abbrX = cx - fm.stringWidth(abbr) / 2;
        int abbrY = cy + size;
        g2d.drawString(abbr, abbrX, abbrY);
    }

    // -- Piece back: wax seal motif --

    public void renderPieceBack(Graphics2D g2d, Player owner, int x, int y, int size) {
        renderPieceBack(g2d, owner, x, y, size, null);
    }

    public void renderPieceBack(Graphics2D g2d, Player owner, int x, int y, int size, Color overrideSealColor) {
        int margin = Constants.PIECE_MARGIN;
        int pw = size - margin * 2;
        int ph = size - margin * 2;
        int px = x + margin;
        int py = y + margin;
        int cx = px + pw / 2;
        int cy = py + ph / 2;

        // Shadow
        drawShadow(g2d, px + 2, py + 2, pw, ph);

        // Shield body -- dark
        Shape shield = createEscutcheon(px, py, pw, ph);
        g2d.setColor(new Color(0x2A, 0x1A, 0x0E));
        g2d.fill(shield);

        // Simple gold border
        g2d.setColor(GameColors.ORO_VIEJO.darker());
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.draw(shield);

        // Wax seal circle
        int sealSize = Math.min(pw, ph) / 2;
        Color sealColor = overrideSealColor != null
            ? new Color(overrideSealColor.getRed(), overrideSealColor.getGreen(), overrideSealColor.getBlue(), 180)
            : (owner == Player.PLAYER_ONE
                ? new Color(0x0D, 0x1B, 0x4C, 180)
                : new Color(0x8B, 0x00, 0x00, 180));
        g2d.setColor(sealColor);
        g2d.fillOval(cx - sealSize / 2, cy - sealSize / 2, sealSize, sealSize);

        // Seal rim
        g2d.setColor(sealColor.brighter());
        g2d.setStroke(new BasicStroke(1f));
        g2d.drawOval(cx - sealSize / 2, cy - sealSize / 2, sealSize, sealSize);

        // Cross imprint on seal
        g2d.setColor(new Color(0, 0, 0, 90));
        g2d.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int arm = sealSize / 4;
        g2d.drawLine(cx, cy - arm, cx, cy + arm);
        g2d.drawLine(cx - arm, cy, cx + arm, cy);
    }

    // -- Selection & move highlights --

    public void renderSelectedHighlight(Graphics2D g2d, int x, int y, int size) {
        int cx = x + size / 2;
        int cy = y + size / 2;

        // Soft outer glow
        for (int i = 2; i >= 0; i--) {
            int radius = size / 2 + i * 5;
            int alpha = 50 - i * 15;
            g2d.setColor(new Color(255, 200, 50, alpha));
            g2d.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
        }
    }

    public void renderLegalMoveDot(Graphics2D g2d, int x, int y, int size) {
        int cx = x + size / 2;
        int cy = y + size / 2;
        int dotSize = size / 6;

        // Soft glow
        g2d.setColor(new Color(255, 200, 50, 60));
        g2d.fillOval(cx - dotSize, cy - dotSize, dotSize * 2, dotSize * 2);

        // Solid center
        g2d.setColor(new Color(255, 200, 50));
        g2d.fillOval(cx - dotSize / 2, cy - dotSize / 2, dotSize, dotSize);
    }

    // -- Color utilities --

    private Color lighten(Color c, int amount) {
        return new Color(
            Math.min(255, c.getRed() + amount),
            Math.min(255, c.getGreen() + amount),
            Math.min(255, c.getBlue() + amount)
        );
    }

    private Color darken(Color c, int amount) {
        return new Color(
            Math.max(0, c.getRed() - amount),
            Math.max(0, c.getGreen() - amount),
            Math.max(0, c.getBlue() - amount)
        );
    }

    private void drawFlagIcon(Graphics2D g2d, int cx, int cy, int size, boolean isPhilippineStyle) {
        if (isPhilippineStyle) {
            drawPhilippineFlagIcon(g2d, cx, cy, size);
        } else {
            drawBanderaIcon(g2d, cx, cy, size);
        }
    }

    // -- Philippine flag icon --

    private void drawPhilippineFlagIcon(Graphics2D g2d, int cx, int cy, int size) {
        // Pole (dark mahogany)
        g2d.setColor(new Color(0x4A, 0x2A, 0x0A));
        g2d.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2d.drawLine(cx - size / 3, cy + size / 2, cx - size / 3, cy - size / 3);

        // Blue stripe (top half)
        int flagX = cx - size / 3 + 2;
        int flagW = size * 2 / 3 - 2;
        int flagH = size / 2;
        int flagY = cy - size / 3;
        g2d.setColor(new Color(0x00, 0x38, 0x96));
        g2d.fillRect(flagX, flagY, flagW, flagH / 2);

        // Red stripe (bottom half)
        g2d.setColor(new Color(0xCE, 0x11, 0x20));
        g2d.fillRect(flagX, flagY + flagH / 2, flagW, flagH / 2);

        // White triangle on hoist side
        int triX = flagX;
        int triMidY = flagY + flagH / 2;
        int triEndX = flagX + flagW / 3;
        g2d.setColor(Color.WHITE);
        int[] triXp = {triX, triEndX, triX};
        int[] triYp = {flagY, triMidY, flagY + flagH};
        g2d.fillPolygon(triXp, triYp, 3);

        // Golden sun in triangle
        int sunCx = flagX + flagW / 6;
        int sunCy = triMidY;
        int sunR = size / 10;
        g2d.setColor(new Color(0xFF, 0xD7, 0x00));
        g2d.fillOval(sunCx - sunR, sunCy - sunR, sunR * 2, sunR * 2);

        // Sun rays
        g2d.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            int rayStart = sunR + 1;
            int rayLen = size / 7;
            int rx1 = sunCx + (int)(rayStart * Math.cos(angle));
            int ry1 = sunCy + (int)(rayStart * Math.sin(angle));
            int rx2 = sunCx + (int)((rayStart + rayLen) * Math.cos(angle));
            int ry2 = sunCy + (int)((rayStart + rayLen) * Math.sin(angle));
            g2d.drawLine(rx1, ry1, rx2, ry2);
        }

        // Small stars at triangle corners
        g2d.setColor(new Color(0xFF, 0xD7, 0x00));
        int starR = size / 14;
        drawSmallStar(g2d, flagX + flagW / 8, flagY + flagH / 5, starR);
        drawSmallStar(g2d, flagX + flagW / 8, flagY + flagH - flagH / 5, starR);
        drawSmallStar(g2d, triEndX - flagW / 12, triMidY, starR);

        // Flag border
        g2d.setColor(new Color(0x4A, 0x2A, 0x0A));
        g2d.setStroke(new BasicStroke(0.8f));
        g2d.drawRect(flagX, flagY, flagW, flagH);

        // Rank abbreviation
        g2d.setColor(GameColors.TEXT_PRIMARY);
        g2d.setFont(GameFonts.pieceLabel());
        FontMetrics fm = g2d.getFontMetrics();
        String abbr = "FLAG";
        int abbrX = cx - fm.stringWidth(abbr) / 2;
        int abbrY = cy + size;
        g2d.drawString(abbr, abbrX, abbrY);
    }

    private void drawSmallStar(Graphics2D g2d, int cx, int cy, int radius) {
        int[] xPoints = new int[10];
        int[] yPoints = new int[10];
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI / 2 + i * Math.PI / 5;
            double r = (i % 2 == 0) ? radius : radius / 2;
            xPoints[i] = cx + (int) (r * Math.cos(angle));
            yPoints[i] = cy - (int) (r * Math.sin(angle));
        }
        g2d.fillPolygon(xPoints, yPoints, 10);
    }

}
