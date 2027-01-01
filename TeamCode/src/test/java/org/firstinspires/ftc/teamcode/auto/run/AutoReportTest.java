package org.firstinspires.ftc.teamcode.auto.run;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.plan.PartnerMode;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.firstinspires.ftc.teamcode.auto.plan.Source;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Plays our three autos, with the settings they use on the robot, through the scenarios in our brief and
 * 1,000 random matches each. Writes TeamCode/build/reports/autos.txt. All results are ESTIMATES.
 *
 * Every match also checks the rules in Match.run().
 */
public class AutoReportTest {
    private static final int RANDOM_MATCHES = 1000;

    private static Map<String, Consumer<Match>> scenarios() {
        Map<String, Consumer<Match>> all = new LinkedHashMap<>();
        all.put("Perfect run", m -> { });
        all.put("1 miss (first shot)", m -> m.robot.missedShots.add(1));
        all.put("1 miss (6th shot)", m -> m.robot.missedShots.add(6));
        all.put("3 misses", m -> m.robot.missedShots.addAll(Arrays.asList(2, 6, 10)));
        all.put("Tips one ball early", m -> m.robot.tipLoad = AutoConstants.TIP_LOAD - 1);
        all.put("Tips one ball late", m -> m.robot.tipLoad = AutoConstants.TIP_LOAD + 1);
        all.put("No Limelight", m -> m.robot.cameraWorks = false);
        all.put("Camera reads 8 in too low", m -> m.robot.tagHeightErrorInches = -8);
        all.put("Empty audience FLOWER", m -> m.robot.balls.put(Source.FLOWER_AUDIENCE, 0));
        all.put("No partner balls", m -> m.robot.balls.put(Source.PARTNER, 0));
        all.put("5 s delay", m -> {
            m.robot.blockedFrom = 3; // something holds the robot right after the first shots
            m.robot.blockedUntil = 8;
        });
        all.put("Pickups 50% slower than we wait", m -> m.pickupPart = 1.5);
        all.put("HIVE swings 2 s late", m -> m.robot.tipDelaySeconds = 2);
        all.put("Slow robot (25%)", m -> m.robot.slower = 1.25);
        all.put("Shooter doesn't work", m -> m.robot.shooterWorks = false);
        return all;
    }

    private static Match match(AutoKind kind, boolean oneSecondWaits, long seed, boolean blue) {
        Match match = new Match(blue, Route.FAST, seed).kind(kind);
        return oneSecondWaits ? match.oneSecondWaits() : match;
    }

    /** Random timing, tip weight, pickups and missing balls. The same number gives the same match. */
    static Match randomMatch(AutoKind kind, boolean oneSecondWaits, double accuracy, int number) {
        Random random = new Random(5000 + number);
        Match match = match(kind, oneSecondWaits, number, random.nextBoolean());
        match.robot.accuracy = accuracy;
        match.robot.slower = 0.95 + 0.3 * random.nextDouble();
        double field = random.nextDouble();
        match.robot.tipLoad = AutoConstants.TIP_LOAD + (field < 0.15 ? -1 : field < 0.85 ? 0 : 1);
        match.robot.tipDelaySeconds = 0.2 + 0.8 * random.nextDouble();
        match.robot.swingSeconds = 0.7 + 0.8 * random.nextDouble();
        match.pickupPart = 0.7 + 0.35 * random.nextDouble();
        for (Source source : Source.values()) {
            if (random.nextDouble() < 0.15) match.robot.balls.put(source, 2 + random.nextInt(2));
        }
        return match;
    }

    /** What we want to know about one match. Keeps no reference to it, to save memory. */
    private static class Score {
        final int tips;
        final boolean parked;
        final int points;

        Score(Match match) {
            tips = match.robot.tips;
            parked = match.parked();
            points = match.points();
        }
    }

