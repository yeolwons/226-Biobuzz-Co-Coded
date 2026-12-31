package org.firstinspires.ftc.teamcode.auto.plan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.plan.MatchSimulator.Camera;
import org.firstinspires.ftc.teamcode.auto.plan.MatchSimulator.Result;
import org.firstinspires.ftc.teamcode.auto.plan.MatchSimulator.Setup;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Plays whole matches. Every match must end parked, with nobody frozen and no rules broken.
 * The tip counts are ESTIMATES. report() writes them to TeamCode/build/reports/auto-simulation.txt.
 */
public class MatchSimulatorTest {
    private static final int RANDOM_MATCHES = 1000;
    private static final Map<Route, PathSet> PATHS = new EnumMap<>(Route.class);

    static {
        for (Route route : Route.values()) PATHS.put(route, PathSet.forRoute(route, true, Field.OURS));
    }

    /** Change this to change a setup in one line. */
    private interface Change {
        void apply(Setup setup);
    }

    private static Setup planned() {
        Setup setup = new Setup();
        for (PathSet paths : PATHS.values()) paths.giveTimesTo(setup.times);
        return setup;
    }

    private static Result play(Change... changes) {
        Setup setup = planned();
        for (Change change : changes) change.apply(setup);
        return playSafely(setup);
    }

    private static Result playSafely(Setup setup) {
        Result result = new MatchSimulator(setup).run();
        assertTrue("must finish parked, but parked at " + result.parkedAtSeconds + "\n" + result.log,
                result.parked || setup.settings.tipBeatsPark);
        if (setup.countsBalls) { // without counting, nothing can stop the intake at 4
            assertTrue("G407: never more than 4", result.mostBallsHeld <= AutoConstants.MAX_BALLS_HELD);
        }
        assertEquals("never shoot while we can see it moving", 0, result.shotsWhileSwingSeen);
        for (Place[] drive : result.drives) {
            Place to = drive[1].approach() == null ? drive[1] : drive[1].approach();
            boolean samePlace = drive[0].blueX == to.blueX && drive[0].blueY == to.blueY;
            assertTrue("no path from " + drive[0] + " to " + to,
                    samePlace || PATHS.get(setup.settings.route).get(drive[0], to) != null);
        }
        return result;
    }

