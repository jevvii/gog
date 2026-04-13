package com.gotg.events;

public interface AnimationListener {
    void onAnimationStarted(AnimationType type);
    void onAnimationCompleted(AnimationType type);

    enum AnimationType {
        MOVE, CHALLENGE, FLAG_CAPTURE, PULSE
    }
}