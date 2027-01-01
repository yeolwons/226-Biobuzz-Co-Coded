package org.firstinspires.ftc.teamcode.auto;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.plan.PlannerSettings;
import org.firstinspires.ftc.teamcode.auto.plan.TravelTimes;
import org.firstinspires.ftc.teamcode.auto.run.AutoExecutor;
import org.firstinspires.ftc.teamcode.auto.run.AutoKind;
import org.firstinspires.ftc.teamcode.auto.run.AutoMenu;
import org.firstinspires.ftc.teamcode.auto.run.MatchLog;
import org.firstinspires.ftc.teamcode.auto.run.PositionCheck;
import org.firstinspires.ftc.teamcode.auto.run.RobotHardware;
import org.firstinspires.ftc.teamcode.robot.utils.MatchCheck;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * All three of our planned autos work like this. They only differ in their AutoKind.
 *
 * Before Init: robot at its start, turret pointing straight ahead, arm up, 4 balls loaded.
 */
public abstract class PlannedAuto extends OpMode {
    private final AutoMenu menu = new AutoMenu(kind().mostTips);
    private RobotHardware robot;
    private PathSet paths;
    private AutoExecutor executor;
    private MatchLog log;
    private double batteryVolts;
    private double nextBatteryCheck = 0;
    private PositionCheck positionCheck;

    /** Which of our autos this is. */
    protected abstract AutoKind kind();

    @Override
    public void init() {
        buildPaths();
        // Nothing moves except the flower arm, which goes up if it isn't already.
        robot = new RobotHardware(hardwareMap, menu.isBlueAlliance(), startPose(), 1, false);
        telemetry.log().setCapacity(12);
    }

    @Override
    public void init_loop() {
        readMenuButtons();
        robot.updateCameraOnly(getRuntime());

        for (String line : menu.getWarning()) telemetry.addLine(line);
        telemetry.addLine("dpad: up/down to pick, left/right to change");
        for (String line : menu.getLines()) telemetry.addLine(line);
        telemetry.addLine();
        telemetry.addData("Limelight", robot.hive.getStatus());
        telemetry.addData("Camera", menu.getCameraCheck(robot.hiveState()));
        telemetry.addData("Battery", "%.1f V", robot.shooter.getBatteryVoltage());
        MatchCheck.addDashboardWarning(telemetry);
        telemetry.addLine("Turret straight ahead? It must be when you press Start. Arm up? 4 balls in?");
        telemetry.update();
    }

    private void readMenuButtons() {
        if (gamepad1.dpadUpWasPressed()) menu.up();
        if (gamepad1.dpadDownWasPressed()) menu.down();

        boolean left = gamepad1.dpadLeftWasPressed();
        boolean right = gamepad1.dpadRightWasPressed();
        if (left) menu.left();
        if (right) menu.right();
        if (left || right) {
            buildPaths(); // takes a moment, so only when something changed
            robot.hive.startOver(menu.isBlueAlliance());
        }
    }

    private void buildPaths() {
        paths = PathSet.forRoute(menu.getRoute(), menu.isBlueAlliance(), Field.OURS);
    }

    private Pose startPose() {
        return paths.pose(menu.getRoute().start);
    }

    @Override
    public void start() {
        resetRuntime(); // first, so our 30 s start when AUTO does
        robot.turret.thisIsStraightAhead(); // again, in case someone straightened it after Init. TeleOp uses it too.
        if (!menu.isAlliancePicked()) return; // loop() says why
        PlannerSettings settings = menu.getSettings();
        kind().adjust(settings);
        TravelTimes times = new TravelTimes();
        paths.giveTimesTo(times);

        log = new MatchLog(kind() + ", " + menu.getSummary());
        executor = new AutoExecutor(robot, paths, Field.OURS, menu.isBlueAlliance(), settings, times, message -> {
            telemetry.log().add(message);
            log.event(message);
        });
        robot.startMatch(menu.isBlueAlliance(), startPose());
        positionCheck = new PositionCheck(startPose());
    }

    @Override
    public void loop() {
        if (executor == null) {
            // Nobody picked an alliance, so probably nobody checked the start position either. From a wrong
            // start the robot drives into a wall, so standing still is safest.
            for (String line : menu.getWarning()) telemetry.addLine(line);
            telemetry.addLine("Before TeleOp aims right, reset its position: dpad up in our corner.");
            telemetry.update();
            return;
        }
        try {
            runAuto();
        } catch (RuntimeException crash) {
            // The SDK doesn't call stop() after a crash, and this is the log we need most.
            log.event(String.format(Locale.US, "%.2f CRASHED: %s", getRuntime(), crash));
            saveLog();
            throw crash;
        }
    }

    private void runAuto() {
        double seconds = getRuntime();
        robot.update(seconds);

        PositionCheck.Result position = positionCheck.update(seconds, robot.pose(), robot.isPinpointFaulty());
        robot.setDrivingPaused(position == PositionCheck.Result.UNSURE);
        boolean timeIsUp = seconds >= AutoConstants.AUTO_SECONDS - AutoConstants.STOP_BEFORE_END_SECONDS;
        if (position == PositionCheck.Result.UNSURE && !timeIsUp) return;
        if (position == PositionCheck.Result.WAIT) {
            robot.follower.setPose(startPose());
            return;
        }
        if (position == PositionCheck.Result.LOST && executor.getStep() != AutoExecutor.Step.FINISHED) {
            executor.finish("THE PINPOINT LOST OUR POSITION, so the robot stays still. It says "
                    + robot.getPinpointStatus() + ". Check its cables.");
        }
        executor.update(seconds);

        if (seconds >= nextBatteryCheck) { // reading it is slow, so not every loop
            batteryVolts = robot.shooter.getBatteryVoltage();
            nextBatteryCheck = seconds + 1;
        }
        log.update(seconds, robot.pose(), executor, batteryVolts);

        telemetry.addData("Time", "%.1f s", seconds);
        telemetry.addData("Doing", executor.getStatus());
        telemetry.addData("Tips", "%d of %d%s", executor.getWorld().getTips(), menu.getSettings().targetTips,
                executor.getWorld().isLastTipAssumed() ? " (last one not seen yet)" : "");
        telemetry.addData("HIVE", robot.hiveState());
        telemetry.addData("Pinpoint", robot.getPinpointStatus());
        telemetry.update();
    }

    @Override
    public void stop() {
        if (robot != null) robot.stop();
        if (log != null) saveLog();
    }

    private void saveLog() {
        String time = new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date());
        telemetry.log().add(log.save(new File(AppUtil.ROBOT_DATA_DIR, "auto-logs"), "auto-" + time + ".csv"));
        telemetry.update();
    }
}
