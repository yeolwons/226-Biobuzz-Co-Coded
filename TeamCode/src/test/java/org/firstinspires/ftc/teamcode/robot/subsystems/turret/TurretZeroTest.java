package org.firstinspires.ftc.teamcode.robot.subsystems.turret;

import static org.junit.Assert.assertEquals;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.junit.Test;

import java.lang.reflect.Proxy;

/** Found in the final review: a turret straightened by hand after Init was off by that much all match. */
public class TurretZeroTest {
    private int ticks = 0;
    private DcMotor.RunMode mode;

    /** A pretend motor that only knows its position and its mode. */
    private Turret turret() {
        DcMotorEx motor = (DcMotorEx) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{DcMotorEx.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getCurrentPosition")) return ticks;
                    if (method.getName().equals("setMode")) {
                        mode = (DcMotor.RunMode) args[0];
                        if (mode == DcMotor.RunMode.STOP_AND_RESET_ENCODER) ticks = 0;
                    }
                    return null;
                });
        HardwareMap map = new HardwareMap(null, null) {
            @Override
            public <T> T get(Class<? extends T> type, String name) {
                return type.cast(motor);
            }
        };
        return new Turret(map);
    }

    @Test
    public void straightenedAfterInitIsStillZeroAtStart() {
        ticks = 93; // 30 degrees off when Init is pressed
        Turret turret = turret();
        turret.thisIsStraightAhead();
        ticks = -93; // someone turns it straight by hand
        assertEquals(-30, turret.getCurrentAngle(), 0.2);

        turret.thisIsStraightAhead(); // Start
        assertEquals(0, turret.getCurrentAngle(), 0);
        assertEquals("the motor must be able to move again", DcMotor.RunMode.RUN_WITHOUT_ENCODER, mode);
    }
}
