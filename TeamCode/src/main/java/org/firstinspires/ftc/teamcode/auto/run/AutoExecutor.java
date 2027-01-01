package org.firstinspires.ftc.teamcode.auto.run;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.ShotTable;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.plan.Decision;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.Planner;
import org.firstinspires.ftc.teamcode.auto.plan.PlannerSettings;
import org.firstinspires.ftc.teamcode.auto.plan.Source;
import org.firstinspires.ftc.teamcode.auto.plan.TravelTimes;
import org.firstinspires.ftc.teamcode.auto.plan.WorldState;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Does what the planner decides. Call update() once per loop. Nothing in here waits or blocks.
 *
 * One task goes through these steps:
 *   COLLECT: DRIVE (then LOWER_ARM and DRIVE_IN, if we have to stop for the arm), then PICK_UP
 *   SHOOT:   DRIVE, then GET_READY, then FEED
 *   PARK:    DRIVE, then FINISHED
 *
 * Every step ends by itself, by a timeout, or because it's time to park. After each task, or when
 * something goes wrong, it asks the planner again.
 */
public class AutoExecutor {
    public enum Step { DECIDE, DRIVE, LOWER_ARM, DRIVE_IN, PICK_UP, GET_READY, FEED, FINISHED }

    private final AutoRobot robot;
    private final PathSet paths;
    private final PlannerSettings settings;
    private final TravelTimes times;
    private final Planner planner;
    private final WorldState world;
    private final Aimer aimer;
    private final ShotTable shots = ShotTable.fromConstants();
    private final Consumer<String> log;

    /** For testing at low speed: 2 gives every path twice as long before we give up on it. */
    private double timeoutFactor = 1;
    /** Not null when a test OpMode wants us to do just this one task. */
    private Decision onlyTask;

    private double now = 0;
    private Step step = Step.DECIDE;
    private double stepStarted = 0;
    private Decision task;
    private String lastLogged = "";
    private boolean saidCameraProblem = false;

    // Driving
    private Place goingTo;
    private double driveTimeout;
    private boolean stopAtDoorway;
    private boolean onPath1;
    private Pose progressPose;
    private double progressTime;
    private int failedDrives = 0;
    private String driveName = "";

    // Arm and intake
    private boolean armDown = false;
    private Place armFlower; // the FLOWER the arm was lowered for. null once the arm is up and clear
    private double armMovedAt = Double.NEGATIVE_INFINITY;
    private Pose pickupPose; // where we last picked up. null once we've left
    private Source pickupSource; // and what
    private double leftPickupAt; // when we started to drive away from it. NaN = not yet
    private double drivenSincePickup;
    private Pose lastPose;
    private boolean onBackupPath;
    private double waitToDriveUntil = 0;

    // Shooting
    private HiveCell target; // blue view
    private int ballsFed;
    private double ballStarted;
    private int failedShots = 0;
    private int shotsFired = 0;
    private boolean firstShot = true;
    private double turretTarget = 0;
    private boolean doneLooking; // on this drive the turret stopped following the HIVE

    public AutoExecutor(AutoRobot robot, PathSet paths, Field field, boolean blueAlliance,
                        PlannerSettings settings, TravelTimes times, Consumer<String> log) {
        this.robot = robot;
        this.paths = paths;
        this.settings = settings;
        this.times = times;
        this.log = log;
        planner = new Planner(settings, times);
        world = new WorldState(blueAlliance, settings);
        aimer = new Aimer(field);
    }

    /** Do just this one task, then stop. For test OpModes. The shooter and turret only run if the task shoots. */
    public void runOnly(Decision task, double timeoutFactor) {
        onlyTask = task;
        this.timeoutFactor = timeoutFactor;
    }

    /** Call before the first update() if the robot already stands in this FLOWER with its arm down. */
    public void startWithArmDown(Place flower) {
        armFlower = flower;
        armDown = true;
        pickedUpHere(flower == settings.route.from(Source.FLOWER_AUDIENCE) ? Source.FLOWER_AUDIENCE : Source.FLOWER_SIDE);
    }

