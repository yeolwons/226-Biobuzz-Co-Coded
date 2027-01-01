package org.firstinspires.ftc.teamcode.auto.test;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.ShotTable;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.plan.Place;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.firstinspires.ftc.teamcode.auto.run.Aimer;
import org.firstinspires.ftc.teamcode.auto.run.HiveWatcher;
import org.firstinspires.ftc.teamcode.robot.subsystems.hood.Hood;
import org.firstinspires.ftc.teamcode.robot.subsystems.intake.Intake;
import org.firstinspires.ftc.teamcode.robot.subsystems.shooter.Shooter;
import org.firstinspires.ftc.teamcode.robot.subsystems.transfer.Transfer;
import org.firstinspires.ftc.teamcode.robot.subsystems.turret.Turret;

import java.util.Locale;

/**
 * Shoots from each spot on the fast route, aimed the same way auto does it. Place the robot by hand
 * exactly on the spot. The wheels are never powered.
 */
@TeleOp(name = "Shooting Spot Test", group = "Test")
public class ShootingSpotTest extends OpMode {
    private static final Place[] SPOTS = {Place.FAST_START, Place.FAST_FLOWER_AUDIENCE, Place.FAST_CORNER,
            Place.FAST_SHOOT_FAR, Place.FAST_GARDEN, Place.FAST_SHOOT_AUDIENCE, Place.FAST_SHOOT_LAST};

    private final Aimer aimer = new Aimer(Field.OURS);
    private final ShotTable shots = ShotTable.fromConstants();
    private final int[] made = new int[SPOTS.length];
    private final int[] missed = new int[SPOTS.length];
    private Shooter shooter;
    private Turret turret;
    private Intake intake;
    private Transfer transfer;
    private Hood hood;
    private HiveWatcher hive;
    private PathSet paths;

    private boolean blueAlliance = true;
    private int spot = 0;
    private boolean on = false;
    private double rpmTrim = 0;
    private double degreesTrim = 0;

    private double feedUntil = Double.NEGATIVE_INFINITY;
    private double feedEnded = Double.NaN;
    private double lowestRPM;
    private HiveState lastHive = HiveState.UNKNOWN;

    @Override
    public void init() {
        shooter = new Shooter(hardwareMap);
        turret = new Turret(hardwareMap);
        turret.thisIsStraightAhead();
        intake = new Intake(hardwareMap);
        transfer = new Transfer(hardwareMap);
        hood = new Hood(hardwareMap);
        telemetry.log().setCapacity(8);
    }

    @Override
    public void init_loop() {
        if (gamepad1.xWasPressed()) blueAlliance = true;
        if (gamepad1.bWasPressed()) blueAlliance = false;
        telemetry.addData("Alliance", "%s   (X = blue, B = red)", blueAlliance ? "BLUE" : "RED");
        telemetry.addLine("Turret pointing straight ahead when you press Start.");
        telemetry.update();
    }

    @Override
    public void start() {
        turret.thisIsStraightAhead(); // again, in case someone straightened it after Init
        paths = PathSet.forRoute(Route.FAST, blueAlliance, Field.OURS);
        hive = new HiveWatcher(hardwareMap, blueAlliance, turret);
    }

    @Override
    public void loop() {
        double now = getRuntime();
        hive.update(now);
        logHive(now);
        readButtons(now);

        Pose blueView = paths.blueView(paths.pose(SPOTS[spot]));
        HiveCell cell = blueView.y() > Field.OURS.centerInches ? HiveCell.FAR : HiveCell.AUDIENCE;
        ShotTable.Shot shot = shots.forDistance(aimer.shotInches(cell, blueView));
        double rpm = shot.rpm + rpmTrim;
        double degrees = aimer.turretDegreesTo(cell, blueView) + degreesTrim;

        if (on) {
            shooter.setTargetRPM(rpm);
            turret.setTargetAngle(degrees);
            hood.setAngle(shot.hoodDegrees);
            turret.update();
        } else {
            shooter.setTargetRPM(0);
            turret.stop();
            feedUntil = Double.NEGATIVE_INFINITY;
        }
        shooter.update();
        feed(now);
        show(rpm, degrees, cell);
    }

