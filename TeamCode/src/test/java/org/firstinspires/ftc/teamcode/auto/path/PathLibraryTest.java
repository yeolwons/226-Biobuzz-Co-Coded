package org.firstinspires.ftc.teamcode.auto.path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.Source;
import org.firstinspires.ftc.teamcode.auto.plan.TravelTimes;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Locale;
import java.util.Map;

/**
 * Drives the robot's outline along every path and checks it against the walls, the HIVE base, the
 * FLOWERS and the other alliance's side. report() writes TeamCode/build/reports/auto-paths.txt.
 *
 * Every check is done twice: at the positions in the code, and 2.82 in closer to the far wall. At
 * the coded start (y = 135) the robot is 2.82 in from the wall, but rule G304 makes it touch. If you
 * place it touching, the real robot is shifted by that much all auto.
 */
public class PathLibraryTest {
    private static final double CLEARANCE_INCHES = 2;
    private static final double[] SHIFTS_Y = {0, 2.82};
    /** HiveTracker needs 5. Twice that leaves room for blurry frames. */
    private static final int FRAMES_NEEDED = 2 * AutoConstants.HIVE_FRAMES_TO_CONFIRM;

    private static final String[] PATHS_THAT_LOOK = {
            PathLibrary.name(Place.START, Place.SHOOT_AUDIENCE),
            PathLibrary.name(Place.START, Place.FLOWER_AUDIENCE_APPROACH),
            PathLibrary.name(Place.GARDEN_END, Place.SHOOT_AUDIENCE),
            PathLibrary.name(Place.GARDEN_END, Place.FLOWER_AUDIENCE_APPROACH),
            PathLibrary.name(Place.SHOOT_FAR, Place.SHOOT_AUDIENCE),
            PathLibrary.name(Place.SHOOT_FAR, Place.FLOWER_AUDIENCE_APPROACH),
            PathLibrary.name(Place.SHOOT_AUDIENCE, Place.SHOOT_FAR),
            PathLibrary.name(Place.SHOOT_AUDIENCE, Place.FLOWER_SIDE_APPROACH),
            PathLibrary.name(Place.FLOWER_AUDIENCE, Place.SHOOT_FAR),
            PathLibrary.name(Place.FLOWER_AUDIENCE, Place.FLOWER_SIDE_APPROACH),
            PathLibrary.name(Place.FLOWER_SIDE, Place.SHOOT_AUDIENCE),
            PathLibrary.name(Place.FLOWER_AUDIENCE, Place.PARTNER_START),
            PathLibrary.name(Place.SHOOT_AUDIENCE, Place.PARTNER_START),
            PathLibrary.name(Place.PARTNER_END, Place.SHOOT_AUDIENCE),
            PathLibrary.name(Place.PARTNER_END, Place.FLOWER_AUDIENCE_APPROACH),
            PathLibrary.name(Place.FLOWER_SIDE, Place.FLOWER_AUDIENCE_APPROACH),
            PathLibrary.name(Place.FLOWER_AUDIENCE, Place.GARDEN_START),
            PathLibrary.name(Place.SHOOT_AUDIENCE, Place.GARDEN_START),
    };

    private final PathLibrary blue = new PathLibrary(true);
    private final PathLibrary red = new PathLibrary(false);

    /** Driving into a FLOWER the arm is down all the way. Leaving, it is down while we back out. */
    private static CollisionChecker.Contact contactFor(String name) {
        if (name.contains("_APPROACH -> ")) return new CollisionChecker.Contact(999, 999, false);
        // Backing out is 9 in at the audience FLOWER and 7 in at the side one. Then it lifts until 16 in.
        if (name.startsWith("FLOWER_AUDIENCE")) return new CollisionChecker.Contact(16, 8.9, name.contains("GARDEN"));
        if (name.startsWith("FLOWER_SIDE")) return new CollisionChecker.Contact(16, 6.9, name.contains("GARDEN"));
        // Touching the far wall is on purpose at the start and along the GARDEN.
        return new CollisionChecker.Contact(0, 0, name.startsWith("START") || name.contains("GARDEN"));
    }

