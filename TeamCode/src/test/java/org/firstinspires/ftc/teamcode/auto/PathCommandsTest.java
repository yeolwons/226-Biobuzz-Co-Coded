package org.firstinspires.ftc.teamcode.auto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.drivetrain.Drivetrain;
import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.behaviors.EndCondition;
import com.pedropathing.ivy.commands.Commands;
import com.pedropathing.ivy.groups.Groups;
import com.pedropathing.localization.Localizer;
import com.pedropathing.localization
.MotionState;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Velocity;

import org.firstinspires.ftc.teamcode.auto.pedro.Constants;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Uses the real Pedro follower with a pretend robot that only moves when the test moves it. */
public class PathCommandsTest {
    private final List<String> log = new ArrayList<>();
    private PretendLocalizer localizer;
    private PretendDrivetrain drivetrain;
    private Follower follower;
    private PedroPaths paths;

    @Before
    public void setUp() {
        localizer = new PretendLocalizer();
        drivetrain = new PretendDrivetrain();
        follower = new Follower(localizer, drivetrain, new Foresight(Constants.foresightConfig));
        paths = new PedroPaths();
        follower.setPose(paths.start);
    }

    private Command drivePath1(double timeoutSeconds) {
        return AutoCommands.followWithTimeout(follower, paths.path1(), "path1", timeoutSeconds, log::add);
    }

    @Test
    public void stuckRobotTimesOutAndStops() throws InterruptedException {
        Command drive = drivePath1(0.05);
        drive.start();
        follower.update(0.02);
        assertFalse("path has just started", drive.done());
        assertTrue("wheels should be driving", drivetrain.driving);

        Thread.sleep(80);
        assertTrue("timed out", drive.done());
        drive.end(EndCondition.NATURALLY);
        follower.update(0.02);

        assertFalse("wheels should be stopped", drivetrain.driving);
        assertEquals(Follower.Mode.IDLE, follower.mode());
        assertTrue(log.get(0).contains("DID NOT FINISH"));
    }

    @Test
    public void interruptedPathStops() {
        Command drive = drivePath1(60);
        drive.start();
        follower.update(0.02);

        drive.end(EndCondition.INTERRUPTED);
        follower.update(0.02);

        assertFalse(drivetrain.driving);
    }

    @Test
    public void finishedPathStillHoldsItsEndPosition() {
        Command drive = drivePath1(60);
        drive.start();
        follower.update(0.02);
        assertFalse(drive.done());

        follower.setPose(paths.path1().endPose());
        for (int i = 0; i < 5 && !drive.done(); i++) {
            follower.update(0.02);
        }

        assertTrue("reached the end", drive.done());
        drive.end(EndCondition.NATURALLY);
        assertFalse("must not be stopped", follower.idle());
        assertFalse(log.get(0).contains("DID NOT FINISH"));
    }

    /** The same shape as path5: the arm lifts only after backing off, and path5 ends the group. */
    @Test
    public void armLiftsAfterBackingOffTheFlower() {
        boolean[] armLifted = {false};
        Pose flower = paths.path5().get(0);
        follower.setPose(flower);

        Command group = Groups.deadline(
                AutoCommands.followWithTimeout(follower, paths.path5(), "path5", 60, log::add),
                Groups.sequential(
                        AutoCommands.waitUntilMoved(follower, 6),
                        Commands.instant(() -> armLifted[0] = true)));
        group.start();

        follower.setPose(flower.withY(flower.y() + 3));
        loop(group);
        assertFalse("still in the flower", armLifted[0]);

        follower.setPose(flower.withY(flower.y() + 7));
        loop(group);
        assertTrue("backed off, so lift", armLifted[0]);
        assertFalse("path5 is still running", group.done());
    }

    private void loop(Command command) {
        for (int i = 0; i < 4; i++) {
            follower.update(0.02);
            command.execute();
        }
    }

    private static class PretendLocalizer implements Localizer {
        private Pose pose = Pose.zero();

        @Override
        public void setPose(Pose pose) {
            this.pose = pose;
        }

        @Override
        public MotionState state() {
            return MotionState.ofVelocity(pose, Velocity.zero());
        }

        @Override
        public void update() {
        }

        @Override
        public void reset() {
        }
    }

    private static class PretendDrivetrain implements Drivetrain {
        boolean driving;

        @Override
        public void drive(DrivePowers powers, boolean manual) {
            driving = true;
        }

        @Override
        public double maxScaling(DrivePowers current, DrivePowers delta) {
            return 1;
        }

        @Override
        public void stop() {
            driving = false;
        }

        @Override
        public void stop(boolean brake) {
            driving = false;
        }

        @Override
        public Map<String, Object> debug() {
            return Collections.emptyMap();
        }

        @Override
        public double interpolateVelocity(double xRadius, double yRadius, double theta) {
            return xRadius;
        }
    }
}
