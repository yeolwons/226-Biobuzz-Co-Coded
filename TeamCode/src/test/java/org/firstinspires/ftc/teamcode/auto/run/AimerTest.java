package org.firstinspires.ftc.teamcode.auto.run;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.junit.Test;

public class AimerTest {
    private final Field field = new Field(141.5);
    private final Aimer aimer = new Aimer(field);

    private Pose at(double x, double y, double headingDegrees) {
        return new Pose(x, y, Math.toRadians(headingDegrees));
    }

    @Test
    public void straightAhead() {
        // Right in front of the far CELL, facing the audience: the turret's 0 is the robot's front.
        assertEquals(0, aimer.turretDegreesTo(HiveCell.FAR, at(field.blueHiveX, 130, 270)), 0.01);
        assertEquals(180, aimer.turretDegreesTo(HiveCell.FAR, at(field.blueHiveX, 130, 90)), 0.01);
    }

    @Test
    public void leftIsPositive() {
        // The HIVE is to the robot's left.
        Pose robot = at(field.blueHiveX - 2.67, 130, 180);
        assertEquals(90, aimer.turretDegreesTo(HiveCell.FAR, robot), 0.01);
    }

    /** The turret sits 2.67 in behind the center, which matters when the HIVE is beside us. */
    @Test
    public void aimsFromTheTurretNotTheRobotCenter() {
        Pose robot = at(field.blueHiveX, 120, 180);
        double inches = 120 - field.raisedOpeningY(HiveCell.FAR);
        assertEquals(90 - Math.toDegrees(Math.atan(2.67 / inches)), aimer.turretDegreesTo(HiveCell.FAR, robot), 0.01);
    }

    @Test
    public void alwaysAnAngleTheTurretCanReach() {
        for (int heading = 0; heading < 720; heading += 7) {
            for (HiveCell cell : HiveCell.values()) {
                double degrees = aimer.turretDegreesTo(cell, at(115, 40, heading));
                assertTrue("" + degrees, degrees >= -90 && degrees < 270);
            }
        }
    }

    /** At ThreeTipAuto's start, TeleOp's distance gives about the 4300 RPM that auto uses there. */
    @Test
    public void distanceMatchesWhatOurRPMWasTunedWith() {
        double inches = aimer.shotInches(HiveCell.FAR, at(101, 135, 0));
        double rpm = org.firstinspires.ftc.teamcode.auto.ShotTable.fixedHoodRPM(inches);
        assertEquals(4300, rpm, 100);
    }
}
