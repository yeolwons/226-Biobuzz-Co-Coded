package org.firstinspires.ftc.teamcode.auto;

/** Every number you may need to tune for auto. Units are in the names. */
public class AutoConstants {
    // Ready to shoot: turret, shooter and hood must all be ready at the same moment.
    // These are the same values Shooter and Turret already use in their own wait commands.
    public static final double SHOOTER_TOLERANCE_RPM = 150;
    public static final double TURRET_TOLERANCE_DEGREES = 1.5;

    // ----- Adjustable hood: NOT BUILT YET -----
    // false = fixed hood, like today. Turn it on once every TODO below has a real value. If one is
    // missing, the robot refuses to start instead of guessing.
    public static final boolean USE_ADJUSTABLE_HOOD = false;
    public static final double HOOD_MIN_DEGREES = Double.NaN; // TODO: measure
    public static final double HOOD_MAX_DEGREES = Double.NaN; // TODO: measure
    public static final double HOOD_SERVO_AT_MIN = Double.NaN; // TODO: servo position, 0 to 1
    public static final double HOOD_SERVO_AT_MAX = Double.NaN; // TODO: servo position, 0 to 1
    public static final double HOOD_MOVE_SECONDS = Double.NaN; // TODO: time for its longest move
    // TODO: shots that went in, nearest first: new ShotTable.Shot(distance in, RPM, hood degrees)
    public static final ShotTable.Shot[] HOOD_SHOTS = {};

    // Added to every turret angle in auto. If "Shooting Spot Test" needs the same correction at every
    // spot, put it here.
    public static final double TURRET_TRIM_DEGREES = 0;

    // ----- AutoExecutor -----
    // TODO: these are first guesses. Check each one on the robot.
    // The robot must be slower than this to shoot.
    public static final double SHOOT_BELOW_INCHES_PER_SECOND = 3;
    // The first shot also has to wait for the shooter to spin up from zero.
    public static final double FIRST_SHOT_TIMEOUT_SECONDS = 3.0;
    // If we run out of time to get ready, still shoot if we're at least this close. Otherwise don't.
    public static final double LOOSE_TOLERANCE_RPM = 300;
    public static final double LOOSE_TURRET_TOLERANCE_DEGREES = 4;
    // After this many failed tries in a row, stop shooting and park.
    public static final int MAX_FAILED_SHOTS = 2;
    // Moving less than this for this long means something is blocking us.
    public static final double STALL_INCHES = 1;
    public static final double STALL_SECONDS = 1;
    // This close, and not moving for this long, counts as arrived. With our nose on a wall the path itself
    // may never finish.
    public static final double ARRIVED_INCHES = 1.5;
    public static final double ARRIVED_SECONDS = 0.2;
    // After this many failed drives in a row, stop collecting and park. Each one takes about 1 s, so this
    // carries on after something held us for a few seconds.
    public static final int MAX_FAILED_DRIVES = 6;
    // No safe way to drive from here: wait this long before trying again.
    public static final double RETRY_DRIVE_SECONDS = 1;
    // Run the intake only near the balls we want, so it doesn't pick up a 5th one on the way (G407).
    public static final double INTAKE_ON_WITHIN_INCHES = 24;
    public static final double INTAKE_OFF_AFTER_INCHES = 10; // after a FLOWER it's FLOWER_HOLD_SECONDS
    public static final double STARTED_MOVING_INCHES = 1;
    // Switch everything off this long before AUTO ends (G403).
    public static final double STOP_BEFORE_END_SECONDS = 0.1;

    // Wait at most this long for the Pinpoint to take over the start position.
    public static final double POSITION_CHECK_SECONDS = 0.3;
    // If our position suddenly jumps farther than this, the Pinpoint has failed and the robot stops.
    public static final double POSITION_JUMP_INCHES = 6;

    // ----- Match log -----
    // One line this often, plus one for every decision. Saved when the auto ends.
    public static final double LOG_SECONDS = 0.1;
    // Older log files are deleted, so they can't fill up the Control Hub.
    public static final int LOG_FILES_TO_KEEP = 40;

    // After this long we shoot anyway and say so on the Driver Station, so one bad reading
    // can't stop the whole auto.
    public static final double READY_TO_SHOOT_TIMEOUT_SECONDS = 2.0;

    // ThreeTipAuto: longest time any one path may take before we give up on it and stop the wheels.
    // TODO: placeholder. Its longest path (path2, 114 in) is ESTIMATED at about 3.1 s.
    // Set this from the real path times that ThreeTipAuto logs on the Driver Station.
    public static final double PATH_TIMEOUT_SECONDS = 4.0;

