package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.plan.Place;

import static org.firstinspires.ftc.teamcode.auto.plan.Place.*;

/**
 * Every path for the BACKUP route, built once during init. PathLibraryTest checks them all for
 * collisions, for both alliances. The numbers are for blue; PathSet turns them for red.
 *
 * On the paths that pass the HIVE the robot turns to face it. That was for a camera on the front.
 * It is on the turret now, so this isn't needed, but it does no harm.
 */
public class PathLibrary extends PathSet {
    /** Next to a wall, drive this far before starting to turn, or stop turning this far before. */
    private static final double CLEAR_OF_WALL_INCHES = 8;

    public PathLibrary(boolean blueAlliance, Field field) {
        super(blueAlliance, field);

        // ----- Picking up -----
        // Straight, so the arm can be down. The robot drives these forward.
        curve(GARDEN_START, GARDEN_END);
        curve(PARTNER_START, PARTNER_END);
        curve(FLOWER_AUDIENCE_APPROACH, FLOWER_AUDIENCE);
        curve(FLOWER_SIDE_APPROACH, FLOWER_SIDE);

        // ----- Past the HIVE, looking at it -----
        // The two numbers say which part of the curve faces the HIVE (0 = start, 1 = end).
        // The near() points pull the curve toward them, to keep it away from the HIVE.
        look(GARDEN_END, SHOOT_AUDIENCE, 0.32, 0.75, near(114, 104), near(120, 48));
        look(GARDEN_END, FLOWER_AUDIENCE_APPROACH, 0.32, 0.60, near(112, 104), near(130, 34));
        look(START, SHOOT_AUDIENCE, 0.30, 0.75, near(122, 112), near(122, 45));
        look(START, FLOWER_AUDIENCE_APPROACH, 0.30, 0.60, near(122, 112), near(130, 32));
        look(SHOOT_FAR, SHOOT_AUDIENCE, 0.20, 0.75, near(118, 95), near(118, 50));
        look(SHOOT_FAR, FLOWER_AUDIENCE_APPROACH, 0.20, 0.60, near(120, 92), near(126, 34));
        look(SHOOT_AUDIENCE, SHOOT_FAR, 0.25, 0.80, near(118, 50), near(118, 95));
        look(SHOOT_AUDIENCE, FLOWER_SIDE_APPROACH, 0.25, 0.60, near(121, 55));
        look(FLOWER_AUDIENCE, SHOOT_FAR, 0.35, 0.80, near(97, 31), near(138, 36), near(118, 95));
        look(FLOWER_AUDIENCE, FLOWER_SIDE_APPROACH, 0.35, 0.65, near(97, 31), near(134, 40), near(120, 75));
        look(FLOWER_SIDE, SHOOT_AUDIENCE, 0.35, 0.75, near(112, 93), near(119, 50));
        look(FLOWER_AUDIENCE, PARTNER_START, 0.40, 0.66, near(97, 31), near(122, 34), near(118, 74));
        look(SHOOT_AUDIENCE, PARTNER_START, 0.20, 0.60, near(122, 34), near(116, 74));
        look(PARTNER_END, SHOOT_AUDIENCE, 0.40, 0.80, near(122, 72), near(120, 44));
        look(FLOWER_SIDE, FLOWER_AUDIENCE_APPROACH, 0.35, 0.65, near(112, 93), near(136, 46), near(100, 40));
        look(FLOWER_AUDIENCE, GARDEN_START, 0.35, 0.75, near(97, 31), near(142, 40), near(112, 112));
        look(SHOOT_AUDIENCE, GARDEN_START, 0.25, 0.75, near(122, 50), near(120, 105));
        look(PARTNER_END, FLOWER_AUDIENCE_APPROACH, 0.35, 0.60, near(122, 72), near(118, 34));

        // ----- Not past the HIVE -----
        curve(START, FLOWER_SIDE_APPROACH, near(101, 105));
        curve(START, PARTNER_START, near(104, 112), near(116, 82));
        curve(GARDEN_END, SHOOT_FAR, near(127, 122));
        curve(GARDEN_END, FLOWER_SIDE_APPROACH);
        curve(GARDEN_END, PARTNER_START, near(112, 108), near(114, 82));
        curve(FLOWER_SIDE, SHOOT_FAR, near(112, 93));
        curve(FLOWER_SIDE, PARTNER_START, near(112, 93), near(116, 78));
        curve(PARTNER_END, SHOOT_FAR, near(118, 78));
        curve(PARTNER_END, FLOWER_SIDE_APPROACH, near(122, 72), near(110, 88));
        curve(SHOOT_FAR, GARDEN_START, near(100, 126));
        curve(FLOWER_SIDE, GARDEN_START, near(112, 93), near(101, 112));
        curve(PARTNER_END, GARDEN_START, near(116, 90), near(101, 112));
        curve(SHOOT_FAR, FLOWER_SIDE_APPROACH);
        curve(SHOOT_FAR, PARTNER_START, near(112, 80));
        curve(SHOOT_AUDIENCE, FLOWER_AUDIENCE_APPROACH);

        // ----- Parking, from anywhere we stop -----
        curve(START, PARK, near(122, 110));
        curve(GARDEN_END, PARK, near(112, 95));
        curve(SHOOT_FAR, PARK, near(122, 95));
        curve(SHOOT_AUDIENCE, PARK);
        curve(FLOWER_AUDIENCE, PARK, near(97, 33));
        curve(FLOWER_SIDE, PARK, near(112, 93), near(122, 65));
        curve(PARTNER_END, PARK);
    }

    /** A point drawn on a 141.5 in field. It keeps its distance from the center on any other field. */
    private Pose near(double x, double y) {
        double fromDrawing = field.centerInches - 141.5 / 2;
        return at(x + fromDrawing, y + fromDrawing);
    }

    /** A curve that turns evenly from the first heading to the last. With no near() points it's straight. */
    private void curve(Place from, Place to, Pose... controls) {
        Pose start = pose(leavingFrom(from));
        Path path = points(start, to, controls);
        if (from.blueHeadingDegrees == to.blueHeadingDegrees) {
            save(from, to, path.constant(start));
            return;
        }
        double turnFrom = isBesideWall(from) ? CLEAR_OF_WALL_INCHES / path.curve.length() : 0;
        double turnUntil = isBesideWall(to) ? 1 - CLEAR_OF_WALL_INCHES / path.curve.length() : 1;

        save(from, to, path.heading(Headings.turn(
                start.heading(), Headings.turnBetween(from, to), turnFrom, turnUntil)));
    }

    /** A curve that turns to face the HIVE, keeps facing it, then turns to the final heading. */
    private void look(Place from, Place to, double lookFrom, double lookUntil, Pose... controls) {
        Pose start = pose(leavingFrom(from));
        Path path = points(start, to, controls);
        Pose hive = at(field.blueHiveX, field.blueHiveY);

        double turnFrom = isBesideWall(from) ? CLEAR_OF_WALL_INCHES / path.curve.length() : 0;
        double turnUntil = isBesideWall(to) ? 1 - CLEAR_OF_WALL_INCHES / path.curve.length() : 1;

        save(from, to, path.heading(Headings.turnLookTurn(start.heading(), pose(to).heading(), hive,
                turnFrom, lookFrom, lookUntil, turnUntil)));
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
        add(from, to, path);
    }
}
