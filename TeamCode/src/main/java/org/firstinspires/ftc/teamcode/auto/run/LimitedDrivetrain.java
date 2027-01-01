package org.firstinspires.ftc.teamcode.auto.run;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.drivetrain.Drivetrain;

import java.util.Map;

/** Drives like the drivetrain it's given, but never with more power than the limit. For slow tests. */
public class LimitedDrivetrain implements Drivetrain {
    private final Drivetrain drivetrain;
    private final double maxPower;
    private boolean paused = false;

    /** @param maxPower 1 is full power, 0.3 is 30% */
    public LimitedDrivetrain(Drivetrain drivetrain, double maxPower) {
        this.drivetrain = drivetrain;
        this.maxPower = maxPower;
    }

    /** While paused the wheels get no power. The follower keeps its path, so it can go on afterwards. */
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    @Override
    public void drive(DrivePowers powers, boolean manual) {
        if (paused) {
            drivetrain.drive(new DrivePowers(0, 0, 0), manual);
            return;
        }
        // The busiest wheel gets the sum of all three.
        double busiest = Math.abs(powers.forward()) + Math.abs(powers.strafe()) + Math.abs(powers.turn());
        double scale = busiest > maxPower ? maxPower / busiest : 1;
        drivetrain.drive(new DrivePowers(powers.forward() * scale, powers.strafe() * scale, powers.turn() * scale), manual);
    }

    @Override
    public double maxScaling(DrivePowers current, DrivePowers delta) {
        return drivetrain.maxScaling(current, delta);
    }

    @Override
    public void stop() {
        drivetrain.stop();
    }

    @Override
    public void stop(boolean brake) {
        drivetrain.stop(brake);
    }

    @Override
    public Map<String, Object> debug() {
        return drivetrain.debug();
    }

    @Override
    public double interpolateAcceleration(double xRadius, double yRadius, double theta) {
        return drivetrain.interpolateAcceleration(xRadius, yRadius, theta);
    }

    @Override
    public double interpolateVelocity(double xRadius, double yRadius, double theta) {
        return drivetrain.interpolateVelocity(xRadius, yRadius, theta);
    }
}
