package org.firstinspires.ftc.teamcode.auto;

import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.CommandBuilder;
import com.qualcomm.robotcore.util.ElapsedTime;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Commands shared by our autos. None of them block: each one is checked once per loop. */
public class AutoCommands {

    /**
     * Waits until the shooter AND the turret are ready at the same moment.
     * If that takes longer than timeoutSeconds it gives up, and logs which one wasn't ready.
     */
    public static Command waitUntilReadyToShoot(BooleanSupplier shooterReady,
                                                BooleanSupplier turretReady,
                                                double timeoutSeconds,
                                                Consumer<String> log) {
        ElapsedTime timer = new ElapsedTime();

        return new CommandBuilder()
                .setStart(timer::reset)
                .setDone(() -> (shooterReady.getAsBoolean() && turretReady.getAsBoolean())
                        || timer.seconds() >= timeoutSeconds)
                .setEnd(endCondition -> {
                    boolean shooterOk = shooterReady.getAsBoolean();
                    boolean turretOk = turretReady.getAsBoolean();

                    log.accept(String.format(Locale.US, "Ready wait %.2f s%s%s",
                            timer.seconds(),
                            shooterOk ? "" : ", SHOOTER NOT READY",
                            turretOk ? "" : ", TURRET NOT READY"));
                });
    }
}
