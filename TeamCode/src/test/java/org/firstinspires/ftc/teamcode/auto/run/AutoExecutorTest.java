package org.firstinspires.ftc.teamcode.auto.run;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.plan.Decision;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.PlannerSettings;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.firstinspires.ftc.teamcode.auto.plan.Source;
import org.firstinspires.ftc.teamcode.auto.plan.TravelTimes;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Runs the real executor, planner and HIVE tracker against a pretend robot. Every test also checks
 * the things that must always be true: see Match.run().
 */
public class AutoExecutorTest {
    private static final double LOOP_SECONDS = PretendRobot.STEP_SECONDS;

    private static Match fast() {
        return new Match(true, Route.FAST, 1);
    }

    // ----- When everything goes right -----

    @Test
    public void todaysWaitsGetTwoTipsAndPark() {
        for (Route route : Route.values()) {
            Match match = new Match(true, route, 1).run();
            assertEquals("" + match, 2, match.robot.tips);
            assertTrue("" + match, match.parked());
            assertEquals("it knows how many", 2, match.executor.getWorld().getTips());
        }
    }

    @Test
    public void oneSecondWaitsGetThreeTipsAndPark() {
        Match match = fast().oneSecondWaits().run();
        assertEquals("" + match, 3, match.robot.tips);
        assertTrue("" + match, match.parked());
    }

    @Test
    public void redDoesExactlyTheSameAsBlue() {
        for (Route route : Route.values()) {
            Match blue = new Match(true, route, 7);
            Match red = new Match(false, route, 7);
            blue.robot.accuracy = red.robot.accuracy = 0.85;
            assertEquals(blue.run().log, red.run().log);
        }
    }

    // ----- When something goes wrong -----

    @Test
    public void aMissIsNoticedAndFixed() {
        Match match = fast();
        match.robot.tipLoad = AutoConstants.TIP_LOAD + 2; // like two misses at the first CELL
        match.run();
        assertTrue("" + match, match.robot.tips >= 1);
        assertTrue("" + match, match.logHas("quickest way to fix a miss") || match.logHas("SHOOT 4 from FAST_SHOOT_FAR"));
        assertTrue("" + match, match.parked());
    }

    @Test
    public void worksWithoutTheLimelight() {
        Match match = fast();
        match.robot.cameraWorks = false;
        match.run();
        assertEquals("" + match, 2, match.robot.tips);
        assertTrue("" + match, match.parked());
    }

    @Test
    public void aBrokenShooterStopsShootingAndParks() {
        Match match = fast();
        match.robot.shooterWorks = false;
        match.run();
        assertEquals(0, match.robot.shots);
        assertTrue("" + match, match.logHas("isn't working"));
        assertTrue("" + match, match.parked());
    }

    @Test
    public void aStuckTurretNeverShootsTheWrongWay() {
        Match match = fast();
        match.robot.turretWorks = false; // stuck pointing forward, which is nearly right at the start only
        match.run();
        assertTrue("" + match, match.robot.shots <= 4);
        assertTrue("" + match, match.parked());
    }

    @Test
    public void aShortBlockOnlyCostsTime() {
        Match match = fast();
        match.robot.blockedFrom = 4.5;
        match.robot.blockedUntil = 5.2;
        match.run();
        assertTrue("" + match, match.robot.tips >= 1);
        assertTrue("" + match, match.parked());
    }

    @Test
    public void aLongBlockGivesUpOnThatTaskAndStillParks() {
        Match match = fast();
        match.robot.blockedFrom = 5;
        match.robot.blockedUntil = 9;
        match.run();
        assertTrue("" + match, match.logHas("BLOCKED"));
        assertTrue("" + match, match.parked());
    }

    @Test
    public void blockedForeverStillSwitchesOffInTime() {
        Match match = fast();
        match.robot.blockedFrom = 5;
        match.run(); // run() checks that everything is off
        assertFalse(match.parked());
    }

    /** Found in the final review: let go late, the arm was still going up after 30 s (G403). */
    @Test
    public void theArmNeverMovesAfterAutoEnds() {
        for (double letGo = 27; letGo < 30; letGo += 0.05) {
            Match match = fast();
            match.robot.blockedFrom = 6.5; // in the FLOWER
            match.robot.blockedUntil = letGo;
            match.run(); // run() checks that nothing moves after 30 s
        }
    }

