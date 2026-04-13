package com.gotg.game;

import com.gotg.pieces.Rank;
import java.awt.Point;

public final class RulesEngine {

    private RulesEngine() {} // static utility class

    public static ChallengeResult resolveChallenge(Rank attacker, Rank defender) {
        // Flag vs Flag
        if (attacker == Rank.FLAG && defender == Rank.FLAG) {
            return ChallengeResult.ATTACKER_WINS;
        }

        // Flag always loses when attacking
        if (attacker == Rank.FLAG) {
            return ChallengeResult.DEFENDER_WINS;
        }

        // Anything attacking Flag wins
        if (defender == Rank.FLAG) {
            return ChallengeResult.ATTACKER_WINS;
        }

        // Spy attacking
        if (attacker == Rank.SPY) {
            if (defender == Rank.PRIVATE) {
                return ChallengeResult.DEFENDER_WINS;
            }
            if (defender == Rank.SPY) {
                return ChallengeResult.BOTH_ELIMINATED;
            }
            // Spy beats all officers (rank 3+)
            return ChallengeResult.ATTACKER_WINS;
        }

        // Private attacking
        if (attacker == Rank.PRIVATE) {
            if (defender == Rank.SPY) {
                return ChallengeResult.ATTACKER_WINS;
            }
            if (defender == Rank.PRIVATE) {
                return ChallengeResult.BOTH_ELIMINATED;
            }
            // Private loses to all officers
            return ChallengeResult.DEFENDER_WINS;
        }

        // Attacker is an officer (rank 3+)
        if (defender == Rank.SPY) {
            return ChallengeResult.DEFENDER_WINS; // Spy beats officers
        }

        if (defender == Rank.PRIVATE) {
            return ChallengeResult.ATTACKER_WINS;
        }

        // Officer vs Officer
        if (attacker.getValue() > defender.getValue()) {
            return ChallengeResult.ATTACKER_WINS;
        }
        if (attacker.getValue() == defender.getValue()) {
            return ChallengeResult.BOTH_ELIMINATED;
        }
        return ChallengeResult.DEFENDER_WINS;
    }

    public static boolean isValidMoveDirection(Point from, Point to) {
        int dx = Math.abs(to.x - from.x);
        int dy = Math.abs(to.y - from.y);
        return (dx + dy) == 1; // exactly one square orthogonal
    }
}
