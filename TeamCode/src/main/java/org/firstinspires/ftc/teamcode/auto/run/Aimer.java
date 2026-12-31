package org.firstinspires.ftc.teamcode.auto.run;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.robot.Constants;

/**
 * Works out where to point the turret, and how far the shot is, from where the robot is.
 *
 * Everything here is in blue view: for red, turn the robot's pose 180 degrees first. The angle
 * between the robot and its HIVE is the same either way.
 */
public class Aimer {
    // Where TeleOp measures its shooting distance to, from the center of the field (Constants, goals).
    private static final double TELEOP_GOAL_X_INCHES = 12.25;
    private static final double TELEOP_GOAL_Y_INCHES = 10;

    private final Field field;

    public Aimer(Field field) {
        this.field = field;
    }

    /** Turret angle to aim at the middle of this CELL's opening, from -90 to 270. */
    public double turretDegreesTo(HiveCell blueViewCell, Pose blueView) {
        return turretDegreesTo(field.blueHiveX, field.raisedOpeningY(blueViewCell), blueView)
                + AutoConstants.TURRET_TRIM_DEGREES;
    }

    /** Turret angle to look at the middle of the HIVE. Beside it, that shows us tags either way. */
    public double turretDegreesToHiveMiddle(Pose blueView) {
        return turretDegreesTo(field.blueHiveX, field.blueHiveY, blueView);
    }

    private double turretDegreesTo(double x, double y, Pose robot) {
        // Aim from the turret's axis, which is behind the robot's center.
        double cos = Math.cos(robot.heading());
        double sin = Math.sin(robot.heading());
        double turretX = robot.x() + Constants.TURRET_FORWARD_INCHES * cos - Constants.TURRET_LEFT_INCHES * sin;
        double turretY = robot.y() + Constants.TURRET_FORWARD_INCHES * sin + Constants.TURRET_LEFT_INCHES * cos;

        double degrees = Math.toDegrees(Math.atan2(y - turretY, x - turretX) - robot.heading());
        return intoTurretRange(degrees);
    }

    /** The same direction, as an angle the turret can reach: -90 to 270. */
    static double intoTurretRange(double degrees) {
        while (degrees >= 270) degrees -= 360;
        while (degrees < -90) degrees += 360;
        return degrees;
    }

    /**
     * How far the shot is, measured the same way TeleOp does it: from the robot's center to its goal
     * point. Our RPM line was tuned with this distance, so auto has to use the same one.
     */
    public double shotInches(HiveCell blueViewCell, Pose blueView) {
        double goalX = field.centerInches + TELEOP_GOAL_X_INCHES;
        double goalY = field.centerInches + (blueViewCell == HiveCell.FAR ? 1 : -1) * TELEOP_GOAL_Y_INCHES;
        return Math.hypot(goalX - blueView.x(), goalY - blueView.y());
    }
}
