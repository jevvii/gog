package com.gotg.game;

import com.gotg.pieces.Piece;
import com.gotg.pieces.Player;
import com.gotg.pieces.Rank;
import java.awt.Point;
import java.util.*;

public class BoardState {
    public static final int COLS = 9;
    public static final int ROWS = 8;

    private final Piece[][] grid;
    private final List<Piece> capturedByP1;
    private final List<Piece> capturedByP2;

    public BoardState() {
        this.grid = new Piece[ROWS][COLS];
        this.capturedByP1 = new ArrayList<>();
        this.capturedByP2 = new ArrayList<>();
    }

    public int countPieces(Player player) {
        int count = 0;
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < COLS; x++) {
                Optional<Piece> pieceOpt = getPieceAt(new Point(x, y));
                if (pieceOpt.isPresent() && pieceOpt.get().getOwner() == player) {
                    count++;
                }
            }
        }
        return count;
    }

    public boolean hasLegalMoves(Player player) {
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < COLS; x++) {
                Point from = new Point(x, y);
                Optional<Piece> pieceOpt = getPieceAt(from);
                if (pieceOpt.isPresent() && pieceOpt.get().getOwner() == player) {
                    if (!getLegalMoves(from).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public Optional<Piece> getPieceAt(Point pos) {
        if (!isInBounds(pos)) return Optional.empty();
        return Optional.ofNullable(grid[pos.y][pos.x]);
    }

    public void placePiece(Piece piece, Point pos) {
        if (!isInBounds(pos)) {
            throw new IllegalArgumentException("Position out of bounds: " + pos);
        }
        grid[pos.y][pos.x] = piece;
        piece.setPosition(pos);
    }

    public Piece removePiece(Point pos) {
        if (!isInBounds(pos)) return null;
        Piece piece = grid[pos.y][pos.x];
        if (piece != null) {
            grid[pos.y][pos.x] = null;
            piece.setPosition(null);
        }
        return piece;
    }

    public boolean isValidMove(Point from, Point to, Player player) {
        if (!isInBounds(from) || !isInBounds(to)) return false;
        if (!RulesEngine.isValidMoveDirection(from, to)) return false;
        Optional<Piece> attackerOpt = getPieceAt(from);
        if (attackerOpt.isEmpty()) return false;
        Piece attacker = attackerOpt.get();
        if (attacker.getOwner() != player) return false;
        Optional<Piece> targetOpt = getPieceAt(to);
        if (targetOpt.isPresent() && targetOpt.get().getOwner() == player) return false;
        return true;
    }

    public List<Point> getLegalMoves(Point from) {
        Optional<Piece> pieceOpt = getPieceAt(from);
        if (pieceOpt.isEmpty()) return List.of();
        Piece piece = pieceOpt.get();
        List<Point> moves = new ArrayList<>();
        int[][] deltas = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        for (int[] d : deltas) {
            Point to = new Point(from.x + d[0], from.y + d[1]);
            if (isValidMove(from, to, piece.getOwner())) {
                moves.add(to);
            }
        }
        return moves;
    }

    public ChallengeResult executeChallenge(Piece attacker, Piece defender) {
        ChallengeResult result = RulesEngine.resolveChallenge(attacker.getRank(), defender.getRank());
        Point fromPos = attacker.getPosition();
        Point toPos = defender.getPosition();

        switch (result) {
            case ATTACKER_WINS -> {
                defender.setRevealed(true);
                removePiece(toPos);
                removePiece(fromPos);
                placePiece(attacker, toPos);
                addCapturedPiece(defender, attacker.getOwner());
            }
            case DEFENDER_WINS -> {
                attacker.setRevealed(true);
                removePiece(fromPos);
                addCapturedPiece(attacker, defender.getOwner());
            }
            case BOTH_ELIMINATED -> {
                attacker.setRevealed(true);
                defender.setRevealed(true);
                removePiece(fromPos);
                removePiece(toPos);
                addCapturedPiece(attacker, defender.getOwner());
                addCapturedPiece(defender, attacker.getOwner());
            }
        }
        return result;
    }

    public boolean isFlagAtEnemyBackRow(Player player) {
        int enemyBackRow = (player == Player.PLAYER_ONE) ? 0 : ROWS - 1;
        for (int x = 0; x < COLS; x++) {
            Optional<Piece> pieceOpt = getPieceAt(new Point(x, enemyBackRow));
            if (pieceOpt.isPresent()
                && pieceOpt.get().getRank() == Rank.FLAG
                && pieceOpt.get().getOwner() == player) {
                return true;
            }
        }
        return false;
    }

    public void addCapturedPiece(Piece piece, Player capturedBy) {
        if (capturedBy == Player.PLAYER_ONE) {
            capturedByP1.add(piece);
        } else {
            capturedByP2.add(piece);
        }
    }

    public List<Piece> getCapturedPieces(Player capturedBy) {
        return (capturedBy == Player.PLAYER_ONE)
            ? Collections.unmodifiableList(capturedByP1)
            : Collections.unmodifiableList(capturedByP2);
    }

    public String getStateSnapshot(Player currentPlayer) {
        StringBuilder sb = new StringBuilder();
        sb.append(currentPlayer).append(":");
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < COLS; x++) {
                Piece p = grid[y][x];
                if (p == null) {
                    sb.append(".");
                } else {
                    sb.append(p.getOwner() == Player.PLAYER_ONE ? "1" : "2");
                    sb.append(p.getRank().getValue());
                }
                sb.append("|");
            }
        }
        return sb.toString();
    }

    private boolean isInBounds(Point pos) {
        return pos.x >= 0 && pos.x < COLS && pos.y >= 0 && pos.y < ROWS;
    }
}