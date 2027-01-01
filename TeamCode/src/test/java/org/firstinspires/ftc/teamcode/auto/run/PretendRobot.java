package org.firstinspires.ftc.teamcode.auto.run;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.firstinspires.ftc.teamcode.auto.hive.HiveTracker;
import org.firstinspires.ftc.teamcode.auto.hive.TagSighting;
import org.firstinspires.ftc.teamcode.auto.path.CameraView;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.path.PathTimer;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.firstinspires.ftc.teamcode.auto.plan.Source;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * A pretend robot, HIVE and field for AutoExecutor. The executor can only ask it what it could ask
 * the real robot. How fast the turret turns and the shooter spins up are GUESSES.
 */
class PretendRobot implements AutoRobot {
    static final double STEP_SECONDS = 0.02;
    private static final double SECONDS_PER_FRAME = 0.05;

    // ----- Change these to make things go wrong -----
    double turretDegreesPerSecond = 300;
    double shooterRPMPerSecond = 2900; // 4300 RPM in 1.5 s
    boolean shooterWorks = true;
    boolean turretWorks = true;
    boolean cameraWorks = true;
    double cameraDiesAt = Double.POSITIVE_INFINITY;
    double tagHeightErrorInches = 0; // a bent mount or wrong calibration
    double accuracy = 1;
    double cornerAccuracy = Double.NaN; // if shots from the two corners are harder
    double slower = 1; // 1.2 = every drive takes 20% longer
    double shareOfTopSpeed = AutoConstants.EST_SHARE_OF_TOP_SPEED;
    double acceleration = AutoConstants.EST_DRIVE_INCHES_PER_SECOND_SQUARED;
    double braking = 140; // Pedro brakes late and hard. Worked out from our tuned numbers.
    double headingOffDegrees = 0; // it drives this much crooked, until the time below
    double headingOffUntil = 0;
    double wallStopsUsShortInches = 0; // the nose reaches a wall this much before the path ends
    double settleSeconds = 0.4; // it still wobbles this long after a path ends
    double armSeconds = AutoConstants.EST_ARM_SECONDS;
    double pickupSeconds = AutoConstants.EST_FLOWER_PICKUP_SECONDS;
    double secondsPerBall = AutoConstants.EST_SECONDS_PER_BALL;
    double tipLoad = AutoConstants.TIP_LOAD;
    double tipDelaySeconds = 0.3;
    double swingSeconds = 1.0;
    double blockedFrom = Double.POSITIVE_INFINITY; // something holds the robot still
    double blockedUntil = Double.POSITIVE_INFINITY;
    final Map<Source, Integer> balls = new EnumMap<>(Source.class);
    private Map<Source, Integer> ballsAtStart;
    final Set<Integer> missedShots = new HashSet<>(); // 1 = our first shot
    double partnerBallsAt = AutoConstants.PLAN_PARTNER_OUT_BY_SECONDS; // when they're in the corner
    int partnerShots = 0;
    double partnerShootsFrom = 6;

    // ----- What really happened -----
    int tips = 0;
    int held = 4;
    int mostHeld = 4;
    int shots = 0;
    int shotsAtLoweredCell = 0;
    int feedsWhileEmpty = 0; // thought it had balls, but didn't
    int shotsWhileSeenSwinging = 0;
    final List<String> problems = new ArrayList<>();

    private final boolean blue;
    private final Route route;
    private final PathSet paths;
    private final Field field = Field.OURS;
    private final Random random;
    private final HiveTracker tracker;

    double now = 0;
    private Pose pose;
    private double speed = 0;
    private double lastHeading = Double.NaN;
    private Path path;
    private double[] pathSeconds;
    private double lastFastAt = Double.NEGATIVE_INFINITY;
    private double pathTime;

    private double intake = 0;
    private double feed = 0;
    private double nextBallAt = Double.POSITIVE_INFINITY;
    private double armPosition = 0; // 0 = up, 1 = down
    private boolean armWanted = false;
    private Path loweredOnPath; // the path we were on when the arm went down
    private double pickupTime = 0;

    private double rpm = 0;
    private double rpmWanted = 0;
    private double turret = 0;
    private double turretWanted = 0;
    private double turretSpeed = 0;

