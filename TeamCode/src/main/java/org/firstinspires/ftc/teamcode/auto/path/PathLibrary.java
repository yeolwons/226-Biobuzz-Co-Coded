package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.pedropathing.paths.curves.Curve;
import com.pedropathing.paths.interpolator.Interpolator;
import com.pedropathing.paths.interpolator.PiecewiseInterpolator;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.TravelTimes;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.firstinspires.ftc.teamcode.auto.plan.Place.*;

/**
 * Every path the planner can ask for, built once during init.
 *
 * All numbers here are for BLUE. toField() turns them 180 degrees for red, so there is only one
 * set of waypoints. PathLibraryTest checks every path for collisions, for both alliances.
 *
 * On the paths that pass the HIVE, the robot turns to face it so the front camera can see which
 * CELL is up.
 */
public class PathLibrary {
    private static final double ALREADY_THERE_INCHES = 0.5;
    /** Next to a wall, drive this far before starting to turn, or stop turning this far before. */
    private static final double CLEAR_OF_WALL_INCHES = 8;

    private final boolean blueAlliance;
    private final Field field;
    private final Map<String, Path> paths = new LinkedHashMap<>();
    private final Map<String, Double> seconds = new HashMap<>();

    public PathLibrary(boolean blueAlliance, Field field) {
        this.blueAlliance = blueAlliance;
        this.field = field;

        // ----- Picking up -----
        // Straight, so the arm can be down. The robot drives these forward.
        curve(GARDEN_START, GARDEN_END);
        curve(PARTNER_START, PARTNER_END);
        curve(FLOWER_AUDIENCE_APPROACH, FLOWER_AUDIENCE);
        curve(FLOWER_SIDE_APPROACH, FLOWER_SIDE);

        // ----- Past the HIVE, looking at it -----
        // The two numbers say which part of the curve faces the HIVE (0 = start, 1 = end).
        // The at() points pull the curve toward them, to keep it away from the HIVE.
        look(GARDEN_END, SHOOT_AUDIENCE, 0.32, 0.75, at(114, 104), at(120, 48));
        look(GARDEN_END, FLOWER_AUDIENCE_APPROACH, 0.32, 0.60, at(112, 104), at(130, 34));
        look(START, SHOOT_AUDIENCE, 0.30, 0.75, at(122, 112), at(122, 45));
        look(START, FLOWER_AUDIENCE_APPROACH, 0.30, 0.60, at(122, 112), at(130, 32));
        look(SHOOT_FAR, SHOOT_AUDIENCE, 0.20, 0.75, at(118, 95), at(118, 50));
        look(SHOOT_FAR, FLOWER_AUDIENCE_APPROACH, 0.20, 0.60, at(120, 92), at(126, 34));
        look(SHOOT_AUDIENCE, SHOOT_FAR, 0.25, 0.80, at(118, 50), at(118, 95));
        look(SHOOT_AUDIENCE, FLOWER_SIDE_APPROACH, 0.25, 0.60, at(121, 55));
        look(FLOWER_AUDIENCE, SHOOT_FAR, 0.35, 0.80, at(97, 31), at(138, 36), at(118, 95));
        look(FLOWER_AUDIENCE, FLOWER_SIDE_APPROACH, 0.35, 0.65, at(97, 31), at(134, 40), at(120, 75));
        look(FLOWER_SIDE, SHOOT_AUDIENCE, 0.35, 0.75, at(112, 93), at(119, 50));
        look(FLOWER_AUDIENCE, PARTNER_START, 0.40, 0.66, at(97, 31), at(122, 34), at(118, 74));
        look(SHOOT_AUDIENCE, PARTNER_START, 0.20, 0.60, at(122, 34), at(116, 74));
        look(PARTNER_END, SHOOT_AUDIENCE, 0.40, 0.80, at(122, 72), at(120, 44));
        look(FLOWER_SIDE, FLOWER_AUDIENCE_APPROACH, 0.35, 0.65, at(112, 93), at(136, 46), at(100, 40));
        look(FLOWER_AUDIENCE, GARDEN_START, 0.35, 0.75, at(97, 31), at(142, 40), at(112, 112));
        look(SHOOT_AUDIENCE, GARDEN_START, 0.25, 0.75, at(122, 50), at(120, 105));
        look(PARTNER_END, FLOWER_AUDIENCE_APPROACH, 0.35, 0.60, at(122, 72), at(118, 34));

        // ----- Not past the HIVE -----
        curve(START, FLOWER_SIDE_APPROACH, at(101, 105));
        curve(START, PARTNER_START, at(104, 112), at(116, 82));
        curve(GARDEN_END, SHOOT_FAR, at(127, 122));
        curve(GARDEN_END, FLOWER_SIDE_APPROACH);
        curve(GARDEN_END, PARTNER_START, at(112, 108), at(114, 82));
        curve(FLOWER_SIDE, SHOOT_FAR, at(112, 93));
        curve(FLOWER_SIDE, PARTNER_START, at(112, 93), at(116, 78));
        curve(PARTNER_END, SHOOT_FAR, at(118, 78));
        curve(PARTNER_END, FLOWER_SIDE_APPROACH, at(122, 72), at(110, 88));
        curve(SHOOT_FAR, GARDEN_START, at(100, 126));
        curve(FLOWER_SIDE, GARDEN_START, at(112, 93), at(101, 112));
        curve(PARTNER_END, GARDEN_START, at(116, 90), at(101, 112));
        curve(SHOOT_FAR, FLOWER_SIDE_APPROACH);
        curve(SHOOT_FAR, PARTNER_START, at(112, 80));
        curve(SHOOT_AUDIENCE, FLOWER_AUDIENCE_APPROACH);

        // ----- Parking, from anywhere we stop -----
        curve(START, PARK, at(122, 110));
        curve(GARDEN_END, PARK, at(112, 95));
        curve(SHOOT_FAR, PARK, at(122, 95));
        curve(SHOOT_AUDIENCE, PARK);
        curve(FLOWER_AUDIENCE, PARK, at(97, 33));
        curve(FLOWER_SIDE, PARK, at(112, 93), at(122, 65));
        curve(PARTNER_END, PARK);
    }

