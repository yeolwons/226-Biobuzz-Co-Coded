package org.firstinspires.ftc.teamcode.robot.subsystems.pinpoint;

import static org.junit.Assert.assertEquals;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.Field;
import org.junit.Test;

/** Checks the Pedro (corner origin) to Pinpoint/TeleOp (center origin) conversion used after auto. */
public class PoseStorageConversionTest {
    private static final double TOLERANCE = 0.001;
    private static final double SIZE = Field.OURS.sizeInches;
    private static final double HALF = SIZE / 2;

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
        check(0, 0, 0, HALF, HALF, 180);
        check(SIZE, 0, 0, -HALF, HALF, 180);
        check(0, SIZE, 0, HALF, -HALF, 180);
        check(SIZE, SIZE, 0, -HALF, -HALF, 180);
    }

    @Test
    public void fieldCenter() {
        check(HALF, HALF, 0, 0, 0, 180);
    }

    @Test
    public void headings() {
        check(HALF, HALF, 90, 0, 0, -90);
        check(HALF, HALF, 180, 0, 0, 0);
        check(HALF, HALF, 270, 0, 0, 90);
        check(HALF, HALF, -90, 0, 0, 90);
        check(HALF, HALF, 360, 0, 0, 180);
    }

    @Test
    public void threeTipAutoParkPose() {
        check(131.5, 46, 270, HALF - 131.5, HALF - 46, 90);
    }
}
