package com.gotg.ui.components;

import com.gotg.data.Constants;
import com.gotg.game.ChallengeResult;
import com.gotg.game.RulesEngine;
import com.gotg.pieces.Rank;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class PlaybookOverlay extends JPanel {
    private JTabbedPane tabbedPane;
    private Runnable onClose;

    public PlaybookOverlay(Runnable onClose) {
        this.onClose = onClose;
        setLayout(new GridBagLayout());
        setOpaque(true);
        setBackground(new Color(0, 0, 0, 200));

        JPanel contentPanel = new JPanel(new BorderLayout(10, 10));
        contentPanel.setBackground(Constants.UI_PANEL_BG);
        contentPanel.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS, 2));
        contentPanel.setPreferredSize(new Dimension(680, 540));

        // Top bar with title and close button
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Constants.UI_PANEL_BG);
        topBar.setBorder(new EmptyBorder(8, 12, 4, 8));

        JLabel titleLabel = new JLabel("PLAYBOOK");
        titleLabel.setFont(GameFonts.titleMedium());
        titleLabel.setForeground(GameColors.BRASS_LIGHT);
        topBar.add(titleLabel, BorderLayout.WEST);

        JButton closeButton = new JButton("X");
        closeButton.setForeground(GameColors.TEXT_PRIMARY);
        closeButton.setBackground(Constants.UI_PANEL_BG);
        closeButton.setBorder(BorderFactory.createLineBorder(Constants.ACCENT_BRASS));
        closeButton.setFont(GameFonts.uiRegular());
        closeButton.addActionListener(e -> onClose.run());
        topBar.add(closeButton, BorderLayout.EAST);

        contentPanel.add(topBar, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabbedPane.setBackground(Constants.UI_PANEL_BG);
        tabbedPane.setForeground(GameColors.TEXT_PRIMARY);
        tabbedPane.setFont(GameFonts.uiRegular());

        tabbedPane.addTab("Pieces", createHierarchyPanel());
        tabbedPane.addTab("Matchups", createMatchupsPanel());
        tabbedPane.addTab("Rules", createRulesPanel());
        tabbedPane.addTab("Strategy", createStrategyPanel());

        contentPanel.add(tabbedPane, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 0.85; gbc.weighty = 0.85;
        add(contentPanel, gbc);
    }

    // ── Matchups tab: challenge outcome matrix derived from RulesEngine ──

    private JPanel createMatchupsPanel() {
        Rank[] ranks = Rank.values();
        int n = ranks.length;

        // Column headers: row header + one column per defender rank
        String[] colNames = new String[n + 1];
        colNames[0] = "Atk \\ Def";
        for (int c = 0; c < n; c++) {
            colNames[c + 1] = ranks[c].getSymbol();
        }

        // Build data model from RulesEngine
        Object[][] data = new Object[n][n + 1];
        for (int r = 0; r < n; r++) {
            data[r][0] = ranks[r].getSymbol();
            for (int c = 0; c < n; c++) {
                ChallengeResult result = RulesEngine.resolveChallenge(ranks[r], ranks[c]);
                data[r][c + 1] = switch (result) {
                    case ATTACKER_WINS -> "W";
                    case DEFENDER_WINS -> "L";
                    case BOTH_ELIMINATED -> "X";
                };
            }
        }

        DefaultTableModel model = new DefaultTableModel(data, colNames) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };

        JTable table = new JTable(model);
        styleMatchupTable(table, n);

        // Row header wider, data columns narrow
        table.getColumnModel().getColumn(0).setPreferredWidth(72);
        for (int c = 1; c <= n; c++) {
            table.getColumnModel().getColumn(c).setPreferredWidth(36);
        }

        // Legend bar
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 4));
        legend.setBackground(Constants.UI_PANEL_BG);
        legend.add(legendLabel("W", new Color(0x81C784), "Win (attacker wins)"));
        legend.add(legendLabel("L", new Color(0xE57373), "Lose (defender wins)"));
        legend.add(legendLabel("X", new Color(0xFFC107), "Both eliminated"));

        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBackground(Constants.UI_PANEL_BG);
        panel.setBorder(new EmptyBorder(4, 4, 4, 4));
        panel.add(wrapScroll(table), BorderLayout.CENTER);
        panel.add(legend, BorderLayout.SOUTH);
        return panel;
    }

    private JLabel legendLabel(String code, Color color, String desc) {
        JLabel label = new JLabel("<html><b style='color:#"
            + Integer.toHexString(color.getRGB() & 0xFFFFFF) + "'>"
            + code + "</b> = " + desc + "</html>");
        label.setFont(GameFonts.uiSmall());
        label.setForeground(Constants.TEXT_PRIMARY);
        return label;
    }

    private void styleMatchupTable(JTable table, int rankCount) {
        final Color WIN_BG  = new Color(0x2E4A2E);
        final Color LOSE_BG = new Color(0x4A2E2E);
        final Color DRAW_BG = new Color(0x4A4A2E);
        final Color HDR_BG  = new Color(0x3D2817);

        table.setBackground(Constants.UI_PANEL_BG);
        table.setForeground(Constants.TEXT_PRIMARY);
        table.setGridColor(new Color(0x5C3D0A));
        table.setFont(GameFonts.uiRegular());
        table.setRowHeight(24);
        table.getTableHeader().setBackground(Constants.UI_PANEL_BG);
        table.getTableHeader().setForeground(Constants.ACCENT_BRASS);
        table.getTableHeader().setFont(GameFonts.uiSmall());

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, val, sel, foc, row, col);
                setHorizontalAlignment(SwingConstants.CENTER);
                if (col == 0) {
                    // Row header — attacker rank symbol
                    c.setBackground(HDR_BG);
                    c.setForeground(Constants.ACCENT_BRASS);
                    setFont(GameFonts.uiRegular().deriveFont(Font.BOLD));
                } else {
                    String s = val != null ? val.toString() : "";
                    switch (s) {
                        case "W" -> { c.setBackground(WIN_BG);  c.setForeground(new Color(0x81C784)); }
                        case "L" -> { c.setBackground(LOSE_BG); c.setForeground(new Color(0xE57373)); }
                        case "X" -> { c.setBackground(DRAW_BG);  c.setForeground(new Color(0xFFC107)); }
                        default  -> { c.setBackground(Constants.UI_PANEL_BG); c.setForeground(Constants.TEXT_PRIMARY); }
                    }
                    setFont(GameFonts.uiRegular());
                }
                return c;
            }
        };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    // ── Pieces tab ──

    private JScrollPane createHierarchyPanel() {
        String[] columns = {"Val", "Name", "Sym", "Qty", "Special"};
        Object[][] data = new Object[Rank.values().length][5];
        Rank[] ranks = Rank.values();
        for (int i = 0; i < ranks.length; i++) {
            data[i][0] = ranks[i].getValue();
            data[i][1] = ranks[i].name().replace("_", " ");
            data[i][2] = ranks[i].getSymbol();
            data[i][3] = ranks[i].getCount();
            data[i][4] = getSpecialNote(ranks[i]);
        }

        JTable table = new JTable(new DefaultTableModel(data, columns));
        styleTable(table);

        return wrapScroll(table);
    }

    // ── Rules tab ──

    private JScrollPane createRulesPanel() {
        JTextArea rules = new JTextArea();
        rules.setBackground(new Color(0xFFF8E7));
        rules.setForeground(new Color(0x2B1A0A));
        rules.setFont(new Font("Georgia", Font.PLAIN, 13));
        rules.setEditable(false);
        rules.setCaretPosition(0);
        rules.setText("""
            ═══════════════════════════════════
                GAME OF THE GENERALS — Rules
            ═══════════════════════════════════

            OBJECTIVE
            Capture the enemy Flag, march your Flag
            to the opponent's back row, or force
            resignation.

            ───────────────────────────────────
            MOVEMENT
            • Each piece moves 1 square orthogonally
              (up, down, left, right).
            • Cannot move onto your own pieces.
            • Can move onto enemy pieces → challenge.

            ───────────────────────────────────
            CHALLENGE RESOLUTION
            • Higher rank beats lower rank.
            • Equal rank → both eliminated.
            • Spy beats all officers (rank 3-14)
              and the Flag, but loses to Private.
            • Private beats Spy and Flag only.
            • Flag loses to everything.

            ───────────────────────────────────
            WIN CONDITIONS
            • Flag Captured — capture enemy Flag.
            • Flag March — your Flag reaches the
              opponent's back row.
            • Resignation — opponent resigns.
            • No Moves — opponent has no legal
              moves or no pieces remaining.

            ───────────────────────────────────
            TIPS
            • The Spy is your assassin — use it
              against high-value officers.
            • Protect your Flag with Privates;
              they're the only pieces that can
              stop an enemy Spy.
            • Flag march is rare but devastating
              if the path is clear.
            """);

        return wrapScroll(rules);
    }

    // ── Strategy tab ──

    private JPanel createStrategyPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(Constants.UI_PANEL_BG);

        JLabel title = new JLabel("Strategy Guide", SwingConstants.CENTER);
        title.setFont(GameFonts.titleSmall());
        title.setForeground(GameColors.BRASS_LIGHT);
        title.setBorder(new EmptyBorder(8, 0, 8, 0));
        panel.add(title, BorderLayout.NORTH);

        JTextArea tips = new JTextArea();
        tips.setBackground(new Color(0xFFF8E7));
        tips.setForeground(new Color(0x2B1A0A));
        tips.setFont(new Font("Georgia", Font.PLAIN, 13));
        tips.setEditable(false);
        tips.setText("""
            ═══════════════════════════════
              OPENING STRATEGIES
            ═══════════════════════════════

            Fortress Formation
            • Keep your Flag deep in the back
              row, flanked by Privates.
            • Place your Spy where it can
              ambush advancing officers.
            • Best for defensive play.

            Blitz Formation
            • Push high-rank officers forward
              to dominate the center.
            • Keep your Flag on the edge
              where it's harder to reach.
            • Best for aggressive play.

            Mirage Formation
            • Disperse your Flag among
              Privates to confuse the enemy.
            • Use your Spy to bait out the
              enemy Private before striking
              their officers.

            ═══════════════════════════════
              MID-GAME TIPS
            ═══════════════════════════════

            • Probe with low-value pieces
              to reveal enemy ranks.
            • Keep your Spy hidden until you
              identify a high-value target.
            • Don't let the enemy Private
              survive — it's the only piece
              that can stop your Spy.
            • Control the center columns
              (D-F) to restrict enemy movement.

            ═══════════════════════════════
              END-GAME TIPS
            ═══════════════════════════════

            • If the enemy has no Private
              left, your Spy is unstoppable
              against officers.
            • A lone Flag can still march
              to victory if the path is clear.
            • If you're down to few pieces,
              focus on flag march rather
              than challenging.
            """);

        panel.add(wrapScroll(tips), BorderLayout.CENTER);
        return panel;
    }

    // ── Helpers ──

    private String getSpecialNote(Rank rank) {
        return switch (rank) {
            case SPY -> "Beats officers & Flag; loses to PVT";
            case FLAG -> "Loses to all; can move";
            case PRIVATE -> "Beats SPY & Flag only";
            case GENERAL_OF_ARMY -> "Highest officer";
            default -> rank.isOfficer() ? "Officer" : "";
        };
    }

    private void styleTable(JTable table) {
        table.setBackground(Constants.UI_PANEL_BG);
        table.setForeground(Constants.TEXT_PRIMARY);
        table.setGridColor(Constants.ACCENT_BRASS);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.getTableHeader().setBackground(Constants.UI_PANEL_BG);
        table.getTableHeader().setForeground(Constants.ACCENT_BRASS);
        table.setRowHeight(22);
    }

    private JScrollPane wrapScroll(JComponent comp) {
        JScrollPane scroll = new JScrollPane(comp);
        scroll.setBackground(Constants.UI_PANEL_BG);
        scroll.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        return scroll;
    }
}
