package com.gotg.game;

import com.gotg.ai.AIKnowledgeModel;
import com.gotg.ai.AIStrategy;
import com.gotg.ai.CadetStrategy;
import com.gotg.ai.CommanderStrategy;
import com.gotg.ai.Difficulty;
import com.gotg.ai.GeneralStrategy;
import com.gotg.ai.TraitorStrategy;
import com.gotg.data.Constants;
import com.gotg.data.FormationPreset;
import com.gotg.data.FormationTemplates;
import com.gotg.events.GameStateListener;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import java.awt.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameController {
    private GameState currentState = GameState.MAIN_MENU;
    private BoardState boardState = new BoardState();
    private Player currentPlayer = Player.PLAYER_ONE;
    private Point selectedPosition;
    private final List<GameStateListener> listeners = new ArrayList<>();
    private final Map<String, Integer> positionHistory = new HashMap<>();
    private AIStrategy aiStrategy;
    private AIKnowledgeModel aiKnowledge;
    private Runnable pendingChallengeCompletion;

    public GameState getCurrentState() { return currentState; }
    public BoardState getBoardState() { return boardState; }
    public Player getCurrentPlayer() { return currentPlayer; }
    public Point getSelectedPosition() { return selectedPosition; }

    public void addListener(GameStateListener listener) {
        listeners.add(listener);
    }

    public void removeListener(GameStateListener listener) {
        listeners.remove(listener);
    }

    public void transitionTo(GameState newState) {
        GameState oldState = currentState;
        currentState = newState;
        notifyStateChanged(oldState, newState);
        if (newState == GameState.PLAYER_TURN) {
            notifyTurnChanged(currentPlayer);
        }
    }

    public void playerSelectPiece(Point position) {
        if (currentState != GameState.PLAYER_TURN) return;
        if (boardState.getPieceAt(position).isPresent()
            && boardState.getPieceAt(position).get().getOwner() == currentPlayer) {
            selectedPosition = position;
        }
    }

    public void playerMovePiece(Point from, Point to) {
        if (currentState != GameState.PLAYER_TURN) return;
        if (!boardState.isValidMove(from, to, currentPlayer)) return;

        Piece attacker = boardState.getPieceAt(from).get();
        Piece target = boardState.getPieceAt(to).orElse(null);

        if (target != null && target.getOwner() != currentPlayer) {
            positionHistory.clear(); // Capture resets repetition history
            transitionTo(GameState.CHALLENGE_RESOLUTION);
            ChallengeResult result = boardState.executeChallenge(attacker, target);
            if (aiKnowledge != null && currentPlayer == Player.PLAYER_ONE) {
                if (result == ChallengeResult.ATTACKER_WINS) {
                    aiKnowledge.observeEnemyMove(from, to);
                    aiKnowledge.incrementEnemyChallengeAt(to);
                    aiKnowledge.updateFromChallenge(to, attacker.getRank());
                } else if (result == ChallengeResult.DEFENDER_WINS) {
                    aiKnowledge.removeEnemyAt(from);
                    aiKnowledge.updateAfterCapture(attacker.getRank());
                } else {
                    aiKnowledge.removeEnemyAt(from);
                    aiKnowledge.updateAfterCapture(attacker.getRank());
                }
            }
            notifyBoardChanged();
            // Notify listeners about challenge for animation
            for (GameStateListener l : listeners) {
                l.onChallengeStarted(to, attacker, target, result);
            }

            notifyChallengeRevealed(to, attacker, target, result);

            // Defer post-challenge logic until the challenge animation completes
            final Point fromPos = from;
            final Point toPos = to;
            if (attacker.getRank() == Rank.FLAG && result == ChallengeResult.DEFENDER_WINS) {
                // Attacker's flag challenged and lost — game over for the attacker
                pendingChallengeCompletion = () -> {
                    transitionTo(GameState.GAME_OVER);
                    notifyGameOver(WinCondition.FLAG_CAPTURED, currentPlayer.opponent());
                    notifyMoveMade(fromPos, toPos);
                };
            } else if (target.getRank() == Rank.FLAG) {
                pendingChallengeCompletion = () -> {
                    transitionTo(GameState.GAME_OVER);
                    notifyGameOver(WinCondition.FLAG_CAPTURED, currentPlayer);
                    notifyMoveMade(fromPos, toPos);
                };
            } else {
                pendingChallengeCompletion = () -> {
                    selectedPosition = null;
                    notifyMoveMade(fromPos, toPos);
                    checkWinCondition();
                    if (currentState != GameState.GAME_OVER) {
                        switchTurn();
                    }
                };
            }
            return;
        } else {
            boardState.removePiece(from);
            boardState.placePiece(attacker, to);
            if (aiKnowledge != null && currentPlayer == Player.PLAYER_ONE) {
                aiKnowledge.observeEnemyMove(from, to);
            }
            notifyBoardChanged();
            updatePositionHistory();
        }

        selectedPosition = null;
        notifyMoveMade(from, to);
        checkWinCondition();
        if (currentState != GameState.GAME_OVER) {
            switchTurn();
        }
    }

    public void checkWinCondition() {
        // Position repetition (3-fold)
        String currentSnapshot = boardState.getStateSnapshot(currentPlayer);
        if (positionHistory.getOrDefault(currentSnapshot, 0) >= 3) {
            transitionTo(GameState.GAME_OVER);
            notifyGameOver(WinCondition.STALEMATE, null);
            return;
        }

        // Flag march: check BOTH players for flag-at-enemy-back-row
        if (boardState.isFlagAtEnemyBackRow(Player.PLAYER_ONE)) {
            transitionTo(GameState.GAME_OVER);
            notifyGameOver(WinCondition.FLAG_MARCH, Player.PLAYER_ONE);
            return;
        }
        if (boardState.isFlagAtEnemyBackRow(Player.PLAYER_TWO)) {
            transitionTo(GameState.GAME_OVER);
            notifyGameOver(WinCondition.FLAG_MARCH, Player.PLAYER_TWO);
            return;
        }

        // Opponent has no remaining pieces — current player wins
        Player opponent = currentPlayer.opponent();
        if (boardState.countPieces(opponent) == 0) {
            transitionTo(GameState.GAME_OVER);
            notifyGameOver(WinCondition.FLAG_CAPTURED, currentPlayer);
            return;
        }

        // Opponent has no legal moves — current player wins
        if (!boardState.hasLegalMoves(opponent)) {
            transitionTo(GameState.GAME_OVER);
            notifyGameOver(WinCondition.FLAG_CAPTURED, currentPlayer);
        }
    }

    private void switchTurn() {
        currentPlayer = currentPlayer.opponent();
        if (currentPlayer == Player.PLAYER_TWO && aiStrategy != null) {
            transitionTo(GameState.AI_THINKING);
        } else {
            transitionTo(GameState.PLAYER_TURN);
        }
    }

    public void startGame() {
        boardState = new BoardState();
        currentPlayer = Player.PLAYER_ONE;
        selectedPosition = null;
        positionHistory.clear();
        if (aiStrategy != null) {
            aiStrategy.reset();
        }
        if (aiKnowledge != null) {
            aiKnowledge = new AIKnowledgeModel(Player.PLAYER_TWO);
        }
        transitionTo(GameState.SETUP_PHASE);
    }

    public void setDifficulty(Difficulty difficulty) {
        this.aiStrategy = switch (difficulty) {
            case CADET -> new CadetStrategy();
            case COMMANDER -> new CommanderStrategy();
            case GENERAL -> new GeneralStrategy();
            case TRAITOR -> new TraitorStrategy();
        };
        this.aiStrategy.reset();
        this.aiKnowledge = new AIKnowledgeModel(Player.PLAYER_TWO);
    }

    public void placeAIPieces() {
        if (aiStrategy != null) {
            aiStrategy.setupBoard(boardState, Player.PLAYER_TWO);
        }
    }

    public Move executeAITurn() {
        if (currentState != GameState.AI_THINKING) return null;
        if (aiStrategy == null) {
            aiStrategy = new CadetStrategy();
            aiKnowledge = new AIKnowledgeModel(Player.PLAYER_TWO);
        }

        Move aiMove = aiStrategy.selectMove(boardState, aiKnowledge, Player.PLAYER_TWO);

        // AI has no legal moves — player wins
        if (aiMove == null) {
            transitionTo(GameState.GAME_OVER);
            notifyGameOver(WinCondition.FLAG_CAPTURED, Player.PLAYER_ONE);
            return null;
        }

        Piece attacker = boardState.getPieceAt(aiMove.from()).get();
        Piece target = boardState.getPieceAt(aiMove.to()).orElse(null);

        if (target != null && target.getOwner() != Player.PLAYER_TWO) {
            positionHistory.clear(); // Capture resets repetition history
            ChallengeResult result = boardState.executeChallenge(attacker, target);
            if (aiKnowledge != null) {
                if (result == ChallengeResult.DEFENDER_WINS) {
                    aiKnowledge.updateFromChallenge(aiMove.to(), target.getRank());
                } else {
                    aiKnowledge.removeEnemyAt(aiMove.to());
                    aiKnowledge.updateAfterCapture(target.getRank());
                }
            }
            notifyBoardChanged();
            // Notify listeners about challenge for animation
            for (GameStateListener l : listeners) {
                l.onChallengeStarted(aiMove.to(), attacker, target, result);
            }

            notifyChallengeRevealed(aiMove.to(), attacker, target, result);

            // Defer post-challenge logic until the challenge animation completes
            final Move aiMoveFinal = aiMove;
            if (attacker.getRank() == Rank.FLAG && result == ChallengeResult.DEFENDER_WINS) {
                // AI's flag challenged and lost — game over for the AI
                pendingChallengeCompletion = () -> {
                    transitionTo(GameState.GAME_OVER);
                    notifyGameOver(WinCondition.FLAG_CAPTURED, Player.PLAYER_ONE);
                    notifyMoveMade(aiMoveFinal.from(), aiMoveFinal.to());
                };
            } else if (target.getRank() == Rank.FLAG) {
                pendingChallengeCompletion = () -> {
                    transitionTo(GameState.GAME_OVER);
                    notifyGameOver(WinCondition.FLAG_CAPTURED, Player.PLAYER_TWO);
                    notifyMoveMade(aiMoveFinal.from(), aiMoveFinal.to());
                };
            } else {
                pendingChallengeCompletion = () -> {
                    notifyMoveMade(aiMoveFinal.from(), aiMoveFinal.to());
                    checkWinCondition();
                    if (currentState != GameState.GAME_OVER) {
                        currentPlayer = Player.PLAYER_ONE;
                        transitionTo(GameState.PLAYER_TURN);
                    }
                };
            }
            return aiMove;
        } else {
            boardState.removePiece(aiMove.from());
            boardState.placePiece(attacker, aiMove.to());
            notifyBoardChanged();
            updatePositionHistory();
        }

        notifyMoveMade(aiMove.from(), aiMove.to());
        checkWinCondition();
        if (currentState != GameState.GAME_OVER) {
            currentPlayer = Player.PLAYER_ONE;
            transitionTo(GameState.PLAYER_TURN);
        }
        return aiMove;
    }

    public AIStrategy getAIStrategy() { return aiStrategy; }
    public AIKnowledgeModel getAIKnowledge() { return aiKnowledge; }

    private void updatePositionHistory() {
        String snapshot = boardState.getStateSnapshot(currentPlayer);
        positionHistory.put(snapshot, positionHistory.getOrDefault(snapshot, 0) + 1);
    }

    private void notifyStateChanged(GameState oldState, GameState newState) {
        for (GameStateListener l : listeners) {
            l.onStateChanged(oldState, newState);
        }
    }

    private void notifyBoardChanged() {
        for (GameStateListener l : listeners) {
            l.onBoardChanged();
        }
    }

    private void notifyPieceRevealed(Point position, Piece piece) {
        for (GameStateListener l : listeners) {
            l.onPieceRevealed(position, piece);
        }
    }

    /** Notify about revealed pieces after a challenge, with correct positions. */
    private void notifyChallengeRevealed(Point challengePos, Piece attacker, Piece defender, ChallengeResult result) {
        switch (result) {
            case ATTACKER_WINS -> {
                // Defender (loser) is revealed at challengePos, attacker now occupies challengePos
                notifyPieceRevealed(challengePos, defender);
            }
            case DEFENDER_WINS -> {
                // Attacker (loser) is revealed; attacker was removed from its from-position
                // but its position is now null, so use challengePos as the location context
                notifyPieceRevealed(challengePos, attacker);
            }
            case BOTH_ELIMINATED -> {
                notifyPieceRevealed(challengePos, defender);
                notifyPieceRevealed(challengePos, attacker);
            }
        }
    }

    private void notifyTurnChanged(Player player) {
        for (GameStateListener l : listeners) {
            l.onTurnChanged(player);
        }
    }

    public void notifyGameOver(WinCondition condition, Player winner) {
        for (GameStateListener l : listeners) {
            l.onGameOver(condition, winner);
        }
    }

    private void notifyMoveMade(Point from, Point to) {
        for (GameStateListener l : listeners) {
            l.onMoveMade(from, to);
        }
    }

    /** Called by the UI when the challenge animation finishes to resume game flow. */
    public void resumeAfterChallenge() {
        if (pendingChallengeCompletion != null) {
            Runnable completion = pendingChallengeCompletion;
            pendingChallengeCompletion = null;
            completion.run();
        }
    }
}
