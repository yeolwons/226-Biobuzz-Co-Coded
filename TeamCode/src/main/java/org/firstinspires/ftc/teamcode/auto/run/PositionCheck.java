package org.firstinspires.ftc.teamcode.auto.run;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;

/**
 * Do we really know where we are? A Pinpoint with a loose cable says 0, 0, 0, or keeps saying the same
 * thing. Without this check the robot would believe that and drive into the HIVE.
 *
 * One bad reading is fine: the robot waits for the next good one. After POSITION_LOST_SECONDS of bad
 * readings the position is lost for good.
 */
public class PositionCheck {
    public enum Result {
        /** The Pinpoint hasn't taken over the start position yet, so give it again. */
        WAIT,
        OK,
        /** A bad reading. Don't use it, and don't power the wheels. */
        UNSURE,
        LOST
    }

    private final Pose start;
    private Result result = Result.WAIT;
    private Pose lastGood;
    private double lastGoodSeconds;

    /** @param start where the robot stands when the auto starts */
    public PositionCheck(Pose start) {
        this.start = start;
    }

    /**
     * Call every loop.
     *
     * @param sensorFault the Pinpoint itself says that something is wrong
     */
    public Result update(double seconds, Pose pose, boolean sensorFault) {
        if (result == Result.LOST) return result;

        boolean good = !sensorFault && !isAllZeros(pose) && (result == Result.WAIT ? isStart(pose) : isPossible(seconds, pose));
        if (good) {
            result = Result.OK;
            lastGood = pose;
            lastGoodSeconds = seconds;
        } else if (result == Result.WAIT) {
            if (seconds >= AutoConstants.POSITION_CHECK_SECONDS) result = Result.LOST;
        } else {
            boolean tooLong = seconds - lastGoodSeconds > AutoConstants.POSITION_LOST_SECONDS;
            result = tooLong ? Result.LOST : Result.UNSURE;
        }
        return result;
    }

    /** What a failed read looks like. No spot on our route is there. */
    private static boolean isAllZeros(Pose pose) {
        return pose.x() == 0 && pose.y() == 0 && pose.heading() == 0;
    }

    private boolean isStart(Pose pose) {
        double degreesOff = Math.toDegrees(Math.IEEEremainder(pose.heading() - start.heading(), 2 * Math.PI));
        return pose.distance(start) < AutoConstants.AT_PLACE_INCHES
                && Math.abs(degreesOff) < AutoConstants.AT_PLACE_DEGREES;
    }

    /** Could we have driven here since the last good reading? False too if it isn't a number. */
    private boolean isPossible(double seconds, Pose pose) {
        double canHaveDriven = (seconds - lastGoodSeconds) * AutoConstants.TOP_SPEED_FORWARD_INCHES_PER_SECOND;
        return pose.distance(lastGood) < canHaveDriven + AutoConstants.POSITION_JUMP_INCHES;
    }
}
