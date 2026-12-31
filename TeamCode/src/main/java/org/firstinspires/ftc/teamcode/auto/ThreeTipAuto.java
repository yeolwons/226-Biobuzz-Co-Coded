package org.firstinspires.ftc.teamcode.auto;

import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.groups.Groups.deadline;
import static com.pedropathing.ivy.groups.Groups.parallel;
import static com.pedropathing.ivy.groups.Groups.sequential;

import org.firstinspires.ftc.teamcode.auto.pedro.Constants;
import org.firstinspires.ftc.teamcode.robot.subsystems.flowerintake.FlowerIntake;
import org.firstinspires.ftc.teamcode.robot.subsystems.hood.Hood;
import org.firstinspires.ftc.teamcode.robot.subsystems.intake.Intake;
import org.firstinspires.ftc.teamcode.robot.subsystems.pinpoint.PoseStorage;
import org.firstinspires.ftc.teamcode.robot.subsystems.shooter.Shooter;
import org.firstinspires.ftc.teamcode.robot.subsystems.transfer.Transfer;
import org.firstinspires.ftc.teamcode.robot.subsystems.turret.Turret;
import org.firstinspires.ftc.teamcode.robot.utils.MatchCheck;

import java.util.Locale;

@Autonomous(name="ThreeTipAuto", group="!Auto")
public class ThreeTipAuto extends OpMode {
    private final double TRANSFER_SPEED = 1.0;
    Shooter shooter;
    Intake intake;
    Transfer transfer;
    Turret turret;
    FlowerIntake flowerIntake;
    Hood hood;
    Follower follower;
    PedroPaths paths;

    /** Every shot goes through this. The turret, the shooter and the hood must all be ready. */
    private Command waitUntilReadyToShoot() {
        return AutoCommands.waitUntilReadyToShoot(
                () -> shooter.atTargetRPM(AutoConstants.SHOOTER_TOLERANCE_RPM),
                () -> Math.abs(turret.getAngleError()) < AutoConstants.TURRET_TOLERANCE_DEGREES,
                hood::isReady,
                AutoConstants.READY_TO_SHOOT_TIMEOUT_SECONDS,
                message -> telemetry.log().add(message + String.format(Locale.US,
                        " (turret off %.1f deg, %.0f of %.0f RPM)",
                        turret.getAngleError(), shooter.getCurrentRPM(), shooter.getTargetRPM()))
        );
    }

    /** Every path goes through this, so no path can hang the auto. */
    private Command drive(String name, Path path) {
        return AutoCommands.followWithTimeout(
                follower,
                path,
                name,
                AutoConstants.PATH_TIMEOUT_SECONDS,
                message -> telemetry.log().add(message)
        );
    }

    private Command firstShot() {
        int FIRST_SHOT_RPM = 4300;
        int FIRST_SHOT_ANGLE = 255;

        return sequential(
                shooter.setTargetRPMCommand(FIRST_SHOT_RPM),
                turret.setTargetAngleCommand(FIRST_SHOT_ANGLE),
                waitUntilReadyToShoot(),
                parallel(
                        intake.startIntake(1),
                        transfer.runForSeconds(1.5, TRANSFER_SPEED)
                )
        );
    }

    private Command intakeAndSecondShot() {
        int SECOND_SHOT_ANGLE = 215;

        return sequential(
                drive("path1", paths.path1()),
                drive("path2", paths.path2()),
                turret.setTargetAngleCommand(SECOND_SHOT_ANGLE),
                waitUntilReadyToShoot(),
                transfer.runForSeconds(1.5, TRANSFER_SPEED)
        );
    }

    private Command flowerIntakeAndThirdShot() {
        int THIRD_SHOT_ANGLE = 205;

        return sequential(
                flowerIntake.deployDown(),
                turret.setTargetAngleCommand(THIRD_SHOT_ANGLE),
                drive("path3", paths.path3()),
                drive("path4", paths.path4()),
                waitMs(2000),
                waitUntilReadyToShoot(),
                transfer.runForSeconds(1.5, TRANSFER_SPEED)
        );
    }

    private Command flowerIntakeAndFourthShot() {
        int FOURTH_FIFTH_SHOT_RPM = 4200;
        int FOURTH_FIFTH_SHOT_ANGLE = -20;

        return sequential(
                shooter.setTargetRPMCommand(FOURTH_FIFTH_SHOT_RPM),
                deadline( // ends when path5 ends
                        drive("path5", paths.path5()),
                        // Back the arm out of the flower first, then lift it before the long turn.
                        sequential(
                                AutoCommands.waitUntilMoved(follower,
                                        AutoConstants.FLOWER_BACK_OFF_INCHES),
                                flowerIntake.retractUp()
                        )
                ),
                flowerIntake.deployDown(), // the turn is done, so lower the arm for the next flower
                drive("path6", paths.path6()),
                waitMs(2000),
                turret.setTargetAngleCommand(FOURTH_FIFTH_SHOT_ANGLE),
                drive("path7", paths.path7()),
                waitUntilReadyToShoot(),
                transfer.runForSeconds(1.5, TRANSFER_SPEED),
                flowerIntake.retractUp()
        );
    }

    private Command allianceIntakeAndFifthShotAndPark() {
        return sequential(
                drive("path8", paths.path8()),
                drive("path9", paths.path9()),
                drive("path10", paths.path10()),
                waitUntilReadyToShoot(),
                transfer.runForSeconds(1.5, TRANSFER_SPEED),
                drive("path11", paths.path11())
        );
    }

    private Command autoRoutine() {
        return sequential(
                firstShot(),
                intakeAndSecondShot(),
                flowerIntakeAndThirdShot(),
                flowerIntakeAndFourthShot(),
                allianceIntakeAndFifthShotAndPark()
        );
    }

    @Override
    public void init() {
        shooter = new Shooter(hardwareMap);
        intake = new Intake(hardwareMap);
        transfer = new Transfer(hardwareMap);
        turret = new Turret(hardwareMap);
        turret.resetTurretEncoder();
        turret.setTurretBehavior();
        flowerIntake = new FlowerIntake(hardwareMap);
        flowerIntake.retractUp();
        flowerIntake.update();
        hood = new Hood(hardwareMap); // does nothing until the adjustable hood is built

        telemetry.log().setCapacity(20); // enough lines for every wait and path in one auto

        Scheduler.reset();
        paths = new PedroPaths();

        follower = Constants.create(hardwareMap);
        follower.setPose(paths.start);
        follower.update();

        MatchCheck.warnIfDashboardOn(telemetry);
    }

    @Override
    public void start() {
        schedule(autoRoutine());
    }

    @Override
    public void loop() {
        PoseStorage.updateFromPedro(follower.pose());

        shooter.update();
        turret.update();
        flowerIntake.update();

        follower.update();
        Scheduler.execute();

        telemetry.addData("X", follower.pose().x());
        telemetry.addData("Y", follower.pose().y());
        telemetry.addData("Heading", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("Follower Mode", follower.mode());
        telemetry.update();
    }
}