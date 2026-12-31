package org.firstinspires.ftc.teamcode.auto.plan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.path.PathLibrary;
import org.firstinspires.ftc.teamcode.auto.plan.MatchSimulator.Camera;
import org.firstinspires.ftc.teamcode.auto.plan.MatchSimulator.Result;
import org.firstinspires.ftc.teamcode.auto.plan.MatchSimulator.Setup;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Plays whole matches. Every match must end parked, with nobody frozen and no rules broken.
 * The tip counts are ESTIMATES. report() writes them to TeamCode/build/reports/auto-simulation.txt.
 */
public class MatchSimulatorTest {
    private static final int RANDOM_MATCHES = 1000;
    private static final PathLibrary PATHS = new PathLibrary(true, Field.OURS);

    /** Change this to change a setup in one line. */
    private interface Change {
        void apply(Setup setup);
    }

    private static Setup planned() {
        Setup setup = new Setup();
        setup.camera = Camera.FRONT_LOOKING;
        PATHS.giveTimesTo(setup.times);
        return setup;
    }

    private static Result play(Change... changes) {
        Setup setup = planned();
        for (Change change : changes) change.apply(setup);
        return playSafely(setup);
    }

    private static Result playSafely(Setup setup) {
        Result result = new MatchSimulator(setup).run();
        assertTrue("must finish parked, but parked at " + result.parkedAtSeconds + "\n" + result.log, result.parked);
        if (setup.countsBalls) { // without counting, nothing can stop the intake at 4
            assertTrue("G407: never more than 4", result.mostBallsHeld <= AutoConstants.MAX_BALLS_HELD);
        }
        assertEquals("never shoot while we can see it moving", 0, result.shotsWhileSwingSeen);
        for (Place[] drive : result.drives) {
            Place to = drive[1].approach() == null ? drive[1] : drive[1].approach();
            boolean samePlace = drive[0].blueX == to.blueX && drive[0].blueY == to.blueY;
            assertTrue("no path from " + drive[0] + " to " + to, samePlace || PATHS.get(drive[0], to) != null);
        }
        return result;
    }

    private static Map<String, Result> scenarios() {
        Map<String, Result> all = new LinkedHashMap<>();
        all.put("Perfect run", play());
        all.put("1 miss (first shot)", play(s -> s.missedShots.add(1)));
        all.put("1 miss (6th shot)", play(s -> s.missedShots.add(6)));
        all.put("3 misses", play(s -> s.missedShots.addAll(Arrays.asList(2, 6, 10))));
        all.put("Tips one ball early", play(s -> s.trueTipLoad = AutoConstants.TIP_LOAD - 1));
        all.put("Tips one ball late", play(s -> s.trueTipLoad = AutoConstants.TIP_LOAD + 1));
        all.put("No Limelight", play(s -> s.camera = Camera.NONE));
        all.put("No Limelight, 1 miss (6th shot)", play(s -> s.camera = Camera.NONE, s -> s.missedShots.add(6)));
        all.put("Empty audience FLOWER", play(s -> s.trueBalls.put(Source.FLOWER_AUDIENCE, 0)));
        all.put("No partner balls", play(s -> s.trueBalls.put(Source.PARTNER, 0)));
        all.put("5 s delay", play(s -> s.startDelaySeconds = 5));
        all.put("Pickups 50% slower", play(s -> s.pickupTimeFactor = 1.5));
        all.put("HIVE swings 2 s late", play(s -> s.tipDelaySeconds = 2));
        all.put("Everything empty but preloads", play(s -> {
            for (Source source : Source.values()) s.trueBalls.put(source, 0);
        }));
        return all;
    }

    /** A match with random timing, tip weight and missing balls. The same number gives the same match. */
    private static Setup randomMatch(int number, double accuracy, Change... changes) {
        Random random = new Random(1000 + number);
        Setup setup = planned();
        setup.seed = number;
        setup.shotAccuracy = accuracy;
        setup.driveTimeFactor = 0.95 + 0.3 * random.nextDouble();
        setup.pickupTimeFactor = 0.9 + 0.6 * random.nextDouble();
        setup.tipDelaySeconds = 0.2 + 0.8 * random.nextDouble();
        setup.swingSeconds = 0.7 + 0.8 * random.nextDouble();

        double field = random.nextDouble();
        setup.trueTipLoad = AutoConstants.TIP_LOAD + (field < 0.15 ? -1 : field < 0.85 ? 0 : 1);
        for (Source source : Source.values()) {
            if (random.nextDouble() < 0.15) setup.trueBalls.put(source, 2 + random.nextInt(2));
        }
        for (Change change : changes) change.apply(setup);
        return setup;
    }

