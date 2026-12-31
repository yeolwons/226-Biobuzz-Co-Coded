package org.firstinspires.ftc.teamcode.robot.subsystems.pinpoint;

import static org.junit.Assert.assertEquals;

import com.pedropathing.math.Pose;

import org.junit.Test;

/** Checks the Pedro (corner origin) to Pinpoint/TeleOp (center origin) conversion used after auto. */
public class PoseStorageConversionTest {
    private static final double TOLERANCE = 0.001;

    private void check(double pedroX, double pedroY, double pedroHeadingDegrees,
                       double expectedX, double expectedY, double expectedHeadingDegrees) {
        PoseStorage.updateFromPedro(
                new Pose(pedroX, pedroY, Math.toRadians(pedroHeadingDegrees)));

        assertEquals("x", expectedX, PoseStorage.getX(), TOLERANCE);
        assertEquals("y", expectedY, PoseStorage.getY(), TOLERANCE);
        assertEquals("heading", expectedHeadingDegrees, PoseStorage.getHeading(), TOLERANCE);
    }

    @Test
    public void allFourCorners() {
        check(0, 0, 0, 72, 72, 180);
        check(144, 0, 0, -72, 72, 180);
        check(0, 144, 0, 72, -72, 180);
        check(144, 144, 0, -72, -72, 180);
    }

    @Test
    public void fieldCenter() {
        check(72, 72, 0, 0, 0, 180);
    }

    @Test
    public void headings() {
        check(72, 72, 90, 0, 0, -90);
        check(72, 72, 180, 0, 0, 0);
        check(72, 72, 270, 0, 0, 90);
        check(72, 72, -90, 0, 0, 90);
        check(72, 72, 360, 0, 0, 180);
    }

    @Test
    public void threeTipAutoParkPose() {
        check(131.5, 46, 270, -59.5, 26, 90);
    }
}
