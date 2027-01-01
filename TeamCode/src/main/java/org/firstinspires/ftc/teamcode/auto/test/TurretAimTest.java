package org.firstinspires.ftc.teamcode.auto.test;

import com.pedropathing.localization.Localizer;
import com.pedropathing.math.Pose;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.pedro.Constants;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.firstinspires.ftc.teamcode.auto.run.Aimer;
import org.firstinspires.ftc.teamcode.auto.run.HiveWatcher;
import org.firstinspires.ftc.teamcode.robot.subsystems.turret.Turret;

/**
 * The turret keeps aiming at the HIVE while you push the robot around by hand. The wheels are never
 * powered. Before Init: put the robot at the fast route's start, with the turret pointing ahead.
 */
@TeleOp(name = "Turret Aim Test", group = "Test")
public class TurretAimTest extends OpMode {
    private final Aimer aimer = new Aimer(Field.OURS);
    private Turret turret;
    private Localizer localizer;
    private HiveWatcher hive;
    private PathSet paths;
    private boolean blueAlliance = true;
    private boolean aiming = false;
    private double trimDegrees = 0;

    @Override
    public void init() {
        turret = new Turret(hardwareMap);
        turret.thisIsStraightAhead();
        localizer = new PinpointLocalizer(hardwareMap, Constants.localizerConfig);
    }

    @Override
    public void init_loop() {
        if (gamepad1.xWasPressed()) blueAlliance = true;
        if (gamepad1.bWasPressed()) blueAlliance = false;
        telemetry.addData("Alliance", "%s   (X = blue, B = red)", blueAlliance ? "BLUE" : "RED");
        telemetry.addLine("Robot at the start: back on the far wall for blue, on the audience wall for red.");
        telemetry.addLine("Turret pointing straight ahead when you press Start.");
        telemetry.update();
    }

    @Override
    public void start() {
        turret.thisIsStraightAhead(); // again, in case someone straightened it after Init
        paths = PathSet.forRoute(Route.FAST, blueAlliance, Field.OURS);
        localizer.setPose(paths.pose(Place.FAST_START));
        hive = new HiveWatcher(hardwareMap, blueAlliance, turret);
    }

    @Override
    public void loop() {
        localizer.update();
        hive.update(getRuntime());

        if (gamepad1.aWasPressed()) aiming = !aiming;
        if (gamepad1.dpadLeftWasPressed()) trimDegrees += 0.5;
        if (gamepad1.dpadRightWasPressed()) trimDegrees -= 0.5;
        if (gamepad1.dpadUpWasPressed()) localizer.setPose(paths.pose(Place.FAST_START));

        Pose blueView = paths.blueView(localizer.pose());
        boolean farSide = blueView.y() > Field.OURS.centerInches;
        HiveCell cell = farSide ? HiveCell.FAR : HiveCell.AUDIENCE;
        boolean beside = Math.abs(blueView.y() - Field.OURS.centerInches) < AutoConstants.BESIDE_HIVE_INCHES;
        double angle = trimDegrees + (beside ? aimer.turretDegreesToHiveMiddle(blueView)
                : aimer.turretDegreesTo(cell, blueView));

        if (aiming) {
            turret.setTargetAngle(angle);
            turret.update();
        } else {
            turret.stop();
        }

        telemetry.addData("Aiming", "%s   (A = on/off)", aiming ? "ON" : "OFF");
        telemetry.addData("At", beside ? "middle of the HIVE" : farSide == blueAlliance ? "CELL away from the audience"
                : "audience CELL");
        telemetry.addData("Turret", "%.1f deg, wants %.1f, off by %.1f",
                turret.getCurrentAngle(), angle, turret.getAngleError());
        telemetry.addData("Trim", "%.1f deg   (dpad left/right)", trimDegrees);
        telemetry.addData("Robot", "x %.1f, y %.1f, heading %.0f   (dpad up = it's at the start)",
                localizer.pose().x(), localizer.pose().y(), Math.toDegrees(localizer.pose().heading()));
        telemetry.addData("Shot", "%.0f in", aimer.shotInches(cell, blueView));
        telemetry.addData("HIVE", "%s, Limelight %s", hive.getState(), hive.getStatus());
        telemetry.update();
    }

    @Override
    public void stop() {
        turret.stop();
        if (hive != null) hive.stop();
    }
}
