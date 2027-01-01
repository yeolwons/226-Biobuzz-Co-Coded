package org.firstinspires.ftc.teamcode.auto.run;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.hive.HiveState;

/**
 * Everything AutoExecutor can ask the robot to do or tell it. RobotHardware is the real one. The
 * laptop tests use a pretend one, so the same executor code runs in both.
 */
public interface AutoRobot {
    // ----- Driving -----
    Pose pose();

    double inchesPerSecond();

    /** Start following this path. Replaces the one we're on. */
    void follow(Path path);

    boolean pathDone();

    /** Wheels off. */
    void stopDriving();

    /** Everything off, and it stays off: wheels, intake, feed, shooter and turret. */
    void turnOff();

    // ----- Balls -----
    /** 1 is full power in, 0 is off. */
    void setIntake(double power);

    /** The transfer, which pushes balls into the shooter. 1 is full power, 0 is off. */
    void setFeed(double power);

    /** The flower intake arm. It is a servo, so it can't tell us when it gets there. */
    void setArmDown(boolean down);

    // ----- Shooting -----
    void setShooterRPM(double rpm);

    /** How far off the target speed. Always positive. */
    double shooterErrorRPM();

    /** 0 = robot front, counterclockwise is positive. */
    void setTurretDegrees(double degrees);

    /** How far off the target angle. Always positive. */
    double turretErrorDegrees();

    /** NaN with the fixed hood. */
    void setHoodDegrees(double degrees);

    boolean hoodReady();

    // ----- HIVE -----
    HiveState hiveState();
}
