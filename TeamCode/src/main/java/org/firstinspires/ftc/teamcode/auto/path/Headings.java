package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.curves.Curve;
import com.pedropathing.paths.interpolator.Interpolator;

import org.firstinspires.ftc.teamcode.auto.plan.Place;

/**
 * Which way the robot faces along a path.
 *
 * We don't use Pedro's Interpolator.piecewise(). At the very end of a path made of several parts,
 * rounding can make "how far along" a hair more than 1, and then piecewise() crashes.
 */
class Headings {

    /**
     * Holds the first heading, turns, then holds the last one. Parts go from 0 to 1.
     *
     * @param turnBy how far to turn, from turnBetween(). Counterclockwise is positive.
     */
    static Interpolator turn(double firstHeading, double turnBy, double turnFrom, double turnUntil) {
        return Interpolator.geometric((curve, t) ->
                firstHeading + turnBy * limit((partDone(curve, t) - turnFrom) / (turnUntil - turnFrom)));
    }

    /**
     * The short way between two places' headings, in radians. Worked out from the BLUE headings for both
     * alliances. Otherwise, for exactly half a turn, rounding could send red the other way than blue.
     */
    static double turnBetween(Place from, Place to) {
        double degrees = to.blueHeadingDegrees - from.blueHeadingDegrees;
        if (degrees > 180) degrees -= 360;
        if (degrees < -180) degrees += 360;
        return Math.toRadians(degrees);
    }

    /** Holds the first heading, turns to face a point, faces it, turns to the last heading, holds that. */
    static Interpolator turnLookTurn(double firstHeading, double lastHeading, Pose lookAt,
                                     double turnFrom, double lookFrom, double lookUntil, double turnUntil) {
        return Interpolator.geometric((curve, t) -> {
            double done = partDone(curve, t);
            if (done < lookFrom) {
                return between(firstHeading, toward(lookAt, curve, lookFrom), (done - turnFrom) / (lookFrom - turnFrom));
            }
            if (done <= lookUntil) {
                return toward(lookAt, curve, done);
            }
            return between(toward(lookAt, curve, lookUntil), lastHeading, (done - lookUntil) / (turnUntil - lookUntil));
        });
    }

    /** How much of the distance is behind us, always 0 to 1. */
    private static double partDone(Curve curve, double t) {
        double done = curve.pathCompletion(limit(t));
        return Double.isNaN(done) ? limit(t) : limit(done);
    }

    private static double toward(Pose target, Curve curve, double partDone) {
        return target.toVector2D().minus(curve.get(limit(curve.parameter(limit(partDone))))).theta();
    }

    private static double between(double first, double last, double part) {
        double shortWay = Math.IEEEremainder(last - first, 2 * Math.PI);
        return first + shortWay * limit(part);
    }

    private static double limit(double value) {
        return Math.max(0, Math.min(1, value));
    }
}
