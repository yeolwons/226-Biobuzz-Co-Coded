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

    @Test
    public void aDeadPinpointIsNoticedBeforeDriving() {
        for (boolean blue : new boolean[]{true, false}) {
            for (Route route : Route.values()) {
                PositionCheck check = new PositionCheck(PathSet.forRoute(route, blue, Field.OURS).pose(route.start));
                assertEquals(PositionCheck.Result.WAIT, check.update(0, DEAD));
                assertEquals(PositionCheck.Result.LOST, check.update(0.31, DEAD));
            }
        }
    }

    @Test
    public void aWrongHeadingCountsToo() {
        Pose start = new Pose(88, 134, Math.toRadians(270));
        PositionCheck check = new PositionCheck(start);
        assertEquals(PositionCheck.Result.WAIT, check.update(0, new Pose(88, 134, 0)));
        assertEquals("-90 is the same as 270", PositionCheck.Result.OK, check.update(0.1, new Pose(88, 134, -Math.PI / 2)));
    }

    /** Blue and red, from every spot we stop at. */
    @Test
    public void losingItDuringAutoIsNoticed() {
        for (boolean blue : new boolean[]{true, false}) {
            PathSet paths = PathSet.forRoute(Route.FAST, blue, Field.OURS);
            for (Place place : Place.values()) {
                Pose here = paths.pose(place);
                PositionCheck check = new PositionCheck(here);
                check.update(0, here);
                assertEquals("" + place, PositionCheck.Result.LOST, check.update(0.02, DEAD));
                assertEquals("it stays lost", PositionCheck.Result.LOST, check.update(0.04, here));
            }
        }
    }

    @Test
    public void aFastRobotAndASlowLoopAreFine() {
        PositionCheck check = new PositionCheck(DEAD);
        check.update(0, DEAD);
        assertEquals(PositionCheck.Result.OK, check.update(0.2, new Pose(17, 0, 0)));
        assertEquals(PositionCheck.Result.LOST, check.update(0.22, new Pose(Double.NaN, 0, 0)));
    }
}
