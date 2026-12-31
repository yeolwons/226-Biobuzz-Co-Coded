package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Plays one 30 s auto with the real planner and a pretend robot and HIVE.
 *
 * The planner only sees what the real one would: its own shots, and what the camera can see.
 * The true HIVE is kept separately. All times are ESTIMATES, so the results are too.
 */
public class MatchSimulator {
    private static final double STEP_SECONDS = 0.02;
    /** HiveTracker needs 5 frames, and the camera takes about 20 per second. */
    private static final double CONFIRM_SECONDS = AutoConstants.HIVE_FRAMES_TO_CONFIRM / 20.0;
    private static final double PATH_1_TURRET_LIMIT_Y = 68;
    private static final double BESIDE_HIVE_MIN_Y = 56;
    private static final double BESIDE_HIVE_MAX_Y = 84;

    /**
     * What the camera can see. From CameraViewTest: on the far side of the field we only see tags
     * when the far CELL is up, on the audience side only when the audience CELL is up, and beside
     * the HIVE, with the turret aimed at its middle, we see them both ways. Under it we see nothing.
     */
    public enum Camera {
        /** Unplugged. */
        NONE,
        /** On the turret, which keeps pointing at the HIVE, even while we drive. */
        TURRET
    }

    /** Everything we can change about a match. The defaults are a perfect run. */
    public static class Setup {
        public boolean blueAlliance = true;
        public PlannerSettings settings = new PlannerSettings();
        public TravelTimes times = new TravelTimes(); // the planner uses these too
        public Camera camera = Camera.TURRET;
        public boolean countsBalls = true;
        public double shotAccuracy = 1;
        public Set<Integer> missedShots = new HashSet<>(); // 1 = our first shot
        public double trueTipLoad = AutoConstants.TIP_LOAD;
        public double tipDelaySeconds = 0.3;
        public double swingSeconds = 1.0;
        public double firstSpinUpSeconds = AutoConstants.EST_FIRST_SPIN_UP_SECONDS;
        public double startDelaySeconds = 0;
        public double partnerFirstShotSeconds = 3;
        public double driveTimeFactor = 1;
        public double pickupTimeFactor = 1;
        public Map<Source, Integer> trueBalls = new EnumMap<>(Source.class);
        public long seed = 1;

        public Setup() {
            for (Source source : Source.values()) trueBalls.put(source, Source.STARTING_POLLEN);
        }
    }

    public static class Result {
        public int tips;
        public boolean parked;
        public double parkedAtSeconds = Double.NaN;
        public int shots;
        /** Shots at a CELL that wasn't up, because we believed the wrong thing. */
        public int shotsAtLoweredCell;
        public int shotsWhileSwingSeen;
        public int mostBallsHeld;
        public int tipsBelieved;
        public final List<String> log = new ArrayList<>();
        /** Every drive as {from, to}. */
        public final List<Place[]> drives = new ArrayList<>();

        /** Points from tips, LEAVE and PARK only. */
        public int points() {
            return tips * 20 + 3 + (parked ? 5 : 0);
        }
    }

    private final Setup setup;
    private final Random random;
    private final Planner planner;
    private final WorldState world;
    private final Result result = new Result();

    private double time = 0;

    // The truth, in blue view
    private double x;
    private double y;
    private int held = 4;
    private HiveCell raised = HiveCell.FAR;
    private double load = AutoConstants.STARTING_NECTAR * AutoConstants.NECTAR_LOAD;
    private double swingStart = Double.NaN;
    private final List<double[]> ballsInAir = new ArrayList<>(); // {landing time, 1 if aimed at FAR}
    private int partnerShotsLeft;
    private boolean spunUp = false;
    private boolean cutShort = false;
    private boolean isDriving = false;
    private Place drivingFrom;
    private HiveState lastView = HiveState.UNKNOWN;
    private double viewStarted = 0;
    private HiveState trackerSays = HiveState.UNKNOWN;

    public MatchSimulator(Setup setup) {
        this.setup = setup;
        random = new Random(setup.seed);
        x = route().start.blueX;
        y = route().start.blueY;
        drivingFrom = route().start;
        setup.settings.countsBalls = setup.countsBalls;
        planner = new Planner(setup.settings, setup.times);
        world = new WorldState(setup.blueAlliance, setup.settings);
        partnerShotsLeft = setup.settings.partnerMode == PartnerMode.SHOOTS ? 4 : 0;
        result.mostBallsHeld = held;
    }

