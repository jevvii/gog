package com.gotg.ui.screens;

import com.gotg.audio.AudioManager;
import com.gotg.audio.SoundEffect;
import com.gotg.ai.Difficulty;
import com.gotg.data.Constants;
import com.gotg.data.GameSettings;
import com.gotg.events.GameStateListener;
import com.gotg.game.*;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.ui.animation.AnimationEngine;
import com.gotg.ui.components.BoardPanel;
import com.gotg.ui.components.ModernButton;
import com.gotg.ui.components.PlaybookOverlay;
import com.gotg.ui.components.ChallengeOverlay;
import com.gotg.ui.components.SidePanel;
import com.gotg.ui.theme.GameColors;
import com.gotg.ui.theme.GameFonts;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import com.gotg.game.ChallengeResult;

public class GameScreen extends JPanel implements GameStateListener {
    private GameController controller;
    private AnimationEngine animator;
    private BoardPanel boardPanel;
    private SidePanel sidePanel;
    private PlaybookOverlay playbookOverlay;
    private boolean playbookVisible = false;
    private Runnable onGameOver;
    private Runnable onExitToMenu;
    private javax.swing.Timer aiTimer;
    private ChallengeOverlay challengeOverlay;

    private JPanel pauseOverlay;
    private boolean paused = false;
    private boolean introDifficultyBannerShown = false;

    public GameScreen(GameController controller, AnimationEngine animator, Runnable onGameOver, Runnable onExitToMenu) {
        this.controller = controller;
        this.animator = animator;
        this.onGameOver = onGameOver;
        this.onExitToMenu = onExitToMenu;
        controller.addListener(this);

        setLayout(new BorderLayout());
        setBackground(Constants.UI_PANEL_BG);

        boardPanel = new BoardPanel(controller, animator);
        sidePanel = new SidePanel(controller);

        add(createTopBar(), BorderLayout.NORTH);
        add(boardPanel, BorderLayout.CENTER);
        add(sidePanel, BorderLayout.EAST);

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bottomBar.setBackground(GameColors.BG_MID);
        ModernButton resignBtn = new ModernButton("RESIGN", GameColors.PLAYER_TWO,
            GameColors.PLAYER_TWO_HIGHLIGHT, GameColors.PLAYER_TWO);
        resignBtn.setPreferredSize(new Dimension(100, 30));
        resignBtn.setFont(GameFonts.uiSmall());
        resignBtn.addActionListener(e -> resign());
        bottomBar.add(resignBtn);
        add(bottomBar, BorderLayout.SOUTH);

        aiTimer = new javax.swing.Timer(Constants.AI_DELAY_MIN_MS, e -> executeAITurn());
        aiTimer.setRepeats(false);

        setupKeyBindings();
    }

    private JPanel createTopBar() {
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        topBar.setBackground(GameColors.BG_MID);

        ModernButton playbookBtn = new ModernButton("PLAYBOOK");
        playbookBtn.setPreferredSize(new Dimension(120, 35));
        playbookBtn.setFont(GameFonts.uiRegular());
        playbookBtn.addActionListener(e -> togglePlaybook());
        topBar.add(playbookBtn);

        ModernButton pauseBtn = new ModernButton("PAUSE", GameColors.PLAYER_ONE,
            GameColors.PLAYER_ONE_HIGHLIGHT, GameColors.PLAYER_ONE);
        pauseBtn.setPreferredSize(new Dimension(100, 35));
        pauseBtn.setFont(GameFonts.uiRegular());
        pauseBtn.addActionListener(e -> togglePause());
        topBar.add(pauseBtn);

        return topBar;
    }