    private static class Summary {
        final int[] matchesWithTips = new int[5];
        double averageTips;
        double averagePoints;
        double averageShotsAtLoweredCell;
        int matchesHoldingTooMany;

        static Summary of(double accuracy, Change... changes) {
            Summary summary = new Summary();
            for (int i = 0; i < RANDOM_MATCHES; i++) {
                Result result = playSafely(randomMatch(i, accuracy, changes));
                summary.matchesWithTips[Math.min(4, result.tips)]++;
                if (result.mostBallsHeld > AutoConstants.MAX_BALLS_HELD) summary.matchesHoldingTooMany++;
                summary.averageTips += (double) result.tips / RANDOM_MATCHES;
                summary.averagePoints += (double) result.points() / RANDOM_MATCHES;
                summary.averageShotsAtLoweredCell += (double) result.shotsAtLoweredCell / RANDOM_MATCHES;
            }
            return summary;
        }

        @Override
        public String toString() {
            StringBuilder text = new StringBuilder(String.format(Locale.US, "avg %.2f |", averageTips));
            for (int tips = 0; tips <= 3; tips++) {
                text.append(String.format(Locale.US, " %d: %4.1f%%", tips, 100.0 * matchesWithTips[tips] / RANDOM_MATCHES));
            }
            return text + String.format(Locale.US, " | %.1f points | %.1f shots at the lowered CELL | %.0f%% held over 4",
                    averagePoints, averageShotsAtLoweredCell, 100.0 * matchesHoldingTooMany / RANDOM_MATCHES);
        }
    }

    @Test
    public void everyScenarioEndsSafely() {
        Map<String, Result> results = scenarios(); // playSafely() does the checks
        assertEquals(2, results.get("Perfect run").tips);
        assertEquals("the 4th preload covers a miss", 2, results.get("1 miss (first shot)").tips);
        assertTrue(results.get("No Limelight").tips >= 1);
        assertEquals(1, results.get("Everything empty but preloads").tips);
    }

    @Test
    public void redAndBlueMakeTheSameDecisions() {
        assertEquals(play().log, play(s -> s.blueAlliance = false).log);

        for (int i = 0; i < 100; i++) {
            Setup red = randomMatch(i, 0.8, s -> s.blueAlliance = false);
            assertEquals(playSafely(randomMatch(i, 0.8)).log, playSafely(red).log);
        }
    }

    @Test
    public void oneTipTargetParksEarly() {
        Result result = play(s -> s.settings.targetTips = 1);
        assertEquals(1, result.tips);
        assertTrue(result.parkedAtSeconds < 15);
    }

    @Test
    public void badLuckStillEndsSafely() {
        for (int i = 0; i < RANDOM_MATCHES; i++) {
            for (Camera camera : Camera.values()) {
                playSafely(randomMatch(i, 0.3, s -> s.camera = camera, s -> s.countsBalls = false));
            }
        }
    }

    /** Every source order, late starts, every partner mode. playSafely() checks each drive has a path. */
    @Test
    public void everyDriveHasAPathWhateverWeChoose() {
        List<Source[]> orders = new ArrayList<>();
        addOrders(orders, Source.values().clone(), 0);
        assertEquals(24, orders.size());

        for (int i = 0; i < 4800; i++) {
            Random random = new Random(i);
            Setup setup = randomMatch(i, 0.3 + 0.7 * random.nextDouble());
            setup.settings.sourceOrder = orders.get(i % 24);
            setup.settings.partnerMode = PartnerMode.values()[random.nextInt(3)];
            setup.settings.saveExtraBalls = random.nextInt(4) == 0;
            setup.settings.partnerShotsDoneSeconds = 3 + random.nextInt(7);
            setup.startDelaySeconds = random.nextInt(10);
            setup.camera = Camera.values()[random.nextInt(4)];
            playSafely(setup);
        }
    }

    private static void addOrders(List<Source[]> orders, Source[] sources, int from) {
        if (from == sources.length) {
            orders.add(sources.clone());
            return;
        }
        for (int i = from; i < sources.length; i++) {
            Source swap = sources[from];
            sources[from] = sources[i];
            sources[i] = swap;
            addOrders(orders, sources, from + 1);
            sources[i] = sources[from];
            sources[from] = swap;
        }
    }

