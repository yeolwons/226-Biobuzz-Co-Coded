package org.firstinspires.ftc.teamcode.auto.run;

import static org.junit.Assert.assertEquals;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.drivetrain.Drivetrain;

import org.junit.Test;

import java.lang.reflect.Proxy;

public class LimitedDrivetrainTest {
    private DrivePowers sent;

    private LimitedDrivetrain limitedTo(double maxPower) {
        Drivetrain pretend = (Drivetrain) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{Drivetrain.class}, (proxy, method, args) -> {
                    if (method.getName().equals("drive")) sent = (DrivePowers) args[0];
                    return null;
                });
        return new LimitedDrivetrain(pretend, maxPower);
    }

    @Test
    public void slowsDownWithoutChangingDirection() {
        limitedTo(0.3).drive(new DrivePowers(0.8, 0.4, 0), false);
        assertEquals(0.2, sent.forward(), 0.001);
        assertEquals(0.1, sent.strafe(), 0.001);
    }

    @Test
    public void leavesSmallPowersAlone() {
        limitedTo(0.3).drive(new DrivePowers(0.1, -0.05, 0.05), false);
        assertEquals(0.1, sent.forward(), 0.001);
        assertEquals(-0.05, sent.strafe(), 0.001);
        assertEquals(0.05, sent.turn(), 0.001);
    }

    @Test
    public void pausedMeansNoPower() {
        LimitedDrivetrain drivetrain = limitedTo(1);
        drivetrain.setPaused(true);
        drivetrain.drive(new DrivePowers(0.8, 0.4, 0.1), false);
        assertEquals(0, sent.forward(), 0);
        assertEquals(0, sent.strafe(), 0);
        assertEquals(0, sent.turn(), 0);

        drivetrain.setPaused(false);
        drivetrain.drive(new DrivePowers(0.2, 0, 0), false);
        assertEquals(0.2, sent.forward(), 0.001);
    }
}