    private static String randomMatches(int matches, AutoKind kind, boolean oneSecondWaits, double accuracy,
                                        Consumer<Match> change) {
        List<Score> scores = IntStream.range(0, matches).parallel().mapToObj(i -> {
            Match match = randomMatch(kind, oneSecondWaits, accuracy, i);
            change.accept(match);
            return new Score(match.run());
        }).collect(Collectors.toList());

        StringBuilder text = new StringBuilder();
        for (int tips = 0; tips <= 3; tips++) {
            int wanted = tips;
            text.append(String.format(Locale.US, "%d: %5.1f%%  ", tips, percent(scores, s -> s.tips == wanted)));
        }
        double tips = scores.stream().mapToInt(s -> s.tips).average().orElse(0);
        double points = scores.stream().mapToInt(s -> s.points).average().orElse(0);
        return text + String.format(Locale.US, "| avg %.2f tips, %.1f points, parked %.1f%%", tips, points,
                percent(scores, s -> s.parked));
    }

    private static double percent(List<Score> scores, java.util.function.Predicate<Score> what) {
        return 100.0 * scores.stream().filter(what).count() / scores.size();
    }

    @Test
    public void everyAutoSurvivesEveryScenario() {
        for (AutoKind kind : AutoKind.values()) {
            for (boolean quick : new boolean[]{false, true}) {
                for (Map.Entry<String, Consumer<Match>> scenario : scenarios().entrySet()) {
                    Match match = match(kind, quick, 1, true);
                    scenario.getValue().accept(match);
                    match.run();
                    String what = kind + ", " + scenario.getKey() + "\n" + match;
                    assertTrue(what, match.parked());
                    boolean canTip = !scenario.getKey().startsWith("Shooter");
                    assertTrue(what, !canTip || match.robot.tips >= 1);
                }
            }
        }
    }

    @Test
    public void everyAutoReachesItsTipsInAPerfectRun() {
        assertEquals(1, match(AutoKind.ONE_TIP, false, 1, true).run().robot.tips);
        assertEquals(2, match(AutoKind.TWO_TIPS, false, 1, true).run().robot.tips);
        assertEquals("today's waits only leave time for 2", 2, match(AutoKind.ADAPTIVE, false, 1, true).run().robot.tips);
        assertEquals(3, match(AutoKind.ADAPTIVE, true, 1, true).run().robot.tips);
    }

    /** Found in the Phase 6 review: a good tip looked like a miss, and we drove past the tipping HIVE. */
    @Test
    public void neverFixesAMissThatDidntHappen() {
        for (AutoKind kind : AutoKind.values()) {
            for (boolean quick : new boolean[]{false, true}) {
                for (int i = 0; i < 100; i++) {
                    Match match = randomMatch(kind, quick, 1, i);
                    match.robot.tipLoad = AutoConstants.TIP_LOAD;
                    for (Source source : Source.values()) match.robot.balls.put(source, Source.STARTING_POLLEN);
                    match.pickupPart = 1;
                    match.run();
                    String what = kind + ", match " + i + "\n" + match;
                    assertFalse(what, match.logHas("fix a miss"));
                    assertTrue(what, match.robot.tips < kind.mostTips || match.robot.held == 0);
                }
            }
        }
    }

    /** Blocked at any moment, for a short or a long time. Long enough before the end, it must still park. */
    @Test
    public void parksWhereverSomethingBlocksUs() {
        List<String> lost = IntStream.range(0, 3 * 2 * 3 * 150).parallel().mapToObj(i -> {
            Match match = match(AutoKind.values()[i % 3], i / 3 % 2 == 0, 1, i % 4 < 2);
            match.robot.blockedFrom = 2 + (i / 18) * 0.13;
            match.robot.blockedUntil = match.robot.blockedFrom + new double[]{1.3, 2, 4}[i / 6 % 3];
            if (i % 5 == 0) match.robot.tipLoad = AutoConstants.TIP_LOAD + 2; // other paths than usual
            match.run();
            boolean couldPark = match.robot.blockedUntil < 24;
            boolean good = (match.parked() || !couldPark) && match.log.size() < 60;
            return good ? null : "blocked from " + match.robot.blockedFrom + "\n" + match;
        }).filter(java.util.Objects::nonNull).collect(Collectors.toList());
        assertTrue(lost.size() + " lost, first: " + (lost.isEmpty() ? "" : lost.get(0)), lost.isEmpty());
    }

