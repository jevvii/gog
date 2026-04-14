package com.gotg.ai;

import com.gotg.game.*;
import com.gotg.pieces.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.awt.Point;
import static org.junit.jupiter.api.Assertions.*;

class AIStrategiesTest {

    private BoardState board;
    private AIKnowledgeModel knowledge;

    @BeforeEach
    void setUp() {
        board = new BoardState();
        knowledge = new AIKnowledgeModel(Player.PLAYER_TWO);
    }

    @Test
    void cadetReturnsAMoveWhenMovesExist() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(4, 4));
        CadetStrategy cadet = new CadetStrategy();
        Move move = cadet.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(Difficulty.CADET, cadet.getDifficulty());
    }

    @Test
    void cadetReturnsNullWhenNoMoves() {
        CadetStrategy cadet = new CadetStrategy();
        Move move = cadet.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNull(move);
    }

    @Test
    void commanderPrefersCapturingKnownLowerRank() {
        Piece aiPiece = new Piece(Rank.GENERAL, Player.PLAYER_TWO);
        Piece enemy = new Piece(Rank.SERGEANT, Player.PLAYER_ONE);
        board.placePiece(aiPiece, new Point(4, 4));
        board.placePiece(enemy, new Point(4, 5));
        knowledge.updateFromChallenge(new Point(4, 5), Rank.SERGEANT);

        CommanderStrategy commander = new CommanderStrategy();
        Move move = commander.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(new Point(4, 5), move.to());
    }

    @Test
    void commanderSetupCreatesBreachCorridor() {
        CommanderStrategy commander = new CommanderStrategy();
        commander.setupBoard(board, Player.PLAYER_TWO);

        assertEquals(Rank.GENERAL_OF_ARMY, board.getPieceAt(new Point(4, 2)).orElseThrow().getRank());
        assertEquals(Rank.GENERAL, board.getPieceAt(new Point(4, 1)).orElseThrow().getRank());
        assertEquals(Rank.SPY, board.getPieceAt(new Point(5, 2)).orElseThrow().getRank());
    }

    @Test
    void commanderStartsFlagEnvoyWhenBreachReachesMidMap() {
        board.placePiece(new Piece(Rank.FLAG, Player.PLAYER_TWO), new Point(4, 1));
        board.placePiece(new Piece(Rank.GENERAL, Player.PLAYER_TWO), new Point(4, 3));
        board.placePiece(new Piece(Rank.LIEUTENANT_GENERAL, Player.PLAYER_TWO), new Point(4, 4));
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_TWO), new Point(0, 0));

        CommanderStrategy commander = new CommanderStrategy();
        Move move = commander.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(new Point(4, 1), move.from());
        assertEquals(new Point(4, 2), move.to());
        assertEquals(MoveType.NORMAL, move.type());
    }

    @Test
    void generalReturnsAMoveWhenMovesExist() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(4, 4));
        GeneralStrategy general = new GeneralStrategy();
        Move move = general.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(Difficulty.GENERAL, general.getDifficulty());
    }

    @Test
    void generalSetupCreatesGhostFortressPattern() {
        GeneralStrategy general = new GeneralStrategy();
        general.setupBoard(board, Player.PLAYER_TWO);

        assertEquals(Rank.FLAG, board.getPieceAt(new Point(2, 1)).orElseThrow().getRank());
        assertEquals(Rank.SERGEANT, board.getPieceAt(new Point(6, 2)).orElseThrow().getRank());
        assertEquals(Rank.SPY, board.getPieceAt(new Point(6, 1)).orElseThrow().getRank());
        assertEquals(Rank.GENERAL_OF_ARMY, board.getPieceAt(new Point(6, 0)).orElseThrow().getRank());
    }

    @Test
    void generalPrioritizesRevealedSpyCapture() {
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_TWO), new Point(4, 4));
        board.placePiece(new Piece(Rank.SPY, Player.PLAYER_ONE), new Point(4, 5));
        board.placePiece(new Piece(Rank.GENERAL, Player.PLAYER_ONE), new Point(5, 4));
        knowledge.updateFromChallenge(new Point(4, 5), Rank.SPY);

        GeneralStrategy general = new GeneralStrategy();
        Move move = general.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(new Point(4, 5), move.to());
        assertEquals(MoveType.CHALLENGE, move.type());
    }

    @Test
    void generalBlocksSuspectedFlagRushNearBackRow() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(3, 1));
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_TWO), new Point(0, 0));
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_ONE), new Point(4, 2));

        knowledge.observeEnemyMove(new Point(4, 5), new Point(4, 4));
        knowledge.observeEnemyMove(new Point(4, 4), new Point(4, 3));
        knowledge.observeEnemyMove(new Point(4, 3), new Point(4, 2));

        GeneralStrategy general = new GeneralStrategy();
        Move move = general.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertTrue(
            move.to().equals(new Point(4, 1))
                || move.to().equals(new Point(3, 2))
                || move.to().equals(new Point(5, 2))
        );
    }

    @Test
    void generalAvoidsBlindFlagAdvanceWithoutEscort() {
        board.placePiece(new Piece(Rank.FLAG, Player.PLAYER_TWO), new Point(4, 1));
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(0, 0));

        GeneralStrategy general = new GeneralStrategy();
        Move move = general.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertNotEquals(new Point(4, 1), move.from());
    }

    @Test
    void generalUsesSacrificialProbeAgainstPacifistSuspect() {
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_TWO), new Point(4, 1));
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_ONE), new Point(4, 2));
        knowledge.observeEnemyMove(new Point(4, 6), new Point(4, 5));
        knowledge.observeEnemyMove(new Point(4, 5), new Point(4, 4));
        knowledge.observeEnemyMove(new Point(4, 4), new Point(4, 3));
        knowledge.observeEnemyMove(new Point(4, 3), new Point(4, 2));

        GeneralStrategy general = new GeneralStrategy();
        Move move = general.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(new Point(4, 1), move.from());
        assertEquals(new Point(4, 2), move.to());
        assertEquals(MoveType.CHALLENGE, move.type());
    }

    @Test
    void traitorCapturesFlagIfAdjacent() {
        Piece aiPiece = new Piece(Rank.PRIVATE, Player.PLAYER_TWO);
        Piece enemyFlag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        board.placePiece(aiPiece, new Point(4, 4));
        board.placePiece(enemyFlag, new Point(4, 5));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(new Point(4, 5), move.to());
    }

    @Test
    void traitorCapturesHighValueWithSpy() {
        Piece spy = new Piece(Rank.SPY, Player.PLAYER_TWO);
        Piece enemyOfficer = new Piece(Rank.GENERAL, Player.PLAYER_ONE);
        board.placePiece(spy, new Point(4, 4));
        board.placePiece(enemyOfficer, new Point(4, 5));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(move);
        assertEquals(new Point(4, 5), move.to());
    }

    @Test
    void traitorPrioritizesFlagDefenseAgainstImmediateThreat() {
        board.placePiece(new Piece(Rank.FLAG, Player.PLAYER_TWO), new Point(4, 0));
        board.placePiece(new Piece(Rank.SERGEANT, Player.PLAYER_TWO), new Point(3, 1));
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_ONE), new Point(4, 1));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);

        assertNotNull(move);
        assertEquals(new Point(3, 1), move.from());
        assertEquals(new Point(4, 1), move.to());
        assertEquals(MoveType.CHALLENGE, move.type());
    }

    @Test
    void traitorAvoidsSuicidalGeneralAttackOnSpy() {
        board.placePiece(new Piece(Rank.GENERAL, Player.PLAYER_TWO), new Point(4, 4));
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_TWO), new Point(3, 5));
        board.placePiece(new Piece(Rank.SPY, Player.PLAYER_ONE), new Point(4, 5));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);

        assertNotNull(move);
        assertFalse(
            move.from().equals(new Point(4, 4))
                && move.to().equals(new Point(4, 5))
                && move.type() == MoveType.CHALLENGE
        );
    }

    @Test
    void traitorSpySticksToTopTargetInsteadOfGreedySideCapture() {
        board.placePiece(new Piece(Rank.SPY, Player.PLAYER_TWO), new Point(4, 4));
        board.placePiece(new Piece(Rank.GENERAL_OF_ARMY, Player.PLAYER_ONE), new Point(4, 6));
        board.placePiece(new Piece(Rank.MAJOR_GENERAL, Player.PLAYER_ONE), new Point(5, 4));
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_ONE), new Point(6, 4));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);

        assertNotNull(move);
        assertEquals(new Point(4, 4), move.from());
        assertEquals(new Point(4, 5), move.to());
        assertEquals(MoveType.NORMAL, move.type());
    }

    @Test
    void traitorAvoidsBackRankDitheringWhenNoImmediateThreat() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(4, 0));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);

        assertNotNull(move);
        assertEquals(new Point(4, 0), move.from());
        assertEquals(new Point(4, 1), move.to());
        assertEquals(MoveType.NORMAL, move.type());
    }

    @Test
    void traitorRotatesPressureInsteadOfSinglePieceTunnelVision() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(2, 0));
        board.placePiece(new Piece(Rank.MAJOR, Player.PLAYER_TWO), new Point(6, 0));

        TraitorStrategy traitor = new TraitorStrategy();
        Move first = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(first);

        Piece movedPiece = board.getPieceAt(first.from()).orElseThrow();
        board.removePiece(first.from());
        board.placePiece(movedPiece, first.to());

        Move second = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);
        assertNotNull(second);

        assertEquals(0, second.from().y);
        assertNotEquals(first.to(), second.from());
    }

    @Test
    void traitorAvoidsUncoveredForwardExposure() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(4, 0));
        board.placePiece(new Piece(Rank.SERGEANT, Player.PLAYER_TWO), new Point(0, 0));
        board.placePiece(new Piece(Rank.GENERAL, Player.PLAYER_ONE), new Point(4, 2));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);

        assertNotNull(move);
        assertFalse(move.from().equals(new Point(4, 0)) && move.to().equals(new Point(4, 1)));
    }

    @Test
    void traitorPrioritizesKillingEnemySpyNearFlag() {
        board.placePiece(new Piece(Rank.FLAG, Player.PLAYER_TWO), new Point(4, 0));
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_TWO), new Point(3, 2));
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(7, 0));
        board.placePiece(new Piece(Rank.SPY, Player.PLAYER_ONE), new Point(4, 2));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);

        assertNotNull(move);
        assertEquals(new Point(3, 2), move.from());
        assertEquals(new Point(4, 2), move.to());
        assertEquals(MoveType.CHALLENGE, move.type());
    }

    @Test
    void traitorSpyFallsBackToFlagHuntWhenNoOfficersRemain() {
        board.placePiece(new Piece(Rank.SPY, Player.PLAYER_TWO), new Point(4, 4));
        board.placePiece(new Piece(Rank.FLAG, Player.PLAYER_ONE), new Point(4, 6));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);

        assertNotNull(move);
        assertEquals(new Point(4, 4), move.from());
        assertEquals(new Point(4, 5), move.to());
    }

    @Test
    void traitorPrioritizesCapturingEnemySpy() {
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_TWO), new Point(4, 4));
        board.placePiece(new Piece(Rank.SPY, Player.PLAYER_ONE), new Point(4, 5));

        TraitorStrategy traitor = new TraitorStrategy();
        Move move = traitor.selectMove(board, knowledge, Player.PLAYER_TWO);

        assertNotNull(move);
        assertEquals(new Point(4, 4), move.from());
        assertEquals(new Point(4, 5), move.to());
        assertEquals(MoveType.CHALLENGE, move.type());
    }

    @Test
    void enumerateAllMovesFindsAllLegalMoves() {
        board.placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(4, 4));
        board.placePiece(new Piece(Rank.SERGEANT, Player.PLAYER_TWO), new Point(0, 0));
        var moves = CadetStrategy.enumerateAllMoves(board, Player.PLAYER_TWO);
        assertEquals(6, moves.size());
    }
}
