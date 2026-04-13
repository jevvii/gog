package com.gotg.data;

import com.gotg.pieces.Rank;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.junit.jupiter.api.Assertions.*;

class FormationTest {

    @ParameterizedTest
    @EnumSource(FormationPreset.class)
    void formationHas21Pieces(FormationPreset preset) {
        Rank[][] formation = FormationTemplates.getFormation(preset);
        int total = 0;
        for (Rank[] row : formation) {
            for (Rank rank : row) {
                if (rank != null) total++;
            }
        }
        assertEquals(21, total);
    }

    @ParameterizedTest
    @EnumSource(FormationPreset.class)
    void formationHasCorrectRankCounts(FormationPreset preset) {
        Rank[][] formation = FormationTemplates.getFormation(preset);
        int[] counts = new int[Rank.values().length];
        for (Rank[] row : formation) {
            for (Rank rank : row) {
                if (rank != null) counts[rank.ordinal()]++;
            }
        }
        assertEquals(2, counts[Rank.SPY.ordinal()], "SPY count");
        assertEquals(1, counts[Rank.FLAG.ordinal()], "FLAG count");
        assertEquals(6, counts[Rank.PRIVATE.ordinal()], "PVT count");
        for (Rank rank : Rank.values()) {
            if (rank.isOfficer()) {
                assertEquals(1, counts[rank.ordinal()], rank.name() + " count");
            }
        }
    }

    @ParameterizedTest
    @EnumSource(FormationPreset.class)
    void formationHasThreeRows(FormationPreset preset) {
        Rank[][] formation = FormationTemplates.getFormation(preset);
        assertEquals(3, formation.length);
    }

    @ParameterizedTest
    @EnumSource(FormationPreset.class)
    void formationHasNineCols(FormationPreset preset) {
        Rank[][] formation = FormationTemplates.getFormation(preset);
        for (Rank[] row : formation) {
            assertEquals(9, row.length);
        }
    }

    @Test
    void randomizePreservesPieceCount() {
        for (FormationPreset preset : FormationPreset.values()) {
            Rank[][] base = FormationTemplates.getFormation(preset);
            Rank[][] randomized = FormationTemplates.randomizeFormation(base);
            int baseCount = 0, randCount = 0;
            for (Rank[] row : base) for (Rank r : row) if (r != null) baseCount++;
            for (Rank[] row : randomized) for (Rank r : row) if (r != null) randCount++;
            assertEquals(baseCount, randCount, preset.name() + " randomize preserves count");
        }
    }

    @Test
    void randomizePreservesRankCounts() {
        for (FormationPreset preset : FormationPreset.values()) {
            Rank[][] base = FormationTemplates.getFormation(preset);
            Rank[][] randomized = FormationTemplates.randomizeFormation(base);
            int[] baseCounts = new int[Rank.values().length];
            int[] randCounts = new int[Rank.values().length];
            for (Rank[] row : base) for (Rank r : row) if (r != null) baseCounts[r.ordinal()]++;
            for (Rank[] row : randomized) for (Rank r : row) if (r != null) randCounts[r.ordinal()]++;
            assertArrayEquals(baseCounts, randCounts, preset.name() + " randomize preserves rank counts");
        }
    }

    @Test
    void randomizeDoesNotModifyOriginal() {
        Rank[][] base = FormationTemplates.getFormation(FormationPreset.FORTRESS);
        Rank[][] copy = new Rank[base.length][];
        for (int i = 0; i < base.length; i++) copy[i] = base[i].clone();
        FormationTemplates.randomizeFormation(base);
        for (int i = 0; i < base.length; i++) {
            assertArrayEquals(copy[i], base[i], "Original formation should not be modified");
        }
    }
}