package org.firstinspires.ftc.teamcode.auto.path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.junit.Test;

import java.util.Locale;
import java.util.Map;

/** Stops the robot partway along every path of the FAST route, then checks the backup path from there. */
public class LivePathTest {
    /** Less than the 2 in we want on normal paths. This only happens when something went wrong. */
    private static final double CLEARANCE_INCHES = 1;
    private static final Place[] TO = {Place.FAST_FLOWER_AUDIENCE, Place.FAST_CORNER, Place.FAST_FLOWER_SIDE,
            Place.FAST_SHOOT_FAR, Place.FAST_GARDEN, Place.FAST_SHOOT_AUDIENCE, Place.FAST_SHOOT_LAST, Place.FAST_PARK};

    @Test
    public void backupPathsHitNothingFromAnywhereOnTheRoute() {
        StringBuilder problems = new StringBuilder();
        int checked = 0;
        for (Field field : new Field[]{new Field(141.5), new Field(144)}) {
            PathSet paths = PathSet.forRoute(Route.FAST, true, field);
            for (Map.Entry<String, Path> entry : paths.all().entrySet()) {
                String[] ends = entry.getKey().split(" -> ");
                Place first = Place.valueOf(ends[0]);
                Place last = Place.valueOf(ends[1]);
                for (double t = 0.05; t < 1; t += 0.15) {
                    Pose stopped = entry.getValue().get(t);
                    Place flower = t < 0.3 && ends[0].contains("FLOWER") ? first
                            : t > 0.7 && ends[1].contains("FLOWER") ? last : null;
                    for (Place to : TO) {
                        boolean toFlower = to == Place.FAST_FLOWER_AUDIENCE || to == Place.FAST_FLOWER_SIDE;
                        Path path = paths.buildLive(stopped, to, flower, toFlower);
                        if (path == null) continue;
                        checked++;
                        // Near a wall or FLOWER to begin with, we may be closer. It must not get worse.
                        CollisionChecker.Contact contact = new CollisionChecker.Contact(
                                flower != null ? 30 : 0, flower != null ? 10 : 4, true)
                                .atTheEnd(toFlower ? 13 : 0, to.needsStraightApproach() ? 13 : 0);
                        for (CollisionChecker.Closest closest : CollisionChecker.check(
                                path, true, field, contact, CollisionChecker.HiveRule.KEEP_OUT)) {
                            if (closest.inches < CLEARANCE_INCHES) {
                                problems.append(String.format(Locale.US, "%n%s at %.2f, then to %s: %s",
                                        entry.getKey(), t, to, closest));
                            }
                        }
                    }
                }
            }
        }
        assertTrue(checked + " checked", checked > 1000);
        assertTrue("Collisions:" + problems, problems.length() == 0);
    }

    @Test
    public void redIsBlueTurned180Degrees() {
        PathSet blue = PathSet.forRoute(Route.FAST, true, Field.OURS);
        PathSet red = PathSet.forRoute(Route.FAST, false, Field.OURS);
        for (Path path : blue.all().values()) {
            Pose stopped = path.get(0.5);
            Pose redStopped = new Pose(Field.OURS.turn(stopped.x()), Field.OURS.turn(stopped.y()), stopped.heading() + Math.PI);
            for (Place to : TO) {
                Path bluePath = blue.buildLive(stopped, to, null, false);
                if (bluePath == null) continue;
                Path redPath = red.buildLive(redStopped, to, null, false);
                for (double t = 0; t <= 1; t += 0.1) {
                    Pose expected = bluePath.get(t);
                    Pose actual = red.blueView(redPath.get(t));
                    assertEquals(0, expected.distance(actual), 0.01);
                    assertEquals(0, Math.IEEEremainder(expected.heading() - actual.heading(), 2 * Math.PI), 0.001);
                }
            }
        }
    }

    @Test
    public void saysSoWhenThereIsNoSafeWay() {
        PathSet paths = PathSet.forRoute(Route.FAST, true, Field.OURS);
        Pose underTheHive = new Pose(Field.OURS.centerInches + 9, Field.OURS.centerInches, Math.toRadians(270));
        assertNull(paths.buildLive(underTheHive, Place.FAST_PARK, null, false));
    }
}
