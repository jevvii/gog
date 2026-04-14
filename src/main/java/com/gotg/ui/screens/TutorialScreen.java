package com.gotg.ui.screens;

import com.gotg.pieces.Rank;
import com.gotg.ui.components.ModernButton;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;
import com.gotg.data.Constants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;

public class TutorialScreen extends JPanel {
    private int currentStep = 0;
    private float fadeAlpha = 1.0f;
    private Timer fadeTimer;
    private JPanel illustrationPanel;
    private JLabel narrationLabel;
    private JLabel titleLabel;
    private JLabel stepCounterLabel;
    private JPanel dotsPanel;

    private static final int TOTAL_STEPS = 13;

    private static final String[] STEP_TITLES = {
        "Welcome, Commander",
        "The Battlefield",
        "Setup Phase",
        "Your Arsenal",
        "Rank Hierarchy",
        "Movement",
        "Challenges",
        "The Spy",
        "The Private & Flag",
        "Equal Rank Clashes",
        "Victory Conditions",
        "Strategy Tips",
        "Ready to Play"
    };

    private static final String[] STEP_NARRATIONS = {
        "Welcome to Game of the Generals — Salpakan! This Filipino strategy board game pits two commanders against each other in a battle of wits. Your pieces' ranks are hidden from your opponent, and theirs from you. Deception, memory, and courage are your greatest weapons.",
        "The battlefield is a 9×8 grid. Each player commands 21 pieces placed in their 3-row home territory. The narrow no-man's land between armies is where the fiercest fighting occurs. Position your forces wisely before the battle begins.",
        "Setup is where battles are won. Drag pieces from the inventory into your 3 setup rows. You can drag pieces back out to change your mind, rearrange by dragging on-board pieces, use Randomize for a quick formation, then press Ready once all 21 pieces are placed. Keep your Flag hidden, protect it with layered guards, and avoid obvious patterns.",
        "Each player fields 21 pieces: 1 General of the Army, 1 General, 1 Lt. General, 1 Maj. General, 1 Brig. General, 1 Colonel, 1 Lt. Colonel, 1 Major, 1 Captain, 1 1st Lieutenant, 1 2nd Lieutenant, 1 Sergeant, 6 Privates, 2 Spies, and 1 Flag. Every piece matters.",
        "Rank determines combat outcome. Higher rank defeats lower rank — a General (13) beats a Captain (6). Officers range from Sergeant (3) to General of the Army (14). Below them, Privates (2) serve as Spy-catchers, Spies (0) are the officer-slayers, and the Flag (1) must be protected at all costs.",
        "Pieces move one square orthogonally — up, down, left, or right. No diagonal movement. No jumping over pieces. You cannot move onto a square occupied by your own piece. The Flag cannot move in standard rules — choose its hiding spot carefully during setup.",
        "When you move onto an enemy piece, a challenge is triggered! Both pieces are revealed, and the higher rank wins. The losing piece is removed from the board. Position and timing are everything — sometimes sacrifice is necessary.",
        "The Spy is the most cunning piece on the board. Despite having the lowest rank value (0), it defeats ALL officers (rank 3–14) and can capture the Flag. The Spy is your assassin — deploy it to eliminate high-value targets, but guard it from Privates.",
        "The Private (rank 2) is the Spy's only weakness. When a Private challenges a Spy, the Private wins. This makes Privates your Spy-hunters — keep them ready to counter enemy infiltrators. The Flag (rank 1) can be captured by any piece and cannot move — guard it with your life.",
        "When two pieces of equal rank clash, both are eliminated. A Captain vs. Captain means both pieces are removed. This can be devastating if you lose a key piece, but it can also be used to sacrifice a piece and eliminate a threatening enemy.",
        "There are two paths to victory: capture the enemy's Flag, or march your own Flag to the opponent's back row (their home row). The Flag capture is the most common path — hunt the enemy Flag while protecting your own. A Flag march is rare but glorious.",
        "Protect your Flag with nearby pieces — but not too obviously, or your opponent will know where it is. Use Spies aggressively against officers, but shield them from Privates. Spread your Privates to cover likely Spy approaches. Remember which enemy pieces have been revealed. Sacrifice lower-rank pieces to test enemy positions.",
        "You have studied the rules of war, Commander. Press \"Start New Game\" from the main menu to begin your campaign. May your strategies be sharp and your courage unwavering. Good luck!"
    };

