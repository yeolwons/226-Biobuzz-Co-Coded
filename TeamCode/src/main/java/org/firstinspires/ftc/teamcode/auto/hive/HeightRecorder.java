package org.firstinspires.ftc.teamcode.auto.hive;

/** Averages each CELL's tag height over a set number of frames. Used for calibration. */
public class HeightRecorder {
    private final int framesWanted;
    private int frames;

    private double farTotal, farMin, farMax;
    private int farCount;
    private double audienceTotal, audienceMin, audienceMax;
    private int audienceCount;

    public HeightRecorder(int framesWanted) {
        this.framesWanted = framesWanted;
        farMin = audienceMin = Double.POSITIVE_INFINITY;
        farMax = audienceMax = Double.NEGATIVE_INFINITY;
    }

    /** Add one new frame. Pass NaN for a CELL whose tags weren't seen. */
    public void add(double farHeightInches, double audienceHeightInches) {
        if (isDone()) return;
        if (Double.isNaN(farHeightInches) && Double.isNaN(audienceHeightInches)) return;
        frames++;

        if (!Double.isNaN(farHeightInches)) {
            farTotal += farHeightInches;
            farMin = Math.min(farMin, farHeightInches);
            farMax = Math.max(farMax, farHeightInches);
            farCount++;
        }
        if (!Double.isNaN(audienceHeightInches)) {
            audienceTotal += audienceHeightInches;
            audienceMin = Math.min(audienceMin, audienceHeightInches);
            audienceMax = Math.max(audienceMax, audienceHeightInches);
            audienceCount++;
        }
    }

    public boolean isDone() {
        return frames >= framesWanted;
    }

    public int getFrames() {
        return frames;
    }

    /** NaN if the far tags were never seen. */
    public double getFarAverage() {
        return farCount == 0 ? Double.NaN : farTotal / farCount;
    }

    /** NaN if the audience tags were never seen. */
    public double getAudienceAverage() {
        return audienceCount == 0 ? Double.NaN : audienceTotal / audienceCount;
    }

    /** Highest minus lowest. A big number means the readings are jumpy. */
    public double getSpreadInches() {
        return Math.max(farCount == 0 ? 0 : farMax - farMin,
                audienceCount == 0 ? 0 : audienceMax - audienceMin);
    }
}