    private void checkAll(PathLibrary library, boolean blueAlliance) {
        StringBuilder problems = new StringBuilder();

        for (Map.Entry<String, Path> entry : library.all().entrySet()) {
            for (double shift : SHIFTS_Y) {
                for (CollisionChecker.Closest closest : CollisionChecker.check(
                        entry.getValue(), blueAlliance, contactFor(entry.getKey()), shift)) {
                    if (closest.inches < CLEARANCE_INCHES) {
                        problems.append(String.format(Locale.US, "%n%s, shifted %.1f: %s",
                                entry.getKey(), shift, closest));
                    }
                }
            }
        }
        assertTrue("Collisions:" + problems, problems.length() == 0);
    }

    @Test
    public void bluePathsHitNothing() {
        checkAll(blue, true);
    }

    @Test
    public void redPathsHitNothing() {
        checkAll(red, false);
    }

    @Test
    public void theCheckerReallyCatchesCollisions() {
        CollisionChecker.Contact noArm = new CollisionChecker.Contact(0, 0, false);
        Pose far = blue.pose(Place.SHOOT_FAR);

        Path throughHive = Paths.line(far, blue.pose(Place.FLOWER_AUDIENCE)).constant(far);
        assertTrue(CollisionChecker.check(throughHive, true, noArm, 0)[CollisionChecker.Obstacle.HIVE.ordinal()].inches < 0);

        Pose outside = new Pose(140, 121, 0);
        Path intoWall = Paths.line(far, outside).constant(outside);
        assertTrue(CollisionChecker.check(intoWall, true, noArm, 0)[CollisionChecker.Obstacle.WALL.ordinal()].inches < 0);

        Pose redSide = new Pose(60, 121, 0);
        Path crossing = Paths.line(far, redSide).constant(redSide);
        assertTrue(CollisionChecker.check(crossing, true, noArm, 0)[CollisionChecker.Obstacle.OPPONENT_SIDE.ordinal()].inches < 0);
    }

    @Test
    public void everyPathStartsAndEndsWhereItsNameSays() {
        for (PathLibrary library : new PathLibrary[]{blue, red}) {
            for (Place from : Place.values()) {
                for (Place to : Place.values()) {
                    Path path = library.get(from, to);
                    if (path == null) continue;
                    samePose(from + " -> " + to + " start", library.pose(from), path.get(0));
                    samePose(from + " -> " + to + " end", library.pose(to), path.endPose());
                }
            }
        }
    }

    @Test
    public void redIsBlueTurned180Degrees() {
        for (Map.Entry<String, Path> entry : blue.all().entrySet()) {
            Path redPath = red.all().get(entry.getKey());
            for (int i = 0; i <= 20; i++) {
                samePose(entry.getKey(), entry.getValue().get(i / 20.0),
                        CollisionChecker.blueView(redPath.get(i / 20.0), false));
            }
        }
    }

    private static void samePose(String what, Pose expected, Pose actual) {
        assertEquals(what + " x", expected.x(), actual.x(), 0.01);
        assertEquals(what + " y", expected.y(), actual.y(), 0.01);
        assertEquals(what + " heading", 0,
                Math.IEEEremainder(expected.heading() - actual.heading(), 2 * Math.PI), 0.001);
    }

    /** Everything the planner can ask for, except driving back to a source we just left. */
    @Test
    public void thePlannerAlwaysHasAPath() {
        Place[] stops = {Place.GARDEN_END, Place.FLOWER_AUDIENCE, Place.FLOWER_SIDE, Place.PARTNER_END,
                Place.SHOOT_FAR, Place.SHOOT_AUDIENCE};
        for (Place from : stops) {
            assertNotNull(from + " to PARK", blue.get(from, Place.PARK));
            if (from != Place.SHOOT_FAR) {
                assertNotNull(from + " to SHOOT_FAR", blue.get(from, Place.SHOOT_FAR));
            }
            if (from != Place.SHOOT_AUDIENCE && from != Place.FLOWER_AUDIENCE) {
                assertNotNull(from + " to SHOOT_AUDIENCE", blue.get(from, Place.SHOOT_AUDIENCE));
            }
        }
        for (Place from : new Place[]{Place.SHOOT_FAR, Place.SHOOT_AUDIENCE, Place.FLOWER_AUDIENCE}) {
            for (Source source : new Source[]{Source.FLOWER_AUDIENCE, Source.FLOWER_SIDE, Source.PARTNER}) {
                if (source.from == from) continue;
                Place to = source.from.approach() == null ? source.from : source.from.approach();
                assertNotNull(from + " to " + to, blue.get(from, to));
            }
        }
        assertNotNull(blue.get(Place.GARDEN_START, Place.GARDEN_END));
        assertNotNull(blue.get(Place.START, Place.PARK));
    }

