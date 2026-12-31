package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.robot.Constants;

/**
 * Works out how many of our tags the front camera can see from a pose, from the official HIVE
 * drawing, the camera position in Constants and the Limelight 3A's 54.5 x 42 degree view.
 * It does not know about blur, lighting, or the HIVE frame getting in the way.
 */
class CameraView {
    private static final double HIVE_TILT = Math.toRadians(30);
    private static final double PIVOT_HEIGHT = 43.95;
    private static final double TAGS_FROM_PIVOT = 42.91 / 2 - (9.938 - 2.75);
    private static final double TAGS_BELOW_PIVOT = 2.9; // measured off the drawing
    private static final double[] TAG_X = {-6.5, -2.75, 2.75, 6.5};
    private static final double TAG_INCHES = 3.25;

    private static final double HALF_WIDTH = Math.tan(Math.toRadians(54.5 / 2));
    private static final double HALF_HEIGHT = Math.tan(Math.toRadians(42.0 / 2));
    private static final double PIXELS = 320 / HALF_WIDTH; // at 640 x 480

    // My own limits for a readable tag. Check them on the robot.
    private static final double MOST_TURNED_AWAY_DEGREES = 65;
    private static final double SMALLEST_PIXELS = 16;

    private static final double FRAMES_PER_SECOND = 20;

    /** Tags we can see on the CELL where we see the most. */
    static int tagsSeen(Pose robot, HiveCell raised) {
        return Math.max(tagsSeen(robot, HiveCell.FAR, raised == HiveCell.FAR),
                tagsSeen(robot, HiveCell.AUDIENCE, raised == HiveCell.AUDIENCE));
    }

    private static int tagsSeen(Pose robot, HiveCell cell, boolean up) {
        double sin = Math.sin(HIVE_TILT) * (up ? 1 : -1);
        double cos = Math.cos(HIVE_TILT);
        double side = cell == HiveCell.FAR ? 1 : -1;
        double tagY = AutoConstants.HIVE_Y_INCHES + side * (TAGS_FROM_PIVOT * cos + TAGS_BELOW_PIVOT * sin);
        double tagZ = PIVOT_HEIGHT + TAGS_FROM_PIVOT * sin - TAGS_BELOW_PIVOT * cos;

        double camX = robot.x() + Constants.LIMELIGHT_FORWARD_INCHES * Math.cos(robot.heading());
        double camY = robot.y() + Constants.LIMELIGHT_FORWARD_INCHES * Math.sin(robot.heading());
        double tilt = Math.toRadians(Constants.LIMELIGHT_TILT_UP_DEGREES);

        int seen = 0;
        for (double offset : TAG_X) {
            double dx = AutoConstants.HIVE_X_INCHES + offset - camX;
            double dy = tagY - camY;
            double dz = tagZ - Constants.LIMELIGHT_HEIGHT_INCHES;

            double ahead = dx * Math.cos(robot.heading()) + dy * Math.sin(robot.heading());
            double right = dx * Math.sin(robot.heading()) - dy * Math.cos(robot.heading());
            double out = ahead * Math.cos(tilt) + dz * Math.sin(tilt);
            double above = -ahead * Math.sin(tilt) + dz * Math.cos(tilt);
            if (out <= 0) continue;

            double edge = TAG_INCHES * 0.6 / out;
            boolean inView = Math.abs(right / out) + edge < HALF_WIDTH && Math.abs(above / out) + edge < HALF_HEIGHT;

            // The tag faces down and, when its CELL is up, away from the HIVE.
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double facing = -(dy * side * sin - dz * cos) / distance;
            double pixels = TAG_INCHES * PIXELS / out * facing;

            if (inView && facing > Math.cos(Math.toRadians(MOST_TURNED_AWAY_DEGREES)) && pixels >= SMALLEST_PIXELS) {
                seen++;
            }
        }
        return seen;
    }

    /** Most camera frames in a row, along this path, that show 2 or more of our tags. */
    static int framesInARow(Path path, boolean blueAlliance, HiveCell raised, double shiftY) {
        double[] seconds = PathTimer.secondsAlong(path);
        int best = 0;
        int run = 0;
        int step = 0;
        for (double time = 0; time <= seconds[seconds.length - 1]; time += 1 / FRAMES_PER_SECOND) {
            while (step < seconds.length - 1 && seconds[step] < time) step++;
            Pose pose = CollisionChecker.blueView(path.get((double) step / (seconds.length - 1)), blueAlliance);
            pose = pose.withY(pose.y() + shiftY);
            run = tagsSeen(pose, raised) >= 2 ? run + 1 : 0;
            best = Math.max(best, run);
        }
        return best;
    }
}