    @Test
    public void report() throws IOException {
        File file = new File("build/reports/auto-simulation.txt");
        file.getParentFile().mkdirs();

        try (PrintWriter out = new PrintWriter(file)) {
            out.println("ESTIMATES. Every time in here is a guess until the robot is timed.\n");

            out.println("SCENARIOS (tips, parked at)");
            for (Map.Entry<String, Result> entry : scenarios().entrySet()) {
                out.printf(Locale.US, "  %-34s %d tips  %.1f s%n",
                        entry.getKey(), entry.getValue().tips, entry.getValue().parkedAtSeconds);
            }

            out.println("\nPERFECT RUN, STEP BY STEP");
            for (String line : play().log) out.println("  " + line);

            out.println("\n1,000 RANDOM MATCHES EACH: camera");
            for (double accuracy : new double[]{1, 0.9, 0.8, 0.7}) {
                for (Camera camera : Camera.values()) {
                    row(out, percent(accuracy) + " accurate, " + camera, Summary.of(accuracy, s -> s.camera = camera));
                }
                row(out, percent(accuracy) + " accurate, FRONT_LOOKING*",
                        Summary.of(accuracy, s -> s.missesLookGoingFar = true));
            }
            out.println("  * the look on the way back from the audience FLOWER fails");

            out.println("\n1,000 RANDOM MATCHES EACH: choices, 90% accurate, FRONT_LOOKING");
            row(out, "Plan as it is", Summary.of(0.9));
            row(out, "Save extra balls (fire 3, save 1)", Summary.of(0.9, s -> s.settings.saveExtraBalls = true));
            row(out, "Only shoot when holding 4", Summary.of(0.9, s -> s.settings.shootWhenHolding = 4));
            row(out, "No ball counting", Summary.of(0.9, s -> s.countsBalls = false));
            row(out, "Partner balls before side FLOWER", Summary.of(0.9, s -> s.settings.sourceOrder = new Source[]{
                    Source.GARDEN, Source.FLOWER_AUDIENCE, Source.PARTNER, Source.FLOWER_SIDE}));
            row(out, "Partner does nothing", Summary.of(0.9, s -> s.settings.partnerMode = PartnerMode.NOTHING));
            for (Camera camera : new Camera[]{Camera.FRONT_LOOKING, Camera.TURRET}) {
                for (double seconds : new double[]{3, 6, 9}) {
                    Change shoots = s -> {
                        s.camera = camera;
                        s.settings.partnerMode = PartnerMode.SHOOTS;
                        s.partnerFirstShotSeconds = seconds;
                        s.settings.partnerShotsDoneSeconds = seconds + 2;
                    };
                    row(out, "Partner at " + (int) seconds + " s, " + camera
                            + ", perfect=" + play(shoots).tips, Summary.of(0.9, shoots));
                }
            }

            out.println("\nWHAT 3 TIPS WOULD TAKE: perfect run, then 1,000 random at 90%");
            speed(out, "Times as estimated now", s -> { });
            speed(out, "FLOWER pickup 1.0 s (was 2.0)", s -> s.times.flowerPickupSeconds = 1);
            speed(out, "Feed 4 balls in 1.0 s (was 1.5)", s -> s.times.secondsPerBall = 0.25);
            speed(out, "Drive 20% quicker", MatchSimulatorTest::driveFaster);
            speed(out, "20% quicker + FLOWER 1.0 s", s -> {
                driveFaster(s);
                s.times.flowerPickupSeconds = 1;
            });
            speed(out, "All three", s -> {
                driveFaster(s);
                s.times.flowerPickupSeconds = 1;
                s.times.secondsPerBall = 0.25;
            });
        }
        assertTrue(file.length() > 0);
    }

    private static void driveFaster(Setup setup) {
        setup.times.drivingFactor = 0.8;
    }

    private static void row(PrintWriter out, String name, Summary summary) {
        out.printf(Locale.US, "  %-36s %s%n", name, summary);
    }

    private static void speed(PrintWriter out, String name, Change change) {
        Result perfect = play(change);
        out.printf(Locale.US, "  %-36s perfect %d tips, parked %.1f s | %s%n",
                name, perfect.tips, perfect.parkedAtSeconds, Summary.of(0.9, change));
    }

    private static String percent(double part) {
        return Math.round(part * 100) + "%";
    }
}
