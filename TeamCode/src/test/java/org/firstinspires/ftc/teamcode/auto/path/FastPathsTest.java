package org.firstinspires.ftc.teamcode.auto.path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.pedropathing.paths.PathSegment;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Locale;
import java.util.Map;

/**
 * Checks every path of the FAST route, with the CAD size, for both alliances and for both a 141.5 in
 * and a 144 in field. report() writes TeamCode/build/reports/fast-route.txt.
 */
public class FastPathsTest {
    private static final Field[] FIELDS = CollisionChecker.FIELDS;
    private static final String PATH_1 = PathSet.name(Place.FAST_START, Place.FAST_FLOWER_AUDIENCE);

    private static final String PATH_4 = PathSet.name(Place.FAST_FLOWER_SIDE, Place.FAST_SHOOT_FAR);

    /** The route in order, with the drawn path each one replaces. */
    private static final String[][] ROUTE = {
            {"Path 1", PATH_1},
            {"Path 2", PathSet.name(Place.FAST_FLOWER_AUDIENCE, Place.FAST_CORNER)},
            {"Path 3", PathSet.name(Place.FAST_CORNER, Place.FAST_FLOWER_SIDE)},
            {"Path 4", PATH_4},
            {"Path 5", PathSet.name(Place.FAST_SHOOT_FAR, Place.FAST_GARDEN)},
            {"Path 6", PathSet.name(Place.FAST_GARDEN, Place.FAST_PARK)},
    };

    private static boolean isFlower(String place) {
        return place.contains("FLOWER");
    }

    /** What is meant to touch, and where the arm is. */
    private static CollisionChecker.Contact contactFor(String name, Path path) {
        String from = name.split(" -> ")[0];
        String to = name.split(" -> ")[1];
        // Back on the far wall at the start. Nose and side on the walls in the two corners.
        boolean besideWall = name.contains("START") || name.contains("CORNER") || name.contains("GARDEN");

        CollisionChecker.Contact contact = isFlower(from)
                ? new CollisionChecker.Contact(CollisionChecker.armOutInches(path, // it lifts while driving
                        Place.valueOf(from), Place.valueOf(to)), 8.7, besideWall)
                : new CollisionChecker.Contact(0, 0, besideWall);
        // Coming in, the arm goes down for the last part. The last 9 in are straight into the FLOWER.
        double armFrom = name.equals(PATH_1) ? AutoConstants.PATH_1_ARM_DOWN_FROM_INCHES : AutoConstants.ARM_DOWN_FROM_INCHES;
        return isFlower(to) ? contact.atTheEnd(armFrom + 2, 9) : contact;
    }

    private static CollisionChecker.Closest[] check(String name, Path path, boolean blue, Field field, boolean underHive) {
        return CollisionChecker.check(path, blue, field, contactFor(name, path), underHive && name.equals(PATH_1)
                ? CollisionChecker.HiveRule.DRIVE_UNDER : CollisionChecker.HiveRule.KEEP_OUT);
    }

    @Test
    public void nothingIsHit() {
        StringBuilder problems = new StringBuilder();
        for (Field field : FIELDS) {
            for (boolean blue : new boolean[]{true, false}) {
                for (boolean underHive : new boolean[]{false, true}) {
                    for (Map.Entry<String, Path> entry : new FastPaths(blue, field, underHive).all().entrySet()) {
                        for (CollisionChecker.Closest closest
                                : check(entry.getKey(), entry.getValue(), blue, field, underHive)) {
                            // If the robot is quicker than we think, the arm is still out when Path 4 ends. Even
                            // then it only comes 0.3 in closer to the wall than we'd like.
                            double allowed = entry.getKey().equals(PATH_4) ? 0.3 : 0;
                            if (closest.inches < CollisionChecker.clearanceInches(field) - allowed) {
                                problems.append(String.format(Locale.US, "%n%s, %s, %.1f in field: %s", entry.getKey(),
                                        blue ? "blue" : "red", field.sizeInches, closest));
                            }
                        }
                    }
                }
            }
        }
        assertTrue("Collisions:" + problems, problems.length() == 0);
    }

    @Test
    public void redIsBlueTurned180Degrees() {
        for (Field field : FIELDS) {
            PathSet blue = new FastPaths(true, field, true);
            PathSet red = new FastPaths(false, field, true);
            for (Map.Entry<String, Path> entry : blue.all().entrySet()) {
                for (int i = 0; i <= 20; i++) {
                    Pose expected = entry.getValue().get(i / 20.0);
                    Pose actual = CollisionChecker.blueView(red.all().get(entry.getKey()).get(i / 20.0), false, field);
                    assertEquals(entry.getKey(), 0, expected.distance(actual), 0.01);
                    assertEquals(entry.getKey(), 0,
                            Math.IEEEremainder(expected.heading() - actual.heading(), 2 * Math.PI), 0.001);
                }
            }
        }
    }