    private void readButtons(double now) {
        if (gamepad1.rightBumperWasPressed()) changeSpot(1);
        if (gamepad1.leftBumperWasPressed()) changeSpot(-1);
        if (gamepad1.startWasPressed()) on = !on;

        if (gamepad1.dpadUpWasPressed()) rpmTrim += 25;
        if (gamepad1.dpadDownWasPressed()) rpmTrim -= 25;
        if (gamepad1.dpadLeftWasPressed()) degreesTrim += 0.5;
        if (gamepad1.dpadRightWasPressed()) degreesTrim -= 0.5;

        if (gamepad1.aWasPressed()) startFeeding(now, 1);
        if (gamepad1.yWasPressed()) startFeeding(now, 4);
        if (gamepad1.xWasPressed()) made[spot]++;
        if (gamepad1.bWasPressed()) missed[spot]++;
    }

    private void changeSpot(int by) {
        on = false; // so nothing spins or turns while you carry the robot
        spot = (spot + by + SPOTS.length) % SPOTS.length;
    }

    private void startFeeding(double now, int balls) {
        if (!ready()) {
            telemetry.log().add("Not ready, so not shooting");
            return;
        }
        if (hive.getState() == HiveState.SWINGING) {
            telemetry.log().add("The HIVE is moving, so not shooting");
            return;
        }
        lowestRPM = shooter.getCurrentRPM();
        feedUntil = now + balls * AutoConstants.EST_SECONDS_PER_BALL;
    }

    private boolean ready() {
        return on && shooter.atTargetRPM(AutoConstants.SHOOTER_TOLERANCE_RPM)
                && Math.abs(turret.getAngleError()) < AutoConstants.TURRET_TOLERANCE_DEGREES && hood.isReady();
    }

    private void feed(double now) {
        boolean feeding = now < feedUntil;
        transfer.update(feeding ? 1 : 0);
        intake.update(feeding ? 1 : 0);

        if (feeding) {
            lowestRPM = Math.min(lowestRPM, shooter.getCurrentRPM());
        } else if (feedUntil > 0) {
            telemetry.log().add(String.format(Locale.US, "Lowest speed while feeding: %.0f RPM", lowestRPM));
            feedUntil = Double.NEGATIVE_INFINITY;
            feedEnded = now;
        }
    }

    /** Shows how long a tip takes, counted from the end of the feed. */
    private void logHive(double now) {
        if (hive.getState() == lastHive) return;
        lastHive = hive.getState();
        telemetry.log().add(String.format(Locale.US, "HIVE %s, %.1f s after the last feed", lastHive, now - feedEnded));
    }

    private void show(double rpm, double degrees, HiveCell cell) {
        Pose pose = paths.pose(SPOTS[spot]);
        boolean farSide = (cell == HiveCell.FAR) == blueAlliance;
        telemetry.addData("Spot", "%s   (bumpers)", SPOTS[spot]);
        telemetry.addData("Put the robot at", "x %.1f, y %.1f, heading %.0f", pose.x(), pose.y(),
                Math.toDegrees(pose.heading()) % 360);
        telemetry.addData("This CELL must be up", farSide ? "away from the audience" : "audience side");
        telemetry.addData("Shooter and turret", "%s   (START button)", on ? ready() ? "READY" : "getting ready" : "OFF");
        telemetry.addData("RPM", "%.0f of %.0f, trim %+.0f   (dpad up/down)", shooter.getCurrentRPM(), rpm, rpmTrim);
        telemetry.addData("Turret", "%.1f of %.1f, trim %+.1f   (dpad left/right)",
                turret.getCurrentAngle(), degrees, degreesTrim);
        telemetry.addData("Feed", "A = 1 ball, Y = 4 balls");
        telemetry.addData("Went in", "%d of %d   (X = in, B = missed)", made[spot], made[spot] + missed[spot]);
        telemetry.addData("HIVE", "%s, Limelight %s", hive.getState(), hive.getStatus());
        for (int i = 0; i < SPOTS.length; i++) {
            if (made[i] + missed[i] > 0) telemetry.addData("  " + SPOTS[i], "%d of %d", made[i], made[i] + missed[i]);
        }
        telemetry.update();
    }

    @Override
    public void stop() {
        shooter.setTargetRPM(0);
        shooter.update();
        turret.stop();
        intake.update(0);
        transfer.update(0);
        if (hive != null) hive.stop();
    }
}
