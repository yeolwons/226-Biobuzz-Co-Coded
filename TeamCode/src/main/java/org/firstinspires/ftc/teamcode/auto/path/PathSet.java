package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.firstinspires.ftc.teamcode.auto.plan.TravelTimes;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * All the paths for one route, by where they start and end. Numbers are for BLUE, and toField()
 * turns them 180 degrees for red, so there is only one set of waypoints.
 */
public abstract class PathSet {
    private static final double ALREADY_THERE_INCHES = 0.5;

    private final boolean blueAlliance;
    final Field field;
    private final Map<String, Path> paths = new LinkedHashMap<>();
    private final Map<String, Double> seconds = new HashMap<>();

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

    Pose at(double blueX, double blueY) {
        return toField(blueX, blueY, 0);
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
