package org.firstinspires.ftc.teamcode.auto;

import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.CommandBuilder;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.util.ElapsedTime;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Commands shared by our autos. None of them block: each one is checked once per loop. */
public class AutoCommands {

    /**
     * Follows a path, but never for longer than timeoutSeconds.
     * If the path doesn't finish (timeout, or the command is interrupted) the wheels are stopped.
     * If it does finish, Pedro holds the end position like it normally does.
     */
    public static Command followWithTimeout(Follower follower,
                                            Path path,
                                            String name,
                                            double timeoutSeconds,
                                            Consumer<String> log) {
        ElapsedTime timer = new ElapsedTime();

        return new CommandBuilder()
                .setStart(() -> {
                    timer.reset();
                    follower.follow(path);
                })
                .setDone(() -> follower.atParametricEnd() || timer.seconds() >= timeoutSeconds)
                .setEnd(endCondition -> {
                    boolean finished = follower.atParametricEnd();
                    if (!finished) {
                        follower.stop(); // the wheels stop on the next follower.update()
                    }

                    log.accept(String.format(Locale.US, "%s %.2f s%s",
                            name, timer.seconds(), finished ? "" : ", DID NOT FINISH"));
                });
    }

    /**
     * Waits until the shooter, the turret AND the hood are ready at the same moment.
     * If that takes longer than timeoutSeconds it gives up, and logs which one wasn't ready.
     */
    public static Command waitUntilReadyToShoot(BooleanSupplier shooterReady,
                                                BooleanSupplier turretReady,
                                                BooleanSupplier hoodReady,
                                                double timeoutSeconds,
                                                Consumer<String> log) {
        ElapsedTime timer = new ElapsedTime();

        return new CommandBuilder()
                .setStart(timer::reset)
                .setDone(() -> (shooterReady.getAsBoolean() && turretReady.getAsBoolean()
                        && hoodReady.getAsBoolean())
                        || timer.seconds() >= timeoutSeconds)
                .setEnd(endCondition -> {
                    boolean shooterOk = shooterReady.getAsBoolean();
                    boolean turretOk = turretReady.getAsBoolean();

                    log.accept(String.format(Locale.US, "Ready wait %.2f s%s%s%s",
                            timer.seconds(),
                            shooterOk ? "" : ", SHOOTER NOT READY",
                            turretOk ? "" : ", TURRET NOT READY",
                            hoodReady.getAsBoolean() ? "" : ", HOOD NOT READY"));
                });
    }

    /** Waits until the robot is this far from where it was when the command started. */
    public static Command waitUntilMoved(Follower follower, double inches) {
        AtomicReference<Pose> startPose = new AtomicReference<>();

        return new CommandBuilder()
                .setStart(() -> startPose.set(follower.pose()))
                .setDone(() -> follower.pose().distance(startPose.get()) >= inches);
    }
}
