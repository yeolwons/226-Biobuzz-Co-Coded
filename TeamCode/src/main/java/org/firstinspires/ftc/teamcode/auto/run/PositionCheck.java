package org.firstinspires.ftc.teamcode.auto.run;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;

/**
 * Do we really know where we are? A Pinpoint with a loose cable says 0, 0, 0. Without this check the robot
 * would believe that and drive into the HIVE. Once the position is lost, it stays lost.
 */
public class PositionCheck {
    public enum Result { WAIT, OK, LOST }

    private final Pose start;
    private Result result = Result.WAIT;
    private Pose last;
    private double lastSeconds;

    /** @param start where the robot stands when the auto starts */
    public PositionCheck(Pose start) {
        this.start = start;
    }

    /** Call every loop. WAIT means the Pinpoint hasn't taken over the start position yet, so give it again. */
    public Result update(double seconds, Pose pose) {
        if (result == Result.WAIT) {
            double degreesOff = Math.toDegrees(Math.IEEEremainder(pose.heading() - start.heading(), 2 * Math.PI));
            boolean right = pose.distance(start) < AutoConstants.AT_PLACE_INCHES
                    && Math.abs(degreesOff) < AutoConstants.AT_PLACE_DEGREES;
            if (right) {
                result = Result.OK;
            } else if (seconds >= AutoConstants.POSITION_CHECK_SECONDS) {
                result = Result.LOST;
            }
        } else if (result == Result.OK) {
            double canHaveDriven = (seconds - lastSeconds) * AutoConstants.TOP_SPEED_FORWARD_INCHES_PER_SECOND;
            boolean possible = pose.distance(last) < canHaveDriven + AutoConstants.POSITION_JUMP_INCHES;
            if (!possible) result = Result.LOST; // also when the position isn't a number
        }
        last = pose;
        lastSeconds = seconds;
        return result;
    }
}