    public Result run() {
        pause(setup.startDelaySeconds);

        while (time < AutoConstants.AUTO_SECONDS) {
            Decision decision = planner.decide(world);
            if (decision.task != Decision.Task.WAIT) {
                result.log.add(String.format(Locale.US, "%5.1f s  %s  (held %d, load %.1f, tips %d)",
                        time, decision, world.getPollenHeld(), world.getCellLoad(), world.getTips()));
            }

            if (decision.task == Decision.Task.PARK) {
                park();
                break;
            }
            if (decision.task == Decision.Task.COLLECT) collect(decision);
            if (decision.task == Decision.Task.SHOOT) shoot(decision);
            if (decision.task == Decision.Task.WAIT) pause(0.1);
        }

        // Tips that finish before TELEOP still count, so let the HIVE settle.
        double end = AutoConstants.AUTO_SECONDS + 5;
        while (time < end) step();
        result.tipsBelieved = world.getTips();
        return result;
    }

    private Route route() {
        return setup.settings.route;
    }

    // ----- Robot -----

    private void collect(Decision decision) {
        Source source = decision.source;
        if (!drive(route().from(source))) return;

        // Without a counter the intake can't stop at 4, so it takes everything there.
        int there = setup.trueBalls.get(source);
        int got = setup.countsBalls ? Math.min(decision.ballsToPickUp, there) : there;
        double seconds = setup.times.pickupSeconds(route(), source) * setup.pickupTimeFactor;

        if (route().from(source) == route().to(source)) {
            if (!pause(seconds)) return;
        } else {
            if (!driveFor(route().to(source), seconds)) return;
        }

        held += got;
        setup.trueBalls.put(source, setup.trueBalls.get(source) - got);
        result.mostBallsHeld = Math.max(result.mostBallsHeld, held);

        if (setup.countsBalls) {
            world.collected(source, got);
            if (got < decision.ballsToPickUp) world.sourceIsEmpty(source);
        } else {
            world.collected(source, decision.ballsToPickUp);
            world.sourceIsEmpty(source);
        }
    }

    private void shoot(Decision decision) {
        HiveCell target = world.getBlueViewRaisedCell();
        if (!drive(decision.place)) return;
        if (!spunUp) {
            if (!pause(setup.firstSpinUpSeconds)) return;
            spunUp = true;
        }
        // The best case for shooting while driving: no settling, and firing costs almost no time.
        boolean free = setup.times.shootsWhileDriving;
        if (!free && !pause(setup.times.readyToShootSeconds)) return;

        for (int i = 0; i < decision.ballsToShoot; i++) {
            // Plans change: it tipped, or it's moving. Stop and ask the planner again.
            if (world.getBlueViewRaisedCell() != target) return;
            if (world.getHiveState() == HiveState.SWINGING) return;

            if (held > 0) fireOne(target);
            else if (setup.countsBalls) return;
            world.shotFired();
            if (!pause(free ? STEP_SECONDS : setup.times.secondsPerBall)) return;
        }
    }

    private void fireOne(HiveCell target) {
        held--;
        result.shots++;
        if (target != raised) result.shotsAtLoweredCell++;
        if (world.getHiveState() == HiveState.SWINGING) result.shotsWhileSwingSeen++;

        boolean goesIn = !setup.missedShots.contains(result.shots) && random.nextDouble() < setup.shotAccuracy;
        if (goesIn) launch(target);
    }

    private void launch(HiveCell target) {
        ballsInAir.add(new double[]{time + AutoConstants.EST_BALL_FLIGHT_SECONDS, target == HiveCell.FAR ? 1 : 0});
    }

    private void park() {
        double seconds = setup.times.driveSeconds(x, y, route().park) * setup.driveTimeFactor;
        driveFor(route().park, seconds, false);
        result.parked = time <= AutoConstants.AUTO_SECONDS;
        result.parkedAtSeconds = time;
    }

    private boolean drive(Place to) {
        return driveFor(to, setup.times.driveSeconds(x, y, to) * setup.driveTimeFactor);
    }

    private boolean driveFor(Place to, double seconds) {
        return driveFor(to, seconds, true);
    }