    // PathLibrary: give up after this many times the estimated time, plus a bit for short paths.
    // TODO: set these once we have real path times.
    public static final double PATH_TIMEOUT_TIMES_ESTIMATE = 1.4;
    public static final double PATH_TIMEOUT_EXTRA_SECONDS = 0.5;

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

    // The camera is on the turret. Ignore frames taken while the turret turns faster than this,
    // because they blur.
    // TODO: placeholder. Find the fastest turn where HIVE Test still reads the tags.
    public static final double HIVE_MAX_TURRET_DEGREES_PER_SECOND = 90;

    // Within this distance of the field's center line (in y) we're beside the HIVE. There the turret looks
    // at the HIVE's middle, because then we see tags whichever CELL is up.
    public static final double BESIDE_HIVE_INCHES = 14;

    // How many new frames must agree before we believe it.
    public static final int HIVE_FRAMES_TO_CONFIRM = 5;

    // Ignore frames older than this, and go to UNKNOWN after this long without seeing our tags.
    public static final double HIVE_MAX_FRAME_AGE_SECONDS = 0.25;
    public static final double HIVE_LOST_SECONDS = 0.3;

    // ----- Game rules (Competition Manual) -----
    public static final double AUTO_SECONDS = 30;
    public static final int MAX_BALLS_HELD = 4; // G407

    // How full a CELL must be to tip, counted in POLLEN. From the official field calibration:
    // 8 POLLEN tip and 7 don't, 3 NECTAR + 3 POLLEN tip and 3 NECTAR + 2 POLLEN don't.
    // Real fields will vary.
    public static final double TIP_LOAD = 8;
    public static final double NECTAR_LOAD = 5.0 / 3.0;
    public static final int STARTING_NECTAR = 3;

    // ----- Field -----
    // Inside of one wall to the inside of the opposite wall.
    // TODO: MEASURE OUR FIELD AND PUT THE NUMBER HERE.
    // 141.5 is what our path tool draws. The manual says "approximately 144", but AndyMark lists the
    // official walls as 143.3 in on the OUTSIDE, so the inside can't be 144.
    public static final double FIELD_SIZE_INCHES = 141.5;

    // ----- Fast route -----
    // Path 1: true drives under the HIVE like the route file, false goes around it. Both are
    // ESTIMATED at 3.2 s. Around stays clear of the HIVE's legs and of the balls that spill.
    public static final boolean FAST_DRIVE_UNDER_HIVE = false;

    // Start lowering the flower arm this far before the FLOWER. Path 1 never turns and has open floor in
    // front of it, so there it can start early and the robot doesn't have to stop. Every other path turns
    // first, so it starts late and the robot stops to wait for the arm.
    public static final double PATH_1_ARM_DOWN_FROM_INCHES = 58;
    public static final double ARM_DOWN_FROM_INCHES = 13;
    // Allow the arm this many times its measured time, in case it's slower with a low battery.
    public static final double ARM_TIME_MARGIN = 1.2;
    public static final double ARM_EXTRA_SECONDS = 1;
    // The last part into a FLOWER is this long and straight. If the arm needs longer than the drive
    // gives it, the robot stops here until it's down.
    public static final double FAST_STRAIGHT_IN_INCHES = 9;
    // Leaving a FLOWER: keep the arm down and the intake running this long after the robot starts to move, so
    // no balls fall out. The robot keeps driving. Then the arm needs EST_ARM_SECONDS to go up.
    public static final double FLOWER_HOLD_SECONDS = 1.0;
    // The longest safe times where 1.0 s is too long. They keep the arm 2 in away from everything.
    // Path 4, side FLOWER to the far shooting spot: with 1.0 s the arm ends up 1.8 in from the wall.
    public static final double FLOWER_HOLD_PATH_4_SECONDS = 0.65;
    // Six rarely used paths, see PathSet.armHoldSeconds(). On some of them 1.0 s would hit a leg of the HIVE.
    public static final double FLOWER_HOLD_SHORT_SECONDS = 0.6;
    // Never lift the arm before we've backed out this far.
    // TODO: check on the robot that it lifts without catching the FLOWER.
    public static final double FAST_ARM_UP_AFTER_INCHES = 6.5;
    // The arm reaches 15.9 in, and the FLOWER starts about 5 in from the wall, so it must be all the way
    // down by here or it hits the FLOWER's pipes.
    public static final double FAST_ARM_DOWN_BY_INCHES = 6.1;

