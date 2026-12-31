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
        CameraMount mount = new CameraMount(8, 0, 9, 0);
        check(mount.locate(42, 0, 0, 50), 58, 0, 9);
        // Limelight's Y points DOWN, so a negative Y is above the camera.
        check(mount.locate(42, 5, -10, 50), 58, -5, 19);
    }

    @Test
    public void cameraPointingStraightUp() {
        CameraMount mount = new CameraMount(8, 0, 9, 90);
        check(mount.locate(42, 0, 0, 40), 8, 0, 49);
        check(mount.locate(42, 0, 10, 40), 18, 0, 49);
    }

    @Test
    public void tiltedCameraAt3And4And5() {
        // tan(tilt) = 3/4, so 50 in out of the lens is 40 forward and 30 up
        CameraMount mount = new CameraMount(0, 0, 0, Math.toDegrees(Math.atan2(3, 4)));
        check(mount.locate(42, 0, 0, 50), 40, 0, 30);
    }

    /** Up and down are about 15 in apart, so a small tilt mistake can't mix them up. */
    @Test
    public void threeDegreesOfTiltErrorStillWorks() {
        double out = 50;
        double right = new CameraMount(8.65, 0, 9.1, 49.8).locate(42, 0, 0, out).heightInches;
        double wrong = new CameraMount(8.65, 0, 9.1, 46.8).locate(42, 0, 0, out).heightInches;
        assertTrue(Math.abs(right - wrong) < 3);
    }
}
