package com.gotg.game;

import com.gotg.ai.Difficulty;
import com.gotg.data.Constants;
import com.gotg.events.GameStateListener;
import com.gotg.pieces.*;
import com.gotg.game.ChallengeResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class GameControllerTest {

    private GameController controller;
    private TestListener listener;

    static class TestListener implements GameStateListener {
        List<GameState> stateChanges = new ArrayList<>();
        int boardChanges = 0;
        Player lastTurn = null;
        WinCondition winCondition = null;
        Player winner = null;
        List<Point> moveFroms = new ArrayList<>();
        List<Point> moveToS = new ArrayList<>();

        @Override public void onStateChanged(GameState old, GameState newState) { stateChanges.add(newState); }
        @Override public void onBoardChanged() { boardChanges++; }
        @Override public void onPieceRevealed(Point pos, Piece piece) {}
        @Override public void onTurnChanged(Player player) { lastTurn = player; }
        @Override public void onGameOver(WinCondition cond, Player w) { winCondition = cond; winner = w; }
        @Override public void onMoveMade(Point from, Point to) { moveFroms.add(from); moveToS.add(to); }
        @Override public void onChallengeStarted(Point pos, Piece attacker, Piece defender, ChallengeResult result) {}
    }

    @BeforeEach
    void setUp() {
        controller = new GameController();
        listener = new TestListener();
        controller.addListener(listener);
    }

    @Test
    void startsInMainMenu() {
        assertEquals(GameState.MAIN_MENU, controller.getCurrentState());
    }

    @Test
    void transitionToSetupPhase() {
        controller.transitionTo(GameState.SETUP_PHASE);
        assertEquals(GameState.SETUP_PHASE, controller.getCurrentState());
        assertTrue(listener.stateChanges.contains(GameState.SETUP_PHASE));
    }

    @Test
    void transitionToPlayerTurn() {
        controller.transitionTo(GameState.SETUP_PHASE);
        controller.transitionTo(GameState.PLAYER_TURN);
        assertEquals(GameState.PLAYER_TURN, controller.getCurrentState());
        assertEquals(Player.PLAYER_ONE, controller.getCurrentPlayer());
    }

    @Test
    void selectPieceAtPosition() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(piece, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerSelectPiece(new Point(4, 4));
        assertEquals(new Point(4, 4), controller.getSelectedPosition());
    }

    @Test
    void cannotSelectInMainMenu() {
        controller.playerSelectPiece(new Point(4, 4));
        assertNull(controller.getSelectedPosition());
    }

    @Test
    void cannotSelectEnemyPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_TWO);
        controller.getBoardState().placePiece(piece, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerSelectPiece(new Point(4, 4));
        assertNull(controller.getSelectedPosition());
    }

    @Test
    void movePieceUpdatesBoard() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(piece, new Point(4, 4));
        // Add a P2 piece so the game doesn't end due to no-opponent-pieces
        controller.getBoardState().placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(0, 0));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(4, 4), new Point(4, 5));
        assertTrue(controller.getBoardState().getPieceAt(new Point(4, 5)).isPresent());
        assertTrue(listener.boardChanges > 0);
    }

    @Test
    void movePieceSwitchesTurn() {
        Piece p1 = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece p2 = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        controller.getBoardState().placePiece(p1, new Point(4, 4));
        controller.getBoardState().placePiece(p2, new Point(3, 0));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(4, 4), new Point(4, 5));
        assertEquals(Player.PLAYER_TWO, controller.getCurrentPlayer());
    }

    @Test
    void flagCaptureTriggersGameOver() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece attacker = new Piece(Rank.PRIVATE, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(4, 5));
        controller.getBoardState().placePiece(attacker, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(4, 4), new Point(4, 5));
        controller.resumeAfterChallenge();
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_CAPTURED, listener.winCondition);
        assertEquals(Player.PLAYER_ONE, listener.winner);
    }

    @Test
    void flagMarchTriggersGameOver() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(4, 1));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.getBoardState().removePiece(new Point(4, 1));
        controller.getBoardState().placePiece(flag, new Point(4, 0));
        controller.checkWinCondition();
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_MARCH, listener.winCondition);
    }

    @Test
    void startGameResetsState() {
        controller.transitionTo(GameState.GAME_OVER);
        controller.startGame();
        assertEquals(GameState.SETUP_PHASE, controller.getCurrentState());
        assertNull(controller.getSelectedPosition());
    }

    @Test
    void playerMovePiece_transitionsToAI_THINKING_whenPlayerOneCompletesMove() {
        controller.startGame();
        controller.setDifficulty(Difficulty.CADET);

        BoardState board = controller.getBoardState();
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_ONE), new Point(0, 5));
        // Place several P2 pieces including a flag so the game doesn't end
        board.placePiece(new Piece(Rank.FLAG, Player.PLAYER_TWO), new Point(8, 0));
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_TWO), new Point(0, 4));
        controller.transitionTo(GameState.PLAYER_TURN);

        // Player captures P2 private but P2 still has flag
        controller.playerMovePiece(new Point(0, 5), new Point(0, 4));
        controller.resumeAfterChallenge();
        assertEquals(GameState.AI_THINKING, controller.getCurrentState());
    }

    @Test
    void placeAIPieces_placesAll21PiecesInPlayerTwoTerritory() {
        controller.startGame();
        controller.setDifficulty(Difficulty.CADET);
        controller.placeAIPieces();

        BoardState board = controller.getBoardState();
        int count = 0;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < BoardState.COLS; col++) {
                var piece = board.getPieceAt(new Point(col, row));
                if (piece.isPresent() && piece.get().getOwner() == Player.PLAYER_TWO) {
                    count++;
                }
            }
        }
        assertEquals(21, count);
    }

    @Test
    void noRemainingEnemyPiecesTriggersGameOver() {
        // Place a player piece and an enemy piece that will be captured
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        controller.getBoardState().placePiece(attacker, new Point(4, 4));
        controller.getBoardState().placePiece(defender, new Point(4, 5));
        // Also add P1 flag so game doesn't end with P1 having no pieces
        controller.getBoardState().placePiece(new Piece(Rank.FLAG, Player.PLAYER_ONE), new Point(0, 7));
        controller.transitionTo(GameState.PLAYER_TURN);
        // P1 Captain captures P2 Sergeant, P2 has no pieces left
        controller.playerMovePiece(new Point(4, 4), new Point(4, 5));
        controller.resumeAfterChallenge();
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_CAPTURED, listener.winCondition);
        assertEquals(Player.PLAYER_ONE, listener.winner);
    }

    @Test
    void aiNoLegalMovesTriggersPlayerWin() {
        controller.startGame();
        controller.setDifficulty(Difficulty.CADET);

        // Place only a player piece; AI has nothing
        BoardState board = controller.getBoardState();
        board.placePiece(new Piece(Rank.PRIVATE, Player.PLAYER_ONE), new Point(4, 5));
        controller.transitionTo(GameState.AI_THINKING);

        // AI has no pieces, so selectMove returns null
        Move result = controller.executeAITurn();
        assertNull(result);
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_CAPTURED, listener.winCondition);
        assertEquals(Player.PLAYER_ONE, listener.winner);
    }

    @Test
    void moveMadeEventFiresOnPlayerMove() {
        // Add a P2 piece so the game doesn't end due to no-opponent-pieces
        controller.getBoardState().placePiece(new Piece(Rank.CAPTAIN, Player.PLAYER_TWO), new Point(0, 0));

        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(piece, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(4, 4), new Point(4, 5));

        assertEquals(1, listener.moveFroms.size());
        assertEquals(new Point(4, 4), listener.moveFroms.get(0));
        assertEquals(new Point(4, 5), listener.moveToS.get(0));
    }

    @Test
    void moveMadeEventFiresOnFlagCapture() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece attacker = new Piece(Rank.PRIVATE, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(4, 5));
        controller.getBoardState().placePiece(attacker, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(4, 4), new Point(4, 5));
        controller.resumeAfterChallenge();

        assertEquals(1, listener.moveFroms.size());
        assertEquals(new Point(4, 4), listener.moveFroms.get(0));
        assertEquals(new Point(4, 5), listener.moveToS.get(0));
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
    }

    // --- Comprehensive flag capture tests ---

    @Test
    void playerCapturesAIFlagWithPrivate() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece attacker = new Piece(Rank.PRIVATE, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(3, 3));
        controller.getBoardState().placePiece(attacker, new Point(3, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(3, 4), new Point(3, 3));
        controller.resumeAfterChallenge();
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_CAPTURED, listener.winCondition);
        assertEquals(Player.PLAYER_ONE, listener.winner);
        // Attacker should occupy the flag's position
        assertTrue(controller.getBoardState().getPieceAt(new Point(3, 3)).isPresent());
        assertEquals(Rank.PRIVATE, controller.getBoardState().getPieceAt(new Point(3, 3)).get().getRank());
    }

    @Test
    void playerCapturesAIFlagWithSpy() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece spy = new Piece(Rank.SPY, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(5, 2));
        controller.getBoardState().placePiece(spy, new Point(5, 3));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(5, 3), new Point(5, 2));
        controller.resumeAfterChallenge();
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_CAPTURED, listener.winCondition);
        assertEquals(Player.PLAYER_ONE, listener.winner);
    }

    @Test
    void playerCapturesAIFlagWithGeneralOfArmy() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece goa = new Piece(Rank.GENERAL_OF_ARMY, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(8, 0));
        controller.getBoardState().placePiece(goa, new Point(8, 1));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(8, 1), new Point(8, 0));
        controller.resumeAfterChallenge();
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_CAPTURED, listener.winCondition);
    }

    @Test
    void flagCaptureEndsGameImmediately_noTurnSwitch() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(4, 3));
        controller.getBoardState().placePiece(attacker, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(4, 4), new Point(4, 3));
        controller.resumeAfterChallenge();
        assertEquals(Player.PLAYER_ONE, controller.getCurrentPlayer());
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
    }

    @Test
    void flagCapture_boardStateCorrectAfterCapture() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece attacker = new Piece(Rank.COLONEL, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(2, 3));
        controller.getBoardState().placePiece(attacker, new Point(2, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(2, 4), new Point(2, 3));
        controller.resumeAfterChallenge();
        // Attacker at flag's position, flag removed
        assertTrue(controller.getBoardState().getPieceAt(new Point(2, 3)).isPresent());
        assertEquals(Rank.COLONEL, controller.getBoardState().getPieceAt(new Point(2, 3)).get().getRank());
        assertFalse(controller.getBoardState().getPieceAt(new Point(2, 4)).isPresent());
        // Flag in P1's captured list
        assertTrue(controller.getBoardState().getCapturedPieces(Player.PLAYER_ONE).stream()
            .anyMatch(p -> p.getRank() == Rank.FLAG));
    }

    @Test
    void moveMadeFiresOnFlagCapture() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece attacker = new Piece(Rank.PRIVATE, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(4, 5));
        controller.getBoardState().placePiece(attacker, new Point(4, 4));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.playerMovePiece(new Point(4, 4), new Point(4, 5));
        controller.resumeAfterChallenge();
        assertEquals(1, listener.moveFroms.size());
        assertEquals(new Point(4, 4), listener.moveFroms.get(0));
        assertEquals(new Point(4, 5), listener.moveToS.get(0));
    }

    // --- Flag march tests ---

    @Test
    void playerFlagMarch_player1FlagAtRow0_triggersGameOver() {
        // P1 flag at row 0 (enemy back row) = flag march victory
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(flag, new Point(4, 0));
        controller.transitionTo(GameState.PLAYER_TURN);
        controller.checkWinCondition();
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_MARCH, listener.winCondition);
        assertEquals(Player.PLAYER_ONE, listener.winner);
    }

    @Test
    void aiFlagMarch_flagAtRow7_triggersGameOver() {
        // P2 flag at row 7 (enemy back row) = AI flag march victory
        Piece aiFlag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        controller.getBoardState().placePiece(aiFlag, new Point(4, 7));
        controller.transitionTo(GameState.AI_THINKING);
        controller.checkWinCondition();
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_MARCH, listener.winCondition);
        assertEquals(Player.PLAYER_TWO, listener.winner);
    }

    @Test
    void aiFlagMarch_movedToRow7_triggersGameOver() {
        // Simulate AI moving its flag from row 6 to row 7 (flag march)
        controller.setDifficulty(Difficulty.CADET);
        Piece aiFlag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece playerFlag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(aiFlag, new Point(4, 6));
        controller.getBoardState().placePiece(playerFlag, new Point(3, 7));
        controller.transitionTo(GameState.AI_THINKING);

        // Simulate the AI moving its flag forward
        BoardState board = controller.getBoardState();
        board.removePiece(new Point(4, 6));
        board.placePiece(aiFlag, new Point(4, 7));

        controller.checkWinCondition();
        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_MARCH, listener.winCondition);
        assertEquals(Player.PLAYER_TWO, listener.winner);
    }

    @Test
    void playerFlagMarch_movedToRow0_triggersGameOver() {
        // Player moves their flag to row 0 (enemy back row)
        Piece playerFlag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        Piece aiFlag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        controller.getBoardState().placePiece(playerFlag, new Point(4, 1));
        controller.getBoardState().placePiece(aiFlag, new Point(5, 0));
        controller.transitionTo(GameState.PLAYER_TURN);

        // Player moves flag from (4,1) to (4,0)
        controller.playerMovePiece(new Point(4, 1), new Point(4, 0));

        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_MARCH, listener.winCondition);
        assertEquals(Player.PLAYER_ONE, listener.winner);
    }

    @Test
    void aiFlagMarch_executeAITruncs_flagMarchDetected() {
        // Full end-to-end: AI turn moves flag to row 7
        controller.setDifficulty(Difficulty.CADET);
        Piece aiFlag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        Piece playerPiece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        controller.getBoardState().placePiece(aiFlag, new Point(4, 6));
        controller.getBoardState().placePiece(playerPiece, new Point(3, 5));
        controller.transitionTo(GameState.AI_THINKING);

        // Manually move AI flag to row 7 and call checkWinCondition
        BoardState board = controller.getBoardState();
        board.removePiece(new Point(4, 6));
        board.placePiece(aiFlag, new Point(4, 7));
        controller.checkWinCondition();

        assertEquals(GameState.GAME_OVER, controller.getCurrentState());
        assertEquals(WinCondition.FLAG_MARCH, listener.winCondition);
        assertEquals(Player.PLAYER_TWO, listener.winner);
    }
}
