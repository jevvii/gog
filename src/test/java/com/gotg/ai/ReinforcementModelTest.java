package com.gotg.ai;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReinforcementModelTest {

    @Test
    void updateMovesPredictionTowardTarget() {
        ReinforcementModel model = new ReinforcementModel(3, 0.5, 0.0);
        double[] features = new double[] {1.0, 0.0, 0.0};

        assertEquals(0.0, model.predict(features), 1e-9);
        model.update(features, 2.0, 0.0);
        assertTrue(model.predict(features) > 0.9);
        assertEquals(1, model.getTransitions());
    }

    @Test
    void featureLengthMismatchThrows() {
        ReinforcementModel model = new ReinforcementModel(2, 0.1, 0.9);
        assertThrows(IllegalArgumentException.class, () -> model.predict(new double[] {1.0}));
        assertThrows(IllegalArgumentException.class, () -> model.update(new double[] {1.0}, 1.0, 0.0));
    }
}

