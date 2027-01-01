package org.firstinspires.ftc.teamcode.auto.test;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.plan.Decision;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.PlannerSettings;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.firstinspires.ftc.teamcode.auto.plan.Source;
import org.firstinspires.ftc.teamcode.auto.plan.TravelTimes;
import org.firstinspires.ftc.teamcode.auto.run.AutoExecutor;
import org.firstinspires.ftc.teamcode.auto.run.PositionCheck;
import org.firstinspires.ftc.teamcode.auto.run.RobotHardware;

/**
 * Runs ONE step of the fast route, with its pickup, at the speed you choose. The shooter and turret stay
 * off. Press B at any time to stop.
 *
 * THE ROBOT DRIVES BY ITSELF. Start at 30%, and keep someone on the Stop button.
 */
@TeleOp(name = "Route Step Test", group = "Test")
public class RouteStepTest extends OpMode {
    private static final int EVERY_BALL = Source.STARTING_POLLEN;

    private static class RouteStep {
        final String name;
        final Place from;
        final Decision task;

        RouteStep(String name, Place from, Decision task) {
            this.name = name;
            this.from = from;
            this.task = task;
        }
    }

    private static final RouteStep[] STEPS = {
            new RouteStep("1: to the audience FLOWER, pick up", Place.FAST_START,
                    Decision.collect(Source.FLOWER_AUDIENCE, Place.FAST_FLOWER_AUDIENCE, EVERY_BALL, "test")),
            new RouteStep("2: to the audience corner, pick up", Place.FAST_FLOWER_AUDIENCE,
                    Decision.collect(Source.PARTNER, Place.FAST_CORNER, EVERY_BALL, "test")),
            new RouteStep("3: to the side FLOWER, pick up", Place.FAST_CORNER,
                    Decision.collect(Source.FLOWER_SIDE, Place.FAST_FLOWER_SIDE, EVERY_BALL, "test")),
            new RouteStep("4: to the far shooting spot", Place.FAST_FLOWER_SIDE,
                    Decision.shoot(Place.FAST_SHOOT_FAR, 0, "test, not shooting")),
            new RouteStep("5: to the GARDEN, pick up", Place.FAST_SHOOT_FAR,
                    Decision.collect(Source.GARDEN, Place.FAST_GARDEN, EVERY_BALL, "test")),
            new RouteStep("6: PARK", Place.FAST_GARDEN, Decision.park(Place.FAST_PARK, "test")),
    };
    private static final double[] SPEEDS = {0.3, 0.6, 1.0};

    private boolean blueAlliance = true;
    private int chosenStep = 0;
    private int chosenSpeed = 0;
    private PathSet paths;
    private RobotHardware robot;
    private AutoExecutor executor;
    private PositionCheck positionCheck;

    @Override
    public void init() {
        telemetry.log().setCapacity(10);
        chooseAlliance(true);
    }

    private void chooseAlliance(boolean blue) {
        blueAlliance = blue;
        paths = PathSet.forRoute(Route.FAST, blueAlliance, Field.OURS);
    }

    /** Paths 2 and 4 back out of a FLOWER, so they start with the arm down in it. */
    private boolean startsInFlower() {
        Place from = STEPS[chosenStep].from;
        return from == Place.FAST_FLOWER_AUDIENCE || from == Place.FAST_FLOWER_SIDE;
    }

    @Override
    public void init_loop() {
        if (gamepad1.xWasPressed()) chooseAlliance(true);
        if (gamepad1.bWasPressed()) chooseAlliance(false);
        if (gamepad1.rightBumperWasPressed()) chosenStep = (chosenStep + 1) % STEPS.length;
        if (gamepad1.leftBumperWasPressed()) chosenStep = (chosenStep + STEPS.length - 1) % STEPS.length;
        if (gamepad1.dpadUpWasPressed()) chosenSpeed = Math.min(SPEEDS.length - 1, chosenSpeed + 1);
        if (gamepad1.dpadDownWasPressed()) chosenSpeed = Math.max(0, chosenSpeed - 1);

        Pose start = paths.pose(STEPS[chosenStep].from);
        telemetry.addData("Alliance", "%s   (X = blue, B = red)", blueAlliance ? "BLUE" : "RED");
        telemetry.addData("Path", "%s   (bumpers)", STEPS[chosenStep].name);
        telemetry.addData("Speed", "%.0f%%   (dpad up/down)", SPEEDS[chosenSpeed] * 100);
        telemetry.addData("Put the robot at", "x %.1f, y %.1f, heading %.0f",
                start.x(), start.y(), Math.toDegrees(start.heading()) % 360);
        if (startsInFlower()) {
            telemetry.addLine("ARM: must already be DOWN in the FLOWER. Run the path before this one first,");
            telemetry.addLine("and don't move the robot. If the arm is up, it will swing down when you press Start.");
        }
        telemetry.addLine("Turret straight ahead. THE ROBOT MOVES WHEN YOU PRESS START.");
        telemetry.update();
    }

    @Override
    public void start() {
        TravelTimes times = new TravelTimes();
        paths.giveTimesTo(times);

        RouteStep step = STEPS[chosenStep];
        robot = new RobotHardware(hardwareMap, blueAlliance, paths.pose(step.from), SPEEDS[chosenSpeed], startsInFlower());
        executor = new AutoExecutor(robot, paths, Field.OURS, blueAlliance, new PlannerSettings(), times,
                message -> telemetry.log().add(message));
        executor.runOnly(step.task, 1.5 / SPEEDS[chosenSpeed]);
        if (startsInFlower()) executor.startWithArmDown(step.from);
        positionCheck = new PositionCheck(paths.pose(step.from));
        resetRuntime();
    }

    @Override
    public void loop() {
        robot.update(getRuntime());
        if (gamepad1.bWasPressed()) executor.finish("B pressed");

        PositionCheck.Result position = positionCheck.update(getRuntime(), robot.pose(), robot.isPinpointFaulty());
        robot.setDrivingPaused(position == PositionCheck.Result.UNSURE);
        if (position == PositionCheck.Result.WAIT) {
            robot.follower.setPose(paths.pose(STEPS[chosenStep].from));
        } else if (position != PositionCheck.Result.UNSURE) {
            if (position == PositionCheck.Result.LOST && executor.getStep() != AutoExecutor.Step.FINISHED) {
                executor.finish("THE PINPOINT LOST OUR POSITION. Check its cable.");
            }
            executor.update(getRuntime());
        }

        telemetry.addData("Doing", executor.getStatus());
        telemetry.addData("Robot", "x %.1f, y %.1f, heading %.0f",
                robot.pose().x(), robot.pose().y(), Math.toDegrees(robot.pose().heading()));
        telemetry.addData("Pinpoint", "%s   (must be READY)", robot.getPinpointStatus());
        telemetry.addData("HIVE", "%s, Limelight %s", robot.hiveState(), robot.hive.getStatus());
        telemetry.addLine("B = stop");
        telemetry.update();
    }

    @Override
    public void stop() {
        if (robot != null) robot.stop();
    }
}