    private void setupKeyBindings() {
        InputMap inputMap = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "pause");
        actionMap.put("pause", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                togglePause();
            }
        });
    }

    private void togglePause() {
        paused = !paused;
        if (paused) {
            showPauseMenu();
        } else {
            hidePauseMenu();
        }
    }

    private void resign() {
        if (controller.getCurrentState() == GameState.GAME_OVER) return;
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to resign?",
            "Resign", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            controller.transitionTo(GameState.GAME_OVER);
            controller.notifyGameOver(WinCondition.RESIGNATION,
                controller.getCurrentPlayer().opponent());
        }
    }

    private void showPauseMenu() {
        pauseOverlay = new JPanel(new GridBagLayout());
        pauseOverlay.setBackground(new Color(0, 0, 0, 200));
        pauseOverlay.setOpaque(true);

        JPanel menuPanel = new JPanel();
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setOpaque(false);

        JLabel titleLabel = new JLabel("PAUSED");
        titleLabel.setFont(GameFonts.titleLarge());
        titleLabel.setForeground(GameColors.TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuPanel.add(titleLabel);
        menuPanel.add(Box.createVerticalStrut(30));

        ModernButton resumeBtn = new ModernButton("RESUME");
        resumeBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        resumeBtn.addActionListener(e -> togglePause());
        menuPanel.add(resumeBtn);
        menuPanel.add(Box.createVerticalStrut(15));

        ModernButton exitBtn = new ModernButton("EXIT TO MENU");
        exitBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        exitBtn.addActionListener(e -> {
            hidePauseMenu();
            paused = false;
            onExitToMenu.run();
        });
        menuPanel.add(exitBtn);

        pauseOverlay.add(menuPanel);

        JRootPane rootPane = getRootPane();
        if (rootPane != null) {
            rootPane.setGlassPane(pauseOverlay);
            pauseOverlay.setVisible(true);
        }
    }

    private void hidePauseMenu() {
        if (pauseOverlay != null) {
            JRootPane rootPane = getRootPane();
            if (rootPane != null) {
                rootPane.getGlassPane().setVisible(false);
            }
            pauseOverlay = null;
        }
    }

    private void togglePlaybook() {
        playbookVisible = !playbookVisible;
        if (playbookVisible) {
            playbookOverlay = new PlaybookOverlay(() -> hidePlaybook());
            playbookOverlay.setOpaque(true);
            JRootPane rootPane = getRootPane();
            if (rootPane != null) {
                rootPane.setGlassPane(playbookOverlay);
                playbookOverlay.setVisible(true);
                playbookOverlay.requestFocus();
            }
        } else {
            hidePlaybook();
        }
    }

    private void hidePlaybook() {
        playbookVisible = false;
        if (playbookOverlay != null) {
            JRootPane rootPane = getRootPane();
            if (rootPane != null) {
                rootPane.getGlassPane().setVisible(false);
            }
            playbookOverlay = null;
        }
    }

    private void executeAITurn() {
        if (controller.getCurrentState() == GameState.AI_THINKING) {
            controller.executeAITurn();
        }
    }

    @Override
    public void onStateChanged(GameState oldState, GameState newState) {
        if (newState == GameState.AI_THINKING) {
            int delay = Constants.AI_DELAY_MIN_MS +
                (int)(Math.random() * (Constants.AI_DELAY_MAX_MS - Constants.AI_DELAY_MIN_MS));
            aiTimer.setInitialDelay(delay);
            aiTimer.restart();
        } else if (newState == GameState.SETUP_PHASE) {
            sidePanel.resetLogs();
            introDifficultyBannerShown = false;
        } else if (oldState == GameState.SETUP_PHASE && newState == GameState.PLAYER_TURN && !introDifficultyBannerShown) {
            showDifficultyBannerIntro();
            introDifficultyBannerShown = true;
        }
    }

    @Override public void onBoardChanged() { repaint(); }
    @Override public void onPieceRevealed(java.awt.Point pos, Piece piece) { repaint(); }
    @Override public void onTurnChanged(Player player) {
        if (player == Player.PLAYER_ONE) {
            AudioManager.getInstance().play(SoundEffect.TURN_NOTIFY);
        }
        repaint();
    }

    @Override
    public void onGameOver(WinCondition condition, Player winner) {
        if (winner == Player.PLAYER_ONE) {
            AudioManager.getInstance().play(SoundEffect.VICTORY);
        } else {
            AudioManager.getInstance().play(SoundEffect.DEFEAT);
        }
        AudioManager.getInstance().stopAmbient();
        Timer timer = new Timer(1000, e -> onGameOver.run());
        timer.setRepeats(false);
        timer.start();
    }

    @Override
    public void onMoveMade(java.awt.Point from, java.awt.Point to) {
        AudioManager.getInstance().play(SoundEffect.PIECE_MOVE);
        sidePanel.addMoveLogEntry(formatMove(from, to));
    }

    private String formatMove(java.awt.Point from, java.awt.Point to) {
        char fromCol = (char) ('A' + from.x);
        int fromRow = 8 - from.y;
        char toCol = (char) ('A' + to.x);
        int toRow = 8 - to.y;
        return String.format("%c%d -> %c%d", fromCol, fromRow, toCol, toRow);

    }

    public void showChallengeAnimation(Point position, Piece attacker, Piece defender, ChallengeResult result) {
        boolean revealOpponentRank = GameSettings.getInstance().isRevealOpponentRank();
        ChallengeOverlay overlay = new ChallengeOverlay(
            attacker,
            defender,
            result,
            revealOpponentRank,
            getDifficultyAccentColor(),
            () -> {
            // Animation complete - restore glass pane and resume game flow
            JRootPane rootPane = getRootPane();
            if (rootPane != null) {
                rootPane.getGlassPane().setVisible(false);
            }
            challengeOverlay = null;
            controller.resumeAfterChallenge();
        });
        overlay.setOpaque(true);
        challengeOverlay = overlay;
        JRootPane rootPane = getRootPane();
        if (rootPane != null) {
            rootPane.setGlassPane(overlay);
            overlay.setVisible(true);
            overlay.requestFocus();
        }
    }

    @Override
    public void onChallengeStarted(Point position, Piece attacker, Piece defender, ChallengeResult result) {
        // Play capture sound for the physical piece removal
        AudioManager.getInstance().play(SoundEffect.PIECE_CAPTURE);

        // Play perspective-based challenge reveal sound
        if (result == ChallengeResult.BOTH_ELIMINATED) {
            AudioManager.getInstance().play(SoundEffect.CHALLENGE_DRAW);
        } else if (attacker.getOwner() == Player.PLAYER_ONE) {
            // Player is attacking
            if (result == ChallengeResult.ATTACKER_WINS) {
                AudioManager.getInstance().play(SoundEffect.CHALLENGE_WIN);
            } else {
                AudioManager.getInstance().play(SoundEffect.CHALLENGE_LOSE);
            }
        } else {
            // Player is defending
            if (result == ChallengeResult.DEFENDER_WINS) {
                AudioManager.getInstance().play(SoundEffect.CHALLENGE_WIN);
            } else {
                AudioManager.getInstance().play(SoundEffect.CHALLENGE_LOSE);
            }
        }

        showChallengeAnimation(position, attacker, defender, result);
    }

    private void showDifficultyBannerIntro() {
        Difficulty difficulty = controller.getAIStrategy() != null
            ? controller.getAIStrategy().getDifficulty()
            : Difficulty.CADET;
        String bannerText = switch (difficulty) {
            case CADET -> "CADET";
            case COMMANDER -> "COMMANDER";
            case GENERAL -> "GENERAL";
            case TRAITOR -> "TRAITOR";
        };
        Color accent = getDifficultyAccentColor();
        boardPanel.showCinematicBanner(bannerText, accent);
    }

    private Color getDifficultyAccentColor() {
        Difficulty difficulty = controller.getAIStrategy() != null
            ? controller.getAIStrategy().getDifficulty()
            : Difficulty.CADET;
        return switch (difficulty) {
            case CADET -> GameColors.AZULEJO_BLUE;
            case COMMANDER -> new Color(0xD9, 0x6A, 0x1A);
            case GENERAL -> GameColors.ORO_VIEJO;
            case TRAITOR -> GameColors.CARMESI;
        };
    }
}
