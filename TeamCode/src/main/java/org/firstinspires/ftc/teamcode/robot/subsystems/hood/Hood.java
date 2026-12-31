package org.firstinspires.ftc.teamcode.robot.subsystems.hood;

import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.ShotTable;
import org.firstinspires.ftc.teamcode.robot.Constants;
import org.firstinspires.ftc.teamcode.robot.utils.Subsystem;

/**
 * The shooter's hood. NOT BUILT YET.
 *
 * While USE_ADJUSTABLE_HOOD is false this does nothing and is always ready, so the robot works with
 * the fixed hood and no hood servo in its configuration.
 *
 * AutoExecutor and "Shooting Spot Test" set the angle. TeleOp and ThreeTipAuto don't yet, so with the
 * adjustable hood on, ThreeTipAuto would wait at every shot for a hood that never moves.
 */
public class Hood implements Subsystem {
    private final Servo servo; // null with the fixed hood
    private final ElapsedTime sinceMoved = new ElapsedTime();
    private double targetDegrees = Double.NaN;

    public Hood(HardwareMap hardwareMap) {
        if (!AutoConstants.USE_ADJUSTABLE_HOOD) {
            servo = null;
            return;
        }

        boolean filledIn = !Double.isNaN(AutoConstants.HOOD_MIN_DEGREES + AutoConstants.HOOD_MAX_DEGREES
                + AutoConstants.HOOD_SERVO_AT_MIN + AutoConstants.HOOD_SERVO_AT_MAX
                + AutoConstants.HOOD_MOVE_SECONDS);
        if (!filledIn || Constants.hoodServo == null) {
            throw new IllegalStateException("The adjustable hood is on, but its TODO values aren't filled in. "
                    + "See HOOD_ in AutoConstants and hoodServo in Constants.");
        }
        ShotTable.fromConstants(); // stops here if HOOD_SHOTS isn't filled in
        servo = hardwareMap.get(Servo.class, Constants.hoodServo);
    }

    /** Does nothing with the fixed hood, or when the angle is NaN. */
    public void setAngle(double degrees) {
        if (servo == null || Double.isNaN(degrees)) return;

        double safe = Math.max(AutoConstants.HOOD_MIN_DEGREES, Math.min(AutoConstants.HOOD_MAX_DEGREES, degrees));
        if (safe == targetDegrees) return;

        targetDegrees = safe;
        sinceMoved.reset();
        double part = (safe - AutoConstants.HOOD_MIN_DEGREES)
                / (AutoConstants.HOOD_MAX_DEGREES - AutoConstants.HOOD_MIN_DEGREES);
        servo.setPosition(AutoConstants.HOOD_SERVO_AT_MIN
                + (AutoConstants.HOOD_SERVO_AT_MAX - AutoConstants.HOOD_SERVO_AT_MIN) * part);
    }

    /** The servo can't tell us where it is, so we wait as long as its longest move takes. */
    public boolean isReady() {
        if (servo == null) return true;
        return !Double.isNaN(targetDegrees) && sinceMoved.seconds() >= AutoConstants.HOOD_MOVE_SECONDS;
    }
}
