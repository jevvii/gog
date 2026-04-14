package com.gotg.ai;

import com.gotg.game.BoardState;
import com.gotg.pieces.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.awt.Point;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class AIKnowledgeModelTest {

    private AIKnowledgeModel model;
    private BoardState board;

    @BeforeEach
    void setUp() {
        model = new AIKnowledgeModel(Player.PLAYER_TWO);
        board = new BoardState();
    }

    @Test
    void unknownPositionHasUniformDistribution() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_ONE), new Point(4, 4));
        Map<Rank, Double> probs = model.getProbabilitiesForPosition(new Point(4, 4));
        assertFalse(probs.isEmpty());
        double sum = probs.values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals(1.0, sum, 0.01, "Probabilities should sum to 1.0");
    }

    @Test
    void updateFromChallengeRevealsRank() {
        Point pos = new Point(4, 4);
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_ONE), pos);
        model.updateFromChallenge(pos, Rank.CAPTAIN);
        Map<Rank, Double> probs = model.getProbabilitiesForPosition(pos);
        assertEquals(1.0, probs.get(Rank.CAPTAIN), 0.01, "Revealed rank should have probability 1.0");
    }

    @Test
    void updateAfterCaptureReducesRemainingCount() {
        model.updateAfterCapture(Rank.CAPTAIN);
        Map<Rank, Double> probs = model.getProbabilitiesForPosition(new Point(0, 0));
        assertEquals(0.0, probs.getOrDefault(Rank.CAPTAIN, 0.0), 0.01);
    }

    @Test
    void isRevealedReturnsTrueAfterChallenge() {
        Point pos = new Point(4, 4);
        model.updateFromChallenge(pos, Rank.CAPTAIN);
        assertTrue(model.isRevealed(pos));
    }

    @Test
    void isRevealedReturnsFalseForUnknown() {
        assertFalse(model.isRevealed(new Point(4, 4)));
    }

    @Test
    void getRemainingCountReturnsCorrectValue() {
        assertEquals(Rank.CAPTAIN.getCount(), model.getRemainingCount(Rank.CAPTAIN));
        model.updateAfterCapture(Rank.CAPTAIN);
        assertEquals(0, model.getRemainingCount(Rank.CAPTAIN));
    }

    @Test
    void observeEnemyMoveTracksPerPieceMoveCount() {
        Point from = new Point(4, 4);
        Point to = new Point(4, 5);
        Point to2 = new Point(5, 5);
        model.observeEnemyMove(from, to);
        model.observeEnemyMove(to, to2);
        assertEquals(2, model.getEnemyMoveCount(to2));
        assertEquals(0, model.getEnemyMoveCount(from));
    }

    @Test
    void removeEnemyAtClearsMoveCount() {
        Point from = new Point(3, 3);
        Point to = new Point(3, 4);
        model.observeEnemyMove(from, to);
        assertEquals(1, model.getEnemyMoveCount(to));
        model.removeEnemyAt(to);
        assertEquals(0, model.getEnemyMoveCount(to));
    }

    @Test
    void observeEnemyMoveTracksForwardAndChallengeCounts() {
        Point p1 = new Point(4, 6);
        Point p2 = new Point(4, 5);
        Point p3 = new Point(4, 4);
        model.observeEnemyMove(p1, p2);
        model.observeEnemyMove(p2, p3);
        model.incrementEnemyChallengeAt(p3);
        assertEquals(2, model.getEnemyMoveCount(p3));
        assertEquals(2, model.getEnemyForwardMoveCount(p3));
        assertEquals(1, model.getEnemyChallengeCount(p3));
    }
}
