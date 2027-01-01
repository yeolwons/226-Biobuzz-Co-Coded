package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.firstinspires.ftc.teamcode.auto.plan.TravelTimes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * All the paths for one route, by where they start and end. Numbers are for BLUE, and toField()
 * turns them 180 degrees for red, so there is only one set of waypoints.
 */
public abstract class PathSet {
    private static final double ALREADY_THERE_INCHES = 0.5;
    /** On our side there's an open lane between the HIVE and the blue wall, this far from the center. */
    private static final double LANE_INCHES = 45;
    // Middle of the HIVE to the outside of its bar on the floor (manual: 49.46 in wide)
    private static final double HIVE_HALF_WIDTH_INCHES = 24.73;
    /** A live path turns in the lane, over at least this many inches. */
    private static final double TURNING_INCHES = 20;
    private static final double KEEP_HEADING_INCHES = 8;
    private static final double CLEAR_OF_FLOWER_INCHES = 9;

    private final boolean blueAlliance;
    final Field field;
    private final Map<String, Path> paths = new LinkedHashMap<>();
    private final Map<String, Double> seconds = new HashMap<>();
    private final Map<String, Path> toDoorway = new HashMap<>();

    PathSet(boolean blueAlliance, Field field) {
        this.blueAlliance = blueAlliance;
        this.field = field;
    }

    public static PathSet forRoute(Route route, boolean blueAlliance, Field field) {
        return route == Route.FAST
                ? new FastPaths(blueAlliance, field, AutoConstants.FAST_DRIVE_UNDER_HIVE)
                : new PathLibrary(blueAlliance, field);
    }

    void add(Place from, Place to, Path path) {
        paths.put(name(from, to), path);
        seconds.put(name(from, to), PathTimer.seconds(path));
    }

    /** The same path, but it stops FAST_STRAIGHT_IN_INCHES before the FLOWER. */
    void addToDoorway(Place from, Place to, Path path) {
        toDoorway.put(name(from, to), path);
    }

    Pose at(double blueX, double blueY) {
        return toField(blueX, blueY, 0);
    }

    /** The path between two places. Null if we're already there, or if we didn't build one. */
    public Path get(Place from, Place to) {
        return paths.get(name(from, to));
    }