    /** @param secondsSinceStart since AUTO started */
    public void update(double secondsSinceStart) {
        now = secondsSinceStart;
        world.setPosition(robot.pose().x(), robot.pose().y());
        world.update(now, robot.hiveState());
        if (world.getCameraProblem() != null && !saidCameraProblem) {
            saidCameraProblem = true;
            say("IGNORING THE CAMERA: " + world.getCameraProblem());
        }

        if (step == Step.FINISHED) return;
        if (onlyTask == null && now >= AutoConstants.AUTO_SECONDS - AutoConstants.STOP_BEFORE_END_SECONDS) {
            finish("time is up");
            return;
        }

        boolean parking = task != null && task.task == Decision.Task.PARK;
        if (onlyTask == null && !parking && planner.mustPark(world)) {
            begin(Decision.park(settings.route.park, "only just enough time left to park"));
        }

        doStep();
        if (step == Step.FINISHED) return;
        updateArmAndIntake();
        updateAim();
    }

    private void doStep() {
        switch (step) {
            case DECIDE:
                decide();
                break;
            case DRIVE:
            case DRIVE_IN:
                drive();
                break;
            case LOWER_ARM:
                if (armIsDown()) {
                    startDrive(goingTo, Step.DRIVE_IN);
                } else if (secondsInStep() > times.armSeconds + AutoConstants.ARM_EXTRA_SECONDS) {
                    driveFailed("the arm didn't go down"); // can't happen, but never wait here forever
                }
                break;
            case PICK_UP:
                pickUp();
                break;
            case GET_READY:
                getReady();
                break;
            case FEED:
                feed();
                break;
            default:
                break;
        }
    }

    private void goTo(Step next) {
        step = next;
        stepStarted = now;
    }

    private double secondsInStep() {
        return now - stepStarted;
    }

    // ----- Deciding -----

    private void decide() {
        if (onlyTask != null) {
            if (task != null) {
                finish("test done");
            } else {
                begin(onlyTask);
            }
            return;
        }
        if (now < waitToDriveUntil) return;

        if (failedDrives >= AutoConstants.MAX_FAILED_DRIVES || failedShots >= AutoConstants.MAX_FAILED_SHOTS) {
            begin(Decision.park(settings.route.park, failedShots >= AutoConstants.MAX_FAILED_SHOTS
                    ? "the shooter or turret isn't working" : "too many drives failed"));
            return;
        }
        begin(planner.decide(world));
    }

    private void begin(Decision decision) {
        robot.setFeed(0);
        task = decision;
        if (!decision.toString().equals(lastLogged)) { // a WAIT repeats every loop, so say it once
            lastLogged = decision.toString();
            say(lastLogged + String.format(Locale.US, "  (held %d, load %.1f, tips %d)",
                    world.getPollenHeld(), world.getCellLoad(), world.getTips()));
        }

        if (decision.task == Decision.Task.WAIT) {
            goTo(Step.DECIDE); // stay here and ask again next loop
            return;
        }
        if (decision.task == Decision.Task.SHOOT) {
            target = cellFor(decision.place);
        }
        startDrive(decision.place, Step.DRIVE);
    }

    private void say(String message) {
        log.accept(String.format(Locale.US, "%5.2f  %s", now, message));
    }

    // ----- Driving -----

