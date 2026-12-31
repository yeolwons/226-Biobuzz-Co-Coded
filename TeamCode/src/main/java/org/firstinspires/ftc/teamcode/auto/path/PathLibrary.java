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
