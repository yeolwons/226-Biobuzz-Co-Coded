package org.firstinspires.ftc.teamcode.auto.run;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.plan.PlannerSettings;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.firstinspires.ftc.teamcode.auto.plan.Source;
import org.firstinspires.ftc.teamcode.auto.plan.TravelTimes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** One auto. Change its robot, settings or times before calling run(). */
class Match {
    private static final Map<String, PathSet> PATHS = new ConcurrentHashMap<>();

    /** How long 4 balls from a FLOWER really take, compared with how long we wait for them. */
    double pickupPart = 1;
    final boolean blue;
    final PathSet paths;
    final PlannerSettings settings = new PlannerSettings();
    final TravelTimes times = new TravelTimes();
    final PretendRobot robot;
    final List<String> log = new ArrayList<>();
    AutoExecutor executor;

    Match(boolean blue, Route route, long seed) {
        this.blue = blue;
        settings.route = route;
        // The same for every match and never changed, so build each one only once.
        paths = PATHS.computeIfAbsent(route + (blue ? " blue" : " red"), name -> PathSet.forRoute(route, blue, Field.OURS));
        paths.giveTimesTo(times);
        robot = new PretendRobot(blue, route, paths, seed);
    }

    Match oneSecondWaits() {
        times.flowerPickupSeconds = robot.pickupSeconds = 1;
        times.secondsPerBall = robot.secondsPerBall = 0.25;
        return this;
    }

    /** What happens to this match when the robot starts late, for example because we press Start late. */
    double startDelaySeconds = 0;

    Match kind(AutoKind kind) {
        settings.targetTips = kind.mostTips;
        kind.adjust(settings);
        return this;
    }

    Match run() {
        robot.pickupSeconds = times.flowerPickupSeconds * pickupPart;
        executor = new AutoExecutor(robot, paths, Field.OURS, blue, settings, times, log::add);
        while (robot.now < AutoConstants.AUTO_SECONDS + 3) {
            robot.step();
            if (robot.now >= startDelaySeconds) executor.update(robot.now);
            watchTheArm();
            if (robot.now >= AutoConstants.AUTO_SECONDS) {
                if (robot.anythingOn()) fail("still running after AUTO (G403)\n" + this);
            }
        }
        assertEquals("" + this, AutoExecutor.Step.FINISHED, executor.getStep());
        assertTrue("" + this, robot.problems.isEmpty());
        assertEquals("shot while we could see it moving\n" + this, 0, robot.shotsWhileSeenSwinging);
        return this;
    }

    /** How long the arm stayed down after each FLOWER, once the robot started to move. */
    final List<Double> holds = new ArrayList<>();
    private Pose armDownAt;
    private double movedAt = Double.NaN;
    private boolean sawTheEnd = false;

    private void watchTheArm() {
        boolean atFlower = robot.pose().distance(paths.pose(settings.route.from(Source.FLOWER_AUDIENCE))) < 1
                || robot.pose().distance(paths.pose(settings.route.from(Source.FLOWER_SIDE))) < 1;
        if (robot.armWantedDown() && atFlower) {
            armDownAt = robot.pose();
            movedAt = Double.NaN;
        } else if (armDownAt != null && Double.isNaN(movedAt)) {
            movedAt = robot.now;
        }
        if (armDownAt != null && !robot.armWantedDown()) {
            holds.add(robot.now - movedAt);
            armDownAt = null;
        } else if (armDownAt != null && !Double.isNaN(movedAt) && robot.pose().distance(armDownAt) > 1.5
                && robot.now < AutoConstants.AUTO_SECONDS - 1) { // in the last moments the arm stays down
            assertTrue("the intake stopped before the arm went up\n" + this, robot.intakeOn());
        }
        if (!sawTheEnd && executor.getStep() == AutoExecutor.Step.FINISHED) {
            sawTheEnd = true;
            if (parked()) assertTrue("parked with the arm not all the way up\n" + this, robot.armIsUp());
        }
    }

    /** TIP, LEAVE and PARK. */
    int points() {
        return robot.tips * 20 + 3 + (parked() ? 5 : 0);
    }

    boolean parked() {
        Pose park = paths.pose(settings.route.park);
        return robot.pose().distance(park) < AutoConstants.AT_PLACE_INCHES;
    }

    boolean logHas(String text) {
        return log.toString().contains(text);
    }

    @Override
    public String toString() {
        return "tips " + robot.tips + ", problems " + robot.problems + "\n" + String.join("\n", log);
    }
}
