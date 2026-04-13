package com.gotg.game;

import com.gotg.pieces.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.awt.Point;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class BoardStateTest {

    private BoardState board;

    @BeforeEach
    void setUp() {
        board = new BoardState();
    }

    // --- Core operations ---

    @Test
    void placeAndGetPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Point pos = new Point(3, 4);
        board.placePiece(piece, pos);
        Optional<Piece> found = board.getPieceAt(pos);
        assertTrue(found.isPresent());
        assertEquals(piece, found.get());
    }

    @Test
    void getPieceAtEmptySquare() {
        assertEquals(Optional.empty(), board.getPieceAt(new Point(0, 0)));
    }

    @Test
    void placePieceSetsPositionOnPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Point pos = new Point(3, 4);
        board.placePiece(piece, pos);
        assertEquals(pos, piece.getPosition());
    }

    @Test
    void removePiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Point pos = new Point(3, 4);
        board.placePiece(piece, pos);
        Piece removed = board.removePiece(pos);
        assertEquals(piece, removed);
        assertEquals(Optional.empty(), board.getPieceAt(pos));
    }

    @Test
    void removePieceClearsPositionOnPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Point pos = new Point(3, 4);
        board.placePiece(piece, pos);
        board.removePiece(pos);
        assertNull(piece.getPosition());
    }

    @Test
    void removePieceFromEmptySquareReturnsNull() {
        assertNull(board.removePiece(new Point(0, 0)));
    }

    @Test
    void placePieceOutOfBoundsThrows() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        assertThrows(IllegalArgumentException.class,
            () -> board.placePiece(piece, new Point(-1, 0)));
        assertThrows(IllegalArgumentException.class,
            () -> board.placePiece(piece, new Point(9, 0)));
        assertThrows(IllegalArgumentException.class,
            () -> board.placePiece(piece, new Point(0, 8)));
    }

    // --- Move validation ---

    @Test
    void validOrthogonalMove() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(3, 4));
        assertTrue(board.isValidMove(new Point(3, 4), new Point(3, 5), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveOntoOwnPiece() {
        Piece p1 = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece p2 = new Piece(Rank.SERGEANT, Player.PLAYER_ONE);
        board.placePiece(p1, new Point(3, 4));
        board.placePiece(p2, new Point(3, 5));
        assertFalse(board.isValidMove(new Point(3, 4), new Point(3, 5), Player.PLAYER_ONE));
    }

    @Test
    void canMoveOntoEnemyPiece() {
        Piece p1 = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece p2 = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        board.placePiece(p1, new Point(3, 4));
        board.placePiece(p2, new Point(3, 5));
        assertTrue(board.isValidMove(new Point(3, 4), new Point(3, 5), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveDiagonally() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(3, 4));
        assertFalse(board.isValidMove(new Point(3, 4), new Point(4, 5), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveTwoSquares() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(3, 4));
        assertFalse(board.isValidMove(new Point(3, 4), new Point(3, 6), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveFromEmptySquare() {
        assertFalse(board.isValidMove(new Point(3, 4), new Point(3, 5), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveOpponentPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_TWO);
        board.placePiece(piece, new Point(3, 4));
        assertFalse(board.isValidMove(new Point(3, 4), new Point(3, 5), Player.PLAYER_ONE));
    }

    @Test
    void cannotMoveOutOfBounds() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(0, 0));
        assertFalse(board.isValidMove(new Point(0, 0), new Point(-1, 0), Player.PLAYER_ONE));
        assertFalse(board.isValidMove(new Point(0, 0), new Point(0, -1), Player.PLAYER_ONE));
    }

    // --- Legal moves ---

    @Test
    void getLegalMovesForCenterPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(4, 4));
        List<Point> moves = board.getLegalMoves(new Point(4, 4));
        assertEquals(4, moves.size());
    }

    @Test
    void getLegalMovesForCornerPiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(0, 0));
        List<Point> moves = board.getLegalMoves(new Point(0, 0));
        assertEquals(2, moves.size()); // right and down only
    }

    @Test
    void getLegalMovesForEdgePiece() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(0, 4));
        List<Point> moves = board.getLegalMoves(new Point(0, 4));
        assertEquals(3, moves.size()); // up, down, right
    }

    @Test
    void getLegalMovesExcludesOwnPieces() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece blocker = new Piece(Rank.SERGEANT, Player.PLAYER_ONE);
        board.placePiece(piece, new Point(4, 4));
        board.placePiece(blocker, new Point(4, 5));
        List<Point> moves = board.getLegalMoves(new Point(4, 4));
        assertFalse(moves.contains(new Point(4, 5)));
        assertEquals(3, moves.size()); // up, left, right
    }

    @Test
    void getLegalMovesIncludesEnemySquares() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece enemy = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        board.placePiece(piece, new Point(4, 4));
        board.placePiece(enemy, new Point(4, 5));
        List<Point> moves = board.getLegalMoves(new Point(4, 4));
        assertTrue(moves.contains(new Point(4, 5)));
    }

    @Test
    void getLegalMovesForEmptySquareIsEmpty() {
        List<Point> moves = board.getLegalMoves(new Point(4, 4));
        assertTrue(moves.isEmpty());
    }

    // --- Challenge execution ---

    @Test
    void executeChallengeAttackerWins() {
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        ChallengeResult result = board.executeChallenge(attacker, defender);
        assertEquals(ChallengeResult.ATTACKER_WINS, result);
        assertEquals(Optional.of(attacker), board.getPieceAt(new Point(3, 5)));
        assertEquals(Optional.empty(), board.getPieceAt(new Point(3, 4)));
    }

    @Test
    void executeChallengeDefenderWins() {
        Piece attacker = new Piece(Rank.SERGEANT, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.CAPTAIN, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        ChallengeResult result = board.executeChallenge(attacker, defender);
        assertEquals(ChallengeResult.DEFENDER_WINS, result);
        assertEquals(Optional.of(defender), board.getPieceAt(new Point(3, 5)));
        assertEquals(Optional.empty(), board.getPieceAt(new Point(3, 4)));
    }

    @Test
    void executeChallengeBothEliminated() {
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.CAPTAIN, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        ChallengeResult result = board.executeChallenge(attacker, defender);
        assertEquals(ChallengeResult.BOTH_ELIMINATED, result);
        assertEquals(Optional.empty(), board.getPieceAt(new Point(3, 4)));
        assertEquals(Optional.empty(), board.getPieceAt(new Point(3, 5)));
    }

    @Test
    void executeChallengeRevealsOnlyLoser() {
        // When attacker wins, only defender (loser) is revealed
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        board.executeChallenge(attacker, defender);
        assertFalse(attacker.isRevealed()); // Winner stays hidden
        assertTrue(defender.isRevealed());  // Loser is revealed
    }

    @Test
    void executeChallengeRevealsLoserWhenDefenderWins() {
        // When defender wins, only attacker (loser) is revealed
        Piece attacker = new Piece(Rank.SERGEANT, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.CAPTAIN, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        board.executeChallenge(attacker, defender);
        assertTrue(attacker.isRevealed());  // Loser is revealed
        assertFalse(defender.isRevealed()); // Winner stays hidden
    }

    @Test
    void executeChallengeRevealsBothWhenBothEliminated() {
        // When both eliminated, both are revealed
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.CAPTAIN, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        board.executeChallenge(attacker, defender);
        assertTrue(attacker.isRevealed());
        assertTrue(defender.isRevealed());
    }

    @Test
    void executeChallengeTracksCapturedPieces() {
        Piece attacker = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        Piece defender = new Piece(Rank.SERGEANT, Player.PLAYER_TWO);
        board.placePiece(attacker, new Point(3, 4));
        board.placePiece(defender, new Point(3, 5));
        board.executeChallenge(attacker, defender);
        assertTrue(board.getCapturedPieces(Player.PLAYER_ONE).contains(defender));
    }

    // --- Win detection helpers ---

    @Test
    void isFlagAtEnemyBackRowTrue() {
        // Player 1's enemy back row is row 0 (Player 2's territory)
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        board.placePiece(flag, new Point(4, 0));
        assertTrue(board.isFlagAtEnemyBackRow(Player.PLAYER_ONE));
    }

    @Test
    void isFlagAtEnemyBackRowFalse() {
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_ONE);
        board.placePiece(flag, new Point(4, 4));
        assertFalse(board.isFlagAtEnemyBackRow(Player.PLAYER_ONE));
    }

    @Test
    void isFlagAtEnemyBackRowForPlayerTwo() {
        // Player 2's enemy back row is row 7 (Player 1's territory)
        Piece flag = new Piece(Rank.FLAG, Player.PLAYER_TWO);
        board.placePiece(flag, new Point(4, 7));
        assertTrue(board.isFlagAtEnemyBackRow(Player.PLAYER_TWO));
    }

    @Test
    void capturedPiecesTracked() {
        Piece piece = new Piece(Rank.CAPTAIN, Player.PLAYER_ONE);
        board.addCapturedPiece(piece, Player.PLAYER_TWO);
        assertTrue(board.getCapturedPieces(Player.PLAYER_TWO).contains(piece));
    }
}