    // ----- Planner -----
    // Go and shoot once we hold this many. 3 did better than 4 in the simulator, because going
    // back for one more ball costs more time than it is worth.
    public static final int PLAN_SHOOT_WHEN_HOLDING = 3;
    // Don't make a trip for fewer balls than this, unless it finishes the tip.
    public static final int PLAN_MIN_PICKUP = 2;
    // A partner who leaves us balls must be out of the corner by now. We don't plan to get there before it.
    public static final double PLAN_PARTNER_OUT_BY_SECONDS = 9;
    // When a partner who shoots should be finished. Agree this with them before the match.
    public static final double PLAN_PARTNER_SHOTS_DONE_SECONDS = 8;
    // True: with enough balls for a tip, shoot them even if we then miss PARK. 20 points against 5.
    // OUR DECISION: still open. False always leaves in time to park.
    public static final boolean TIP_BEATS_PARK = false;
    // Once we have this many tips, only go for another if there is time to finish it. Otherwise park.
    public static final int PLAN_SAFE_TIPS = 2;
    public static final double PARK_MARGIN_SECONDS = 1.0;
    // After something blocked us we may have to take a longer way to PARK.
    public static final double EXTRA_PARK_MARGIN_AFTER_BLOCK_SECONDS = 1.5;
    public static final double AT_PLACE_INCHES = 4.0;
    public static final double AT_PLACE_DEGREES = 15;

    // TODO: time this with the Shooting Spot Test: from the last ball landing until the HIVE starts to swing.
    // Use the slowest one you see, plus 0.2 s for the camera. Too short: we think a good tip missed, and drive
    // past the HIVE while it tips. Too long: we notice a real miss later.
    public static final double EST_SLOWEST_TIP_START_SECONDS = 1.2;
    // After we start to feed the last ball, a tip must have started by now. If the camera still sees no swing,
    // at least one ball missed. If it can't see the HIVE, we assume it tipped.
    public static final double TIP_STARTED_BY_SECONDS = AutoConstants.EST_SECONDS_PER_BALL
            + AutoConstants.EST_BALL_FLIGHT_SECONDS + EST_SLOWEST_TIP_START_SECONDS;
    // The same for a usual tip, not the slowest. Only for when we drive off and lose sight of the HIVE: if it
    // still hadn't moved by now, we count a miss.
    public static final double EST_USUAL_TIP_START_SECONDS = 0.3;
    public static final double TIP_USUALLY_STARTED_BY_SECONDS = AutoConstants.EST_SECONDS_PER_BALL
            + AutoConstants.EST_BALL_FLIGHT_SECONDS + EST_USUAL_TIP_START_SECONDS;
    // The camera can lose the tags for a moment. After this long, go by the last thing it saw.
    public static final double LOST_SIGHT_SECONDS = 0.5;

    // A CELL this many balls short of full might still tip, because fields vary.
    public static final double TIP_EARLY_BALLS = 2;
    // If the HIVE seems to move for longer than this, the camera must be wrong. Ignore it from then on.
    public static final double HIVE_STUCK_SECONDS = 4;
    // The same before anyone could have tipped it.
    public static final double CAMERA_WRONG_SECONDS = 0.5;
    // A partner who shoots can't have tipped the HIVE before this.
    public static final double PARTNER_CANT_TIP_BEFORE_SECONDS = 2;

    // ----- Time ESTIMATES for the planner and simulator -----
    // TODO: replace every one of these with times measured on the robot.
    public static final double EST_DRIVE_INCHES_PER_SECOND = 60;
    public static final double EST_DRIVE_INCHES_PER_SECOND_SQUARED = 60;
    // For timing real paths. The top speeds were measured by Pedro's tuner (auto/pedro/Constants).
    public static final double TOP_SPEED_FORWARD_INCHES_PER_SECOND = 83.6;
    public static final double TOP_SPEED_SIDEWAYS_INCHES_PER_SECOND = 65.3;
    public static final double EST_SHARE_OF_TOP_SPEED = 0.75;
    public static final double EST_TURN_DEGREES_PER_SECOND = 180;
    public static final double EST_PATH_DETOUR = 1.1; // real paths are longer than straight lines
    public static final double EST_FLOWER_PICKUP_SECONDS = 2.0; // the wait ThreeTipAuto uses today
    public static final double EST_ROW_PICKUP_SECONDS = 0.3; // after driving into a group of balls
    // GIVEN BY THE TEAM on 2027-01-01: the flower arm takes 0.5 s to go down and 0.5 s to go up.
    public static final double EST_ARM_SECONDS = 0.5;
    public static final double EST_READY_TO_SHOOT_SECONDS = 0.5; // settle and aim
    public static final double EST_FIRST_SPIN_UP_SECONDS = 1.5; // extra before the first shot
    public static final double EST_BALL_FLIGHT_SECONDS = 0.6;
    public static final double EST_SECONDS_PER_BALL = 0.375; // 4 balls in the 1.5 s used today
}