    @Test
    public void redAndBlueDoTheSame() {
        for (AutoKind kind : AutoKind.values()) {
            Match blue = match(kind, true, 3, true);
            Match red = match(kind, true, 3, false);
            blue.robot.accuracy = red.robot.accuracy = 0.85;
            assertEquals(blue.run().log, red.run().log);
        }
    }

    @Test
    public void report() throws IOException {
        File file = new File("build/reports/autos.txt");
        file.getParentFile().mkdirs();
        try (PrintWriter out = new PrintWriter(file)) {
            out.println("ESTIMATES, with the real executor and a pretend robot. FAST start.\n");
            for (boolean quick : new boolean[]{false, true}) {
                String waits = quick ? "1 s FLOWER pickups and 1 s feeds" : "today's waits";
                out.println("SCENARIOS, " + waits + ": tips, and when it parked");
                out.printf("  %-34s %-16s %-16s %-16s%n", "", "One Tip", "Two Tip", "Adaptive");
                for (Map.Entry<String, Consumer<Match>> scenario : scenarios().entrySet()) {
                    out.printf("  %-34s", scenario.getKey());
                    for (AutoKind kind : AutoKind.values()) {
                        Match match = match(kind, quick, 1, true);
                        scenario.getValue().accept(match);
                        match.run();
                        String parked = match.log.get(match.log.size() - 1).trim().split(" ")[0];
                        out.printf(" %-16s", match.robot.tips + " tips, " + parked + " s");
                    }
                    out.println();
                }
                out.println("\n1,000 RANDOM MATCHES EACH, " + waits + ": how many got 0, 1, 2 and 3 tips");
                for (AutoKind kind : AutoKind.values()) {
                    for (double accuracy : new double[]{0.7, 0.8, 0.9, 0.95, 1}) {
                        out.printf(Locale.US, "  %-9s %3.0f%% go in  %s%n", kind, accuracy * 100,
                                randomMatches(RANDOM_MATCHES, kind, quick, accuracy, m -> { }));
                    }
                }
                out.println("  400 matches each at 90%, if something is different:");
                for (AutoKind kind : new AutoKind[]{AutoKind.TWO_TIPS, AutoKind.ADAPTIVE}) {
                    other(out, kind, quick, "no Limelight", m -> m.robot.cameraWorks = false);
                    other(out, kind, quick, "partner leaves nothing", m -> m.robot.balls.put(Source.PARTNER, 0));
                    other(out, kind, quick, "same, chosen in the menu", m -> {
                        m.settings.partnerMode = PartnerMode.NOTHING;
                        m.robot.balls.put(Source.PARTNER, 0);
                    });
                    other(out, kind, quick, "partner shoots 4 from 6 s", m -> {
                        m.settings.partnerMode = PartnerMode.SHOOTS;
                        m.robot.balls.put(Source.PARTNER, 0);
                        m.robot.partnerShots = 4;
                    });
                    other(out, kind, quick, "held for 5 s at 3 s", m -> {
                        m.robot.blockedFrom = 3;
                        m.robot.blockedUntil = 8;
                    });
                    other(out, kind, quick, "a tip beats PARK", m -> m.settings.tipBeatsPark = true);
                    other(out, kind, quick, "corners only 70% go in", m -> m.robot.cornerAccuracy = 0.7);
                    other(out, kind, quick, "the other shooting spots", m -> m.settings.shootFromCorners ^= true);
                }
                out.println();
            }
        }
        assertTrue(file.length() > 0);
    }

    private static void other(PrintWriter out, AutoKind kind, boolean quick, String name, Consumer<Match> change) {
        out.printf("  %-9s %-27s %s%n", kind, name, randomMatches(400, kind, quick, 0.9, change));
    }
}
