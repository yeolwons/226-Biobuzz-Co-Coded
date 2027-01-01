package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.robot.Constants;

/**
 * Drives the robot's outline along a path and finds the closest it gets to each obstacle.
 * Works in blue view. Red paths are turned 180 degrees first.
 */
class CollisionChecker {
    // FLOWER: 2.4 in from center to flat side in the official drawing, so 2.8 to a corner.
    private static final double FLOWER_RADIUS = 2.8;

    /** Touching a wall is fine where it's allowed. Going farther than this through it never is. */
    private static final double THROUGH_WALL_INCHES = 0.15;

    /** Which rule to use for the HIVE. */
    enum HiveRule {
        /** Nothing may go between the bars. */
        KEEP_OUT,
        /** Driving under is approved for this path. Keep clear of the real bars and legs. */
        DRIVE_UNDER
    }

    enum Obstacle { WALL, HIVE, FLOWER, OPPONENT_SIDE }

    static class Closest {
        final Obstacle obstacle;
        double inches = Double.POSITIVE_INFINITY;
        Pose where;

        Closest(Obstacle obstacle) {
            this.obstacle = obstacle;
        }

        @Override
        public String toString() {
            return String.format("%.1f in from %s at (%.1f, %.1f, %.0f deg)", inches, obstacle,
                    where.x(), where.y(), Math.toDegrees(where.heading()));
        }
    }

    /** What may touch what during a path, and where the flower arm is. Distances are inches driven since the path started. */
    static class Contact {
        /** The arm may be out until here. */
        final double outUntil;
        /** Until here the arm is meant to touch its FLOWER and the wall behind it. */
        final double touchingUntil;
        /** Our side may touch a wall, but only while we're parallel to it. */
        final boolean besideWall;
        /** The same two for the end of the path: the arm is out, and may touch, for this many last inches. */
        double outForLast = 0;
        double touchingForLast = 0;

        Contact(double outUntil, double touchingUntil, boolean besideWall) {
            this.outUntil = outUntil;
            this.touchingUntil = touchingUntil;
            this.besideWall = besideWall;
        }

        Contact atTheEnd(double outForLast, double touchingForLast) {
            this.outForLast = outForLast;
            this.touchingForLast = touchingForLast;
            return this;
        }
    }

    /** The field sizes our test plan allows, and the smallest gap we accept in each. */
    static final Field[] FIELDS = {new Field(140.5), new Field(141), new Field(141.5), new Field(144)};

    /** 2 in normally. On a field smaller than our 141.5 in everything is closer together, so 1.5 in. */
    static double clearanceInches(Field field) {
        return field.sizeInches < 141.5 ? 1.5 : 2;
    }

    /** From our estimate up to twice as quick, because we haven't measured it. */
    private static final double[] ACCELERATIONS = {60, 80, 100, 120};

    /**
     * The farthest we can get out of a FLOWER before the arm is all the way up, however quickly the robot
     * speeds up. Lifts it by the same rules as AutoExecutor. The arm gets 20% longer than its measured time.
     */
    static double armOutInches(Path path, Place flower, Place to) {
        double[] driven = new double[201];
        for (int i = 0; i < 200; i++) {
            driven[i + 1] = driven[i] + path.get(i / 200.0).distance(path.get((i + 1) / 200.0));
        }
        boolean parking = to == Place.PARK || to == Place.FAST_PARK;
        double holdSeconds = parking ? 0 : PathSet.armHoldSeconds(flower, to);
        double holdInches = PathSet.armHoldInches(flower, to);

        double most = 0;
        for (double acceleration : ACCELERATIONS) {
            for (double shareOfTopSpeed : new double[]{AutoConstants.EST_SHARE_OF_TOP_SPEED, 1}) {
                double[] seconds = PathTimer.secondsAlong(path, shareOfTopSpeed, 140, acceleration);
                double movedAt = Double.NaN;
                double armUpAt = Double.POSITIVE_INFINITY;
                int i = 0;
                while (i < 200 && seconds[i] < armUpAt) {
                    i++;
                    if (Double.isNaN(movedAt) && driven[i] > AutoConstants.STARTED_MOVING_INCHES) movedAt = seconds[i];
                    boolean lift = driven[i] > AutoConstants.FAST_ARM_UP_AFTER_INCHES
                            && (seconds[i] - movedAt >= holdSeconds || driven[i] >= holdInches);
                    if (lift && Double.isInfinite(armUpAt)) {
                        armUpAt = seconds[i] + AutoConstants.EST_ARM_SECONDS * AutoConstants.ARM_TIME_MARGIN;
                    }
                }
                most = Math.max(most, driven[i]);
            }
        }
        return most;
    }

