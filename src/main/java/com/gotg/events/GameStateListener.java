package com.gotg.events;

import com.gotg.game.GameState;
import com.gotg.game.WinCondition;
import com.gotg.game.ChallengeResult;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import java.awt.Point;

public interface GameStateListener {
    void onStateChanged(GameState oldState, GameState newState);
    void onBoardChanged();
    void onPieceRevealed(Point position, Piece piece);
    void onTurnChanged(Player newPlayer);
    void onGameOver(WinCondition condition, Player winner);
    void onMoveMade(Point from, Point to);

    /**
     * Called when a challenge is initiated between two pieces.
     * @param position The position where the challenge occurs
     * @param attacker The attacking piece
     * @param defender The defending piece
     * @param result The challenge result
     */
    void onChallengeStarted(Point position, Piece attacker, Piece defender, ChallengeResult result);
}