    /** The path between two places. Null if we're already there, or if we didn't build one. */
    public Path get(Place from, Place to) {
        return paths.get(name(from, to));
    }

    /** Tells the planner how long each of these paths should take. */
    public void giveTimesTo(TravelTimes times) {
        for (Place from : Place.values()) {
            for (Place to : Place.values()) {
                Double toThere = seconds.get(name(from, to.approach() == null ? to : to.approach()));
                if (toThere == null) continue;

                double straightIn = to.approach() == null ? 0 : seconds.get(name(to.approach(), to));
                times.setPathSeconds(from, to, toThere + straightIn);
            }
        }
    }

    /** Every path by name, for tests and timing. */
    public Map<String, Path> all() {
        return Collections.unmodifiableMap(paths);
    }

    public static String name(Place from, Place to) {
        return from + " -> " + to;
    }

    /** Give up on this path after this long. Longer paths get more time. */
    public double timeoutSeconds(Place from, Place to) {
        return seconds.get(name(from, to)) * AutoConstants.PATH_TIMEOUT_TIMES_ESTIMATE
                + AutoConstants.PATH_TIMEOUT_EXTRA_SECONDS;
    }

    /**
     * A straight line from wherever we are, or null if we're already there. Only for recovering
     * from an unexpected position: it is NOT checked for collisions.
     */
    public Path buildLive(Pose current, Place to) {
        Pose end = pose(to);
        if (current.distance(end) < ALREADY_THERE_INCHES) return null; // Pedro can't make a 0 in line
        return Paths.line(current, end).linear(current, end);
    }

    /** A place on the real field, for our alliance. */
    public Pose pose(Place place) {
        return toField(place.blueX, place.blueY, place.blueHeadingDegrees);
    }

    /** Red is blue turned 180 degrees around the middle of the field. */
    private Pose toField(double blueX, double blueY, double blueHeadingDegrees) {
        double heading = Math.toRadians(blueHeadingDegrees);
        return blueAlliance
                ? new Pose(blueX, blueY, heading)
                : new Pose(field.turn(blueX), field.turn(blueY), heading + Math.PI);
    }