    @Test
    public void aSlowArmIsNeverRushed() {
        Match match = fast();
        match.robot.armSeconds = match.times.armSeconds = 1.2;
        match.run(); // the pretend robot complains if the arm isn't down in time
        assertTrue("" + match, match.parked());
    }

    /** So no balls fall out. Path 2 has to lift after 18 in, and Path 4 after 0.65 s. */
    @Test
    public void holdsTheArmDownWhileDrivingAwayFromAFlower() {
        for (boolean blue : new boolean[]{true, false}) {
            Match match = new Match(blue, Route.FAST, 1).kind(AutoKind.ADAPTIVE).oneSecondWaits().run();
            assertEquals("" + match, 2, match.holds.size());
            assertEquals("leaving the audience FLOWER\n" + match.holds, 0.8, match.holds.get(0), 0.1);
            assertEquals("leaving the side FLOWER", AutoConstants.FLOWER_HOLD_PATH_4_SECONDS, match.holds.get(1), 0.05);
        }
    }

    /** Found in the final review: a robot that speeds up quicker got farther before the arm was up. */
    @Test
    public void aQuickerRobotLiftsTheArmSooner() {
        Match match = new Match(true, Route.FAST, 1).kind(AutoKind.ADAPTIVE).oneSecondWaits();
        match.robot.acceleration = 120;
        match.robot.shareOfTopSpeed = 1;
        match.run(); // also checks that the arm is down in time on the way in
        assertTrue("" + match.holds, match.holds.get(0) < 0.7 && match.holds.get(0) > 0.4);
    }

    /** It lifts the arm as soon as it's clear when it has to park. Match.run() checks it's up at the end. */
    @Test
    public void theArmIsUpBeforeParkingStraightFromAFlower() {
        for (Route route : Route.values()) {
            for (double startLate = 0; startLate < 22; startLate += 0.5) {
                Match match = new Match(true, route, 1).oneSecondWaits();
                match.startDelaySeconds = startLate;
                match.run();
            }
        }
    }

    /** Found in the Phase 4 review: the arm was still moving when a fast robot reached the FLOWER. */
    @Test
    public void theArmIsDownInTimeEvenAtTopSpeed() {
        for (double armSeconds : new double[]{0.2, 0.4, 0.5, 0.6, 0.9}) {
            for (Route route : Route.values()) {
                Match match = new Match(true, route, 1);
                match.robot.armSeconds = match.times.armSeconds = armSeconds;
                match.robot.shareOfTopSpeed = 1;
                match.robot.braking = 200;
                match.run(); // the pretend robot complains if it isn't
            }
        }
    }

    /** Found in the final review: 2.5 degrees crooked, and the arm never went down on Path 1. */
    @Test
    public void theArmGoesDownOnPath1EvenIfWeDriveABitCrooked() {
        for (double off : new double[]{-5, -2.5, 2.5, 5}) {
            Match match = fast();
            match.robot.headingOffDegrees = off;
            match.robot.headingOffUntil = 5.8; // until it stands in the FLOWER
            match.run(); // the pretend robot complains if the arm isn't down in time
            assertTrue("" + match, match.logHas("FAST_START to FAST_FLOWER_AUDIENCE"));
        }
    }

    /** Blocked on Path 3, so it has to use a backup path to the FLOWER, with a slow arm. */
    @Test
    public void aBackupPathAlsoWaitsForTheArm() {
        for (double blockedFrom = 15; blockedFrom < 18; blockedFrom += 0.5) {
            Match match = fast();
            match.robot.armSeconds = match.times.armSeconds = 1.0;
            match.robot.blockedFrom = blockedFrom;
            match.robot.blockedUntil = blockedFrom + 1.3;
            match.run();
        }
    }

    /** Found in the Phase 6 review: stopped at the FLOWER, it thought it had our partner's balls. */
    @Test
    public void blockedLeavingAFlowerItKnowsItIsEmpty() {
        int blocked = 0;
        for (double from = 9.6; from < 10.25; from += 0.05) { // still near the FLOWER
            Match match = fast();
            match.robot.blockedFrom = from;
            match.robot.blockedUntil = from + 1.2;
            match.run();
            if (!match.logHas("FAST_CORNER: BLOCKED")) continue;
            blocked++;
            assertEquals("" + match, 0, match.robot.feedsWhileEmpty);
        }
        assertTrue(blocked > 5);
    }