    /**
     * Reads every path the way Pedro's follower does, part by part, right up to the end. Pedro's own
     * piecewise headings crashed here because of rounding. Also checks the heading never jumps.
     */
    @Test
    public void headingsAreSafeAndSmoothToTheVeryEnd() {
        for (Field field : FIELDS) {
            for (Route route : Route.values()) {
                for (boolean blue : new boolean[]{true, false}) {
                    for (Map.Entry<String, Path> entry : PathSet.forRoute(route, blue, field).all().entrySet()) {
                        double last = entry.getValue().get(0).heading();
                        for (PathSegment part : entry.getValue().getSegments()) {
                            for (int i = 0; i <= 500; i++) {
                                double heading = part.heading(i / 500.0);
                                assertTrue(entry.getKey(), !Double.isNaN(heading));
                                double jump = Math.abs(Math.IEEEremainder(heading - last, 2 * Math.PI));
                                assertTrue(entry.getKey() + " jumps " + Math.toDegrees(jump), jump < Math.toRadians(4));
                                last = heading;
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    public void theBackTouchesTheWallAtTheStart() {
        for (Field field : FIELDS) {
            double back = Place.FAST_START.blueY(field) + 7.34; // as drawn in CAD, turret pointing forward
            assertEquals(field.sizeInches, back, 0.01);
        }
    }

    /** PARK counts if we're at least partly in the LOADING ZONE: 11 in from our wall, 23 in long. */
    @Test
    public void bothRoutesParkWellInsideTheLoadingZone() {
        for (Field field : FIELDS) {
            for (Route route : Route.values()) {
                Pose park = PathSet.forRoute(route, true, field).pose(route.park);
                // Both park facing along the wall. The zone is the tile next to the middle of our wall.
                double nearSide = park.x() + 6.18;
                double into = Math.min(nearSide - (field.sizeInches - 11), 12.37);
                boolean awayFromAudience = Math.sin(park.heading()) > 0;
                double low = park.y() - (awayFromAudience ? 7.34 : 10.51);
                double high = park.y() + (awayFromAudience ? 10.51 : 7.34);
                double along = Math.min(high, field.centerInches - 24.5) - Math.max(low, field.centerInches - 47.5);
                assertTrue(route + " is " + into + " in into the zone", into > 2);
                assertTrue(route + " overlaps " + along + " in of it", along > 2);
            }
        }
    }

    /** CameraViewTest has the reasons. This checks the real shooting spots. */
    @Test
    public void theCameraSeesTheCellFromEveryShootingSpot() {
        for (Field field : FIELDS) {
            PathSet paths = new FastPaths(true, field, false);
            for (HiveCell cell : HiveCell.values()) {
                for (boolean corners : new boolean[]{true, false}) {
                    for (Place spot : Route.FAST.shootingSpots(cell, corners)) {
                        assertTrue(spot + " in " + field.sizeInches,
                                CameraView.tagsSeen(paths.pose(spot), cell, cell, field) >= 3);
                    }
                }
            }
        }
    }

    @Test
    public void report() throws IOException {
        File file = new File("build/reports/fast-route.txt");
        file.getParentFile().mkdirs();
        try (PrintWriter out = new PrintWriter(file)) {
            out.println("Smallest gap in inches over field sizes 140.5, 141, 141.5 and 144. Times are ESTIMATES.\n");
            beforeAndAfter(out);
            shootingSpots(out);
            spill(out);
            out.println("\nEVERY PATH");
            for (Map.Entry<String, Path> entry : new FastPaths(true, Field.OURS, false).all().entrySet()) {
                out.printf(Locale.US, "  %-44s %.2f s  %s%n", entry.getKey(), PathTimer.seconds(entry.getValue()),
                        smallest(entry.getKey(), false));
            }
        }
        assertTrue(file.length() > 0);
    }

    private static void beforeAndAfter(PrintWriter out) {
        out.println("BEFORE (as drawn) AND AFTER");
        double before = 0;
        double after = 0;
        for (String[] step : ROUTE) {
            Path drawn = RouteAsDrawn.paths().get(step[0]);
            Path fixed = new FastPaths(true, Field.OURS, false).all().get(step[1]);
            before += PathTimer.seconds(drawn);
            after += PathTimer.seconds(fixed);

            CollisionChecker.Closest worst = null;
            for (CollisionChecker.Closest closest : CollisionChecker.check(drawn, true, new Field(141.5),
                    contactFor(step[1], drawn), CollisionChecker.HiveRule.DRIVE_UNDER)) {
                if (worst == null || closest.inches < worst.inches) worst = closest;
            }
            out.printf(Locale.US, "  %s  before %.2f s, %s%n          after  %.2f s, %s%n", step[0],
                    PathTimer.seconds(drawn), worst, PathTimer.seconds(fixed), smallest(step[1], false));
            if (step[1].equals(PATH_1)) {
                out.printf(Locale.US, "          under the HIVE %.2f s, %s%n",
                        PathTimer.seconds(new FastPaths(true, Field.OURS, true).all().get(PATH_1)), smallest(PATH_1, true));
            }
        }
        out.printf(Locale.US, "  Total driving: before %.1f s, after %.1f s%n", before, after);
    }

    private static CollisionChecker.Closest smallest(String name, boolean underHive) {
        CollisionChecker.Closest worst = null;
        for (Field field : FIELDS) {
            Path path = new FastPaths(true, field, underHive).all().get(name);
            for (CollisionChecker.Closest closest : check(name, path, true, field, underHive)) {
                if (worst == null || closest.inches < worst.inches) worst = closest;
            }
        }
        return worst;
    }

    /**
     * Where the robot is while tip 1 spills. The balls fall out of the far CELL, on its far side. The
     * timing is an ESTIMATE, counted from when our 4th ball leaves. The 3rd ball is the one that tips it.
     */
    private static void spill(PrintWriter out) {
        double hiveX = Field.OURS.blueHiveX;
        double lowX = hiveX - 11; // the CELL is 20 in wide
        double highX = hiveX + 11;
        double lowY = Field.OURS.centerInches + 14;
        double highY = Field.OURS.centerInches + 36; // they roll out and bounce
        double thirdBallLands = -AutoConstants.EST_SECONDS_PER_BALL + AutoConstants.EST_BALL_FLIGHT_SECONDS;
        double swingStarts = thirdBallLands + 0.3;
        double fallingFrom = swingStarts + 0.5; // halfway, when the opening points down
        double fallingUntil = swingStarts + 1.0 + 0.5; // the swing ends, then the last ones drop
        double drivesOff = AutoConstants.EST_SECONDS_PER_BALL; // the feed finishes before we leave
        out.printf(Locale.US, "%nSPILL FROM TIP 1, seconds after our 4th shot: balls fall from %.1f to %.1f%n", fallingFrom, fallingUntil);

        for (boolean underHive : new boolean[]{true, false}) {
            Path path = new FastPaths(true, Field.OURS, underHive).all().get(PATH_1);
            double[] seconds = PathTimer.secondsAlong(path);
            double enters = Double.NaN;
            double leaves = Double.NaN;
            for (int i = 0; i < seconds.length; i++) {
                Pose pose = path.get((double) i / (seconds.length - 1)); // always facing the audience here
                boolean inside = pose.x() + 6.18 > lowX && pose.x() - 6.18 < highX
                        && pose.y() + 7.47 > lowY && pose.y() - 10.51 < highY;
                if (inside && Double.isNaN(enters)) enters = seconds[i];
                if (inside) leaves = seconds[i];
            }
            out.printf(Locale.US, "  %-6s in the spill area from %.1f to %.1f, path %.2f s%n",
                    underHive ? "UNDER" : "AROUND", drivesOff + enters, drivesOff + leaves, seconds[seconds.length - 1]);
        }
    }

    /** How wide the CELL's 20 in opening looks from each spot, minus the ball's 2.8 in. */
    private static void shootingSpots(PrintWriter out) {
        out.println("\nSHOOTING SPOTS: distance, angle away from straight in front, room for aiming error");
        PathSet paths = new FastPaths(true, Field.OURS, false);
        for (HiveCell cell : HiveCell.values()) {
            for (Place spot : new Place[]{Place.FAST_START, Place.FAST_FLOWER_AUDIENCE, Place.FAST_CORNER,
                    Place.FAST_SHOOT_AUDIENCE, Place.FAST_SHOOT_FAR, Place.FAST_GARDEN, Place.FAST_SHOOT_LAST,
                    Place.SHOOT_FAR, Place.SHOOT_AUDIENCE}) {
                boolean rightSide = (paths.pose(spot).y() > Field.OURS.centerInches) == (cell == HiveCell.FAR);
                if (!rightSide) continue;
                Pose pose = paths.pose(spot);
                double x = pose.x() - 2.67 * Math.cos(pose.heading());
                double y = pose.y() - 2.67 * Math.sin(pose.heading());
                double across = Field.OURS.blueHiveX - x;
                double along = Math.abs(Field.OURS.raisedOpeningY(cell) - y);
                double distance = Math.hypot(across, along);
                double angle = Math.atan2(Math.abs(across), along);
                double looksWide = 20 * Math.cos(angle) - 2.8;
                out.printf(Locale.US, "  %-22s %2.0f in  %2.0f deg  looks %4.1f in wide  +/- %.1f deg%n", spot, distance,
                        Math.toDegrees(angle), looksWide, Math.toDegrees(Math.atan(looksWide / 2 / distance)));
            }
        }
    }
}