    /** The path to just in front of a FLOWER, for lowering the arm there. Null if there isn't one. */
    public Path getToDoorway(Place from, Place to) {
        return toDoorway.get(name(from, to));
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

    /** Give up on a path after this long. Longer paths get more time. */
    public static double timeoutSeconds(Path path) {
        return PathTimer.seconds(path) * AutoConstants.PATH_TIMEOUT_TIMES_ESTIMATE
                + AutoConstants.PATH_TIMEOUT_EXTRA_SECONDS;
    }

    /**
     * A path from wherever we are, for when something went wrong. It goes sideways into the open lane
     * beside the HIVE, along the lane while turning, then to the place. That is slow, but it stays away
     * from the HIVE, FLOWERS and walls (LivePathTest).
     *
     * @param flower the FLOWER we may still be in, so we back straight out of it first. null if none
     * @param stopAtDoorway stop FAST_STRAIGHT_IN_INCHES before the end, to lower the arm there
     * @return null if we're already there, or if we're under the HIVE and there's no safe way. Beside the
     *         HIVE is fine: the first part goes straight away from it.
     */
    public Path buildLive(Pose current, Place to, Place flower, boolean stopAtDoorway) {
        Pose end = pose(to);
        if (stopAtDoorway) end = doorway(to);
        if (current.distance(end) < ALREADY_THERE_INCHES) return null;

        Pose from = blueView(current);
        double lane = field.centerInches + LANE_INCHES;
        boolean underHive = Math.abs(from.y() - field.centerInches) < 32
                && from.x() < field.centerInches + HIVE_HALF_WIDTH_INCHES;
        if (underHive) return null;

        List<Pose> points = new ArrayList<>();
        points.add(from);
        double backOutInches = flower == null ? 0 : CLEAR_OF_FLOWER_INCHES - current.distance(pose(flower));
        if (backOutInches > ALREADY_THERE_INCHES) points.add(along(from, -backOutInches));
        Pose start = points.get(points.size() - 1);

        Pose blueEnd = blueView(end);
        Pose door = to.needsStraightApproach() ? along(blueView(pose(to)), -TURNING_INCHES * 0.6) : blueEnd;

        // Sideways into the lane. If that leaves too little lane to turn in, go on a bit first, toward
        // the middle of the field, and come back.
        points.add(new Pose(lane, start.y(), start.heading()));
        if (Math.abs(start.y() - door.y()) < TURNING_INCHES) {
            double towardMiddle = door.y() > field.centerInches ? -1 : 1;
            points.add(new Pose(lane, door.y() + towardMiddle * TURNING_INCHES, start.heading()));
        }
        points.add(new Pose(lane, door.y(), blueEnd.heading()));
        points.add(door);
        points.add(blueEnd);

        List<Path> parts = new ArrayList<>();
        for (int i = 1; i < points.size(); i++) {
            Pose a = points.get(i - 1);
            Pose b = points.get(i);
            if (a.distance(b) < ALREADY_THERE_INCHES) continue; // Pedro can't make a 0 in line

            Pose fieldA = toField(a.x(), a.y(), Math.toDegrees(a.heading()));
            Pose fieldB = toField(b.x(), b.y(), Math.toDegrees(b.heading()));
            Path line = Paths.line(fieldA, fieldB);
            double turnBy = Math.IEEEremainder(b.heading() - a.heading(), 2 * Math.PI);
            parts.add(line.heading(Headings.turn(fieldA.heading(), turnBy,
                    Math.min(0.4, KEEP_HEADING_INCHES / a.distance(b)), 1)));
        }
        return parts.isEmpty() ? null : Paths.path(parts.toArray(new Path[0]));
    }

    /** How long the arm stays down after we start to leave a FLOWER. */
    public static double armHoldSeconds(Place flower, Place to) {
        boolean path4 = flower == Place.FAST_FLOWER_SIDE && to == Place.FAST_SHOOT_FAR;
        return path4 ? AutoConstants.FLOWER_HOLD_PATH_4_SECONDS : AutoConstants.FLOWER_HOLD_SECONDS;
    }

    /**
     * But lift it after this many inches at the latest, or it could hit a leg of the HIVE, a FLOWER or a
     * wall. Time alone isn't safe: we don't know yet how quickly the real robot speeds up. These are the
     * longest distances that stay safe up to twice our estimate (EST_DRIVE_INCHES_PER_SECOND_SQUARED).
     * FastPathsTest and PathLibraryTest check them.
     */
    public static double armHoldInches(Place flower, Place to) {
        Double inches = ARM_HOLD_INCHES.get(name(flower, to));
        return inches == null ? Double.POSITIVE_INFINITY : inches;
    }

    private static final Map<String, Double> ARM_HOLD_INCHES = new HashMap<>();
    static {
        ARM_HOLD_INCHES.put(name(Place.FAST_FLOWER_AUDIENCE, Place.FAST_CORNER), 18.0); // Path 2
        ARM_HOLD_INCHES.put(name(Place.FAST_FLOWER_AUDIENCE, Place.FAST_GARDEN), 7.0);
        ARM_HOLD_INCHES.put(name(Place.FAST_FLOWER_AUDIENCE, Place.FAST_SHOOT_LAST), 7.0);
        ARM_HOLD_INCHES.put(name(Place.FAST_FLOWER_AUDIENCE, Place.FAST_SHOOT_FAR), 35.0);
        ARM_HOLD_INCHES.put(name(Place.FAST_FLOWER_SIDE, Place.FAST_CORNER), 36.0);
        ARM_HOLD_INCHES.put(name(Place.FAST_FLOWER_SIDE, Place.FAST_GARDEN), 11.0);
        ARM_HOLD_INCHES.put(name(Place.FLOWER_AUDIENCE, Place.PARTNER_START), 9.0);
        ARM_HOLD_INCHES.put(name(Place.FLOWER_SIDE, Place.PARTNER_START), 12.0);
        ARM_HOLD_INCHES.put(name(Place.FLOWER_SIDE, Place.GARDEN_START), 18.0);
        ARM_HOLD_INCHES.put(name(Place.FLOWER_SIDE, Place.SHOOT_AUDIENCE), 23.0);
        ARM_HOLD_INCHES.put(name(Place.FLOWER_SIDE, Place.FLOWER_AUDIENCE_APPROACH), 27.0);
    }

    /** Just in front of a FLOWER, where we stop to lower the arm. */
    public Pose doorway(Place flower) {
        return along(pose(flower), -AutoConstants.FAST_STRAIGHT_IN_INCHES);
    }

    /** The last straight part, from in front of a FLOWER into it. Null if we're already there. */
    public Path straightTo(Pose current, Place to) {
        Pose end = pose(to);
        return current.distance(end) < ALREADY_THERE_INCHES ? null : Paths.line(current, end).constant(end);
    }

    /** Turns a real pose for red so it matches the blue spots. Blue stays the same. */
    public Pose blueView(Pose pose) {
        return blueAlliance ? pose
                : new Pose(field.turn(pose.x()), field.turn(pose.y()), pose.heading() + Math.PI);
    }

    static Pose along(Pose pose, double inches) {
        return new Pose(pose.x() + inches * Math.cos(pose.heading()),
                pose.y() + inches * Math.sin(pose.heading()), pose.heading());
    }

    /** A place on the real field, for our alliance. */
    public Pose pose(Place place) {
        return toField(place.blueX(field), place.blueY(field), place.blueHeadingDegrees);
    }

    /** Red is blue turned 180 degrees around the middle of the field. */
    Pose toField(double blueX, double blueY, double blueHeadingDegrees) {
        double heading = Math.toRadians(blueHeadingDegrees);
        return blueAlliance
                ? new Pose(blueX, blueY, heading)
                : new Pose(field.turn(blueX), field.turn(blueY), heading + Math.PI);
    }
}