    /** Blocked at every possible moment of the route. It must always find something sensible to do. */
    @Test
    public void blockedAnywhereItNeverGetsLost() {
        for (double from = 3; from < 22; from += 0.25) {
            Match match = fast();
            match.robot.blockedFrom = from;
            match.robot.blockedUntil = from + 1.5;
            match.run();
            assertFalse("blocked from " + from + "\n" + match, match.logHas("no safe way"));
            assertTrue("blocked from " + from + "\n" + match, match.parked());
        }
    }

    @Test
    public void aWallJustBeforeTheEndDoesntCostASecond() {
        Match normal = fast().run();
        Match shorter = fast();
        shorter.robot.wallStopsUsShortInches = 0.6;
        shorter.run();
        assertEquals("" + shorter, normal.robot.tips, shorter.robot.tips);
        assertFalse("" + shorter, shorter.logHas("BLOCKED"));
        assertFalse("" + shorter, shorter.logHas("close enough"));
    }

    @Test
    public void missingPartnerBallsDontStopUs() {
        Match match = fast();
        match.robot.balls.put(Source.PARTNER, 0);
        match.run();
        assertTrue("" + match, match.robot.tips >= 1);
        assertTrue("" + match, match.parked());
    }

    // ----- One Tip Auto -----

    private static Match oneTip(boolean blue, Route route, long seed) {
        Match match = new Match(blue, route, seed);
        return match.kind(AutoKind.ONE_TIP);
    }

    @Test
    public void oneTipShootsItsPreloadsAndGoesStraightToPark() {
        for (Route route : Route.values()) {
            Match match = oneTip(true, route, 1).run();
            assertEquals("" + match, 1, match.robot.tips);
            assertEquals("no extra driving or shooting\n" + match, 4, match.robot.shots);
            assertFalse("" + match, match.logHas("COLLECT"));
            assertTrue("" + match, match.parked());
        }
    }

    @Test
    public void oneTipTriesAgainAfterMissing() {
        for (Route route : Route.values()) {
            Match match = oneTip(true, route, 1);
            match.robot.tipLoad = AutoConstants.TIP_LOAD + 2; // like missing 2 of the 4 preloads
            match.run();
            assertEquals("" + match, 1, match.robot.tips);
            assertTrue("" + match, match.logHas("fix a miss"));
            assertTrue("" + match, match.parked());
        }
    }

    @Test
    public void oneTipLeavesAndParksEvenIfItCantShoot() {
        for (Route route : Route.values()) {
            Match match = oneTip(false, route, 1);
            match.robot.shooterWorks = false;
            match.run();
            assertTrue("" + match, match.parked());
        }
    }

    /** A bent mount or wrong calibration, from far too low to far too high. */
    @Test
    public void oneTipStillShootsWhenTheCameraReadsWrong() {
        for (Route route : Route.values()) {
            for (double error = -16; error <= 16; error += 1) {
                Match match = oneTip(true, route, 1);
                match.robot.tagHeightErrorInches = error;
                match.run();
                assertTrue(error + " in off\n" + match, match.robot.shots >= 4);
                assertEquals(error + " in off\n" + match, 1, match.robot.tips);
                assertTrue(error + " in off\n" + match, match.parked());
            }
        }
    }

    @Test
    public void oneTipStaysSimpleWhenTheCameraDiesPartway() {
        for (double diesAt = 0.2; diesAt < 5; diesAt += 0.2) {
            Match match = oneTip(true, Route.FAST, 1);
            match.robot.cameraDiesAt = diesAt;
            match.run();
            assertEquals("" + match, 1, match.robot.tips);
            assertTrue("no wandering around the field\n" + match, match.robot.shots <= 4);
            assertTrue("" + match, match.parked());
        }
    }

