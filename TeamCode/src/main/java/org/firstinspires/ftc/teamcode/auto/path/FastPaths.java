package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.plan.Place;

import java.util.ArrayList;
import java.util.List;

import static org.firstinspires.ftc.teamcode.auto.plan.Place.*;

/**
 * Every path for the FAST route (rllyfastthreetip.json), built once during init. FastPathsTest
 * checks them all for collisions, for both alliances and both field sizes.
 *
 * Every path is: straight out, a curve, straight in. The robot only turns during the curve. That way
 * the flower arm goes in and out of a FLOWER straight, and corners don't scrape the walls.
 *
 * The c(x, y) points pull the curve toward them. They are measured from the CENTER of the field.
 */
public class FastPaths extends PathSet {

    /** @param underHive true to drive Path 1 under the HIVE, like the route file. false to go around it. */
    public FastPaths(boolean blueAlliance, Field field, boolean underHive) {
        super(blueAlliance, field);

        // ----- The route, in order -----
        if (underHive) { // the only path that may drive under the HIVE
            go(FAST_START, FAST_FLOWER_AUDIENCE, c(6.5, 50), c(16.6, 11.7), c(-8.9, -34.5), c(22.8, -26.5));
        } else {
            go(FAST_START, FAST_FLOWER_AUDIENCE, c(39, 24), c(36, 24), c(50, -31), c(24.6, -30));
        }
        go(FAST_FLOWER_AUDIENCE, FAST_CORNER, c(24, -36), c(65, -35));
        go(FAST_CORNER, FAST_FLOWER_SIDE, c(65, -37), c(34.7, 16.5));
        go(FAST_FLOWER_SIDE, FAST_SHOOT_FAR, c(41.8, 23.8));
        go(FAST_SHOOT_FAR, FAST_GARDEN, c(64.6, 48.3));
        go(FAST_GARDEN, FAST_PARK, c(45, 4), c(62, -7.6));

        // ----- With the better shooting spots, instead of shooting from the corners -----
        go(FAST_CORNER, FAST_SHOOT_AUDIENCE, c(65, -47.7), c(42.8, -42.2));
        go(FAST_SHOOT_AUDIENCE, FAST_FLOWER_SIDE, c(30.3, 23.2));
        go(FAST_GARDEN, FAST_SHOOT_LAST, c(64.6, 49.6));
        go(FAST_SHOOT_LAST, FAST_PARK, c(46.5, 40));

        // ----- Only if something goes wrong, or the source order changes -----
        // These curves were found by a search for the quickest one that stays 2 in clear.
        go(FAST_START, FAST_CORNER, c(45.4, 14.3), c(65.0, -28.4));
        go(FAST_START, FAST_SHOOT_AUDIENCE, c(43.3, 24.4), c(29.4, 20.6));
        go(FAST_START, FAST_FLOWER_SIDE, c(20, 38), c(28, 23.75));
        go(FAST_START, FAST_GARDEN, c(18, 40), c(61, 32));
        go(FAST_START, FAST_PARK, c(24, 40), c(48, 10));
        go(FAST_FLOWER_AUDIENCE, FAST_FLOWER_SIDE, c(47.3, -19.7), c(34.5, 23.0));
        go(FAST_FLOWER_AUDIENCE, FAST_GARDEN, c(57.7, 9.9), c(45.0, 14.1));
        go(FAST_FLOWER_AUDIENCE, FAST_PARK, c(43.0, -18.4), c(61.4, -24.9));
        go(FAST_FLOWER_AUDIENCE, FAST_SHOOT_FAR, c(24.2, -26.3), c(44.3, -35.8));
        go(FAST_FLOWER_AUDIENCE, FAST_SHOOT_LAST, c(59.9, 13.5), c(41.9, 3.3));
        go(FAST_CORNER, FAST_FLOWER_AUDIENCE, c(64.1, -41.6), c(24.3, -35.6));
        go(FAST_CORNER, FAST_GARDEN, c(62.3, -27.6), c(36.6, 0.1));
        go(FAST_CORNER, FAST_PARK, c(64.9, -43.6), c(48.5, -32.8));
        go(FAST_CORNER, FAST_SHOOT_FAR, c(65.4, -41.3), c(39.6, 2.1));
        go(FAST_SHOOT_AUDIENCE, FAST_CORNER, c(47.1, -40.3), c(64.6, -43.4));
        go(FAST_SHOOT_AUDIENCE, FAST_FLOWER_AUDIENCE, c(33.5, -43.1), c(24.0, -41.6));
        go(FAST_SHOOT_AUDIENCE, FAST_GARDEN, c(34.9, -7.1), c(40.3, -11.2));
        go(FAST_SHOOT_AUDIENCE, FAST_PARK, c(44, -40), c(57, -20));
        go(FAST_FLOWER_SIDE, FAST_CORNER, c(47.0, -42.3), c(64.5, -38.1));
        go(FAST_FLOWER_SIDE, FAST_FLOWER_AUDIENCE, c(44.6, -31.2), c(24.3, -29.6));
        go(FAST_FLOWER_SIDE, FAST_GARDEN, c(41, 38), c(63.5, 43));
        go(FAST_FLOWER_SIDE, FAST_PARK, c(54.1, -20.7), c(59.9, -14.0));
        go(FAST_FLOWER_SIDE, FAST_SHOOT_AUDIENCE, c(40.1, -59.5), c(41.7, -31.8));
        go(FAST_FLOWER_SIDE, FAST_SHOOT_LAST, c(43.9, 23.7), c(41.4, 26.8));
        go(FAST_SHOOT_FAR, FAST_CORNER, c(47.8, 15.6), c(49.0, -5.9));
        go(FAST_SHOOT_FAR, FAST_FLOWER_AUDIENCE, c(48.0, -18.9), c(24.0, -37.5));
        go(FAST_SHOOT_FAR, FAST_FLOWER_SIDE, c(50.9, 41.5), c(40.6, 23.9));
        go(FAST_SHOOT_FAR, FAST_PARK, c(53.6, 15.4), c(49.6, 17.9));
        go(FAST_SHOOT_FAR, FAST_SHOOT_AUDIENCE, c(36.1, -29.2), c(51.5, 7.3));
        go(FAST_GARDEN, FAST_CORNER, c(34.0, -11.6), c(60.5, -32.2));
        go(FAST_GARDEN, FAST_FLOWER_AUDIENCE, c(40.5, -4.6), c(51.9, -1.7));
        go(FAST_GARDEN, FAST_FLOWER_SIDE, c(65.3, 44.2), c(42.4, 30.9));
        go(FAST_GARDEN, FAST_SHOOT_AUDIENCE, c(41.6, -6.1), c(46.4, 6.1));
        go(FAST_GARDEN, FAST_SHOOT_FAR, c(64.4, 48.8), c(54.0, 45.0));
        go(FAST_SHOOT_LAST, FAST_CORNER, c(54.3, 1.5), c(53.8, -20.7));
        go(FAST_SHOOT_LAST, FAST_FLOWER_AUDIENCE, c(58.3, -21.4), c(24.3, -28.0));
        go(FAST_SHOOT_LAST, FAST_FLOWER_SIDE, c(42.8, 41.5), c(40.2, 23.9));
        go(FAST_SHOOT_LAST, FAST_GARDEN, c(46.9, 43.0), c(65.0, 47.1));
        go(FAST_SHOOT_LAST, FAST_SHOOT_AUDIENCE, c(48.2, -34.5), c(41.6, 6.8));
    }