    // The HIVE, in blue view
    private HiveCell raised = HiveCell.FAR;
    private double load = AutoConstants.STARTING_NECTAR * AutoConstants.NECTAR_LOAD;
    private double swingStart = Double.NaN;
    private final List<double[]> inAir = new ArrayList<>(); // {landing time, 1 if aimed at FAR}
    private double nextFrameAt = 0;
    private int frame = 0;

    PretendRobot(boolean blue, Route route, PathSet paths, long seed) {
        this.blue = blue;
        this.route = route;
        this.paths = paths;
        random = new Random(seed);
        tracker = new HiveTracker(blue);
        pose = paths.pose(route.start);
        for (Source source : Source.values()) balls.put(source, Source.STARTING_POLLEN);
    }

    /** Everything that happens in one loop of real time. */
    void step() {
        if (ballsAtStart == null) ballsAtStart = new EnumMap<>(balls);
        now += STEP_SECONDS;
        partnerShoots();
        moveRobot();
        moveMechanisms();
        pickUp();
        shoot();
        moveHive();
        look();
    }

    // ----- Robot -----

    private void moveRobot() {
        Pose before = pose;
        boolean blocked = now >= blockedFrom && now < blockedUntil;
        if (path != null && !blocked) {
            pathTime += STEP_SECONDS / slower;
            int last = pathSeconds.length - 1;
            int i = 0;
            while (i < last && pathSeconds[i] < pathTime) i++;
            Pose next = path.get((double) i / last);
            boolean atWall = isAtWall(path.endPose()) && next.distance(path.endPose()) < wallStopsUsShortInches;
            if (!atWall) pose = next;
        }
        speed = before.distance(pose) / STEP_SECONDS;
        if (speed > 5) lastFastAt = now;
        if (now - lastFastAt < settleSeconds) speed = Math.max(speed, 4);
    }

    private boolean isAtWall(Pose end) {
        return end.distance(paths.pose(Place.FAST_CORNER)) < 1 || end.distance(paths.pose(Place.FAST_GARDEN)) < 1;
    }

    private void moveMechanisms() {
        double armStep = STEP_SECONDS / armSeconds;
        armPosition = Math.max(0, Math.min(1, armPosition + (armWanted ? armStep : -armStep)));

        double turretBefore = turret;
        if (turretWorks) turret += limit(turretWanted - turret, turretDegreesPerSecond * STEP_SECONDS);
        turretSpeed = (turret - turretBefore) / STEP_SECONDS;
        if (shooterWorks) rpm += limit(rpmWanted - rpm, shooterRPMPerSecond * STEP_SECONDS);
    }

    private static double limit(double value, double most) {
        return Math.max(-most, Math.min(most, value));
    }

    private void pickUp() {
        for (Source source : Source.values()) {
            double inches = pose.distance(paths.pose(route.to(source)));
            boolean goingIn = path != null && path.endPose().distance(paths.pose(route.to(source))) < 1;
            if (source.isFlower() && goingIn && inches < AutoConstants.FAST_ARM_DOWN_BY_INCHES - 0.3) {
                if (armPosition < 1) {
                    problem("the arm isn't all the way down, " + Math.round(inches) + " in from " + source);
                }
            }
            if (source == Source.PARTNER && now < partnerBallsAt) continue;
            // A row of balls goes in while we drive into it. At a FLOWER we have to stand still.
            if (inches > (source.isFlower() ? 1 : 4) || intake <= 0 || balls.get(source) == 0) continue;

            // The balls come in one at a time, so leaving early means missing some.
            pickupTime += STEP_SECONDS;
            double needed = source.isFlower() ? pickupSeconds
                    : route.from(source) == route.to(source) ? AutoConstants.EST_ROW_PICKUP_SECONDS
                    : 0; // it collects while driving along the row
            int here = ballsAtStart.get(source);
            int shouldHave = needed == 0 ? here : (int) Math.min(here, (pickupTime + 0.05) / needed * here);
            int more = shouldHave - (here - balls.get(source));
            if (more <= 0) continue;
            held += more; // nothing stops the intake at 4
            balls.put(source, balls.get(source) - more);
            mostHeld = Math.max(mostHeld, held);
            if (held > AutoConstants.MAX_BALLS_HELD) problem("holding " + held + " (G407)");
        }
        if (speed > 4.5 && !atRow()) pickupTime = 0;
        double degreesTurned = Math.toDegrees(Math.IEEEremainder(pose.heading() - lastHeading, 2 * Math.PI));
        double leftToTurn = path == null ? 0
                : Math.toDegrees(Math.IEEEremainder(path.endPose().heading() - pose.heading(), 2 * Math.PI));
        // On the way in, never lower the arm before the turn is done. On the way out it may still be down.
        if (armWanted && path == loweredOnPath && path != null && Math.abs(degreesTurned) / STEP_SECONDS > 20 && Math.abs(leftToTurn) > 3) {
            problem("turning with the arm down");
        }
        lastHeading = pose.heading();
    }