    /** Our fallback has to park in every match that isn't blocked near the end. */
    @Test
    public void oneTipAlwaysParksAndUsuallyTips() {
        int tipped = 0;
        int matches = 400;
        for (int i = 0; i < matches; i++) {
            Random random = new Random(1000 + i);
            Match match = oneTip(random.nextBoolean(), random.nextBoolean() ? Route.FAST : Route.BACKUP, i);
            match.robot.accuracy = 0.7 + 0.3 * random.nextDouble();
            match.robot.slower = 0.9 + 0.35 * random.nextDouble();
            match.robot.turretDegreesPerSecond = 120 + 300 * random.nextDouble();
            match.robot.cameraWorks = random.nextInt(8) != 0;
            if (random.nextInt(6) == 0) match.robot.tagHeightErrorInches = -12 + 24 * random.nextDouble();
            if (random.nextInt(6) == 0) match.robot.cameraDiesAt = 10 * random.nextDouble();
            match.robot.tipLoad = 7 + random.nextInt(3);
            match.robot.tipDelaySeconds = 0.2 + random.nextDouble();
            match.robot.swingSeconds = 0.6 + random.nextDouble();
            if (random.nextInt(4) == 0) { // a short block, early enough to recover from
                match.robot.blockedFrom = 15 * random.nextDouble();
                match.robot.blockedUntil = match.robot.blockedFrom + 2 * random.nextDouble();
            }
            match.run();
            assertTrue("" + match, match.parked());
            if (match.robot.tips >= 1) tipped++;
        }
        System.out.println("One Tip Auto: " + tipped + " of " + matches + " matches with trouble got a tip");
        assertTrue("only " + tipped, tipped > 0.85 * matches);
    }

    /** Whatever happens, it ends switched off, never breaks a rule we can check, and almost always parks. */
    @Test
    public void randomTroubleAlwaysEndsSafely() {
        int parked = 0;
        int matches = 400;
        for (int i = 0; i < matches; i++) {
            Random random = new Random(i);
            Match match = new Match(random.nextBoolean(), random.nextInt(4) == 0 ? Route.BACKUP : Route.FAST, i);
            if (random.nextBoolean()) match.oneSecondWaits();
            match.settings.tipBeatsPark = random.nextInt(4) == 0;
            match.settings.shootFromCorners = random.nextBoolean();
            match.robot.accuracy = 0.5 + 0.5 * random.nextDouble();
            match.robot.slower = 0.9 + 0.35 * random.nextDouble();
            match.robot.shareOfTopSpeed = 0.6 + 0.4 * random.nextDouble();
            match.robot.braking = 60 + 140 * random.nextDouble();
            match.robot.wallStopsUsShortInches = random.nextBoolean() ? 0 : 0.8 * random.nextDouble();
            match.robot.turretDegreesPerSecond = 120 + 300 * random.nextDouble();
            match.robot.shooterRPMPerSecond = 1500 + 2500 * random.nextDouble();
            match.robot.cameraWorks = random.nextInt(4) != 0;
            if (random.nextInt(6) == 0) match.robot.tagHeightErrorInches = -12 + 24 * random.nextDouble();
            if (random.nextInt(6) == 0) match.robot.cameraDiesAt = 25 * random.nextDouble();
            match.robot.tipLoad = 7 + random.nextInt(3);
            match.robot.tipDelaySeconds = 0.2 + random.nextDouble();
            match.robot.swingSeconds = 0.6 + random.nextDouble();
            if (random.nextInt(4) == 0) {
                match.robot.blockedFrom = 25 * random.nextDouble();
                match.robot.blockedUntil = match.robot.blockedFrom + 3 * random.nextDouble();
            }
            for (Source source : Source.values()) {
                if (random.nextInt(8) == 0) match.robot.balls.put(source, 0);
            }
            match.run();
            if (match.parked()) parked++;
        }
        assertTrue("parked in " + parked + " of " + matches, parked >= 0.9 * matches);
    }

    // ----- One task at a time, for the test OpModes -----

    @Test
    public void runsOnlyOneTaskAndStops() {
        Match match = fast();
        match.executor = new AutoExecutor(match.robot, match.paths, Field.OURS, true, match.settings, match.times, match.log::add);
        match.executor.runOnly(Decision.collect(Source.FLOWER_AUDIENCE, Place.FAST_FLOWER_AUDIENCE, 4, "test"), 3);
        match.robot.slower = 2.5; // low speed
        for (double t = 0; t < 20; t += LOOP_SECONDS) {
            match.robot.step();
            match.executor.update(match.robot.now);
        }
        assertEquals("" + match, AutoExecutor.Step.FINISHED, match.executor.getStep());
        assertFalse("" + match, match.robot.anythingOn());
        assertEquals(0, match.robot.shots);
        assertEquals("the turret must not move, or the next test starts with a wrong zero", 0, match.robot.turretNow(), 0);
        assertTrue(match.robot.pose().distance(match.paths.pose(Place.FAST_FLOWER_AUDIENCE)) < 1);
    }
}