    static Closest[] check(Path path, boolean blueAlliance, Field field, Contact contact, HiveRule hiveRule) {
        Closest[] closest = new Closest[Obstacle.values().length];
        for (Obstacle obstacle : Obstacle.values()) closest[obstacle.ordinal()] = new Closest(obstacle);

        double length = 0;
        for (int i = 0; i < 200; i++) length += path.get(i / 200.0).distance(path.get((i + 1) / 200.0));

        double driven = 0;
        Pose last = null;
        for (int i = 0; i <= 200; i++) {
            Pose pose = blueView(path.get(i / 200.0), blueAlliance, field);
            if (last != null) driven += last.distance(pose);
            last = pose;

            boolean armOut = driven < contact.outUntil || length - driven < contact.outForLast;
            boolean touching = driven < contact.touchingUntil || length - driven < contact.touchingForLast;

            // The robot's body must always keep clear of the walls. At a FLOWER, both may touch it.
            boolean parallel = Math.abs(Math.sin(2 * pose.heading())) < 0.02;
            checkOutline(pose, Constants.CENTER_TO_FRONT_INCHES, contact.besideWall && parallel,
                    touching, field, hiveRule, closest);
            if (armOut) {
                checkOutline(pose, Constants.CENTER_TO_FRONT_FLOWER_OUT_INCHES, touching, touching,
                        field, hiveRule, closest);
            }
        }
        return closest;
    }

    static Pose blueView(Pose pose, boolean blueAlliance, Field field) {
        return blueAlliance ? pose
                : new Pose(field.turn(pose.x()), field.turn(pose.y()), pose.heading() + Math.PI);
    }

    private static void checkOutline(Pose pose, double front, boolean mayTouchWall, boolean mayTouchFlower,
                                     Field field, HiveRule hiveRule, Closest[] closest) {
        double back = -Constants.CENTER_TO_BACK_INCHES;
        double side = Constants.CENTER_TO_SIDE_INCHES;

        for (int k = 0; k <= 40; k++) {
            double part = k / 40.0;
            double along = back + (front - back) * part;
            double across = -side + 2 * side * part;
            checkPoint(pose, along, side, mayTouchWall, mayTouchFlower, field, hiveRule, closest);
            checkPoint(pose, along, -side, mayTouchWall, mayTouchFlower, field, hiveRule, closest);
            checkPoint(pose, back, across, mayTouchWall, mayTouchFlower, field, hiveRule, closest);
            checkPoint(pose, front, across, mayTouchWall, mayTouchFlower, field, hiveRule, closest);
        }
    }

    private static void checkPoint(Pose pose, double forward, double left, boolean mayTouchWall,
                                   boolean mayTouchFlower, Field field, HiveRule hiveRule,
                                   Closest[] closest) {
        double cos = Math.cos(pose.heading());
        double sin = Math.sin(pose.heading());
        double x = pose.x() + forward * cos - left * sin;
        double y = pose.y() + forward * sin + left * cos;

        keepSmallest(closest, Obstacle.HIVE, pose, hiveRule == HiveRule.DRIVE_UNDER
                ? HiveFrame.distance(x, y, field) : HiveFrame.distanceToSolidBlock(x, y, field));
        keepSmallest(closest, Obstacle.OPPONENT_SIDE, pose, x - field.centerInches);
        double toWall = Math.min(Math.min(x, y), Math.min(field.sizeInches - x, field.sizeInches - y));
        boolean arm = forward > Constants.CENTER_TO_FRONT_INCHES; // it folds up against the wall
        if (!mayTouchWall || (!arm && toWall < -THROUGH_WALL_INCHES)) {
            keepSmallest(closest, Obstacle.WALL, pose, toWall);
        }
        if (mayTouchFlower) return;
        double[][] flowers = {
                {field.audienceFlowerX, field.audienceFlowerY},
                {field.sideFlowerX, field.sideFlowerY},
                {field.turn(field.audienceFlowerX), field.turn(field.audienceFlowerY)},
                {field.turn(field.sideFlowerX), field.turn(field.sideFlowerY)}};
        for (double[] flower : flowers) {
            keepSmallest(closest, Obstacle.FLOWER, pose,
                    Math.hypot(x - flower[0], y - flower[1]) - FLOWER_RADIUS);
        }
    }

    private static void keepSmallest(Closest[] closest, Obstacle obstacle, Pose pose, double inches) {
        Closest entry = closest[obstacle.ordinal()];
        if (inches < entry.inches) {
            entry.inches = inches;
            entry.where = pose;
        }
    }
}
