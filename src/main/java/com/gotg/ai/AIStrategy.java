package com.gotg.ai;

import com.gotg.game.BoardState;
import com.gotg.game.Move;
import com.gotg.pieces.Player;

public interface AIStrategy {
    Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer);
    Difficulty getDifficulty();

    default void reset() {
        // Stateless strategies can ignore this.
    }
}
