package com.catdetector.logic;

/**
 * Turns a noisy per-frame yes/no into a stable state: the state only flips after
 * {@code requiredFrames} consecutive frames agree.
 */
public final class Debouncer {

    private final int requiredFrames;
    private boolean state;
    private int streak;

    public Debouncer(int requiredFrames) {
        if (requiredFrames < 1) {
            throw new IllegalArgumentException("requiredFrames must be >= 1");
        }
        this.requiredFrames = requiredFrames;
    }

    /**
     * Feeds one frame's result.
     *
     * @return true if the stable state changed with this frame
     */
    public boolean update(boolean frameValue) {
        if (frameValue == state) {
            streak = 0;
            return false;
        }
        streak++;
        if (streak >= requiredFrames) {
            state = frameValue;
            streak = 0;
            return true;
        }
        return false;
    }

    public boolean state() {
        return state;
    }
}
