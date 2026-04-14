package com.gotg.ai;

import com.gotg.ai.AIKnowledgeModel;
import com.gotg.data.Constants;
import com.gotg.data.FormationPreset;
import com.gotg.data.FormationTemplates;
import com.gotg.game.BoardState;
import com.gotg.game.Move;
import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import java.awt.Point;

public interface AIStrategy {
    Move selectMove(BoardState board, AIKnowledgeModel knowledge, Player aiPlayer);
    Difficulty getDifficulty();

    default void reset() {
        // Stateless strategies can ignore this.
    }

    default void setupBoard(BoardState board, Player aiPlayer) {
        FormationPreset preset = FormationPreset.values()[
            (int)(Math.random() * FormationPreset.values().length)];
        Rank[][] formation = FormationTemplates.randomizeFormation(
            FormationTemplates.getFormation(preset));
        for (int row = 0; row < Constants.SETUP_ROWS; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                if (formation[row][col] != null) {
                    Piece piece = new Piece(formation[row][col], aiPlayer);
                    board.placePiece(piece, new Point(col, row));
                }
            }
        }
    }
}
