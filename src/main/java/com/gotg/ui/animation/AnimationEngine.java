package com.gotg.ui.animation;

import com.gotg.data.Constants;
import com.gotg.events.AnimationListener;
import com.gotg.events.AnimationListener.AnimationType;
import com.gotg.game.ChallengeResult;
import com.gotg.pieces.Piece;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Timer;

public class AnimationEngine {
    private Timer timer;
    private Animation currentAnimation;
    private Runnable onComplete;
    private long startTime;
    private final List<AnimationListener> listeners = new ArrayList<>();

    private Point animFrom;
    private Point animTo;
    private Piece animPiece;
    private float progress;

    private Piece challengeAttacker;
    private Piece challengeDefender;
    private ChallengeResult challengeResult;
    private int challengePhase;
    private float challengeScaleX;
    private float fadeAlpha;

    private Point pulsePosition;
    private boolean pulsing;
    private float pulseAlpha;

    public AnimationEngine() {
        timer = new Timer(1000 / 60, e -> tick());
    }

    public void animateMove(Piece piece, Point from, Point to, Runnable onComplete) {
        this.animPiece = piece;
        this.animFrom = from;
        this.animTo = to;
        this.onComplete = onComplete;
        this.progress = 0f;
        this.currentAnimation = Animation.MOVE;
        this.startTime = System.currentTimeMillis();
        notifyStarted(AnimationType.MOVE);
        timer.start();
    }

    public void animateChallenge(Piece attacker, Piece defender, ChallengeResult result, Runnable onComplete) {
        this.challengeAttacker = attacker;
        this.challengeDefender = defender;
        this.challengeResult = result;
        this.onComplete = onComplete;
        this.challengePhase = 0;
        this.challengeScaleX = 1.0f;
        this.fadeAlpha = 1.0f;
        this.currentAnimation = Animation.CHALLENGE;
        this.startTime = System.currentTimeMillis();
        notifyStarted(AnimationType.CHALLENGE);
        timer.start();
    }

    public void animateFlagCapture(Piece capturer, Runnable onComplete) {
        this.animPiece = capturer;
        this.onComplete = onComplete;
        this.currentAnimation = Animation.FLAG_CAPTURE;
        this.startTime = System.currentTimeMillis();
        notifyStarted(AnimationType.FLAG_CAPTURE);
        timer.start();
    }

    public void startPulseHighlight(Point position) {
        this.pulsePosition = position;
        this.pulsing = true;
        this.pulseAlpha = 0.2f;
        this.currentAnimation = Animation.PULSE;
        notifyStarted(AnimationType.PULSE);
        timer.start();
    }

    public void stopPulseHighlight() {
        this.pulsing = false;
        this.pulsePosition = null;
        if (currentAnimation == Animation.PULSE) {
            currentAnimation = null;
            timer.stop();
            notifyCompleted(AnimationType.PULSE);
        }
    }

    private void tick() {
        long elapsed = System.currentTimeMillis() - startTime;

        if (currentAnimation == Animation.MOVE) {
            progress = Math.min(1f, (float) elapsed / Constants.MOVE_ANIMATION_MS);
            if (progress >= 1f) {
                currentAnimation = null;
                timer.stop();
                notifyCompleted(AnimationType.MOVE);
                if (onComplete != null) onComplete.run();
            }
        } else if (currentAnimation == Animation.CHALLENGE) {
            tickChallenge(elapsed);
        } else if (currentAnimation == Animation.PULSE) {
            pulseAlpha = 0.2f + 0.4f * (float) (0.5 + 0.5 * Math.sin(elapsed * 0.006));
        }
    }

    private void tickChallenge(long elapsed) {
        int phase1End = Constants.FLIP_PHASE_MS;
        int phase2End = phase1End + Constants.FLIP_PHASE_MS;
        int phase3End = phase2End + Constants.RESULT_DISPLAY_MS;
        int phase4End = phase3End + Constants.FADE_OUT_MS;

        if (elapsed < phase1End) {
            challengePhase = 0;
            challengeScaleX = 1.0f - (float) elapsed / phase1End;
        } else if (elapsed < phase2End) {
            challengePhase = 1;
            challengeScaleX = (float) (elapsed - phase1End) / (phase2End - phase1End);
        } else if (elapsed < phase3End) {
            challengePhase = 2;
            challengeScaleX = 1.0f;
        } else if (elapsed < phase4End) {
            challengePhase = 3;
            fadeAlpha = 1.0f - (float) (elapsed - phase3End) / (phase4End - phase3End);
        } else {
            currentAnimation = null;
            timer.stop();
            notifyCompleted(AnimationType.CHALLENGE);
            if (onComplete != null) onComplete.run();
        }
    }

    public float easeOut(float t) {
        return 1 - (1 - t) * (1 - t);
    }

    public Point getAnimFrom() { return animFrom; }
    public Point getAnimTo() { return animTo; }
    public Piece getAnimPiece() { return animPiece; }
    public float getProgress() { return progress; }
    public boolean isAnimating() { return currentAnimation != null; }

    public Piece getChallengeAttacker() { return challengeAttacker; }
    public Piece getChallengeDefender() { return challengeDefender; }
    public ChallengeResult getChallengeResult() { return challengeResult; }
    public int getChallengePhase() { return challengePhase; }
    public float getChallengeScaleX() { return challengeScaleX; }
    public float getFadeAlpha() { return fadeAlpha; }

    public Point getPulsePosition() { return pulsePosition; }
    public boolean isPulsing() { return pulsing; }
    public float getPulseAlpha() { return pulseAlpha; }

    public void addListener(AnimationListener listener) { listeners.add(listener); }
    public void removeListener(AnimationListener listener) { listeners.remove(listener); }

    private void notifyStarted(AnimationType type) {
        for (AnimationListener l : listeners) l.onAnimationStarted(type);
    }
    private void notifyCompleted(AnimationType type) {
        for (AnimationListener l : listeners) l.onAnimationCompleted(type);
    }

    private enum Animation {
        MOVE, CHALLENGE, FLAG_CAPTURE, PULSE
    }
}