    /** False if we had to give up because it is time to park. */
    private boolean driveFor(Place to, double seconds, boolean mayStopToPark) {
        double fromX = x;
        double fromY = y;
        double start = time;

        if (!cutShort && seconds > 0) result.drives.add(new Place[]{drivingFrom, to});
        isDriving = true;
        while (time - start < seconds) {
            step();
            double part = Math.min(1, (time - start) / seconds);
            x = fromX + (to.blueX - fromX) * part;
            y = fromY + (to.blueY - fromY) * part;
            world.setBlueViewPosition(x, y);
            if (mayStopToPark && planner.mustPark(world)) break;
        }
        isDriving = false;
        drivingFrom = to;
        cutShort |= time - start < seconds; // from here on we aren't at a known place
        return !mayStopToPark || !planner.mustPark(world);
    }

    private boolean pause(double seconds) {
        double start = time;
        while (time - start < seconds) {
            step();
            if (planner.mustPark(world)) return false;
        }
        return true;
    }

    // ----- HIVE -----

    private void step() {
        time += STEP_SECONDS;

        if (partnerShotsLeft > 0 && time > setup.partnerFirstShotSeconds + 0.5 * (4 - partnerShotsLeft)) {
            partnerShotsLeft--;
            if (random.nextDouble() < setup.shotAccuracy) launch(raised);
        }

        for (int i = ballsInAir.size() - 1; i >= 0; i--) {
            double[] ball = ballsInAir.get(i);
            if (time < ball[0]) continue;
            ballsInAir.remove(i);
            boolean aimedAtRaised = (ball[1] == 1) == (raised == HiveCell.FAR);
            if (aimedAtRaised && !isSwinging()) load += 1;
        }

        if (Double.isNaN(swingStart) && load >= setup.trueTipLoad - 0.001) {
            swingStart = time + setup.tipDelaySeconds;
        }
        if (!Double.isNaN(swingStart) && time >= swingStart + setup.swingSeconds) {
            raised = raised.opposite();
            load = 0;
            result.tips++;
            swingStart = Double.NaN;
        }

        world.update(time, whatTheTrackerSays());
    }

    private boolean isSwinging() {
        return !Double.isNaN(swingStart) && time >= swingStart;
    }

    /** Like HiveTracker: a steady view must last for 5 frames before it is believed. */
    private HiveState whatTheTrackerSays() {
        HiveState view = whatTheCameraSees();
        if (view != lastView) {
            lastView = view;
            viewStarted = time;
        }

        boolean steady = view == HiveState.FAR_UP || view == HiveState.AUDIENCE_UP;
        if (!steady || time - viewStarted >= CONFIRM_SECONDS) {
            trackerSays = view;
        }
        return trackerSays;
    }

    private HiveState whatTheCameraSees() {
        boolean underHive = Math.abs(x - Field.OURS.centerInches) < 30 && Math.abs(y - Field.OURS.centerInches) < 30;
        if (setup.camera == Camera.NONE || underHive) return HiveState.UNKNOWN;

        // On Path 1 the HIVE is on the robot's right. Partway past it the turret reaches its -90 degree
        // limit and has to swing all the way around, so it can't look again until it's done.
        boolean turretSwinging = drivingFrom == Place.FAST_START && y < PATH_1_TURRET_LIMIT_Y && isDriving;
        if (turretSwinging) return HiveState.UNKNOWN;

        boolean besideHive = y > BESIDE_HIVE_MIN_Y && y < BESIDE_HIVE_MAX_Y;
        boolean seesFarUp = besideHive || y >= BESIDE_HIVE_MAX_Y;
        boolean seesAudienceUp = besideHive || y <= BESIDE_HIVE_MIN_Y;

        // Halfway through a swing the tags change from facing one side to facing the other.
        HiveCell leaning = raised;
        if (isSwinging() && time >= swingStart + setup.swingSeconds / 2) leaning = raised.opposite();

        if (leaning == HiveCell.FAR ? !seesFarUp : !seesAudienceUp) return HiveState.UNKNOWN;
        if (isSwinging()) return HiveState.SWINGING;

        HiveCell real = setup.blueAlliance ? raised : raised.opposite();
        return real == HiveCell.FAR ? HiveState.FAR_UP : HiveState.AUDIENCE_UP;
    }
}