    private Pose at(double blueX, double blueY) {
        return toField(blueX, blueY, 0);
    }

    /** A curve that turns evenly from the first heading to the last. With no at() points it's straight. */
    private void curve(Place from, Place to, Pose... controls) {
        Pose start = pose(leavingFrom(from));
        Path path = points(start, to, controls);
        if (from.blueHeadingDegrees == to.blueHeadingDegrees) {
            save(from, to, path.constant(start));
            return;
        }
        double turnFrom = isBesideWall(from) ? CLEAR_OF_WALL_INCHES / path.curve.length() : 0;
        double turnUntil = isBesideWall(to) ? 1 - CLEAR_OF_WALL_INCHES / path.curve.length() : 1;

        save(from, to, turnBetween(path, turnFrom, turnUntil, start.heading(), pose(to).heading(),
                Interpolator.linear(start, pose(to))));
    }

    /** A curve that turns to face the HIVE, keeps facing it, then turns to the final heading. */
    private void look(Place from, Place to, double lookFrom, double lookUntil, Pose... controls) {
        Pose start = pose(leavingFrom(from));
        Path path = points(start, to, controls);
        Pose hive = at(field.blueHiveX, field.blueHiveY);

        double turnFrom = isBesideWall(from) ? CLEAR_OF_WALL_INCHES / path.curve.length() : 0;
        double turnUntil = isBesideWall(to) ? 1 - CLEAR_OF_WALL_INCHES / path.curve.length() : 1;

        PiecewiseInterpolator heading = Interpolator.piecewise();
        if (turnFrom > 0) heading.until(turnFrom, Interpolator.constant(start));
        heading.until(lookFrom, Interpolator.linear(start.heading(), headingToward(hive, path.curve, lookFrom)));
        heading.until(lookUntil, Interpolator.facingPoint(hive));
        heading.until(turnUntil, Interpolator.linear(
                headingToward(hive, path.curve, lookUntil), pose(to).heading()));
        if (turnUntil < 1) heading.until(1, Interpolator.constant(pose(to)));
        save(from, to, path.heading(heading));
    }

    /** Holds the first heading, turns, then holds the last heading. */
    private static Path turnBetween(Path path, double turnFrom, double turnUntil,
                                    double firstHeading, double lastHeading, Interpolator turn) {
        PiecewiseInterpolator heading = Interpolator.piecewise();
        if (turnFrom > 0) heading.until(turnFrom, Interpolator.constant(firstHeading));
        heading.until(turnUntil, turn);
        if (turnUntil < 1) heading.until(1, Interpolator.constant(lastHeading));
        return path.heading(heading);
    }

    /** We're right next to a wall here, so turning would scrape it. */
    private static boolean isBesideWall(Place place) {
        return place == START || place == GARDEN_START || place == GARDEN_END
                || place == PARTNER_START || place == PARTNER_END;
    }

    private Path points(Pose start, Place to, Pose... controls) {
        if (controls.length == 0) return Paths.line(start, pose(to));

        Pose[] all = new Pose[controls.length + 2];
        all[0] = start;
        System.arraycopy(controls, 0, all, 1, controls.length);
        all[all.length - 1] = pose(to);
        return Paths.curve(all);
    }

    /** At a FLOWER we back straight out to its lined-up spot before turning, because the arm is down. */
    private static Place leavingFrom(Place from) {
        return from.approach() == null ? from : from.approach();
    }

    private void save(Place from, Place to, Path path) {
        if (from.approach() != null) {
            Pose flower = pose(from);
            path = Paths.path(Paths.line(flower, pose(from.approach())).constant(flower), path);
        }
        paths.put(name(from, to), path);
        seconds.put(name(from, to), PathTimer.seconds(path));
    }

    private static double headingToward(Pose target, Curve curve, double partDone) {
        return target.toVector2D().minus(curve.get(curve.parameter(partDone))).theta();
    }
}