    /** From the center of the field, turned for our alliance. */
    Pose c(double x, double y) {
        return at(field.centerInches + x, field.centerInches + y);
    }

    private void go(Place from, Place to, Pose... pulls) {
        add(from, to, build(from, to, pulls));
        if (to == FAST_FLOWER_AUDIENCE || to == FAST_FLOWER_SIDE) {
            addToDoorway(from, to, build(from, to, false, pulls)); // for when we stop to lower the arm
        }
    }

    /** Package-private so a test can try out other curves. */
    Path build(Place from, Place to, Pose... pulls) {
        return build(from, to, true, pulls);
    }

    /** @param allTheWay false to stop before the straight part at the end */
    private Path build(Place from, Place to, boolean allTheWay, Pose... pulls) {
        Pose start = pose(from);
        Pose end = pose(to);
        Pose out = along(start, -straightOut(from)); // backward
        Pose in = along(end, -straightIn(to));       // so the last part drives forward

        List<Path> parts = new ArrayList<>();
        if (straightOut(from) > 0) parts.add(Paths.line(start, out).constant(start));
        parts.add(turningCurve(out, in, start, Headings.turnBetween(from, to), turnAfter(from), turnBefore(to), pulls));
        if (allTheWay && straightIn(to) > 0) parts.add(Paths.line(in, end).constant(end));

        return parts.size() == 1 ? parts.get(0) : Paths.path(parts.toArray(new Path[0]));
    }

    /** Holds the first heading, turns the short way, then holds the last heading. */
    private static Path turningCurve(Pose from, Pose to, Pose start, double turnBy,
                                     double turnAfterInches, double turnBeforeInches, Pose... pulls) {
        Pose[] points = new Pose[pulls.length + 2];
        points[0] = from;
        System.arraycopy(pulls, 0, points, 1, pulls.length);
        points[points.length - 1] = to;
        Path curve = pulls.length == 0 ? Paths.line(from, to) : Paths.curve(points);

        double length = curve.curve.length();
        return curve.heading(Headings.turn(start.heading(), turnBy,
                turnAfterInches / length, 1 - turnBeforeInches / length));
    }

    /** Inches to back straight out before anything else. */
    private static double straightOut(Place place) {
        if (place == FAST_FLOWER_AUDIENCE || place == FAST_FLOWER_SIDE) return 8.7; // the arm is in it
        if (place == FAST_CORNER || place == FAST_GARDEN) return 4; // our nose is on the wall
        return 0;
    }

    /** Inches to drive straight in at the end. */
    private static double straightIn(Place place) {
        if (place == FAST_FLOWER_AUDIENCE || place == FAST_FLOWER_SIDE) return AutoConstants.FAST_STRAIGHT_IN_INCHES;
        if (place == FAST_CORNER) return 11; // long enough for 4 balls in a line
        if (place == FAST_GARDEN) return 6;
        return 0;
    }

    /** Inches of curve to drive before turning, so we're clear of the walls. */
    private static double turnAfter(Place place) {
        if (place == FAST_START) return 10; // our back is on the wall
        if (place == FAST_CORNER || place == FAST_GARDEN) return 12; // the blue wall is beside us
        return 0;
    }

    /** Inches of curve to have finished turning before. */
    private static double turnBefore(Place place) {
        if (place == FAST_CORNER || place == FAST_GARDEN) return 6;
        if (place == FAST_FLOWER_SIDE) return 4;
        return 0;
    }
}
