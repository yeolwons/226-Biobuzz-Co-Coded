package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.firstinspires.ftc.teamcode.auto.path.Looks;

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
    private static final double BALL_FLIGHT_SECONDS = 0.6;
    /** HiveTracker needs 5 frames, and the camera takes about 20 per second. */
    private static final double CONFIRM_SECONDS = AutoConstants.HIVE_FRAMES_TO_CONFIRM / 20.0;
    private static final double BESIDE_HIVE_MIN_Y = 45;
    private static final double BESIDE_HIVE_MAX_Y = 100;

    /**
     * Which tags the camera can see. From the Phase 1 geometry (docs/phase-1-hive-test.md):
     * on the far side of the field you can only see the tags when the far CELL is up, on the
     * audience side only when the audience CELL is up, and beside the HIVE you see them both ways.
     */
    public enum Camera {
        /** Unplugged, or never facing the HIVE. */
        NONE,
        /** Fixed at the front, with today's headings: it only sees the HIVE at SHOOT_FAR. */
        FRONT,
        /**
         * Fixed at the front, and the robot faces the HIVE at both shooting spots and as it drives past.
         * It only sees the HIVE on the drives where the real path gives it a long enough look (Looks),
         * and only in the middle third of the drive.
         */
        FRONT_LOOKING,
        /** On the turret, which keeps pointing at the HIVE, even while we drive. */
        TURRET
    }

    /** Everything we can change about a match. The defaults are a perfect run. */
    public static class Setup {
        public boolean blueAlliance = true;
        public PlannerSettings settings = new PlannerSettings();
        public TravelTimes times = new TravelTimes(); // the planner uses these too
        public Camera camera = Camera.TURRET;
        /** For FRONT_LOOKING: the look on the way back to the far side fails (blur, or a bad angle). */
        public boolean missesLookGoingFar = false;
        public boolean countsBalls = true;
        public double shotAccuracy = 1;
        public Set<Integer> missedShots = new HashSet<>(); // 1 = our first shot
        public double trueTipLoad = AutoConstants.TIP_LOAD;
        public double tipDelaySeconds = 0.3;
        public double swingSeconds = 1.0;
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
    private double x = Place.START.blueX;
    private double y = Place.START.blueY;
    private int held = 4;
    private HiveCell raised = HiveCell.FAR;
    private double load = AutoConstants.STARTING_NECTAR * AutoConstants.NECTAR_LOAD;
    private double swingStart = Double.NaN;
    private final List<double[]> ballsInAir = new ArrayList<>(); // {landing time, 1 if aimed at FAR}
    private int partnerShotsLeft;
    private boolean spunUp = false;
    private boolean isDriving = false;
    private boolean isGoingFar = false;
    private double driveDone = 0;
    private boolean cutShort = false;
    private Place drivingFrom = Place.START;
    private Place drivingTo = Place.START;
    private HiveState lastView = HiveState.UNKNOWN;
    private double viewStarted = 0;
    private HiveState trackerSays = HiveState.UNKNOWN;

    public MatchSimulator(Setup setup) {
        this.setup = setup;
        random = new Random(setup.seed);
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

    // ----- Robot -----

    private void collect(Decision decision) {
        Source source = decision.source;
        if (!drive(source.from)) return;

        // Without a counter the intake can't stop at 4, so it takes everything there.
        int there = setup.trueBalls.get(source);
        int got = setup.countsBalls ? Math.min(decision.ballsToPickUp, there) : there;
        double seconds = setup.times.pickupSeconds(source) * setup.pickupTimeFactor;

        if (source.isFlower()) {
            if (!pause(seconds)) return;
        } else {
            if (!driveFor(source.to, seconds)) return;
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
            if (!pause(AutoConstants.EST_FIRST_SPIN_UP_SECONDS)) return;
            spunUp = true;
        }
        if (!pause(setup.times.readyToShootSeconds)) return;

        for (int i = 0; i < decision.ballsToShoot; i++) {
            // Plans change: it tipped, or it's moving. Stop and ask the planner again.
            if (world.getBlueViewRaisedCell() != target) return;
            if (world.getHiveState() == HiveState.SWINGING) return;

            if (held > 0) fireOne(target);
            else if (setup.countsBalls) return;
            world.shotFired();
            if (!pause(setup.times.secondsPerBall)) return;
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
        ballsInAir.add(new double[]{time + BALL_FLIGHT_SECONDS, target == HiveCell.FAR ? 1 : 0});
    }

    private void park() {
        double seconds = setup.times.driveSeconds(x, y, Place.PARK) * setup.driveTimeFactor;
        driveFor(Place.PARK, seconds, false);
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
        while (time - start < seconds) {
            step();
            isDriving = true;
            isGoingFar = to.blueY > fromY;
            drivingTo = to;
            double part = Math.min(1, (time - start) / seconds);
            driveDone = part;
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
        boolean besideHive = y > BESIDE_HIVE_MIN_Y && y < BESIDE_HIVE_MAX_Y;
        boolean seesFarUp;
        boolean seesAudienceUp;

        if (setup.camera == Camera.TURRET) {
            seesFarUp = besideHive || y >= BESIDE_HIVE_MAX_Y;
            seesAudienceUp = besideHive || y <= BESIDE_HIVE_MIN_Y;
        } else {
            boolean atShootAudience = Math.hypot(x - Place.SHOOT_AUDIENCE.blueX, y - Place.SHOOT_AUDIENCE.blueY)
                    < AutoConstants.AT_PLACE_INCHES;
            boolean atShootFar = Math.hypot(x - Place.SHOOT_FAR.blueX, y - Place.SHOOT_FAR.blueY)
                    < AutoConstants.AT_PLACE_INCHES;
            boolean looking = setup.camera == Camera.FRONT_LOOKING && isDriving
                    && driveDone > 1.0 / 3 && driveDone < 2.0 / 3
                    && !(isGoingFar && setup.missesLookGoingFar);
            seesFarUp = (looking && Looks.sees(drivingFrom, drivingTo, HiveCell.FAR))
                    || (setup.camera != Camera.NONE && atShootFar);
            seesAudienceUp = (looking && Looks.sees(drivingFrom, drivingTo, HiveCell.AUDIENCE))
                    || (setup.camera == Camera.FRONT_LOOKING && atShootAudience);
        }

        // Halfway through a swing the tags change from facing one side to facing the other.
        HiveCell leaning = raised;
        if (isSwinging() && time >= swingStart + setup.swingSeconds / 2) leaning = raised.opposite();

        if (leaning == HiveCell.FAR ? !seesFarUp : !seesAudienceUp) return HiveState.UNKNOWN;
        if (isSwinging()) return HiveState.SWINGING;

        HiveCell real = setup.blueAlliance ? raised : raised.opposite();
        return real == HiveCell.FAR ? HiveState.FAR_UP : HiveState.AUDIENCE_UP;
    }
}
