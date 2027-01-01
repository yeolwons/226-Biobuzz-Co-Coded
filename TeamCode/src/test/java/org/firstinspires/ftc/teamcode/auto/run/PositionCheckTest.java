package org.firstinspires.ftc.teamcode.auto.run;

import static org.junit.Assert.assertEquals;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.junit.Test;

/** Found in the final review: with a dead Pinpoint the robot drove at the HIVE for the whole auto. */
public class PositionCheckTest {
    private static final Pose DEAD = new Pose(0, 0, 0);
    private static final Pose HERE = new Pose(50, 50, 0);

    @Test
    public void aDeadPinpointIsNoticedBeforeDriving() {
        for (boolean blue : new boolean[]{true, false}) {
            for (Route route : Route.values()) {
                PositionCheck check = new PositionCheck(PathSet.forRoute(route, blue, Field.OURS).pose(route.start));
                assertEquals(PositionCheck.Result.WAIT, check.update(0, DEAD, false));
                assertEquals(PositionCheck.Result.LOST, check.update(0.31, DEAD, false));
            }
        }
    }

    @Test
    public void aWrongHeadingCountsToo() {
        Pose start = new Pose(88, 134, Math.toRadians(270));
        PositionCheck check = new PositionCheck(start);
        assertEquals(PositionCheck.Result.WAIT, check.update(0, new Pose(88, 134, 0), false));
        assertEquals("-90 is the same as 270", PositionCheck.Result.OK, check.update(0.1, new Pose(88, 134, -Math.PI / 2), false));
    }

    /** Blue and red, from every spot we stop at. */
    @Test
    public void losingItDuringAutoIsNoticed() {
        for (boolean blue : new boolean[]{true, false}) {
            PathSet paths = PathSet.forRoute(Route.FAST, blue, Field.OURS);
            for (Place place : Place.values()) {
                Pose here = paths.pose(place);
                PositionCheck check = new PositionCheck(here);
                check.update(0, here, false);
                assertEquals("" + place, PositionCheck.Result.UNSURE, check.update(0.02, DEAD, false));
                assertEquals("" + place, PositionCheck.Result.LOST, check.update(0.25, DEAD, false));
                assertEquals("it stays lost", PositionCheck.Result.LOST, check.update(0.27, here, false));
            }
        }
    }

    @Test
    public void aFastRobotAndASlowLoopAreFine() {
        PositionCheck check = new PositionCheck(HERE);
        check.update(0, HERE, false);
        assertEquals(PositionCheck.Result.OK, check.update(0.2, new Pose(67, 50, 0), false));
        assertEquals(PositionCheck.Result.UNSURE, check.update(0.22, new Pose(Double.NaN, 50, 0), false));
    }

    @Test
    public void oneBadReadingDoesntEndTheAuto() {
        PositionCheck check = new PositionCheck(HERE);
        check.update(0, HERE, false);
        assertEquals(PositionCheck.Result.UNSURE, check.update(0.02, DEAD, false));
        assertEquals(PositionCheck.Result.OK, check.update(0.04, HERE, false));
    }

    /** With a pod unplugged the position just stops changing. Only the Pinpoint itself can tell us. */
    @Test
    public void aFrozenPositionIsNoticed() {
        PositionCheck check = new PositionCheck(HERE);
        check.update(0, HERE, false);
        assertEquals(PositionCheck.Result.UNSURE, check.update(0.02, HERE, true));
        assertEquals(PositionCheck.Result.LOST, check.update(0.25, HERE, true));
    }
}