    private void startDrive(Place to, Step driveStep) {
        goingTo = to;
        stopAtDoorway = false;
        doneLooking = false;

        // The backup route has its own spot in front of each FLOWER, where it always stops.
        Place next = driveStep == Step.DRIVE && to.approach() != null ? to.approach() : to;
        if (isAt(to) || isAt(next)) {
            arrived();
            return;
        }

        Place from = knownPlaceWithPathTo(next);
        Path path = from == null ? null : paths.get(from, next);
        // Only Path 1 can leave the arm enough time to go down on the way.
        onPath1 = from == Place.FAST_START && to == Place.FAST_FLOWER_AUDIENCE;
        stopAtDoorway = driveStep == Step.DRIVE && to.approach() == null && isFlower(to)
                && !(onPath1 && task.task == Decision.Task.COLLECT && !times.path1StopsForArm());
        if (stopAtDoorway && robot.pose().distance(paths.doorway(to)) < AutoConstants.ARRIVED_INCHES && facing(to)) {
            goTo(Step.DRIVE);
            arrived(); // we're already in front of it, so only lower the arm
            return;
        }
        if (path != null && stopAtDoorway) {
            path = paths.getToDoorway(from, next);
        }

        driveName = from + " to " + next;
        onBackupPath = path == null;
        if (path == null) {
            // We aren't where we should be. Back out of a FLOWER first if we might still be in one.
            driveName = "backup path to " + next;
            path = paths.buildLive(robot.pose(), next, armFlower, stopAtDoorway);
        }
        if (driveStep == Step.DRIVE_IN) {
            path = paths.straightTo(robot.pose(), to);
            driveName = "straight in to " + to;
        }
        if (path == null) {
            goTo(driveStep);
            waitToDriveUntil = now + AutoConstants.RETRY_DRIVE_SECONDS; // don't use up all our tries at once
            driveFailed("no safe way to " + next);
            return;
        }

        driveTimeout = PathSet.timeoutSeconds(path) * timeoutFactor;
        progressPose = robot.pose();
        progressTime = now;
        robot.follow(path);
        goTo(driveStep);
    }

    private void drive() {
        if (secondsInStep() <= 0) return; // the path starts on the robot's next update

        Pose pose = robot.pose();
        if (pose.distance(progressPose) > AutoConstants.STALL_INCHES) {
            progressPose = pose;
            progressTime = now;
        }
        boolean arrivedAtWall = pose.distance(paths.pose(goingTo)) < AutoConstants.ARRIVED_INCHES
                && robot.inchesPerSecond() < AutoConstants.SHOOT_BELOW_INCHES_PER_SECOND
                && now - progressTime > AutoConstants.ARRIVED_SECONDS;
        boolean stalled = now - progressTime > AutoConstants.STALL_SECONDS * timeoutFactor;
        boolean tooLong = secondsInStep() > driveTimeout;

        if (robot.pathDone() || arrivedAtWall) {
            say(String.format(Locale.US, "%s: %.2f s", driveName, secondsInStep()));
            failedDrives = 0;
            arrived();
        } else if (stalled || tooLong) {
            robot.stopDriving();
            if (isAt(goingTo)) { // close enough, for example with our nose on a wall
                say(driveName + ": stopped a bit early, but close enough");
                arrived();
            } else {
                driveFailed(driveName + (stalled ? ": BLOCKED" : ": TOOK TOO LONG"));
            }
        }
    }

    private void arrived() {
        // To shoot we stay in front of the FLOWER. Only a pickup goes in.
        boolean lowerArmHere = task.task == Decision.Task.COLLECT && step != Step.DRIVE_IN && isFlower(goingTo)
                && (stopAtDoorway || goingTo.approach() != null) && !isAt(goingTo);
        if (lowerArmHere) {
            lowerArmFor(goingTo);
            goTo(Step.LOWER_ARM);
            return;
        }

        switch (task.task) {
            case COLLECT:
                pickedUpHere(task.source);
                boolean row = settings.route.to(task.source) != goingTo;
                if (row) { // the balls are in a line, so drive along it
                    startDrive(settings.route.to(task.source), Step.DRIVE);
                } else {
                    goTo(Step.PICK_UP);
                }
                break;
            case SHOOT:
                goTo(Step.GET_READY);
                break;
            default:
                finish("parked");
                break;
        }
    }

    private void driveFailed(String why) {
        failedDrives++;
        world.driveFailed();
        say(why);
        if (task.task == Decision.Task.COLLECT) {
            // If the intake was already running we may have some of the balls. Believe we have them all: then
            // we go and shoot instead of picking up more than 4 (G407).
            double toGo = robot.pose().distance(paths.pose(settings.route.from(task.source)));
            boolean startedPickingUp = pickupPose != null && pickupSource == task.source;
            if (toGo < AutoConstants.INTAKE_ON_WITHIN_INCHES || startedPickingUp) {
                world.collected(task.source, task.ballsToPickUp);
                world.sourceIsEmpty(task.source);
            } else {
                world.couldNotReach(task.source);
            }
        }
        if (task.task == Decision.Task.PARK) {
            task = null; // so decide() can try to park again, from here
        }
        if (onlyTask != null) {
            finish("test stopped");
            return;
        }
        goTo(Step.DECIDE);
    }

