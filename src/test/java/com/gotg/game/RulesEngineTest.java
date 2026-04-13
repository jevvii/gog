package com.gotg.game;

import com.gotg.pieces.Rank;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.awt.Point;
import static org.junit.jupiter.api.Assertions.*;

class RulesEngineTest {

    // --- Spy vs others ---

    @Test
    void spyBeatsFlag() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.SPY, Rank.FLAG));
    }

    @Test
    void spyLosesToPrivate() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.SPY, Rank.PRIVATE));
    }

    @ParameterizedTest
    @EnumSource(names = {"SERGEANT", "SECOND_LIEUTENANT", "FIRST_LIEUTENANT",
        "CAPTAIN", "MAJOR", "LIEUTENANT_COLONEL", "COLONEL",
        "BRIGADIER_GENERAL", "MAJOR_GENERAL", "LIEUTENANT_GENERAL",
        "GENERAL", "GENERAL_OF_ARMY"})
    void spyBeatsAllOfficers(Rank officer) {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.SPY, officer));
    }

    @Test
    void spyVsSpyBothEliminated() {
        assertEquals(ChallengeResult.BOTH_ELIMINATED,
            RulesEngine.resolveChallenge(Rank.SPY, Rank.SPY));
    }

    // --- Private vs others ---

    @Test
    void privateBeatsSpy() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.PRIVATE, Rank.SPY));
    }

    @Test
    void privateBeatsFlag() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.PRIVATE, Rank.FLAG));
    }

    @Test
    void privateVsPrivateBothEliminated() {
        assertEquals(ChallengeResult.BOTH_ELIMINATED,
            RulesEngine.resolveChallenge(Rank.PRIVATE, Rank.PRIVATE));
    }

    @ParameterizedTest
    @EnumSource(names = {"SERGEANT", "CAPTAIN", "GENERAL", "GENERAL_OF_ARMY"})
    void privateLosesToOfficers(Rank officer) {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.PRIVATE, officer));
    }

    // --- Flag vs others ---

    @Test
    void flagLosesToPrivate() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.FLAG, Rank.PRIVATE));
    }

    @Test
    void flagLosesToSergeant() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.FLAG, Rank.SERGEANT));
    }

    @Test
    void flagLosesToSpy() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.FLAG, Rank.SPY));
    }

    @Test
    void flagVsFlagAttackerWins() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.FLAG, Rank.FLAG));
    }

    // --- Officer vs officer ---

    @Test
    void higherRankBeatsLower() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.GENERAL_OF_ARMY, Rank.SERGEANT));
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.COLONEL, Rank.CAPTAIN));
    }

    @Test
    void lowerRankLosesToHigher() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.SERGEANT, Rank.GENERAL_OF_ARMY));
    }

    @Test
    void equalRankBothEliminated() {
        assertEquals(ChallengeResult.BOTH_ELIMINATED,
            RulesEngine.resolveChallenge(Rank.CAPTAIN, Rank.CAPTAIN));
        assertEquals(ChallengeResult.BOTH_ELIMINATED,
            RulesEngine.resolveChallenge(Rank.GENERAL, Rank.GENERAL));
    }

    // --- Officer vs Spy/Private ---

    @Test
    void officerLosesToSpyDefending() {
        assertEquals(ChallengeResult.DEFENDER_WINS,
            RulesEngine.resolveChallenge(Rank.CAPTAIN, Rank.SPY));
    }

    @Test
    void officerBeatsPrivate() {
        assertEquals(ChallengeResult.ATTACKER_WINS,
            RulesEngine.resolveChallenge(Rank.CAPTAIN, Rank.PRIVATE));
    }

    // --- Move validation ---

    @Test
    void orthogonalMoveIsValid() {
        assertTrue(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(3, 4)));
        assertTrue(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(3, 2)));
        assertTrue(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(4, 3)));
        assertTrue(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(2, 3)));
    }

    @Test
    void diagonalMoveIsInvalid() {
        assertFalse(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(4, 4)));
    }

    @Test
    void twoSquareMoveIsInvalid() {
        assertFalse(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(3, 5)));
    }

    @Test
    void sameSquareIsInvalid() {
        assertFalse(RulesEngine.isValidMoveDirection(new Point(3, 3), new Point(3, 3)));
    }
}
