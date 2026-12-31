package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;

/**
 * How long things take. The starting values are ESTIMATES until we time the robot.
 * Driving speeds up, cruises, then slows down, over a bit more distance than a straight line.
 */
public class TravelTimes {
    private static final Place[] PLACES = Place.values();

    public double inchesPerSecond = AutoConstants.EST_DRIVE_INCHES_PER_SECOND;
    public double inchesPerSecondSquared = AutoConstants.EST_DRIVE_INCHES_PER_SECOND_SQUARED;
    public double flowerPickupSeconds = AutoConstants.EST_FLOWER_PICKUP_SECONDS;
    public double readyToShootSeconds = AutoConstants.EST_READY_TO_SHOOT_SECONDS;
    public double secondsPerBall = AutoConstants.EST_SECONDS_PER_BALL;

    /** 1 is normal. 0.8 means every drive takes 20% less time. For trying out "what if". */
    public double drivingFactor = 1;

    // [from][to], 0 when we have no path between them
    private final double[][] pathSeconds = new double[Place.values().length][Place.values().length];

    /** Use the real path's time between these two places, instead of a straight-line guess. */
    public void setPathSeconds(Place from, Place to, double seconds) {
        pathSeconds[from.ordinal()][to.ordinal()] = seconds;
    }

    public double driveSeconds(Place from, Place to) {
        double seconds = pathSeconds[from.ordinal()][to.ordinal()];
        return seconds > 0 ? seconds * drivingFactor
                : straightLineSeconds(from.blueX, from.blueY, to);
    }

    /** From anywhere, in blue view. If we're at a known place, this uses the real path's time. */
    public double driveSeconds(double fromX, double fromY, Place to) {
        for (Place from : PLACES) {
            boolean here = Math.hypot(fromX - from.blueX, fromY - from.blueY) < AutoConstants.AT_PLACE_INCHES;
            if (here && pathSeconds[from.ordinal()][to.ordinal()] > 0) return driveSeconds(from, to);
        }
        return straightLineSeconds(fromX, fromY, to);
    }

    private double straightLineSeconds(double fromX, double fromY, Place to) {
        double inches = Math.hypot(to.blueX - fromX, to.blueY - fromY) * AutoConstants.EST_PATH_DETOUR;
        double inchesToReachFullSpeed = inchesPerSecond * inchesPerSecond / inchesPerSecondSquared;

        double seconds = inches < inchesToReachFullSpeed
                ? 2 * Math.sqrt(inches / inchesPerSecondSquared)
                : inches / inchesPerSecond + inchesPerSecond / inchesPerSecondSquared;
        return seconds * drivingFactor;
    }

    /** Time at the source: sitting at a FLOWER, or driving along a row of balls. */
    public double pickupSeconds(Source source) {
        return source.isFlower() ? flowerPickupSeconds : driveSeconds(source.from, source.to);
    }

    /** Settle, aim and fire. */
    public double shootSeconds(int balls) {
        return readyToShootSeconds + balls * secondsPerBall;
    }
}