    private boolean isAt(Place place) {
        Pose there = paths.pose(place);
        Pose here = robot.pose();
        double degreesOff = Math.toDegrees(Math.IEEEremainder(here.heading() - there.heading(), 2 * Math.PI));
        return here.distance(there) < AutoConstants.AT_PLACE_INCHES
                && Math.abs(degreesOff) < AutoConstants.AT_PLACE_DEGREES;
    }

    /** The place we're standing at, if there's a ready-made path from it to the next one. */
    private Place knownPlaceWithPathTo(Place next) {
        for (Place place : Place.values()) {
            if (paths.get(place, next) != null && isAt(place)) return place;
        }
        return null;
    }

    private static boolean isFlower(Place place) {
        return place == Place.FAST_FLOWER_AUDIENCE || place == Place.FAST_FLOWER_SIDE
                || place == Place.FLOWER_AUDIENCE || place == Place.FLOWER_SIDE;
    }

    // ----- Picking up -----

    private void pickUp() {
        double seconds = task.source.isFlower() ? times.flowerPickupSeconds
                : settings.route.from(task.source) == settings.route.to(task.source) ? times.rowPickupSeconds : 0;
        if (secondsInStep() < seconds) return;

        // Nothing counts the balls yet, so we have to believe we got them all. If we didn't, the camera
        // notices later that the HIVE didn't tip.
        world.collected(task.source, task.ballsToPickUp);
        world.sourceIsEmpty(task.source);
        goTo(Step.DECIDE);
    }

    private void pickedUpHere(Source source) {
        pickupPose = robot.pose();
        pickupSource = source;
        leftPickupAt = Double.NaN;
        drivenSincePickup = 0;
        lastPose = pickupPose;
    }

    /** After a pickup, the intake keeps running for a bit so no balls fall out. Is that over? */
    private boolean isPickupOver(Pose pose) {
        double moved = pose.distance(pickupPose);
        if (!pickupSource.isFlower()) return moved > AutoConstants.INTAKE_OFF_AFTER_INCHES;

        drivenSincePickup += pose.distance(lastPose);
        lastPose = pose;
        if (Double.isNaN(leftPickupAt) && moved > AutoConstants.STARTED_MOVING_INCHES) leftPickupAt = now;

        Place flower = settings.route.from(pickupSource);
        Place next = goingTo.approach() != null ? goingTo.approach() : goingTo; // BACKUP stops there first
        boolean longEnough = now - leftPickupAt >= PathSet.armHoldSeconds(flower, next) // false for NaN
                || drivenSincePickup >= PathSet.armHoldInches(flower, next);
        return longEnough && moved > AutoConstants.FAST_ARM_UP_AFTER_INCHES;
    }

    private void updateArmAndIntake() {
        Pose pose = robot.pose();
        boolean collecting = task != null && task.task == Decision.Task.COLLECT;
        boolean busyAtSource = collecting && step != Step.DECIDE;
        double toGo = collecting ? pose.distance(paths.pose(settings.route.from(task.source))) : Double.NaN;

        // Lower the arm on the way in, but never before the turn is done. Path 1 never turns and doesn't stop to
        // wait for the arm, so there it must go down even if our heading is a bit off.
        double lowerFrom = onPath1 ? AutoConstants.PATH_1_ARM_DOWN_FROM_INCHES : AutoConstants.ARM_DOWN_FROM_INCHES;
        if (step == Step.DRIVE && collecting && isFlower(goingTo) && goingTo.approach() == null
                && toGo < lowerFrom && (onPath1 || facing(goingTo))) {
            lowerArmFor(goingTo);
        }

        if (pickupPose != null && step != Step.PICK_UP && isPickupOver(pose)) pickupPose = null;

        // Leaving a FLOWER: hold the arm down for a moment, so no balls fall out. Lift it while driving. To
        // park, or when something went wrong, lift it as soon as it's clear of the FLOWER.
        boolean parking = task != null && task.task == Decision.Task.PARK;
        boolean holdingBalls = pickupPose != null && pickupSource.isFlower() && !parking && !onBackupPath;
        boolean usingArm = busyAtSource && settings.route.from(task.source) == armFlower;
        if (armDown && !usingArm && !holdingBalls
                && pose.distance(paths.pose(armFlower)) > AutoConstants.FAST_ARM_UP_AFTER_INCHES) {
            setArm(false);
            if (!armDown) armFlower = null;
        }

        boolean alongRow = busyAtSource && goingTo == settings.route.to(task.source)
                && goingTo != settings.route.from(task.source);
        boolean nearBalls = alongRow || (busyAtSource && toGo < AutoConstants.INTAKE_ON_WITHIN_INCHES);
        boolean intakeOn = nearBalls || pickupPose != null || step == Step.PICK_UP || step == Step.FEED;
        robot.setIntake(intakeOn ? 1 : 0);
    }

