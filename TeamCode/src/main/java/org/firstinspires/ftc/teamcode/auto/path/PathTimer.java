package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;

/**
 * ESTIMATES how long a path takes. It speeds up, slows down for turns and tight curves, and stops
 * at the end.
 * Driving sideways is slower than driving forward, and so is driving while turning.
 */
public class PathTimer {
    private static final int STEPS = 200;

    /** Time at each of the 201 points along the path, in seconds from the start. */
    public static double[] secondsAlong(Path path) {
        return secondsAlong(path, AutoConstants.EST_SHARE_OF_TOP_SPEED,
                AutoConstants.EST_DRIVE_INCHES_PER_SECOND_SQUARED);
    }

    /** With a different top speed, and braking harder or softer than it speeds up. */
    public static double[] secondsAlong(Path path, double shareOfTopSpeed, double braking) {
        return secondsAlong(path, shareOfTopSpeed, braking, AutoConstants.EST_DRIVE_INCHES_PER_SECOND_SQUARED);
    }

    /** And speeding up quicker or slower than our estimate. */
    public static double[] secondsAlong(Path path, double shareOfTopSpeed, double braking, double acceleration) {
        Pose[] points = new Pose[STEPS + 1];
        for (int i = 0; i <= STEPS; i++) {
            points[i] = path.get((double) i / STEPS);
        }

        double[] inches = new double[STEPS]; // length of each step
        double[] speed = new double[STEPS + 1]; // fastest allowed at each point
        for (int i = 0; i < STEPS; i++) {
            inches[i] = points[i].distance(points[i + 1]);
            speed[i + 1] = i + 1 < STEPS ? speedLimit(points[i], points[i + 1], inches[i], shareOfTopSpeed) : 0;
            if (i > 0) {
                speed[i] = Math.min(speed[i], curveLimit(points[i - 1], points[i], points[i + 1], inches[i], acceleration));
            }
        }
        speed[0] = 0;

        // Can't speed up faster than this, going forward. Same for slowing down, going backward.
        for (int i = 1; i <= STEPS; i++) {
            speed[i] = Math.min(speed[i], Math.sqrt(speed[i - 1] * speed[i - 1] + 2 * acceleration * inches[i - 1]));
        }
        for (int i = STEPS - 1; i >= 0; i--) {
            speed[i] = Math.min(speed[i], Math.sqrt(speed[i + 1] * speed[i + 1] + 2 * braking * inches[i]));
        }

        double[] seconds = new double[STEPS + 1];
        for (int i = 0; i < STEPS; i++) {
            double averageSpeed = Math.max(0.1, (speed[i] + speed[i + 1]) / 2);
            seconds[i + 1] = seconds[i] + inches[i] / averageSpeed;
        }
        return seconds;
    }

    public static double seconds(Path path) {
        return secondsAlong(path)[STEPS];
    }

    /** Going around a curve uses up grip too: speed squared / radius can't be more than we can accelerate. */
    private static double curveLimit(Pose before, Pose here, Pose after, double inches, double acceleration) {
        double directionIn = Math.atan2(here.y() - before.y(), here.x() - before.x());
        double directionOut = Math.atan2(after.y() - here.y(), after.x() - here.x());
        double bend = Math.abs(Math.IEEEremainder(directionOut - directionIn, 2 * Math.PI));
        if (bend < 1e-6) return Double.POSITIVE_INFINITY;
        return Math.sqrt(acceleration * inches / bend);
    }

    private static double speedLimit(Pose from, Pose to, double inches, double shareOfTopSpeed) {
        double direction = Math.atan2(to.y() - from.y(), to.x() - from.x()) - from.heading();
        double topSpeed = shareOfTopSpeed / Math.hypot(
                Math.cos(direction) / AutoConstants.TOP_SPEED_FORWARD_INCHES_PER_SECOND,
                Math.sin(direction) / AutoConstants.TOP_SPEED_SIDEWAYS_INCHES_PER_SECOND);

        double turn = Math.abs(Math.IEEEremainder(to.heading() - from.heading(), 2 * Math.PI));
        if (turn < 1e-6) return topSpeed;
        double turnLimit = Math.toRadians(AutoConstants.EST_TURN_DEGREES_PER_SECOND) * inches / turn;
        return Math.min(topSpeed, turnLimit);
    }
}