    private static Map<String, Result> scenarios(Route route) {
        Change on = s -> s.settings.route = route;
        Map<String, Result> all = new LinkedHashMap<>();
        all.put("Perfect run", play(on));
        all.put("1 miss (first shot)", play(on, s -> s.missedShots.add(1)));
        all.put("1 miss (6th shot)", play(on, s -> s.missedShots.add(6)));
        all.put("3 misses", play(on, s -> s.missedShots.addAll(Arrays.asList(2, 6, 10))));
        all.put("Tips one ball early", play(on, s -> s.trueTipLoad = AutoConstants.TIP_LOAD - 1));
        all.put("Tips one ball late", play(on, s -> s.trueTipLoad = AutoConstants.TIP_LOAD + 1));
        all.put("No Limelight", play(on, s -> s.camera = Camera.NONE));
        all.put("No Limelight, 1 miss (6th shot)", play(on, s -> s.camera = Camera.NONE, s -> s.missedShots.add(6)));
        all.put("Empty audience FLOWER", play(on, s -> s.trueBalls.put(Source.FLOWER_AUDIENCE, 0)));
        all.put("No partner balls", play(on, s -> s.trueBalls.put(Source.PARTNER, 0)));
        all.put("5 s delay", play(on, s -> s.startDelaySeconds = 5));
        all.put("Pickups 50% slower", play(on, s -> s.pickupTimeFactor = 1.5));
        all.put("HIVE swings 2 s late", play(on, s -> s.tipDelaySeconds = 2));
        all.put("Everything empty but preloads", play(on, s -> {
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
            // Matches don't affect each other, so play them side by side. The order stays the same.
            List<Result> results = IntStream.range(0, RANDOM_MATCHES).parallel()
                    .mapToObj(i -> playSafely(randomMatch(i, accuracy, changes))).collect(Collectors.toList());
            for (Result result : results) {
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
        for (Route route : Route.values()) scenariosEndSafely(scenarios(route)); // playSafely() does the checks
    }

    private static void scenariosEndSafely(Map<String, Result> results) {
        assertTrue(results.get("Perfect run").tips >= 2);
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
            setup.settings.route = i % 2 == 0 ? Route.FAST : Route.BACKUP;
            setup.settings.shootFromCorners = random.nextBoolean();
            setup.settings.sourceOrder = orders.get(i % 24);
            setup.settings.partnerMode = PartnerMode.values()[random.nextInt(3)];
            setup.settings.saveExtraBalls = random.nextInt(4) == 0;
            setup.settings.partnerShotsDoneSeconds = 3 + random.nextInt(7);
            setup.startDelaySeconds = random.nextInt(10);
            setup.camera = Camera.values()[random.nextInt(2)];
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

            for (Route route : Route.values()) {
                out.println("SCENARIOS, " + route + " route (tips, parked at)");
                for (Map.Entry<String, Result> entry : scenarios(route).entrySet()) {
                    out.printf(Locale.US, "  %-34s %d tips  %.1f s%n",
                            entry.getKey(), entry.getValue().tips, entry.getValue().parkedAtSeconds);
                }
                out.println();
            }

            out.println("PERFECT RUN, FAST route, 1 s pickups and 1 s feeds");
            for (String line : play(MatchSimulatorTest::oneSecond).log) out.println("  " + line);

            out.println("\n1,000 RANDOM MATCHES EACH: old and new route");
            for (boolean quick : new boolean[]{false, true}) {
                for (double accuracy : new double[]{0.8, 0.9, 0.95, 1}) {
                    for (Route route : new Route[]{Route.BACKUP, Route.FAST}) {
                        Change setup = s -> {
                            s.settings.route = route;
                            if (quick) oneSecond(s);
                        };
                        row(out, (quick ? "1 s waits, " : "today's waits, ") + percent(accuracy) + ", " + route
                                + ", perfect=" + play(setup).tips, Summary.of(accuracy, setup));
                    }
                }
            }

            out.println("\nCHOICES, FAST route, 90% accurate, 1 s waits");
            row(out, "Plan as it is", Summary.of(0.9, MatchSimulatorTest::oneSecond));
            row(out, "A tip beats PARK", Summary.of(0.9, MatchSimulatorTest::oneSecond, s -> s.settings.tipBeatsPark = true));
            row(out, "Better spots than the corners", Summary.of(0.9, MatchSimulatorTest::oneSecond, s -> s.settings.shootFromCorners = false));
            row(out, "Save extra balls (fire 3, save 1)", Summary.of(0.9, MatchSimulatorTest::oneSecond, s -> s.settings.saveExtraBalls = true));
            row(out, "No Limelight", Summary.of(0.9, MatchSimulatorTest::oneSecond, s -> s.camera = Camera.NONE));
            row(out, "No ball counting", Summary.of(0.9, MatchSimulatorTest::oneSecond, s -> s.countsBalls = false));
            row(out, "Flower arm takes 1.0 s, not 0.5", Summary.of(0.9, MatchSimulatorTest::oneSecond, s -> s.times.armSeconds = 1));
            row(out, "Partner leaves nothing", Summary.of(0.9, MatchSimulatorTest::oneSecond, s -> s.trueBalls.put(Source.PARTNER, 0)));
            row(out, "Partner shoots 4 from 6 s", Summary.of(0.9, MatchSimulatorTest::oneSecond, s -> {
                s.settings.partnerMode = PartnerMode.SHOOTS;
                s.partnerFirstShotSeconds = 6;
                s.settings.partnerShotsDoneSeconds = 8;
            }));

            whatRaisesTheChanceOfThree(out);
        }
        assertTrue(file.length() > 0);
    }

    private static void oneSecond(Setup setup) {
        setup.times.flowerPickupSeconds = 1;
        setup.times.secondsPerBall = 0.25;
    }

    /** Each improvement alone, all of them, and the best sets of three. */
    private static void whatRaisesTheChanceOfThree(PrintWriter out) {
        Map<String, Change> improvements = new LinkedHashMap<>();
        improvements.put("FLOWER pickup 2.0 to 1.0 s", s -> s.times.flowerPickupSeconds = 1);
        improvements.put("Feed 4 balls 1.5 to 1.0 s", s -> s.times.secondsPerBall = 0.25);
        improvements.put("Drive 20% quicker", s -> s.times.drivingFactor = 0.8);
        improvements.put("Settle and aim 0.5 to 0.2 s", s -> s.times.readyToShootSeconds = 0.2);
        improvements.put("First spin-up 1.5 to 0.5 s", s -> s.firstSpinUpSeconds = 0.5);
        improvements.put("A tip beats PARK", s -> s.settings.tipBeatsPark = true);
        improvements.put("Accuracy 90 to 95%", s -> s.shotAccuracy = 0.95);
        improvements.put("Flower arm 0.5 to 0.2 s", s -> s.times.armSeconds = 0.2);
        improvements.put("Shoot while driving (best case)", s -> s.times.shootsWhileDriving = true);

        Change[] all = improvements.values().toArray(new Change[0]);
        out.println("\nWHAT RAISES THE CHANCE OF 3 TIPS, FAST route, from 90% accuracy and today's waits");
        row(out, "Today", Summary.of(0.9));
        for (Map.Entry<String, Change> entry : improvements.entrySet()) {
            row(out, "Only: " + entry.getKey(), Summary.of(0.9, entry.getValue()));
        }
        row(out, "All of them", Summary.of(0.9, all));

        // Every set of three, best first
        List<String> names = new ArrayList<>(improvements.keySet());
        List<Object[]> threes = new ArrayList<>();
        for (int a = 0; a < names.size(); a++) {
            for (int b = a + 1; b < names.size(); b++) {
                for (int c = b + 1; c < names.size(); c++) {
                    threes.add(new Object[]{names.get(a) + " + " + names.get(b) + " + " + names.get(c), Summary.of(0.9,
                            improvements.get(names.get(a)), improvements.get(names.get(b)), improvements.get(names.get(c)))});
                }
            }
        }
        threes.sort((x, y) -> {
            Summary first = (Summary) x[1];
            Summary second = (Summary) y[1];
            int byThreeTips = second.matchesWithTips[3] - first.matchesWithTips[3];
            return byThreeTips != 0 ? byThreeTips : Double.compare(second.averageTips, first.averageTips);
        });
        out.println("  The best sets of three:");
        for (Object[] three : threes.subList(0, 4)) out.println("    " + three[0] + "\n      " + three[1]);
        out.println("  The best sets of three without shooting while driving:");
        threes.stream().filter(three -> !three[0].toString().contains("Shoot while driving")).limit(4)
                .forEach(three -> out.println("    " + three[0] + "\n      " + three[1]));

        row(out, "All, and 100% accurate", Summary.of(1, s -> {
            for (Change change : all) change.apply(s);
            s.shotAccuracy = 1;
        }));
    }

    private static void row(PrintWriter out, String name, Summary summary) {
        out.printf(Locale.US, "  %-46s %s%n", name, summary);
    }

    private static String percent(double part) {
        return Math.round(part * 100) + "%";
    }
}