    private void shoot() {
        if (feed <= 0) {
            nextBallAt = Double.POSITIVE_INFINITY;
            return;
        }
        if (Double.isInfinite(nextBallAt) && held == 0) feedsWhileEmpty++;
        if (Double.isInfinite(nextBallAt)) nextBallAt = now + 0.6 * secondsPerBall; // partway through its turn
        if (now < nextBallAt || held == 0) return;

        nextBallAt += secondsPerBall;
        held--;
        shots++;
        if (speed > 5) problem("shooting while driving");
        boolean cameraIsRight = tagHeightErrorInches == 0;
        if (cameraIsRight && tracker.getState() == HiveState.SWINGING) shotsWhileSeenSwinging++;

        HiveCell aimedAt = paths.blueView(pose).y() > field.centerInches ? HiveCell.FAR : HiveCell.AUDIENCE;
        double rightAngle = new Aimer(field).turretDegreesTo(aimedAt, paths.blueView(pose));
        boolean aimed = Math.abs(turret - rightAngle) < AutoConstants.LOOSE_TURRET_TOLERANCE_DEGREES
                && shooterErrorRPM() < AutoConstants.LOOSE_TOLERANCE_RPM;
        if (aimedAt != raised) shotsAtLoweredCell++;
        if (aimed && !missedShots.contains(shots) && random.nextDouble() < accuracyHere()) {
            inAir.add(new double[]{now + AutoConstants.EST_BALL_FLIGHT_SECONDS, aimedAt == HiveCell.FAR ? 1 : 0});
        }
    }

    private double accuracyHere() {
        boolean corner = pose.distance(paths.pose(Place.FAST_CORNER)) < 3 || pose.distance(paths.pose(Place.FAST_GARDEN)) < 3;
        return corner && !Double.isNaN(cornerAccuracy) ? cornerAccuracy : accuracy;
    }

    private boolean atRow() {
        return pose.distance(paths.pose(route.to(Source.PARTNER))) < 4 || pose.distance(paths.pose(route.to(Source.GARDEN))) < 4;
    }

    private void partnerShoots() {
        if (partnerShots == 0 || now < partnerShootsFrom) return;
        partnerShots--;
        partnerShootsFrom += 0.5;
        if (random.nextDouble() < accuracy) {
            inAir.add(new double[]{now + AutoConstants.EST_BALL_FLIGHT_SECONDS, raised == HiveCell.FAR ? 1 : 0});
        }
    }

    private void problem(String what) {
        if (problems.size() < 5) problems.add(String.format("%.2f s: %s", now, what));
    }

    // ----- HIVE -----

    private boolean swinging() {
        return !Double.isNaN(swingStart) && now >= swingStart;
    }

    private void moveHive() {
        for (int i = inAir.size() - 1; i >= 0; i--) {
            if (now < inAir.get(i)[0]) continue;
            boolean atRaised = (inAir.remove(i)[1] == 1) == (raised == HiveCell.FAR);
            if (atRaised && !swinging()) load++;
        }
        if (Double.isNaN(swingStart) && load >= tipLoad - 0.001) swingStart = now + tipDelaySeconds;
        if (!Double.isNaN(swingStart) && now >= swingStart + swingSeconds) {
            raised = raised.opposite();
            load = 0;
            tips++;
            swingStart = Double.NaN;
        }
    }

