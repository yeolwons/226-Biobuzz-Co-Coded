package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.robot.Constants;

/**
 * Drives the robot's outline along a path and finds the closest it gets to each obstacle.
 * Works in blue view. Red paths are turned 180 degrees first.
 */
class CollisionChecker {
    static final double FIELD_INCHES = 144;

    // HIVE frame base, from the official drawing: 49.46 x 38.95 in, centered. All of it is blocked.
    private static final double HIVE_HALF_X = 49.46 / 2;
    private static final double HIVE_HALF_Y = 38.95 / 2;

    // FLOWER: 2.4 in from center to flat side in the official drawing, so 2.8 to a corner.
    private static final double FLOWER_RADIUS = 2.8;
    private static final double[][] FLOWERS = {{96, 2.4}, {141.6, 96}, {48, 141.6}, {2.4, 48}};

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
        /** Our side may touch the far wall, but only while we're parallel to it. */
        final boolean besideFarWall;

        Contact(double outUntil, double touchingUntil, boolean besideFarWall) {
            this.outUntil = outUntil;
            this.touchingUntil = touchingUntil;
            this.besideFarWall = besideFarWall;
        }
    }

    /** @param shiftY moves the whole path, to check a robot that really starts closer to the far wall */
    static Closest[] check(Path path, boolean blueAlliance, Contact contact, double shiftY) {
        Closest[] closest = new Closest[Obstacle.values().length];
        for (Obstacle obstacle : Obstacle.values()) closest[obstacle.ordinal()] = new Closest(obstacle);

        double driven = 0;
        Pose last = null;
        for (int i = 0; i <= 200; i++) {
            Pose pose = blueView(path.get(i / 200.0), blueAlliance);
            pose = pose.withY(pose.y() + shiftY);
            if (last != null) driven += last.distance(pose);
            last = pose;

            // The robot's body must always keep clear of the walls. At a FLOWER, both may touch it.
            boolean parallel = Math.abs(Math.sin(pose.heading())) < 0.01;
            checkOutline(pose, Constants.CENTER_TO_FRONT_INCHES, contact.besideFarWall && parallel,
                    driven < contact.touchingUntil, closest);
            if (driven < contact.outUntil) {
                checkOutline(pose, Constants.CENTER_TO_FRONT_FLOWER_OUT_INCHES, driven < contact.touchingUntil,
                        driven < contact.touchingUntil, closest);
            }
        }
        return closest;
    }

    static Pose blueView(Pose pose, boolean blueAlliance) {
        return blueAlliance ? pose : new Pose(FIELD_INCHES - pose.x(), FIELD_INCHES - pose.y(), pose.heading() + Math.PI);
    }

    private static void checkOutline(Pose pose, double front, boolean mayTouchWall, boolean mayTouchFlower,
                                     Closest[] closest) {
        double back = -Constants.CENTER_TO_BACK_INCHES;
        double side = Constants.CENTER_TO_SIDE_INCHES;

        for (int k = 0; k <= 40; k++) {
            double part = k / 40.0;
            double along = back + (front - back) * part;
            double across = -side + 2 * side * part;
            checkPoint(pose, along, side, mayTouchWall, mayTouchFlower, closest);
            checkPoint(pose, along, -side, mayTouchWall, mayTouchFlower, closest);
            checkPoint(pose, back, across, mayTouchWall, mayTouchFlower, closest);
            checkPoint(pose, front, across, mayTouchWall, mayTouchFlower, closest);
        }
    }

    private static void checkPoint(Pose pose, double forward, double left, boolean mayTouchWall,
                                   boolean mayTouchFlower, Closest[] closest) {
        double cos = Math.cos(pose.heading());
        double sin = Math.sin(pose.heading());
        double x = pose.x() + forward * cos - left * sin;
        double y = pose.y() + forward * sin + left * cos;

        keepSmallest(closest, Obstacle.HIVE, pose, distanceToHive(x, y));
        keepSmallest(closest, Obstacle.OPPONENT_SIDE, pose, x - FIELD_INCHES / 2);
        if (!mayTouchWall) {
            keepSmallest(closest, Obstacle.WALL, pose,
                    Math.min(Math.min(x, y), Math.min(FIELD_INCHES - x, FIELD_INCHES - y)));
        }
        if (mayTouchFlower) return;
        for (double[] flower : FLOWERS) {
            keepSmallest(closest, Obstacle.FLOWER, pose,
                    Math.hypot(x - flower[0], y - flower[1]) - FLOWER_RADIUS);
        }
    }

    /** Negative inside. */
    private static double distanceToHive(double x, double y) {
        double dx = Math.abs(x - FIELD_INCHES / 2) - HIVE_HALF_X;
        double dy = Math.abs(y - FIELD_INCHES / 2) - HIVE_HALF_Y;
        if (dx <= 0 && dy <= 0) return Math.max(dx, dy);
        return Math.hypot(Math.max(dx, 0), Math.max(dy, 0));
    }

    private static void keepSmallest(Closest[] closest, Obstacle obstacle, Pose pose, double inches) {
        Closest entry = closest[obstacle.ordinal()];
        if (inches < entry.inches) {
            entry.inches = inches;
            entry.where = pose;
        }
    }
}
