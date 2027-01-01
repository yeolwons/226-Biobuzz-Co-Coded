package org.firstinspires.ftc.teamcode.robot;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;

public class Constants {
    // Hardware Map
    public static String driveMotorFL = "frontLeft"; // 0 control hub
    public static String driveMotorFR = "frontRight"; // 1 control hub
    public static String driveMotorBL = "backLeft"; // 2 control hub
    public static String driveMotorBR = "backRight"; // 3 control hub

    public static String imu = "imu";

    public static String pinpoint = "pinpoint";
    public static String limelight = "limelight";
    public static String shooterMotor = "shooter"; // 0 expansion
    public static String intakeMotor = "intake"; // 3 expansion
    public static String transferMotor = "transfer"; // 2 expansion
    public static String turretMotor = "turret"; // 1 expansion

    public static String flowerIntakeServo = "flowerIntake";

    // TODO: the adjustable hood isn't built. Put its name from the robot configuration here.
    public static String hoodServo = null;

    public static String RGBIndicator = " RGBIndicator";


    public static String expansionHub = "Expansion Hub 2";

    // Values
    public static Double ticksPerRev = 28.0;

    public static Double pinpointXOffset = 54.5;
    public static Double pinpointYOffset = -130.0;

    public static Pose2D redGoal1 = new Pose2D(DistanceUnit.INCH, 12.25, -10, AngleUnit.DEGREES, 0);
    public static Pose2D redGoal2 = new Pose2D(DistanceUnit.INCH, 12.25, 10, AngleUnit.DEGREES, 0);
    public static Pose2D blueGoal1 = new Pose2D(DistanceUnit.INCH, -12.25, -10, AngleUnit.DEGREES, 0);
    public static Pose2D blueGoal2 = new Pose2D(DistanceUnit.INCH, -12.25, 10, AngleUnit.DEGREES, 0);

    /** The goal point TeleOp aims at for this CELL. The first goal is on the side away from the audience. */
    public static Pose2D goalOn(AllianceColor alliance, HiveCell cell) {
        if (alliance == AllianceColor.BLUE) return cell == HiveCell.FAR ? blueGoal1 : blueGoal2;
        return cell == HiveCell.FAR ? redGoal1 : redGoal2;
    }

    // TeleOp: true = aim at the CELL the camera saw up. If it doesn't know, aim at the closest CELL, like
    // before. Drivers can switch it with dpad left. false = always start with the closest CELL.
    public static final boolean TELEOP_AIM_AT_RAISED_CELL = true;

    // ---------------------------------------------------------------------------------------
    // ROBOT SIZE: CAD, VERIFY ON ROBOT (MK6.2-Crucible, exported 2026-12-31).
    // Nothing below has been measured on the real robot. When you measure one, fix the number
    // and write "measured" and the date next to it.
    //
    // All distances are from the center point between the four wheels, at floor level.
    // Forward is toward the roller intake and flower intake.
    // ---------------------------------------------------------------------------------------

    // Size with the flower intake up
    public static final double ROBOT_LENGTH_INCHES = 17.85; // CAD, verify on robot (start limit is 18)
    public static final double ROBOT_WIDTH_INCHES = 12.37; // CAD, verify on robot
    public static final double ROBOT_HEIGHT_INCHES = 13.8; // CAD, verify on robot
    public static final double CENTER_TO_FRONT_INCHES = 10.51; // CAD, verify on robot
    public static final double CENTER_TO_BACK_INCHES = 7.47; // CAD, verify on robot (worst turret angle, 7.34 as drawn)
    public static final double CENTER_TO_SIDE_INCHES = 6.18; // CAD, verify on robot
    public static final double TURNING_RADIUS_INCHES = 11.7; // CAD, verify on robot

    // Wheels
    public static final double WHEEL_SPACING_FRONT_TO_BACK_INCHES = 7.48; // CAD, verify on robot
    public static final double WHEEL_SPACING_SIDE_TO_SIDE_INCHES = 8.54; // CAD, verify on robot

    // Flower intake (one arm that swings down over the front)
    public static final double FLOWER_PIVOT_FORWARD_INCHES = 6.81; // CAD, verify on robot
    public static final double FLOWER_PIVOT_HEIGHT_INCHES = 4.65; // CAD, verify on robot
    public static final double FLOWER_ARM_REACH_INCHES = 9.10; // CAD, verify on robot (from its pivot)
    public static final double CENTER_TO_FRONT_FLOWER_OUT_INCHES = 15.91; // CAD, verify on robot (worst arm angle)
    public static final double ROBOT_LENGTH_FLOWER_OUT_INCHES = 23.4; // CAD, verify on robot (worst angles, limit is 24)
    public static final double TURNING_RADIUS_FLOWER_OUT_INCHES = 16.8; // CAD, verify on robot

    // Turret and shooter. Negative forward means behind the center.
    public static final double TURRET_FORWARD_INCHES = -2.67; // CAD, verify on robot
    public static final double TURRET_LEFT_INCHES = 0.0; // CAD, verify on robot
    public static final double TURRET_RING_HEIGHT_INCHES = 9.1; // CAD, verify on robot
    public static final double TURRET_SWING_RADIUS_INCHES = 4.8; // CAD, verify on robot
    public static final double FLYWHEEL_SHAFT_HEIGHT_INCHES = 11.8; // CAD, verify on robot (approximate)

    // Limelight, mounted on the turret (NOT on the moving hood). It turns with the turret and faces
    // the same way the shooter does. Measured from the turret's axis.
    // TODO: it is mounted, but NOT MEASURED. These four are still the PLAN. How to measure each one is in
    // docs/phase-1-hive-test.md. No part of the camera may stick out more than 4.8 in from the turret's
    // axis, or the robot is over the 18 in start limit when the turret points backward.
    public static final double LIMELIGHT_FORWARD_OF_TURRET_INCHES = 4.0; // PLAN, measure on robot
    public static final double LIMELIGHT_LEFT_OF_TURRET_INCHES = 0.0; // PLAN, measure on robot
    public static final double LIMELIGHT_HEIGHT_INCHES = 12.0; // PLAN, measure on robot
    public static final double LIMELIGHT_TILT_UP_DEGREES = 35.0; // PLAN, measure on robot

    public static enum AllianceColor {
        RED, BLUE
    }
}