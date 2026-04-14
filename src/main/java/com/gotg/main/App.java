package com.gotg.main;

import com.formdev.flatlaf.FlatDarkLaf;
import com.gotg.audio.AudioManager;
import com.gotg.audio.SoundEffect;
import com.gotg.data.Constants;
import com.gotg.events.GameStateListener;
import com.gotg.game.ChallengeResult;
import com.gotg.game.*;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.ui.animation.AnimationEngine;
import com.gotg.ui.screens.*;
import com.gotg.ui.theme.GameFonts;
import javax.swing.*;
import java.awt.*;
import java.util.List;

public class App {
    private static JFrame frame;
    private static GameController controller;
    private static AnimationEngine animator;
    private static JPanel cardPanel;
    private static CardLayout cardLayout;

    private static MainMenuScreen mainMenuScreen;
    private static SetupScreen setupScreen;
    private static GameScreen gameScreen;
    private static TutorialScreen tutorialScreen;
    private static SettingsScreen settingsScreen;

    private static WinCondition lastWinCondition;
    private static Player lastWinner;
    private static long gameStartTimeMs;
    private static int victoryCounter = 0;

    // Game statistics
    private static int moveCount = 0;
    private static int challengeCount = 0;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlatDarkLaf.setup();
            GameFonts.loadFonts();
            AudioManager.getInstance();

            controller = new GameController();
            animator = new AnimationEngine();

            frame = new JFrame("Game of the Generals");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(900, 700);
            frame.setLocationRelativeTo(null);
            frame.setResizable(false);

            cardLayout = new CardLayout();
            cardPanel = new JPanel(cardLayout);
            cardPanel.setBackground(Constants.UI_PANEL_BG);

            mainMenuScreen = new MainMenuScreen(controller,
                () -> showScreen("setup"),
                () -> showScreen("tutorial"),
                () -> showScreen("settings"));

            setupScreen = new SetupScreen(controller,
                () -> showScreen("game"));

            gameScreen = new GameScreen(controller, animator,
                () -> buildAndShowVictoryScreen(),
                () -> {
                    controller.transitionTo(GameState.MAIN_MENU);
                    showScreen("menu");
                });

            tutorialScreen = new TutorialScreen(
                () -> showScreen("menu"));

            settingsScreen = new SettingsScreen(
                () -> showScreen("menu"));

            // Core state + stats listener
            controller.addListener(new GameStateListener() {
                @Override public void onStateChanged(GameState old, GameState newState) {
                    if (newState == GameState.PLAYER_TURN || newState == GameState.AI_THINKING) {
                        if (gameStartTimeMs == 0) {
                            gameStartTimeMs = System.currentTimeMillis();
                        }
                    }
                }
                @Override public void onBoardChanged() {}
                @Override public void onPieceRevealed(java.awt.Point pos, Piece piece) {}
                @Override public void onTurnChanged(Player player) {}
                @Override public void onGameOver(WinCondition condition, Player winner) {
                    lastWinCondition = condition;
                    lastWinner = winner;
                }
                @Override public void onMoveMade(java.awt.Point from, java.awt.Point to) {
                    moveCount++;
                }
                @Override public void onChallengeStarted(java.awt.Point pos, Piece attacker, Piece defender, ChallengeResult result) {}
            });

            // Challenge counter
            controller.addListener(new GameStateListener() {
                @Override public void onStateChanged(GameState old, GameState newState) {
                    if (old == GameState.CHALLENGE_RESOLUTION) {
                        challengeCount++;
                    }
                }
                @Override public void onBoardChanged() {}
                @Override public void onPieceRevealed(java.awt.Point pos, Piece piece) {}
                @Override public void onTurnChanged(Player player) {}
                @Override public void onGameOver(WinCondition condition, Player winner) {}
                @Override public void onMoveMade(java.awt.Point from, java.awt.Point to) {}
                @Override public void onChallengeStarted(java.awt.Point pos, Piece attacker, Piece defender, ChallengeResult result) {}
            });

            cardPanel.add(mainMenuScreen, "menu");
            cardPanel.add(setupScreen, "setup");
            cardPanel.add(gameScreen, "game");
            cardPanel.add(tutorialScreen, "tutorial");
            cardPanel.add(settingsScreen, "settings");

            frame.add(cardPanel);
            frame.setVisible(true);

            showScreen("menu");
        });
    }

    private static void buildAndShowVictoryScreen() {
        victoryCounter++;
        String cardName = "victory_" + victoryCounter;

        BoardState board = controller.getBoardState();
        List<Piece> capturedByP1 = board.getCapturedPieces(Player.PLAYER_ONE);
        List<Piece> capturedByP2 = board.getCapturedPieces(Player.PLAYER_TWO);
        long duration = gameStartTimeMs > 0 ? System.currentTimeMillis() - gameStartTimeMs : 0;

        VictoryScreen victoryScreen = new VictoryScreen(lastWinner, lastWinCondition,
            () -> {
                resetGameStats();
                controller.startGame();
                showScreen("setup");
            },
            () -> {
                controller.transitionTo(GameState.MAIN_MENU);
                showScreen("menu");
            });

        victoryScreen.setMoveCount(moveCount);
        victoryScreen.setGameDuration(duration);
        victoryScreen.setPiecesCaptured(capturedByP1.size());
        victoryScreen.setChallengesResolved(challengeCount);
        victoryScreen.setCapturedByPlayer(capturedByP1);
        victoryScreen.setCapturedByAI(capturedByP2);

        cardPanel.add(victoryScreen, cardName);
        showScreen(cardName);
    }

    private static void showScreen(String name) {
        cardLayout.show(cardPanel, name);
        frame.revalidate();
        frame.repaint();

        // Manage ambient music based on screen
        AudioManager audio = AudioManager.getInstance();
        if (name.equals("game")) {
            audio.startAmbient();
        } else {
            audio.stopAmbient();
        }
    }

    private static void resetGameStats() {
        moveCount = 0;
        challengeCount = 0;
        gameStartTimeMs = 0;
    }
}
