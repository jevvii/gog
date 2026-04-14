package com.gotg.ai;

import java.util.Arrays;

/**
 * Lightweight linear Q approximator for online reinforcement updates.
 * Keeps inference fast for Swing turn-time constraints.
 */
final class ReinforcementModel {
    private final double[] weights;
    private final double learningRate;
    private final double discount;
    private int transitions;

    ReinforcementModel(int featureCount, double learningRate, double discount) {
        this.weights = new double[featureCount];
        this.learningRate = learningRate;
        this.discount = discount;
        this.transitions = 0;
    }

    double predict(double[] features) {
        if (features.length != weights.length) {
            throw new IllegalArgumentException("Feature length mismatch");
        }
        double sum = 0.0;
        for (int i = 0; i < weights.length; i++) {
            sum += weights[i] * features[i];
        }
        return sum;
    }

    void update(double[] features, double reward, double nextBestQ) {
        if (features.length != weights.length) {
            throw new IllegalArgumentException("Feature length mismatch");
        }
        double predicted = predict(features);
        double target = reward + discount * nextBestQ;
        double error = target - predicted;

        for (int i = 0; i < weights.length; i++) {
            weights[i] += learningRate * error * features[i];
        }
        transitions++;
    }

    int getTransitions() {
        return transitions;
    }

    double[] getWeightsSnapshot() {
        return Arrays.copyOf(weights, weights.length);
    }
}