    public TutorialScreen(Runnable onBack) {
        setLayout(new BorderLayout(0, 0));
        setBackground(GameColors.BG_DARKEST);

        add(buildTopBar(onBack), BorderLayout.NORTH);
        add(buildCenterPanel(), BorderLayout.CENTER);
        add(buildBottomPanel(onBack), BorderLayout.SOUTH);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateStep();
            }
        });

        setupFadeTimer();
    }

    // ── Top bar ──────────────────────────────────────────────────

    private JPanel buildTopBar(Runnable onBack) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(GameColors.BG_DARK);
        bar.setBorder(new EmptyBorder(8, 15, 8, 15));

        ModernButton backBtn = new ModernButton("✠  MENU", GameColors.BG_MID, GameColors.BG_LIGHT, GameColors.BG_DARKEST);
        backBtn.setPreferredSize(new Dimension(110, 32));
        backBtn.setFont(GameFonts.uiSmall());
        backBtn.setForeground(GameColors.TEXT_PRIMARY);
        backBtn.addActionListener(e -> onBack.run());
        bar.add(backBtn, BorderLayout.WEST);

        stepCounterLabel = new JLabel(stepCounterText());
        stepCounterLabel.setFont(GameFonts.uiSmall());
        stepCounterLabel.setForeground(GameColors.TEXT_MUTED);
        stepCounterLabel.setHorizontalAlignment(SwingConstants.CENTER);
        bar.add(stepCounterLabel, BorderLayout.CENTER);

        return bar;
    }

    // ── Center panel (illustration) ─────────────────────────────

    private JPanel buildCenterPanel() {
        illustrationPanel = new JPanel(true) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                drawIllustration(g2d, getWidth(), getHeight());
                g2d.dispose();
            }
        };
        illustrationPanel.setBackground(GameColors.BG_DARKEST);
        illustrationPanel.setPreferredSize(new Dimension(800, 420));
        return illustrationPanel;
    }

    // ── Bottom panel (title + narration + nav) ───────────────────

    private JPanel buildBottomPanel(Runnable onBack) {
        JPanel bottom = new JPanel(new BorderLayout(0, 0));
        bottom.setBackground(GameColors.BG_DARKEST);
        bottom.setBorder(new EmptyBorder(0, 20, 12, 20));

        // Title
        titleLabel = new JLabel(STEP_TITLES[0], SwingConstants.CENTER);
        titleLabel.setFont(GameFonts.titleMedium());
        titleLabel.setForeground(GameColors.ORO_BRILLANTE);
        titleLabel.setBorder(new EmptyBorder(6, 0, 4, 0));
        bottom.add(titleLabel, BorderLayout.NORTH);

        // Parchment narration
        JPanel narrationPanel = new JPanel(new BorderLayout());
        narrationPanel.setBackground(GameColors.PARCHMENT);
        narrationPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(GameColors.ORO_VIEJO, 2),
            new EmptyBorder(12, 18, 12, 18)
        ));

        narrationLabel = new JLabel(wrapHtml(STEP_NARRATIONS[0]));
        narrationLabel.setFont(GameFonts.bodyRegular());
        narrationLabel.setForeground(new Color(0x2B1A0A));
        narrationPanel.add(narrationLabel, BorderLayout.CENTER);
        bottom.add(narrationPanel, BorderLayout.CENTER);

        // Navigation: prev | dots | next
        JPanel navRow = new JPanel(new BorderLayout());
        navRow.setOpaque(false);
        navRow.setBorder(new EmptyBorder(8, 0, 0, 0));

        ModernButton prevBtn = new ModernButton("◄  PREV");
        prevBtn.setPreferredSize(new Dimension(120, 36));
        prevBtn.setFont(GameFonts.uiRegular());
        prevBtn.addActionListener(e -> navigate(-1));

        ModernButton nextBtn = new ModernButton("NEXT  ►");
        nextBtn.setPreferredSize(new Dimension(120, 36));
        nextBtn.setFont(GameFonts.uiRegular());
        nextBtn.addActionListener(e -> navigate(1));

        dotsPanel = buildDotsPanel();

        navRow.add(prevBtn, BorderLayout.WEST);
        navRow.add(dotsPanel, BorderLayout.CENTER);
        navRow.add(nextBtn, BorderLayout.EAST);
        bottom.add(navRow, BorderLayout.SOUTH);

        return bottom;
    }

    private JPanel buildDotsPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        panel.setOpaque(false);
        for (int i = 0; i < TOTAL_STEPS; i++) {
            JLabel dot = new JLabel("●");
            dot.setFont(GameFonts.uiTiny().deriveFont(Font.BOLD, 11f));
            dot.setForeground(i == 0 ? GameColors.ORO_BRILLANTE : GameColors.TEXT_MUTED);
            panel.add(dot);
        }
        return panel;
    }

    private void updateDots() {
        for (int i = 0; i < dotsPanel.getComponentCount(); i++) {
            JLabel dot = (JLabel) dotsPanel.getComponent(i);
            dot.setForeground(i == currentStep ? GameColors.ORO_BRILLANTE : GameColors.TEXT_MUTED);
        }
    }

    // ── Navigation & fade ────────────────────────────────────────

    private void navigate(int delta) {
        int next = currentStep + delta;
        if (next < 0 || next >= TOTAL_STEPS) return;
        currentStep = next;
        fadeAlpha = 0f;
        illustrationPanel.repaint();
        updateStep();
        fadeTimer.restart();
    }

    private void setupFadeTimer() {
        fadeTimer = new Timer(16, e -> {
            fadeAlpha = Math.min(1.0f, fadeAlpha + 0.06f);
            illustrationPanel.repaint();
            if (fadeAlpha >= 1.0f) fadeTimer.stop();
        });
    }

    private void updateStep() {
        titleLabel.setText(STEP_TITLES[currentStep]);
        narrationLabel.setText(wrapHtml(STEP_NARRATIONS[currentStep]));
        stepCounterLabel.setText(stepCounterText());
        updateDots();
    }

    private String stepCounterText() {
        return "Step " + (currentStep + 1) + " of " + TOTAL_STEPS;
    }

    private String wrapHtml(String text) {
        int textWidth = Math.max(520, getWidth() - 140);
        return "<html><div style='width:" + textWidth + "px; line-height:1.5; margin:0;'>" + text + "</div></html>";
    }

    // ══════════════════════════════════════════════════════════════
    //  ILLUSTRATION ENGINE
    // ══════════════════════════════════════════════════════════════

    private void drawIllustration(Graphics2D g, int w, int h) {
        Composite orig = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fadeAlpha));

        switch (currentStep) {
            case 0  -> drawWelcome(g, w, h);
            case 1  -> drawBattlefield(g, w, h);
            case 2  -> drawSetupPhase(g, w, h);
            case 3  -> drawArsenal(g, w, h);
            case 4  -> drawRankHierarchy(g, w, h);
            case 5  -> drawMovement(g, w, h);
            case 6  -> drawChallenge(g, w, h);
            case 7  -> drawSpyRules(g, w, h);
            case 8  -> drawPrivateAndFlag(g, w, h);
            case 9  -> drawEqualRank(g, w, h);
            case 10 -> drawVictory(g, w, h);
            case 11 -> drawStrategy(g, w, h);
            case 12 -> drawReady(g, w, h);
        }

        g.setComposite(orig);
    }

    // ── Step 0: Welcome ──────────────────────────────────────────

    private void drawWelcome(Graphics2D g, int w, int h) {
        // Decorative double border
        drawParchmentFrame(g, w, h);

        int cx = w / 2, cy = h / 2;

        // Large burgundian cross
        g.setColor(GameColors.BORGONA);
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.CAP_ROUND));
        int arm = 50;
        g.drawLine(cx, cy - arm - 20, cx, cy + arm - 20);
        g.drawLine(cx - arm, cy - 20, cx + arm, cy - 20);

        // Ornamental diamond at intersection
        g.setColor(GameColors.ORO_VIEJO);
        int ds = 10;
        Path2D diamond = new Path2D.Double();
        diamond.moveTo(cx, cy - 20 - ds);
        diamond.lineTo(cx + ds, cy - 20);
        diamond.lineTo(cx, cy - 20 + ds);
        diamond.lineTo(cx - ds, cy - 20);
        diamond.closePath();
        g.fill(diamond);

        // Title text
        g.setColor(GameColors.ORO_BRILLANTE);
        g.setFont(GameFonts.titleHuge());
        FontMetrics fm = g.getFontMetrics();
        String title = "GAME OF THE GENERALS";
        g.drawString(title, cx - fm.stringWidth(title) / 2, cy + 50);

        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.titleSmall());
        fm = g.getFontMetrics();
        String subtitle = "S A L P A K A N";
        g.drawString(subtitle, cx - fm.stringWidth(subtitle) / 2, cy + 80);

        // Decorative line
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(1));
        g.drawLine(cx - 160, cy + 100, cx + 160, cy + 100);

        // Fleurons
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(GameColors.ORO_VIEJO);
        g.drawString("✠", cx - 170, cy + 105);
        g.drawString("✠", cx + 160, cy + 105);

        g.setColor(GameColors.TEXT_MUTED);
        g.setFont(GameFonts.bodyRegular());
        fm = g.getFontMetrics();
        String tagline = "A game of strategy, deception, and courage";
        g.drawString(tagline, cx - fm.stringWidth(tagline) / 2, cy + 135);
    }

    // ── Step 1: Battlefield ──────────────────────────────────────

    private void drawBattlefield(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        int cellSize = 38;
        int cols = 9, rows = 8;
        int boardW = cols * cellSize;
        int boardH = rows * cellSize;
        int ox = (w - boardW) / 2;
        int oy = 20;

        // Draw board squares
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int x = ox + col * cellSize;
                int y = oy + row * cellSize;
                boolean light = (row + col) % 2 == 0;

                // Color territories
                if (row < 3) {
                    g.setColor(light ? new Color(0x3A5090) : new Color(0x2A3A70));
                } else if (row >= 5) {
                    g.setColor(light ? new Color(0x903030) : new Color(0x702020));
                } else {
                    g.setColor(light ? GameColors.WOOD_LIGHT : GameColors.WOOD_MID);
                }
                g.fillRect(x, y, cellSize, cellSize);
                g.setColor(new Color(0, 0, 0, 30));
                g.drawRect(x, y, cellSize, cellSize);
            }
        }

        // Territory boundary lines
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(2));
        int boundaryY1 = oy + 3 * cellSize;
        int boundaryY2 = oy + 5 * cellSize;
        g.drawLine(ox, boundaryY1, ox + boardW, boundaryY1);
        g.drawLine(ox, boundaryY2, ox + boardW, boundaryY2);

        // Labels
        g.setColor(GameColors.TEXT_PRIMARY);
        g.setFont(GameFonts.uiRegular());
        FontMetrics fm = g.getFontMetrics();

        String blueLabel = "YOUR TERRITORY";
        g.drawString(blueLabel, ox + boardW / 2 - fm.stringWidth(blueLabel) / 2, oy + 3 * cellSize / 2 + 5);

        String redLabel = "ENEMY TERRITORY";
        g.drawString(redLabel, ox + boardW / 2 - fm.stringWidth(redLabel) / 2, oy + 5 * cellSize + (3 * cellSize) / 2 + 5);

        String midLabel = "NO-MAN'S LAND";
        g.setColor(GameColors.TEXT_SECONDARY);
        g.drawString(midLabel, ox + boardW / 2 - fm.stringWidth(midLabel) / 2, oy + 3 * cellSize + cellSize + 10);

        // Column/row labels
        g.setColor(GameColors.TEXT_MUTED);
        g.setFont(GameFonts.coordinateFont());
        for (int col = 0; col < cols; col++) {
            String label = String.valueOf((char) ('A' + col));
            g.drawString(label, ox + col * cellSize + cellSize / 2 - 4, oy + boardH + 16);
        }
        for (int row = 0; row < rows; row++) {
            g.drawString(String.valueOf(row + 1), ox - 16, oy + row * cellSize + cellSize / 2 + 4);
        }

        // Dimensions annotation
        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.uiSmall());
        String dim = "9 columns × 8 rows  •  21 pieces per side  •  3 setup rows each";
        fm = g.getFontMetrics();
        g.drawString(dim, w / 2 - fm.stringWidth(dim) / 2, oy + boardH + 38);
    }

    // ── Step 2: Setup Phase ──────────────────────────────────────

    private void drawSetupPhase(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        int cell = 36;
        int cols = 9;
        int setupRows = 3;
        int boardW = cols * cell;
        int boardH = setupRows * cell;
        int ox = 52;
        int oy = 58;

        g.setColor(GameColors.ORO_BRILLANTE);
        g.setFont(GameFonts.bodyLarge());
        FontMetrics fm = g.getFontMetrics();
        String title = "SETUP ZONE (YOUR BACK 3 ROWS)";
        g.drawString(title, ox + boardW / 2 - fm.stringWidth(title) / 2, oy - 14);

        for (int r = 0; r < setupRows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = ox + c * cell;
                int y = oy + r * cell;
                g.setColor((r + c) % 2 == 0 ? new Color(0x3A5090) : new Color(0x2A3A70));
                g.fillRect(x, y, cell, cell);
                g.setColor(new Color(0, 0, 0, 35));
                g.drawRect(x, y, cell, cell);
            }
        }
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(2f));
        g.drawRect(ox, oy, boardW, boardH);

        int invX = ox + boardW + 34;
        int invY = oy - 4;
        int invW = 250;
        int invH = boardH + 10;
        g.setColor(new Color(0x1A0E02));
        g.fillRoundRect(invX, invY, invW, invH, 10, 10);
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(invX, invY, invW, invH, 10, 10);
        g.setColor(GameColors.ORO_BRILLANTE);
        g.setFont(GameFonts.uiRegular());
        g.drawString("PIECE INVENTORY", invX + 16, invY + 24);
        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.uiSmall());
        g.drawString("Drag from inventory \u2192 drop into setup cells", invX + 16, invY + 46);
        g.drawString("Drag piece out to return it to inventory", invX + 16, invY + 66);
        g.drawString("Drag placed piece to reposition it", invX + 16, invY + 86);
        g.drawString("Counter must read 21 / 21 before READY", invX + 16, invY + 106);

        int btnY = oy + boardH + 24;
        drawSetupButton(g, ox + 40, btnY, 130, 34, "RANDOMIZE", GameColors.BG_LIGHT, GameColors.ORO_BRILLANTE);
        drawSetupButton(g, ox + 190, btnY, 110, 34, "READY", GameColors.ORO_VIEJO, GameColors.BG_DARKEST);

        g.setColor(GameColors.TEXT_MUTED);
        g.setFont(GameFonts.uiSmall());
        String tip = "Setup tip: Hide the Flag behind layered guards, not obvious corners every game.";
        fm = g.getFontMetrics();
        g.drawString(tip, w / 2 - fm.stringWidth(tip) / 2, btnY + 54);
    }

    private void drawSetupButton(Graphics2D g, int x, int y, int w, int h, String label, Color bg, Color fg) {
        g.setColor(bg);
        g.fillRoundRect(x, y, w, h, 8, 8);
        g.setColor(GameColors.ORO_VIEJO.darker());
        g.setStroke(new BasicStroke(1f));
        g.drawRoundRect(x, y, w, h, 8, 8);
        g.setColor(fg);
        g.setFont(GameFonts.uiRegular().deriveFont(Font.BOLD));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(label, x + w / 2 - fm.stringWidth(label) / 2, y + h / 2 + fm.getAscent() / 3);
    }

    // ── Step 3: Arsenal ──────────────────────────────────────────

    private void drawArsenal(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        int cx = w / 2;

        // Categories
        record PieceCategory(String name, String symbol, String count, String desc, Color color) {}
        List<PieceCategory> categories = List.of(
            new PieceCategory("FLAG", "⚑", "×1", "Objective — protect at all costs", GameColors.ORO_VIEJO),
            new PieceCategory("SPY", "🕵", "×2", "Assassin — defeats all officers", new Color(0x8B0000)),
            new PieceCategory("PRIVATE", "PVT", "×6", "Spy-hunter — the only piece that beats Spies", new Color(0x556B2F)),
            new PieceCategory("SERGEANT", "SGT", "×1", "Lowest officer — rank 3", GameColors.WOOD_DARK),
            new PieceCategory("OFFICERS", "★", "×11", "2LT through GoA — rank 4–14", GameColors.PLAYER_ONE)
        );

        int startY = 30;
        int cardH = 52;
        int cardW = 360;
        int gap = 10;

        for (int i = 0; i < categories.size(); i++) {
            PieceCategory cat = categories.get(i);
            int y = startY + i * (cardH + gap);
            int x = cx - cardW / 2;

            // Card background
            g.setColor(new Color(0x1A0E02));
            g.fillRoundRect(x, y, cardW, cardH, 8, 8);

            // Left accent bar
            g.setColor(cat.color);
            g.fillRoundRect(x, y, 6, cardH, 4, 4);
            g.fillRect(x + 3, y, 3, cardH);

            // Symbol
            g.setColor(cat.color);
            g.setFont(new Font("SansSerif", Font.BOLD, 22));
            g.drawString(cat.symbol, x + 16, y + 34);

            // Name + count
            g.setColor(GameColors.ORO_BRILLANTE);
            g.setFont(GameFonts.uiRegular());
            g.drawString(cat.name, x + 52, y + 20);

            g.setColor(GameColors.TEXT_SECONDARY);
            g.setFont(GameFonts.uiSmall());
            g.drawString(cat.count, x + 52, y + 38);

            // Description
            g.setColor(GameColors.TEXT_MUTED);
            g.setFont(GameFonts.uiSmall());
            g.drawString(cat.desc, x + 120, y + 30);

            // Border
            g.setColor(GameColors.BG_LIGHT);
            g.setStroke(new BasicStroke(1));
            g.drawRoundRect(x, y, cardW, cardH, 8, 8);
        }

        // Total
        g.setColor(GameColors.ORO_BRILLANTE);
        g.setFont(GameFonts.bodyLarge());
        FontMetrics fm = g.getFontMetrics();
        String total = "Total: 21 pieces per player";
        g.drawString(total, cx - fm.stringWidth(total) / 2, startY + categories.size() * (cardH + gap) + 20);
    }

    // ── Step 3: Rank Hierarchy ───────────────────────────────────

    private void drawRankHierarchy(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        Rank[] ranks = Rank.values();
        // Display in descending order (highest first)
        int startX = 30;
        int startY = 15;
        int rowH = 24;
        int col1W = 40;  // rank value
        int col2W = 60;  // symbol
        int col3W = 160; // name
        int col4W = 50;  // count
        int col5W = 80;  // category

        // Header
        g.setColor(GameColors.ORO_VIEJO);
        g.setFont(GameFonts.uiRegular());
        g.drawString("RANK", startX, startY);
        g.drawString("BADGE", startX + col1W, startY);
        g.drawString("TITLE", startX + col1W + col2W, startY);
        g.drawString("QTY", startX + col1W + col2W + col3W, startY);
        g.drawString("TYPE", startX + col1W + col2W + col3W + col4W, startY);

        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(1));
        g.drawLine(startX, startY + 4, startX + col1W + col2W + col3W + col4W + col5W, startY + 4);

        int y = startY + 18;
        for (int i = ranks.length - 1; i >= 0; i--) {
            Rank rank = ranks[i];
            boolean isSpecial = rank == Rank.SPY || rank == Rank.FLAG || rank == Rank.PRIVATE;
            boolean isSpyOrFlag = rank == Rank.SPY || rank == Rank.FLAG;

            // Highlight special ranks
            if (isSpyOrFlag) {
                g.setColor(new Color(197, 160, 40, 30));
                g.fillRect(startX - 4, y - 12, col1W + col2W + col3W + col4W + col5W + 8, rowH);
            } else if (rank == Rank.PRIVATE) {
                g.setColor(new Color(85, 107, 47, 30));
                g.fillRect(startX - 4, y - 12, col1W + col2W + col3W + col4W + col5W + 8, rowH);
            }

            Color rowColor = isSpecial ? GameColors.ORO_BRILLANTE : GameColors.TEXT_PRIMARY;
            g.setColor(rowColor);

            g.setFont(isSpecial ? GameFonts.uiRegular() : GameFonts.uiSmall());
            g.drawString(String.valueOf(rank.getValue()), startX + 8, y);
            g.drawString(rank.getBadge(), startX + col1W, y);
            g.drawString(rank.name().replace("_", " "), startX + col1W + col2W, y);
            g.drawString("×" + rank.getCount(), startX + col1W + col2W + col3W, y);

            String type = rank.isOfficer() ? "Officer" : (rank == Rank.FLAG ? "Objective" : (rank == Rank.SPY ? "Assassin" : "Soldier"));
            g.setColor(GameColors.TEXT_MUTED);
            g.setFont(GameFonts.uiTiny());
            g.drawString(type, startX + col1W + col2W + col3W + col4W, y);

            y += rowH;
        }

        // Key insight annotation
        y += 10;
        g.setColor(GameColors.ORO_VIEJO);
        g.setFont(GameFonts.uiSmall());
        FontMetrics fm = g.getFontMetrics();
        String note = "★ Higher rank defeats lower rank  •  Spy (0) beats officers  •  Private (2) beats Spy";
        g.drawString(note, w / 2 - fm.stringWidth(note) / 2, y);
    }

    // ── Step 4: Movement ─────────────────────────────────────────

    private void drawMovement(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        int cellSize = 60;
        int gridCols = 5, gridRows = 5;
        int gw = gridCols * cellSize, gh = gridRows * cellSize;
        int ox = (w - gw) / 2 - 40;
        int oy = 30;

        // Draw grid
        for (int row = 0; row < gridRows; row++) {
            for (int col = 0; col < gridCols; col++) {
                int x = ox + col * cellSize;
                int y = oy + row * cellSize;
                g.setColor((row + col) % 2 == 0 ? GameColors.WOOD_LIGHT : GameColors.WOOD_MID);
                g.fillRect(x, y, cellSize, cellSize);
                g.setColor(new Color(0, 0, 0, 40));
                g.drawRect(x, y, cellSize, cellSize);
            }
        }

        // Center piece (the selected piece)
        int pieceRow = 2, pieceCol = 2;
        int px = ox + pieceCol * cellSize + cellSize / 2;
        int py = oy + pieceRow * cellSize + cellSize / 2;

        // Highlight valid moves
        Color moveHighlight = new Color(144, 238, 144, 100);
        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] d : dirs) {
            int mr = pieceRow + d[0], mc = pieceCol + d[1];
            if (mr >= 0 && mr < gridRows && mc >= 0 && mc < gridCols) {
                g.setColor(moveHighlight);
                g.fillRect(ox + mc * cellSize, oy + mr * cellSize, cellSize, cellSize);
            }
        }

        // Draw arrows for each direction
        g.setColor(Constants.HIGHLIGHT_GOLD);
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.CAP_ROUND));
        int arrowLen = cellSize / 2 - 5;
        for (int[] d : dirs) {
            int tx = px + d[1] * arrowLen;
            int ty = py + d[0] * arrowLen;
            drawArrowHead(g, px, py, tx, ty, 10);
            g.drawLine(px, py, tx, ty);
        }

        // Draw center piece shield
        drawMiniShield(g, px, py, GameColors.PLAYER_ONE, "CPT", true);

        // Legend on the right
        int lx = ox + gw + 20;
        int ly = oy + 30;
        g.setColor(GameColors.TEXT_PRIMARY);
        g.setFont(GameFonts.uiRegular());
        g.drawString("Movement Rules:", lx, ly);
        ly += 25;

        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.uiSmall());
        String[] rules = {
            "• One square per turn",
            "• Orthogonal only (↑↓←→)",
            "• No diagonal movement",
            "• Cannot move onto your",
            "  own pieces",
            "• Flag cannot move"
        };
        for (String rule : rules) {
            g.drawString(rule, lx, ly);
            ly += 18;
        }

        // "No diagonal" illustration
        int nx = ox + pieceCol * cellSize + cellSize / 2;
        int ny = oy + pieceRow * cellSize + cellSize / 2;
        g.setColor(new Color(255, 80, 80, 80));
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.CAP_ROUND));
        // Diagonal crosses (forbidden)
        int diagLen = cellSize / 2 - 15;
        g.drawLine(nx - diagLen, ny - diagLen, nx + diagLen, ny + diagLen);
        g.drawLine(nx + diagLen, ny - diagLen, nx - diagLen, ny + diagLen);

        g.setColor(new Color(255, 80, 80));
        g.setFont(GameFonts.uiTiny());
        g.drawString("✗ NO DIAGONAL", nx + diagLen + 5, ny - diagLen);
    }

    // ── Step 5: Challenge ────────────────────────────────────────

    private void drawChallenge(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        int cy = h / 2;

        // Attacker
        int ax = w / 2 - 120, ay = cy - 40;
        drawMiniShield(g, ax, ay, GameColors.PLAYER_ONE, "GEN", true);

        // VS symbol
        g.setColor(GameColors.ORO_VIEJO);
        g.setFont(GameFonts.titleMedium());
        FontMetrics fm = g.getFontMetrics();
        String vs = "VS";
        g.drawString(vs, w / 2 - fm.stringWidth(vs) / 2, ay + 45);

        // Defender
        int dx = w / 2 + 120, dy = cy - 40;
        drawMiniShield(g, dx, dy, GameColors.PLAYER_TWO, "CPT", true);

        // Arrow showing challenge direction
        g.setColor(Constants.HIGHLIGHT_GOLD);
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.CAP_ROUND));
        drawArrowHead(g, ax + 30, ay, dx - 30, dy, 12);
        g.drawLine(ax + 30, ay, dx - 30, dy);

        // Result box
        int bx = w / 2 - 150, by = cy + 50;
        g.setColor(new Color(0x1A0E02));
        g.fillRoundRect(bx, by, 300, 90, 8, 8);
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(bx, by, 300, 90, 8, 8);

        g.setColor(GameColors.ORO_BRILLANTE);
        g.setFont(GameFonts.bodyLarge());
        fm = g.getFontMetrics();
        String result = "GEN (13) defeats CPT (6)";
        g.drawString(result, w / 2 - fm.stringWidth(result) / 2, by + 30);

        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.uiRegular());
        String rule = "Higher rank wins — the losing piece is removed";
        fm = g.getFontMetrics();
        g.drawString(rule, w / 2 - fm.stringWidth(rule) / 2, by + 55);

        g.setColor(GameColors.TEXT_MUTED);
        g.setFont(GameFonts.uiSmall());
        String note = "Both pieces are revealed during a challenge";
        fm = g.getFontMetrics();
        g.drawString(note, w / 2 - fm.stringWidth(note) / 2, by + 75);
    }

    // ── Step 6: Spy Rules ────────────────────────────────────────

    private void drawSpyRules(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        int cx = w / 2;

        // Spy in center
        g.setColor(GameColors.BORGONA);
        g.setFont(GameFonts.titleMedium());
        FontMetrics fm = g.getFontMetrics();
        String spyTitle = "THE SPY  —  Rank 0";
        g.drawString(spyTitle, cx - fm.stringWidth(spyTitle) / 2, 40);

        // Arrow diagram: Spy defeats officers
        int startY = 70;
        drawMiniShield(g, cx, startY + 30, GameColors.BORGONA, "SPY", true);

        g.setColor(GameColors.ORO_BRILLANTE);
        g.setFont(GameFonts.uiRegular());
        g.drawString("DEFEATS", cx - fm.stringWidth("DEFEATS") / 2, startY + 75);

        // Officer shields
        int officerY = startY + 100;
        String[] officers = {"GoA", "GEN", "LTG", "MG", "BG", "COL", "LTC", "MAJ", "CPT", "1LT", "2LT", "SGT"};
        int shieldSpacing = 58;
        int startX = cx - (officers.length - 1) * shieldSpacing / 2;
        for (int i = 0; i < officers.length; i++) {
            int ox = startX + i * shieldSpacing;
            drawMiniShield(g, ox, officerY, GameColors.PLAYER_TWO, officers[i], true);
        }

        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.uiSmall());
        String spyBeat = "Spy defeats ALL officers (rank 3–14) and the Flag";
        fm = g.getFontMetrics();
        g.drawString(spyBeat, cx - fm.stringWidth(spyBeat) / 2, officerY + 55);

        // But Spy loses to Private
        int privateY = officerY + 90;
        drawMiniShield(g, cx - 70, privateY, new Color(0x556B2F), "PVT", true);
        g.setColor(GameColors.ORO_BRILLANTE);
        g.drawString("DEFEATS", cx, privateY + 5);
        drawMiniShield(g, cx + 70, privateY, GameColors.BORGONA, "SPY", true);

        g.setColor(new Color(255, 80, 80));
        g.setFont(GameFonts.uiRegular());
        String warning = "⚠ The Spy's ONLY weakness is the Private";
        fm = g.getFontMetrics();
        g.drawString(warning, cx - fm.stringWidth(warning) / 2, privateY + 65);

        // Spy vs Spy
        g.setColor(GameColors.TEXT_MUTED);
        g.setFont(GameFonts.uiSmall());
        String spyVsSpy = "Spy vs Spy → Both eliminated";
        fm = g.getFontMetrics();
        g.drawString(spyVsSpy, cx - fm.stringWidth(spyVsSpy) / 2, privateY + 90);
    }

    // ── Step 7: Private & Flag ────────────────────────────────────

    private void drawPrivateAndFlag(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        int cx = w / 2;

        // Private section
        int py = 35;
        g.setColor(new Color(0x556B2F));
        g.setFont(GameFonts.titleSmall());
        FontMetrics fm = g.getFontMetrics();
        String pvtTitle = "THE PRIVATE  —  Rank 2";
        g.drawString(pvtTitle, cx - fm.stringWidth(pvtTitle) / 2, py);

        drawMiniShield(g, cx - 80, py + 50, new Color(0x556B2F), "PVT", true);
        g.setColor(GameColors.ORO_BRILLANTE);
        g.drawString("→ DEFEATS →", cx - 10, py + 55);
        drawMiniShield(g, cx + 80, py + 50, GameColors.BORGONA, "SPY", true);

        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.uiRegular());
        String pvtNote = "The Private is the ONLY piece that can defeat a Spy";
        fm = g.getFontMetrics();
        g.drawString(pvtNote, cx - fm.stringWidth(pvtNote) / 2, py + 95);

        // Divider
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(1));
        g.drawLine(cx - 200, py + 115, cx + 200, py + 115);
        g.drawString("✠", cx - 5, py + 120);

        // Flag section
        int fy = py + 140;
        g.setColor(GameColors.ORO_VIEJO);
        g.setFont(GameFonts.titleSmall());
        String flagTitle = "THE FLAG  —  Rank 1";
        g.drawString(flagTitle, cx - fm.stringWidth(flagTitle) / 2, fy);

        drawMiniShield(g, cx, fy + 50, GameColors.ORO_VIEJO, "FLAG", true);

        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.uiRegular());
        String[] flagRules = {
            "• The Flag can be captured by ANY piece",
            "• The Flag CANNOT move",
            "• Protect your Flag — losing it means defeat!",
            "• The Flag is your most important piece"
        };
        int ly = fy + 90;
        for (String rule : flagRules) {
            fm = g.getFontMetrics();
            g.drawString(rule, cx - fm.stringWidth(rule) / 2, ly);
            ly += 22;
        }
    }

    // ── Step 8: Equal Rank ────────────────────────────────────────

    private void drawEqualRank(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        int cx = w / 2;
        int cy = h / 2 - 40;

        // Two identical pieces
        drawMiniShield(g, cx - 100, cy, GameColors.PLAYER_ONE, "CPT", true);
        drawMiniShield(g, cx + 100, cy, GameColors.PLAYER_TWO, "CPT", true);

        // Collision symbol
        g.setColor(new Color(255, 80, 80));
        g.setFont(new Font("SansSerif", Font.BOLD, 28));
        FontMetrics fm = g.getFontMetrics();
        g.drawString("⚔", cx - fm.stringWidth("⚔") / 2, cy + 10);

        // Result: both eliminated
        int resultY = cy + 80;

        // Explosion X marks
        g.setColor(new Color(255, 80, 80));
        g.setFont(GameFonts.titleMedium());
        String elim = "BOTH ELIMINATED";
        fm = g.getFontMetrics();
        g.drawString(elim, cx - fm.stringWidth(elim) / 2, resultY);

        // Strike-through on both shields
        g.setColor(new Color(255, 80, 80, 180));
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.CAP_ROUND));
        g.drawLine(cx - 120, cy - 25, cx - 80, cy + 25);
        g.drawLine(cx + 80, cy - 25, cx + 120, cy + 25);

        // Explanation
        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.uiRegular());
        String[] notes = {
            "When pieces of equal rank clash, BOTH are removed from the board.",
            "Same rank = mutual destruction — use this tactically!",
            "Example: CPT vs CPT, SPY vs SPY — both pieces eliminated."
        };
        int ny = resultY + 35;
        for (String note : notes) {
            fm = g.getFontMetrics();
            g.drawString(note, cx - fm.stringWidth(note) / 2, ny);
            ny += 22;
        }
    }

    // ── Step 9: Victory Conditions ────────────────────────────────

    private void drawVictory(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        int cx = w / 2;

        // Two victory paths
        // Path 1: Flag Capture
        int leftX = w / 3;
        int topY = 30;

        g.setColor(GameColors.ORO_BRILLANTE);
        g.setFont(GameFonts.bodyLarge());
        FontMetrics fm = g.getFontMetrics();
        String path1 = "PATH TO VICTORY I";
        g.drawString(path1, leftX - fm.stringWidth(path1) / 2, topY);

        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.uiRegular());
        String cap1 = "Capture the Enemy Flag";
        fm = g.getFontMetrics();
        g.drawString(cap1, leftX - fm.stringWidth(cap1) / 2, topY + 28);

        // Mini illustration: piece moving to enemy flag
        drawMiniShield(g, leftX - 40, topY + 70, GameColors.PLAYER_ONE, "GEN", true);
        g.setColor(Constants.HIGHLIGHT_GOLD);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.drawString("→", leftX, topY + 80);
        drawMiniShield(g, leftX + 40, topY + 70, GameColors.PLAYER_TWO, "⚑", true);
        g.setColor(new Color(144, 238, 144));
        g.drawString("✓", leftX + 75, topY + 85);

        // Path 2: Flag March
        int rightX = 2 * w / 3;

        g.setColor(GameColors.ORO_BRILLANTE);
        g.setFont(GameFonts.bodyLarge());
        String path2 = "PATH TO VICTORY II";
        g.drawString(path2, rightX - fm.stringWidth(path2) / 2, topY);

        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.uiRegular());
        String cap2 = "March Your Flag to Enemy Back Row";
        fm = g.getFontMetrics();
        g.drawString(cap2, rightX - fm.stringWidth(cap2) / 2, topY + 28);

        // Mini board showing flag march
        int miniCell = 30;
        int miniRows = 4;
        int miniCols = 3;
        int mox = rightX - (miniCols * miniCell) / 2;
        int moy = topY + 50;
        for (int r = 0; r < miniRows; r++) {
            for (int c = 0; c < miniCols; c++) {
                g.setColor((r + c) % 2 == 0 ? GameColors.WOOD_LIGHT : GameColors.WOOD_MID);
                g.fillRect(mox + c * miniCell, moy + r * miniCell, miniCell, miniCell);
                g.setColor(new Color(0, 0, 0, 30));
                g.drawRect(mox + c * miniCell, moy + r * miniCell, miniCell, miniCell);
            }
        }
        // Enemy back row highlighted
        g.setColor(new Color(144, 238, 144, 60));
        g.fillRect(mox, moy, miniCols * miniCell, miniCell);
        // Flag in second row
        g.setColor(GameColors.ORO_VIEJO);
        g.setFont(GameFonts.uiSmall());
        g.drawString("⚑", mox + miniCell + 8, moy + miniCell * 2 + 18);
        // Arrow pointing up
        g.setColor(Constants.HIGHLIGHT_GOLD);
        g.setStroke(new BasicStroke(2));
        drawArrowHead(g, mox + miniCell + miniCell / 2, moy + miniCell * 2, mox + miniCell + miniCell / 2, moy + miniCell + 5, 8);
        g.drawLine(mox + miniCell + miniCell / 2, moy + miniCell * 2, mox + miniCell + miniCell / 2, moy + miniCell + 5);
        g.setColor(new Color(144, 238, 144));
        g.drawString("★", mox + miniCell, moy + 10);

        // Divider
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(1));
        g.drawLine(cx, topY, cx, topY + 160);

        // Bottom note
        g.setColor(GameColors.TEXT_MUTED);
        g.setFont(GameFonts.uiSmall());
        String[] notes = {
            "Flag Capture is the most common victory — hunt the enemy flag!",
            "Flag March is rare but decisive — your flag must survive the journey.",
            "Both paths require careful planning and strategic sacrifice."
        };
        int ny = topY + 190;
        for (String note : notes) {
            fm = g.getFontMetrics();
            g.drawString(note, cx - fm.stringWidth(note) / 2, ny);
            ny += 20;
        }
    }

    // ── Step 10: Strategy Tips ────────────────────────────────────

    private void drawStrategy(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        record Tip(String icon, String title, String desc) {}

        List<Tip> tips = List.of(
            new Tip("⚑", "Guard Your Flag", "Place it in a corner, surrounded by protectors — but not too obviously."),
            new Tip("🕵", "Deploy Spies Wisely", "Spies can assassinate any officer but die to Privates. Send them after high-value targets."),
            new Tip("✦", "Spread Your Privates", "Privates are Spy-hunters. Position them to intercept enemy Spies before they reach your officers."),
            new Tip("★", "Sacrifice to Scout", "Send a low-rank piece into unknown territory to reveal enemy positions. Information is power."),
            new Tip("◆", "Control the Center", "Pieces in the center have more movement options and can respond to threats faster."),
            new Tip("⚖", "Watch for Equal Trades", "Trading a Captain for their Captain removes both — sometimes worth it, sometimes not.")
        );

        int startY = 25;
        int cardH = 50;
        int cardW = w - 80;
        int gap = 8;

        for (int i = 0; i < tips.size(); i++) {
            Tip tip = tips.get(i);
            int y = startY + i * (cardH + gap);
            int x = 40;

            // Card background
            g.setColor(new Color(0x1A0E02));
            g.fillRoundRect(x, y, cardW, cardH, 6, 6);
            g.setColor(GameColors.BG_LIGHT);
            g.setStroke(new BasicStroke(1));
            g.drawRoundRect(x, y, cardW, cardH, 6, 6);

            // Icon
            g.setColor(GameColors.ORO_BRILLANTE);
            g.setFont(new Font("SansSerif", Font.PLAIN, 22));
            g.drawString(tip.icon, x + 10, y + 32);

            // Title
            g.setColor(GameColors.ORO_VIEJO);
            g.setFont(GameFonts.uiRegular());
            g.drawString(tip.title, x + 42, y + 22);

            // Description
            g.setColor(GameColors.TEXT_SECONDARY);
            g.setFont(GameFonts.uiSmall());
            g.drawString(tip.desc, x + 42, y + 40);
        }
    }

    // ── Step 11: Ready to Play ────────────────────────────────────

    private void drawReady(Graphics2D g, int w, int h) {
        drawParchmentFrame(g, w, h);

        int cx = w / 2, cy = h / 2;

        // Large decorative cross
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.CAP_ROUND));
        int arm = 40;
        g.drawLine(cx, cy - arm, cx, cy + arm);
        g.drawLine(cx - arm, cy, cx + arm, cy);
        // Diagonal arms (Burgundian)
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.CAP_ROUND));
        g.setColor(GameColors.BORGONA);
        g.drawLine(cx - arm + 10, cy - arm + 10, cx + arm - 10, cy + arm - 10);
        g.drawLine(cx + arm - 10, cy - arm + 10, cx - arm + 10, cy + arm - 10);

        g.setColor(GameColors.ORO_BRILLANTE);
        g.setFont(GameFonts.titleLarge());
        FontMetrics fm = g.getFontMetrics();
        String ready = "READY, COMMANDER?";
        g.drawString(ready, cx - fm.stringWidth(ready) / 2, cy + 80);

        g.setColor(GameColors.TEXT_SECONDARY);
        g.setFont(GameFonts.bodyRegular());
        String sub = "Return to the main menu and press \"Start New Game\"";
        fm = g.getFontMetrics();
        g.drawString(sub, cx - fm.stringWidth(sub) / 2, cy + 110);

        // Decorative line
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(1));
        g.drawLine(cx - 180, cy + 130, cx + 180, cy + 130);

        // Tip
        g.setColor(GameColors.TEXT_MUTED);
        g.setFont(GameFonts.uiSmall());
        String tip = "Tip: You can re-read this tutorial anytime from the main menu";
        fm = g.getFontMetrics();
        g.drawString(tip, cx - fm.stringWidth(tip) / 2, cy + 155);
    }

    // ══════════════════════════════════════════════════════════════
    //  DRAWING HELPERS
    // ══════════════════════════════════════════════════════════════

    private void drawParchmentFrame(Graphics2D g, int w, int h) {
        // Subtle vignette/parchment background
        GradientPaint bg = new GradientPaint(0, 0, new Color(0x1E1005), w / 2f, h / 2f, new Color(0x2A1608));
        g.setPaint(bg);
        g.fillRect(0, 0, w, h);

        // Double border
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(8, 8, w - 16, h - 16, 4, 4);
        g.setColor(GameColors.ORO_VIEJO.darker());
        g.setStroke(new BasicStroke(1));
        g.drawRoundRect(12, 12, w - 24, h - 24, 3, 3);

        // Corner fleurons
        int s = 14;
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.CAP_ROUND));
        int m = 14;
        // Top-left
        g.drawArc(m, m, s, s, 0, 90);
        // Top-right
        g.drawArc(w - m - s, m, s, s, 90, 90);
        // Bottom-left
        g.drawArc(m, h - m - s, s, s, 270, 90);
        // Bottom-right
        g.drawArc(w - m - s, h - m - s, s, s, 180, 90);
    }

    private void drawMiniShield(Graphics2D g, int cx, int cy, Color color, String label, boolean faceUp) {
        int sw = 44, sh = 52;
        int sx = cx - sw / 2, sy = cy - sh / 2;

        // Shield shape
        Path2D shield = new Path2D.Double();
        shield.moveTo(sx, sy);
        shield.lineTo(sx + sw, sy);
        shield.lineTo(sx + sw, sy + sh * 0.60);
        shield.quadTo(cx, sy + sh, sx, sy + sh * 0.60);
        shield.closePath();

        // Shadow
        g.setColor(new Color(0, 0, 0, 40));
        g.fill(shield);

        // Gradient body
        GradientPaint gradient = new GradientPaint(sx, sy, lighten(color, 20), sx, sy + sh, darken(color, 20));
        g.setPaint(gradient);
        g.fill(shield);

        // Border
        g.setColor(GameColors.ORO_VIEJO);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(shield);

        // Label
        g.setColor(Color.WHITE);
        g.setFont(GameFonts.pieceLabel());
        FontMetrics fm = g.getFontMetrics();
        g.drawString(label, cx - fm.stringWidth(label) / 2, cy + 4);
    }

    private void drawArrowHead(Graphics2D g, int fromX, int fromY, int toX, int toY, int size) {
        double angle = Math.atan2(toY - fromY, toX - fromX);
        double offset = Math.PI / 6;

        int x1 = (int) (toX - size * Math.cos(angle - offset));
        int y1 = (int) (toY - size * Math.sin(angle - offset));
        int x2 = (int) (toX - size * Math.cos(angle + offset));
        int y2 = (int) (toY - size * Math.sin(angle + offset));

        Polygon arrowHead = new Polygon();
        arrowHead.addPoint(toX, toY);
        arrowHead.addPoint(x1, y1);
        arrowHead.addPoint(x2, y2);
        g.fillPolygon(arrowHead);
    }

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
}