    /** Makes tag sightings from the real camera geometry, and gives them to the real HiveTracker. */
    private void look() {
        List<TagSighting> tags = new ArrayList<>();
        boolean newFrame = now >= nextFrameAt;
        if (newFrame) {
            nextFrameAt = now + SECONDS_PER_FRAME;
            frame++;
        }
        if (newFrame && cameraWorks && now < cameraDiesAt) {
            double done = swinging() ? (now - swingStart) / swingSeconds : 0;
            double lean = 7.5 * (1 - 2 * done) * (raised == HiveCell.FAR ? 1 : -1); // + = far CELL up
            HiveCell higher = lean > 0 ? HiveCell.FAR : HiveCell.AUDIENCE;
            for (HiveCell cell : HiveCell.values()) {
                int seen = CameraView.tagsOn(cell, paths.blueView(pose), turret, higher, field);
                double height = 41.5 + (cell == HiveCell.FAR ? lean : -lean) + tagHeightErrorInches;
                HiveCell real = blue ? cell : cell.opposite();
                int firstId = blue ? (real == HiveCell.FAR ? 42 : 38) : (real == HiveCell.FAR ? 30 : 34);
                for (int i = 0; i < seen; i++) tags.add(new TagSighting(firstId + i, 0, 0, height));
            }
        }
        tracker.update(now, frame, 0.05, tags, turretSpeed);
    }

    boolean armIsUp() {
        return armPosition == 0;
    }

    boolean armWantedDown() {
        return armWanted;
    }

    boolean intakeOn() {
        return intake > 0;
    }

    double turretNow() {
        return turret;
    }

    /** True if anything is still running. */
    boolean anythingOn() {
        boolean armMoving = armPosition > 0 && armPosition < 1;
        return path != null || intake != 0 || feed != 0 || rpmWanted != 0 || turretSpeed != 0 || armMoving;
    }

    // ----- AutoRobot -----

    @Override
    public Pose pose() {
        return now >= headingOffUntil ? pose
                : new Pose(pose.x(), pose.y(), pose.heading() + Math.toRadians(headingOffDegrees));
    }

    @Override
    public double inchesPerSecond() {
        return speed;
    }

    @Override
    public void follow(Path newPath) {
        if (newPath.get(0).distance(pose) > AutoConstants.AT_PLACE_INCHES + 0.5) {
            problem("a path starts " + Math.round(newPath.get(0).distance(pose)) + " in away from the robot");
        }
        path = newPath;
        pathSeconds = PathTimer.secondsAlong(newPath, shareOfTopSpeed, braking, acceleration);
        pathTime = 0;
    }

    @Override
    public boolean pathDone() {
        if (path == null) return true;
        boolean stoppedShort = isAtWall(path.endPose()) && wallStopsUsShortInches > 0.3; // Pedro needs 97.5%
        return !stoppedShort && pathTime >= pathSeconds[pathSeconds.length - 1];
    }

    @Override
    public void stopDriving() {
        path = null;
    }

    @Override
    public void turnOff() {
        path = null;
        intake = 0;
        feed = 0;
        rpmWanted = 0;
        turretWanted = turret;
    }

    @Override
    public void setIntake(double power) {
        intake = power;
    }

    @Override
    public void setFeed(double power) {
        feed = power;
    }

    @Override
    public void setArmDown(boolean down) {
        if (down && !armWanted) loweredOnPath = path;
        armWanted = down;
    }

    @Override
    public void setShooterRPM(double newRPM) {
        rpmWanted = newRPM;
    }

    @Override
    public double shooterErrorRPM() {
        return Math.abs(rpmWanted - rpm);
    }

    @Override
    public void setTurretDegrees(double degrees) {
        if (degrees < -90 || degrees > 270) problem("turret sent to " + degrees);
        turretWanted = degrees;
    }

    @Override
    public double turretErrorDegrees() {
        return Math.abs(turretWanted - turret);
    }

    @Override
    public void setHoodDegrees(double degrees) {
    }

    @Override
    public boolean hoodReady() {
        return true;
    }

    @Override
    public HiveState hiveState() {
        return tracker.getState();
    }
}
