package org.firstinspires.ftc.teamcode.auto.run;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.localizers.PinpointLocalizer;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.firstinspires.ftc.teamcode.auto.pedro.Constants;
import org.firstinspires.ftc.teamcode.robot.subsystems.flowerintake.FlowerIntake;
import org.firstinspires.ftc.teamcode.robot.subsystems.hood.Hood;
import org.firstinspires.ftc.teamcode.robot.subsystems.intake.Intake;
import org.firstinspires.ftc.teamcode.robot.subsystems.pinpoint.PoseStorage;
import org.firstinspires.ftc.teamcode.robot.subsystems.shooter.Shooter;
import org.firstinspires.ftc.teamcode.robot.subsystems.transfer.Transfer;
import org.firstinspires.ftc.teamcode.robot.subsystems.turret.Turret;

/**
 * The real robot for AutoExecutor, made from the subsystems TeleOp and ThreeTipAuto already use.
 *
 * Each loop: call update(), then AutoExecutor.update(). Call stop() from the OpMode's stop().
 */
public class RobotHardware implements AutoRobot {
    public final Follower follower;
    public final Shooter shooter;
    public final Turret turret;
    public final HiveWatcher hive;
    private final Intake intake;
    private final Transfer transfer;
    private final FlowerIntake flowerIntake;
    private final Hood hood;
    private final LimitedDrivetrain drivetrain;
    private final GoBildaPinpointDriver pinpoint; // the same one the follower reads
    private boolean off = false;

    /**
     * The turret must point straight ahead when this runs, because that becomes 0 degrees.
     *
     * @param maxDrivePower 1 for matches, less for slow tests
     * @param armDown       true only if the robot already stands in a FLOWER with its arm down
     */
    public RobotHardware(HardwareMap hardwareMap, boolean blueAlliance, Pose start, double maxDrivePower,
                         boolean armDown) {
        shooter = new Shooter(hardwareMap);
        intake = new Intake(hardwareMap);
        transfer = new Transfer(hardwareMap);
        turret = new Turret(hardwareMap);
        turret.thisIsStraightAhead();
        flowerIntake = new FlowerIntake(hardwareMap);
        flowerIntake.setDown(armDown);
        flowerIntake.update();
        hood = new Hood(hardwareMap);
        hive = new HiveWatcher(hardwareMap, blueAlliance, turret);

        drivetrain = new LimitedDrivetrain(new Mecanum(hardwareMap, Constants.drivetrainConfig), maxDrivePower);
        follower = new Follower(
                new PinpointLocalizer(hardwareMap, Constants.localizerConfig),
                drivetrain,
                new Foresight(Constants.foresightConfig));
        follower.setPose(start);
        follower.update();
        pinpoint = hardwareMap.get(GoBildaPinpointDriver.class, Constants.localizerConfig.name.get());
    }

    /** READY when all is well. From the last update(). */
    public String getPinpointStatus() {
        return pinpoint.getDeviceStatus().toString();
    }

    /** The Pinpoint can't be read, or one of its pods is unplugged. Then the position stops changing. */
    public boolean isPinpointFaulty() {
        switch (pinpoint.getDeviceStatus()) {
            case FAULT_BAD_READ:
            case FAULT_X_POD_NOT_DETECTED:
            case FAULT_Y_POD_NOT_DETECTED:
            case FAULT_NO_PODS_DETECTED:
                return true;
            default:
                return false;
        }
    }

    /** No power to the wheels for now. The path isn't lost. */
    public void setDrivingPaused(boolean paused) {
        drivetrain.setPaused(paused);
    }

    /** Call when AUTO starts, with what was chosen during init. */
    public void startMatch(boolean blueAlliance, Pose start) {
        hive.startOver(blueAlliance);
        follower.setPose(start);
    }

    /** During init: reads the camera and powers nothing. */
    public void updateCameraOnly(double nowSeconds) {
        hive.update(nowSeconds);
    }

    /** Reads the sensors and runs the motor controllers. Nothing in here waits. */
    public void update(double nowSeconds) {
        follower.update();
        hive.update(nowSeconds);
        PoseStorage.updateFromPedro(follower.pose()); // so TeleOp knows where we are
        if (off) return; // nothing may move on its own any more (G403)

        shooter.update();
        turret.update();
        flowerIntake.update();
    }

    /** For the OpMode's stop(). */
    public void stop() {
        turnOff();
        hive.stop();
    }

    @Override
    public void turnOff() {
        off = true;
        follower.stop();
        follower.update();
        shooter.setTargetRPM(0);
        shooter.update();
        intake.update(0);
        transfer.update(0);
        turret.stop();
    }

    // ----- AutoRobot -----

    @Override
    public Pose pose() {
        return follower.pose();
    }

    @Override
    public double inchesPerSecond() {
        return follower.velocity().linSpeed();
    }

    @Override
    public void follow(Path path) {
        follower.follow(path);
    }

    @Override
    public boolean pathDone() {
        return follower.atParametricEnd();
    }

    @Override
    public void stopDriving() {
        follower.stop();
    }

    @Override
    public void setIntake(double power) {
        intake.update(power);
    }

    @Override
    public void setFeed(double power) {
        transfer.update(power);
    }

    @Override
    public void setArmDown(boolean down) {
        flowerIntake.setDown(down);
    }

    @Override
    public void setShooterRPM(double rpm) {
        shooter.setTargetRPM(rpm);
    }

    @Override
    public double shooterErrorRPM() {
        return Math.abs(shooter.getTargetRPM() - shooter.getCurrentRPM());
    }

    @Override
    public void setTurretDegrees(double degrees) {
        turret.setTargetAngle(degrees);
    }

    @Override
    public double turretErrorDegrees() {
        return Math.abs(turret.getAngleError());
    }

    @Override
    public void setHoodDegrees(double degrees) {
        hood.setAngle(degrees);
    }

    @Override
    public boolean hoodReady() {
        return hood.isReady();
    }

    @Override
    public HiveState hiveState() {
        return hive.getState();
    }
}
