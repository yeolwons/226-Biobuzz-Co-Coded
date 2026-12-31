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

    // ----- HIVE tracking -----
    // Height of each CELL's AprilTags above the floor, when that CELL is up and when it is down.
    // TODO: calibrate with the "HIVE Test" OpMode (docs/phase-1-hive-test.md). These four are
    // ESTIMATES worked out from the official field drawing. They have not been measured.
    public static final double HIVE_FAR_TAGS_UP_INCHES = 49.0;
    public static final double HIVE_FAR_TAGS_DOWN_INCHES = 34.0;
    public static final double HIVE_AUDIENCE_TAGS_UP_INCHES = 49.0;
    public static final double HIVE_AUDIENCE_TAGS_DOWN_INCHES = 34.0;

    // Closer than this to halfway between up and down, neither CELL counts as up.
    public static final double HIVE_MIDDLE_BAND_INCHES = 3.0;

    // The HIVE is moving if the height changed more than this over the last few frames.
    // TODO: check on the robot. It must be bigger than the "spread" HIVE Test shows when still.
    public static final double HIVE_STILL_INCHES = 1.5;

    // Our tags can never be lower or higher than this, so such readings are ignored.
    public static final double HIVE_TAG_MIN_HEIGHT_INCHES = 25.0;
    public static final double HIVE_TAG_MAX_HEIGHT_INCHES = 60.0;

    // How many new frames must agree before we believe it.
    public static final int HIVE_FRAMES_TO_CONFIRM = 5;

    // Ignore frames older than this, and go to UNKNOWN after this long without seeing our tags.
    public static final double HIVE_MAX_FRAME_AGE_SECONDS = 0.25;
    public static final double HIVE_LOST_SECONDS = 0.3;
}
