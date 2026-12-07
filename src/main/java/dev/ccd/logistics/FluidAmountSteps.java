package dev.ccd.logistics;

/** Snap fluid controls to useful recipe and bucket increments without carrying a remainder. */
public final class FluidAmountSteps {
    private FluidAmountSteps() {}

    public static int scroll(int current, int direction, boolean shift, boolean control, int minimum, int maximum) {
        int step = shift ? 1000 : control ? 250 : 50;
        long next = direction > 0 ? ((long) current / step + 1) * step
            : direction < 0 ? Math.floorDiv((long) current - 1, step) * step : current;
        return (int) Math.clamp(next, minimum, maximum);
    }
}