    @Test
    public void theCameraGetsALongLookOnTheWayPast() {
        for (String name : PATHS_THAT_LOOK) {
            for (double shift : SHIFTS_Y) {
                for (HiveCell raised : HiveCell.values()) {
                    int frames = CameraView.framesInARow(blue.all().get(name), true, raised, shift);
                    assertTrue(name + " with " + raised + " up: only " + frames + " frames", frames >= FRAMES_NEEDED);
                }
            }
        }
    }

    @Test
    public void theCameraSeesTheCellWeShootAt() {
        assertEquals(4, CameraView.tagsSeen(blue.pose(Place.SHOOT_FAR), HiveCell.FAR));
        assertEquals(4, CameraView.tagsSeen(blue.pose(Place.SHOOT_AUDIENCE), HiveCell.AUDIENCE));
    }

    @Test
    public void buildLiveCopesWithBeingThereAlready() {
        assertNull(blue.buildLive(blue.pose(Place.START), Place.START));
        assertNotNull(blue.buildLive(new Pose(110, 100, 0), Place.PARK));
    }

    @Test
    public void timeoutsLeaveRoomForASlowRobot() {
        double estimate = PathTimer.seconds(blue.get(Place.FLOWER_AUDIENCE, Place.SHOOT_FAR));
        double timeout = blue.timeoutSeconds(Place.FLOWER_AUDIENCE, Place.SHOOT_FAR);
        assertTrue(timeout > estimate * 1.25 && timeout < 7);
    }

    @Test
    public void timesLookSensible() {
        TravelTimes times = new TravelTimes();
        blue.giveTimesTo(times);
        double toFlower = PathTimer.seconds(blue.get(Place.SHOOT_AUDIENCE, Place.FLOWER_AUDIENCE_APPROACH))
                + PathTimer.seconds(blue.get(Place.FLOWER_AUDIENCE_APPROACH, Place.FLOWER_AUDIENCE));
        assertEquals("includes stopping to lower the arm", toFlower,
                times.driveSeconds(Place.SHOOT_AUDIENCE, Place.FLOWER_AUDIENCE), 0.001);

        for (Map.Entry<String, Path> entry : blue.all().entrySet()) {
            double seconds = PathTimer.seconds(entry.getValue());
            assertTrue(entry.getKey() + " " + seconds, seconds > 0.3 && seconds < 4.5);
        }
    }

    @Test
    public void report() throws IOException {
        File file = new File("build/reports/auto-paths.txt");
        file.getParentFile().mkdirs();

        try (PrintWriter out = new PrintWriter(file)) {
            out.println("Closest distance in inches, the smaller of: as coded, and 2.82 in closer to the far wall.");
            out.println("Looks are camera frames in a row with 2+ tags: far CELL up / audience CELL up. Times are ESTIMATES.\n");
            out.printf("%-46s %6s %6s %6s %6s %6s  %s%n", "path", "sec", "wall", "HIVE", "FLOWER", "side", "look");
            for (Map.Entry<String, Path> entry : blue.all().entrySet()) {
                double[] least = {999, 999, 999, 999};
                int far = 999;
                int audience = 999;
                for (double shift : SHIFTS_Y) {
                    CollisionChecker.Closest[] closest = CollisionChecker.check(
                            entry.getValue(), true, contactFor(entry.getKey()), shift);
                    for (int i = 0; i < 4; i++) least[i] = Math.min(least[i], closest[i].inches);
                    far = Math.min(far, CameraView.framesInARow(entry.getValue(), true, HiveCell.FAR, shift));
                    audience = Math.min(audience, CameraView.framesInARow(entry.getValue(), true, HiveCell.AUDIENCE, shift));
                }
                out.printf(Locale.US, "%-46s %6.2f", entry.getKey(), PathTimer.seconds(entry.getValue()));
                for (double inches : least) { // "touch" means it touches on purpose the whole way
                    out.printf(Locale.US, " %6s", inches == 999 ? "touch" : String.format(Locale.US, "%.1f", inches));
                }
                out.printf(Locale.US, "  %d / %d%n", far, audience);
            }
        }
        assertTrue(file.length() > 0);
    }
}