    private boolean facing(Place place) {
        double off = Math.IEEEremainder(robot.pose().heading() - paths.pose(place).heading(), 2 * Math.PI);
        return Math.abs(Math.toDegrees(off)) < 2;
    }

    private void lowerArmFor(Place flower) {
        armFlower = flower;
        setArm(true);
    }

    private void setArm(boolean down) {
        // A move that starts too late would still be going after AUTO ends (G403).
        double armStopsAt = now + times.armSeconds * AutoConstants.ARM_TIME_MARGIN;
        if (onlyTask == null && armStopsAt > AutoConstants.AUTO_SECONDS) return;

        if (armDown != down) armMovedAt = now;
        armDown = down;
        robot.setArmDown(down);
    }

    private boolean armIsDown() {
        return armDown && now - armMovedAt >= times.armSeconds;
    }

    // ----- Shooting -----

    /** In blue view: the CELL that can be up when we're on this side of the HIVE. */
    private HiveCell cellFor(Place place) {
        return place.blueY > Field.OURS.centerInches ? HiveCell.FAR : HiveCell.AUDIENCE;
    }

    private void getReady() {
        if (task.ballsToShoot == 0) { // only driving here, for a test
            goTo(Step.DECIDE);
            return;
        }
        boolean moving = world.getHiveState() == HiveState.SWINGING;
        boolean rightCell = world.getBlueViewRaisedCell() == target;
        if (onlyTask == null && (moving || !rightCell)) {
            // Hold fire. If it's just about to tip, wait here for it. Otherwise ask the planner again.
            boolean aboutToTip = moving || world.isWaitingForTip();
            if (!aboutToTip) goTo(Step.DECIDE);
            stepStarted = now; // this wait doesn't count toward the timeout
            return;
        }

        double timeout = firstShot ? AutoConstants.FIRST_SHOT_TIMEOUT_SECONDS
                : AutoConstants.READY_TO_SHOOT_TIMEOUT_SECONDS;
        if (readyToShoot(AutoConstants.SHOOTER_TOLERANCE_RPM, AutoConstants.TURRET_TOLERANCE_DEGREES)) {
            startFeeding("ready");
        } else if (secondsInStep() > timeout) {
            if (readyToShoot(AutoConstants.LOOSE_TOLERANCE_RPM, AutoConstants.LOOSE_TURRET_TOLERANCE_DEGREES)) {
                startFeeding("NOT QUITE READY, shooting anyway");
            } else {
                failedShots++;
                say("NOT READY, not shooting" + howFarOff());
                goTo(Step.DECIDE);
            }
        }
    }

    private boolean readyToShoot(double rpm, double degrees) {
        return robot.inchesPerSecond() < AutoConstants.SHOOT_BELOW_INCHES_PER_SECOND
                && robot.shooterErrorRPM() < rpm
                && robot.turretErrorDegrees() < degrees
                && robot.hoodReady();
    }

    private String howFarOff() {
        return String.format(Locale.US, " (%.0f RPM off, turret %.1f deg off%s)", robot.shooterErrorRPM(),
                robot.turretErrorDegrees(), robot.hoodReady() ? "" : ", hood not ready");
    }

