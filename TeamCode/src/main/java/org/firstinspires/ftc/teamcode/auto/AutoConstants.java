package org.firstinspires.ftc.teamcode.auto;

/** Every number you may need to tune for auto. Units are in the names. */
public class AutoConstants {
    // Ready to shoot: both must be true at the same moment.
    // These are the same values Shooter and Turret already use in their own wait commands.
    public static final double SHOOTER_TOLERANCE_RPM = 150;
    public static final double TURRET_TOLERANCE_DEGREES = 1.5;

    // After this long we shoot anyway and say so on the Driver Station, so one bad reading
    // can't stop the whole auto.
    public static final double READY_TO_SHOOT_TIMEOUT_SECONDS = 2.0;

    // Longest time any one path may take before we give up on it and stop the wheels.
    // TODO: placeholder. Our longest path (path2, 114 in) is ESTIMATED at about 2.8 s.
    // Set this from the real path times that ThreeTipAuto logs on the Driver Station.
    public static final double PATH_TIMEOUT_SECONDS = 4.0;

    // How far to back away from a flower before lifting the flower intake.
    // The arm reaches about 5.4 in past the front of the robot (CAD, verify on robot).
    // TODO: check on the robot that the arm lifts without catching the flower or the wall.
    public static final double FLOWER_BACK_OFF_INCHES = 6.0;
}
