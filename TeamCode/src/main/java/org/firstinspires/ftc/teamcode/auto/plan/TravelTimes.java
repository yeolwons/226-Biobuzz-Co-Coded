package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;

/**
 * How long things take. The starting values are ESTIMATES until we time the robot.
 * Driving speeds up, cruises, then slows down, over a bit more distance than a straight line.
 */
public class TravelTimes {
    public double inchesPerSecond = AutoConstants.EST_DRIVE_INCHES_PER_SECOND;
    public double inchesPerSecondSquared = AutoConstants.EST_DRIVE_INCHES_PER_SECOND_SQUARED;
    public double flowerPickupSeconds = AutoConstants.EST_FLOWER_PICKUP_SECONDS;
    public double readyToShootSeconds = AutoConstants.EST_READY_TO_SHOOT_SECONDS;
    public double secondsPerBall = AutoConstants.EST_SECONDS_PER_BALL;

    public double driveSeconds(double fromX, double fromY, double toX, double toY) {
        double inches = Math.hypot(toX - fromX, toY - fromY) * AutoConstants.EST_PATH_DETOUR;
        double inchesToReachFullSpeed = inchesPerSecond * inchesPerSecond / inchesPerSecondSquared;

        if (inches < inchesToReachFullSpeed) {
            return 2 * Math.sqrt(inches / inchesPerSecondSquared);
        }
        return inches / inchesPerSecond + inchesPerSecond / inchesPerSecondSquared;
    }

    public double driveSeconds(Place from, Place to) {
        return driveSeconds(from.blueX, from.blueY, to.blueX, to.blueY);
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
