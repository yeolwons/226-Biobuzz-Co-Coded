package org.firstinspires.ftc.teamcode.auto.hive;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CameraMountTest {
    private static final double TOLERANCE = 0.01;

    private void check(TagSighting tag, double forward, double left, double height) {
        assertEquals("forward", forward, tag.forwardInches, TOLERANCE);
        assertEquals("left", left, tag.leftInches, TOLERANCE);
        assertEquals("height", height, tag.heightInches, TOLERANCE);
    }

    @Test
    public void levelCamera() {
        CameraMount mount = new CameraMount(-3, 0, 4, 0, 12, 0);
        check(mount.locate(42, 0, 0, 50, 0), 51, 0, 12);
        // Limelight's Y points DOWN, so a negative Y is above the camera.
        check(mount.locate(42, 5, -10, 50, 0), 51, -5, 22);
    }

    @Test
    public void cameraPointingStraightUp() {
        CameraMount mount = new CameraMount(0, 0, 4, 0, 12, 90);
        check(mount.locate(42, 0, 0, 40, 0), 4, 0, 52);
        check(mount.locate(42, 0, 10, 40, 0), 14, 0, 52);
    }

    @Test
    public void tiltedCameraAt3And4And5() {
        // tan(tilt) = 3/4, so 50 in out of the lens is 40 forward and 30 up
        CameraMount mount = new CameraMount(0, 0, 0, 0, 0, Math.toDegrees(Math.atan2(3, 4)));
        check(mount.locate(42, 0, 0, 50, 0), 40, 0, 30);
    }

    @Test
    public void turretTurnedLeftAndBack() {
        CameraMount mount = new CameraMount(-3, 0, 4, 0, 12, 0);
        check(mount.locate(42, 0, 0, 50, 90), -3, 54, 12);
        check(mount.locate(42, 0, 0, 50, 180), -57, 0, 12);
        check(mount.locate(42, 5, 0, 50, 90), 2, 54, 12); // right of a left-facing camera is forward
    }

    /** What the tip tracker depends on. */
    @Test
    public void heightIsTheSameAtEveryTurretAngle() {
        CameraMount mount = new CameraMount(-2.67, 0, 4, 0.5, 12, 35);
        double height = mount.locate(42, 6, -8, 55, 0).heightInches;
        for (int turret = -90; turret <= 270; turret += 5) {
            assertEquals("turret at " + turret, height, mount.locate(42, 6, -8, 55, turret).heightInches, 0.000001);
        }
    }

    /** Up and down are about 15 in apart, so a small tilt mistake can't mix them up. */
    @Test
    public void threeDegreesOfTiltErrorStillWorks() {
        double right = new CameraMount(0, 0, 4, 0, 12, 35).locate(42, 0, 0, 60, 0).heightInches;
        double wrong = new CameraMount(0, 0, 4, 0, 12, 32).locate(42, 0, 0, 60, 0).heightInches;
        assertTrue(Math.abs(right - wrong) < 3);
    }
}
