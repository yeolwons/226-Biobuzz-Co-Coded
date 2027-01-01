package org.firstinspires.ftc.teamcode.auto.hive;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.robot.Constants;
import org.firstinspires.ftc.teamcode.robot.subsystems.pinpoint.PoseStorage;
import org.junit.Test;

/** TeleOp aiming at the raised CELL. */
public class KnownRaisedCellTest {
    private final KnownRaisedCell cell = new KnownRaisedCell();

    @Test
    public void knowsNothingUntilTheCameraSeesIt() {
        assertNull(cell.update(HiveState.UNKNOWN, true));
        assertEquals(HiveCell.FAR, cell.update(HiveState.FAR_UP, true));
    }

    @Test
    public void remembersWhenTheTagsAreOutOfSight() {
        cell.update(HiveState.FAR_UP, true);
        assertEquals(HiveCell.FAR, cell.update(HiveState.UNKNOWN, true));
        assertEquals("and corrects itself", HiveCell.AUDIENCE, cell.update(HiveState.AUDIENCE_UP, true));
    }

    @Test
    public void forgetsWhenTheHiveSwings() {
        cell.update(HiveState.FAR_UP, true);
        assertNull(cell.update(HiveState.SWINGING, true));
        assertNull("we lost sight of it while it moved", cell.update(HiveState.UNKNOWN, true));
    }

    @Test
    public void forgetsWhenTheCameraIsUnplugged() {
        cell.update(HiveState.FAR_UP, true);
        assertNull(cell.update(HiveState.UNKNOWN, false));
        assertNull("still doesn't know when it comes back", cell.update(HiveState.UNKNOWN, true));
    }

    /** Auto and TeleOp use frames that are turned 180 degrees. Both must mean the same CELL, for both alliances. */
    @Test
    public void everyCellIsTheRightTeleOpGoal() {
        for (boolean blue : new boolean[]{true, false}) {
            Constants.AllianceColor alliance = blue ? Constants.AllianceColor.BLUE : Constants.AllianceColor.RED;
            for (HiveCell which : HiveCell.values()) {
                Field field = Field.OURS;
                double x = blue ? field.blueHiveX : field.turn(field.blueHiveX);
                PoseStorage.updateFromPedro(new Pose(x, field.raisedOpeningY(which), 0));
                Pose2D goal = Constants.goalOn(alliance, which);
                assertTrue(alliance + " " + which, PoseStorage.getX() * goal.getX(DistanceUnit.INCH) > 0);
                assertTrue(alliance + " " + which, PoseStorage.getY() * goal.getY(DistanceUnit.INCH) > 0);
            }
        }
    }
}
