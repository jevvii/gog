package com.gotg.data;

import com.gotg.pieces.Rank;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class FormationTemplates {
    private static final Random RANDOM = new Random();

    private FormationTemplates() {}

    public static Rank[][] getFormation(FormationPreset preset) {
        return switch (preset) {
            case FORTRESS -> new Rank[][] {
                { null,                    Rank.PRIVATE,             Rank.SPY,                 Rank.GENERAL_OF_ARMY,     Rank.FLAG,               Rank.SPY,                 Rank.PRIVATE,             null,                    null           },
                { Rank.GENERAL,            Rank.LIEUTENANT_GENERAL,  Rank.MAJOR_GENERAL,       Rank.BRIGADIER_GENERAL,   Rank.COLONEL,            Rank.LIEUTENANT_COLONEL,  Rank.MAJOR,               Rank.CAPTAIN,            Rank.FIRST_LIEUTENANT },
                { Rank.PRIVATE,            Rank.PRIVATE,             Rank.PRIVATE,             Rank.SECOND_LIEUTENANT,   Rank.SERGEANT,           Rank.PRIVATE,             null,                    null,                    null           }
            };
            case BLITZ -> new Rank[][] {
                { Rank.FLAG,               Rank.PRIVATE,             Rank.PRIVATE,             null,                    null,                    null,                    null,                    Rank.PRIVATE,            null           },
                { Rank.SPY,                Rank.GENERAL_OF_ARMY,     Rank.GENERAL,             Rank.LIEUTENANT_GENERAL,  Rank.MAJOR_GENERAL,      Rank.BRIGADIER_GENERAL,   Rank.COLONEL,            Rank.LIEUTENANT_COLONEL, Rank.SPY       },
                { Rank.PRIVATE,            Rank.PRIVATE,             Rank.MAJOR,               Rank.CAPTAIN,            Rank.FIRST_LIEUTENANT,   Rank.SECOND_LIEUTENANT,   Rank.SERGEANT,           Rank.PRIVATE,            null           }
            };
            case MIRAGE -> new Rank[][] {
                { null,                    null,                    Rank.PRIVATE,             Rank.PRIVATE,            Rank.FLAG,               Rank.PRIVATE,             Rank.PRIVATE,            null,                    null           },
                { Rank.SPY,                Rank.GENERAL_OF_ARMY,     Rank.GENERAL,             Rank.LIEUTENANT_GENERAL,  Rank.MAJOR_GENERAL,      Rank.BRIGADIER_GENERAL,   Rank.COLONEL,            Rank.LIEUTENANT_COLONEL, Rank.SPY       },
                { Rank.PRIVATE,            Rank.PRIVATE,             null,                    Rank.MAJOR,               Rank.CAPTAIN,            Rank.FIRST_LIEUTENANT,   Rank.SECOND_LIEUTENANT,  Rank.SERGEANT,           null           }
            };
        };
    }

    public static Rank[][] randomizeFormation(Rank[][] base) {
        Rank[][] result = deepCopy(base);
        swapFlagWithRandomPrivate(result);
        swapSpiesToRandomPositions(result);
        shufflePrivates(result);
        return result;
    }

    private static Rank[][] deepCopy(Rank[][] original) {
        Rank[][] copy = new Rank[original.length][];
        for (int i = 0; i < original.length; i++) {
            copy[i] = original[i].clone();
        }
        return copy;
    }

    private static void swapFlagWithRandomPrivate(Rank[][] formation) {
        java.awt.Point flagPos = findRank(formation, Rank.FLAG);
        if (flagPos == null) return;

        List<java.awt.Point> pvtPositions = new ArrayList<>();
        for (int x = 0; x < formation[0].length; x++) {
            if (formation[0][x] == Rank.PRIVATE) {
                pvtPositions.add(new java.awt.Point(x, 0));
            }
        }
        if (pvtPositions.isEmpty()) return;

        java.awt.Point swapTarget = pvtPositions.get(RANDOM.nextInt(pvtPositions.size()));
        Rank temp = formation[flagPos.y][flagPos.x];
        formation[flagPos.y][flagPos.x] = formation[swapTarget.y][swapTarget.x];
        formation[swapTarget.y][swapTarget.x] = temp;
    }

    private static void swapSpiesToRandomPositions(Rank[][] formation) {
        // Collect only non-null positions as swap candidates to prevent
        // spies from being placed into null (empty) slots, which would
        // reduce the number of pieces placed on the board.
        List<java.awt.Point> nonNullPositions = new ArrayList<>();
        for (int y = 0; y < formation.length; y++) {
            for (int x = 0; x < formation[y].length; x++) {
                if (formation[y][x] != null) {
                    nonNullPositions.add(new java.awt.Point(x, y));
                }
            }
        }

        List<java.awt.Point> spyPositions = new ArrayList<>();
        for (int y = 0; y < formation.length; y++) {
            for (int x = 0; x < formation[y].length; x++) {
                if (formation[y][x] == Rank.SPY) {
                    spyPositions.add(new java.awt.Point(x, y));
                }
            }
        }

        for (java.awt.Point spyPos : spyPositions) {
            List<java.awt.Point> candidates = new ArrayList<>();
            for (java.awt.Point pos : nonNullPositions) {
                if (formation[pos.y][pos.x] != Rank.SPY) {
                    candidates.add(pos);
                }
            }
            if (candidates.isEmpty()) break;

            java.awt.Point target = candidates.get(RANDOM.nextInt(candidates.size()));
            Rank temp = formation[spyPos.y][spyPos.x];
            formation[spyPos.y][spyPos.x] = formation[target.y][target.x];
            formation[target.y][target.x] = temp;
        }
    }

    private static void shufflePrivates(Rank[][] formation) {
        List<java.awt.Point> pvtPositions = new ArrayList<>();
        for (int y = 0; y < formation.length; y++) {
            for (int x = 0; x < formation[y].length; x++) {
                if (formation[y][x] == Rank.PRIVATE) {
                    pvtPositions.add(new java.awt.Point(x, y));
                }
            }
        }

        for (int i = pvtPositions.size() - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            java.awt.Point a = pvtPositions.get(i);
            java.awt.Point b = pvtPositions.get(j);
            Rank temp = formation[a.y][a.x];
            formation[a.y][a.x] = formation[b.y][b.x];
            formation[b.y][b.x] = temp;
        }
    }

    private static java.awt.Point findRank(Rank[][] formation, Rank target) {
        for (int y = 0; y < formation.length; y++) {
            for (int x = 0; x < formation[y].length; x++) {
                if (formation[y][x] == target) {
                    return new java.awt.Point(x, y);
                }
            }
        }
        return null;
    }
}