    private void startFeeding(String how) {
        say(String.format(Locale.US, "shooting %d after %.2f s, %s%s",
                task.ballsToShoot, secondsInStep(), how, howFarOff()));
        failedShots = 0;
        firstShot = false;
        ballsFed = 0;
        ballStarted = Double.NEGATIVE_INFINITY;
        goTo(Step.FEED);
        feed();
    }

    /** Runs the transfer for a set time per ball. One "ball" is one turn of this timer. */
    private void feed() {
        boolean tippedOrMoving = world.getHiveState() == HiveState.SWINGING
                || world.getBlueViewRaisedCell() != target;
        if (onlyTask == null && tippedOrMoving) {
            robot.setFeed(0);
            if (ballsFed > 0 && now - ballStarted < times.secondsPerBall) world.lastBallMayStillBeHeld();
            goTo(Step.DECIDE);
            return;
        }
        if (now - ballStarted < times.secondsPerBall) return;

        if (ballsFed >= task.ballsToShoot) {
            robot.setFeed(0);
            goTo(Step.DECIDE);
            return;
        }
        robot.setFeed(1);
        world.shotFired();
        shotsFired++;
        ballsFed++;
        ballStarted = now;
    }

    // ----- Aiming, all the time -----

    private void updateAim() {
        if (task == null || goingTo == null) return;
        if (onlyTask != null && onlyTask.ballsToShoot == 0) return; // a driving test: shooter and turret stay still
        if (task.task == Decision.Task.PARK) {
            robot.setShooterRPM(0);
            return;
        }

        Pose here = paths.blueView(robot.pose());
        Pose there = paths.blueView(paths.pose(goingTo));
        HiveCell cell = task.task == Decision.Task.SHOOT ? target : cellFor(goingTo);

        boolean driving = step == Step.DRIVE || step == Step.DRIVE_IN || step == Step.LOWER_ARM;
        ShotTable.Shot shot = shots.forDistance(aimer.shotInches(cell, driving ? there : here));
        robot.setShooterRPM(shot.rpm);
        robot.setHoodDegrees(shot.hoodDegrees);

        turretTarget = driving ? turretWhileDriving(cell, here, there) : aimer.turretDegreesTo(cell, here);
        robot.setTurretDegrees(turretTarget);
    }

    /**
     * On the way, watch the HIVE while there's a tip to confirm. Otherwise turn straight to the angle
     * we'll need when we get there.
     *
     * The turret can't turn all the way around. If following the HIVE would send it past its limit and
     * swing it back the other way, stop following and go to the final angle.
     */
    private double turretWhileDriving(HiveCell cell, Pose here, Pose there) {
        double atTheEnd = aimer.turretDegreesTo(cell, there);
        boolean tipToConfirm = world.isWaitingForTip() || world.isLastTipAssumed();
        if (doneLooking || !tipToConfirm) return atTheEnd;

        boolean besideHive = Math.abs(here.y() - Field.OURS.centerInches) < AutoConstants.BESIDE_HIVE_INCHES;
        HiveCell nearCell = here.y() > Field.OURS.centerInches ? HiveCell.FAR : HiveCell.AUDIENCE;
        double follow = besideHive ? aimer.turretDegreesToHiveMiddle(here) : aimer.turretDegreesTo(nearCell, here);
        if (Math.abs(follow - turretTarget) > 180) {
            doneLooking = true;
            return atTheEnd;
        }
        return follow;
    }

    // ----- The end -----

    /** Everything off. Safe to call at any time, also from an OpMode's stop(). */
    public void finish(String why) {
        if (step != Step.FINISHED) say("FINISHED: " + why);
        step = Step.FINISHED;
        robot.turnOff();
    }

    public int getShotsFired() {
        return shotsFired;
    }

    public Step getStep() {
        return step;
    }

    public WorldState getWorld() {
        return world;
    }

    /** What we're doing, for the Driver Station. */
    public String getStatus() {
        return step + (task == null ? "" : "  " + task);
    }
}
