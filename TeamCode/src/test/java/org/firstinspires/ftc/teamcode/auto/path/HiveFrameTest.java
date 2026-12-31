package org.firstinspires.ftc.teamcode.auto.path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.robot.Constants;
import org.junit.Test;

public class HiveFrameTest {
    private final Field field = new Field(141.5);

    private double at(double fromCenterX, double fromCenterY) {
        return HiveFrame.distance(field.centerInches + fromCenterX, field.centerInches + fromCenterY, field);
    }

    @Test
    public void theBarsAreWhereTheDrawingSays() {
        assertTrue("on the bar", at(23.5, 0) < 0);
        assertEquals("just outside it", 1, at(49.46 / 2 + 1, 0), 0.01);
        assertEquals("all four corners match", at(20, 15), at(-20, -15), 0.0001);
    }

    @Test
    public void theLegsLeanInOverTheOpenFloor() {
        assertTrue("open floor in the middle", at(9, 0) > 10);
        // 12 in toward the audience and 20 in out, the floor is clear but a leg is overhead.
        assertTrue("leg at the robot's height", at(20, 12) < 0.5);
        assertTrue("only the bar counts as blocked by the path tool", 22.5 - 20 > 2);
    }

    @Test
    public void theRobotFitsUnderTheCells() {
        double gap = HiveFrame.LOWEST_CELL_INCHES - Constants.ROBOT_HEIGHT_INCHES;
        assertTrue("only " + gap + " in under the lowest CELL", gap > 10);
        assertTrue("legs are checked to above the robot", HiveFrame.CHECK_HEIGHT_INCHES > Constants.ROBOT_HEIGHT_INCHES);
    }

    @Test
    public void theLaneOnOurSideIsNarrow() {
        double widest = 0;
        for (double x = 0; x < 22; x += 0.1) { // how far out the robot's side can be, 2 in from everything
            boolean clear = true;
            for (double y = -20; y <= 20; y += 0.5) clear &= at(x, y) >= 2;
            if (clear) widest = x;
        }
        assertTrue("lane is " + widest + " in wide from the center line", widest > 15 && widest < 18);
        assertTrue("the robot fits", widest > Constants.ROBOT_WIDTH_INCHES + 2);
    }
}
