package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.robot.Constants;

/**
 * Works out how many of our tags the turret camera can see while the turret aims at a CELL. Uses the
 * official HIVE drawing, the camera position in Constants and the Limelight 3A's 54.5 x 42 degree view.
 * It does not know about blur, lighting, or the HIVE frame getting in the way.
 */
public class CameraView {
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

    /**
     * Tags we can see on the CELL where we see the most.
     *
     * @param aimAt the CELL the turret aims at, or null to aim at the middle of the HIVE. The middle is
     *              best beside the HIVE, because then we see tags whichever CELL is up.
     */
    static int tagsSeen(Pose robot, HiveCell aimAt, HiveCell raised, Field field) {
        double turretX = robot.x() + Constants.TURRET_FORWARD_INCHES * Math.cos(robot.heading());
        double turretY = robot.y() + Constants.TURRET_FORWARD_INCHES * Math.sin(robot.heading());
        double aimY = aimAt == null ? field.blueHiveY : field.raisedOpeningY(aimAt);
        double aim = Math.atan2(aimY - turretY, field.blueHiveX - turretX);
        Pose camera = new Pose(
                turretX + Constants.LIMELIGHT_FORWARD_OF_TURRET_INCHES * Math.cos(aim),
                turretY + Constants.LIMELIGHT_FORWARD_OF_TURRET_INCHES * Math.sin(aim), aim);

        return Math.max(tagsOnCell(camera, HiveCell.FAR, raised == HiveCell.FAR, field),
                tagsOnCell(camera, HiveCell.AUDIENCE, raised == HiveCell.AUDIENCE, field));
    }

    /** Tags we can see on one CELL, with the turret at this angle (0 = robot front). */
    public static int tagsOn(HiveCell cell, Pose robot, double turretDegrees, HiveCell raised, Field field) {
        double aim = robot.heading() + Math.toRadians(turretDegrees);
        double cos = Math.cos(robot.heading());
        double sin = Math.sin(robot.heading());
        Pose camera = new Pose(
                robot.x() + Constants.TURRET_FORWARD_INCHES * cos + Constants.LIMELIGHT_FORWARD_OF_TURRET_INCHES * Math.cos(aim),
                robot.y() + Constants.TURRET_FORWARD_INCHES * sin + Constants.LIMELIGHT_FORWARD_OF_TURRET_INCHES * Math.sin(aim), aim);
        return tagsOnCell(camera, cell, raised == cell, field);
    }

    private static int tagsOnCell(Pose camera, HiveCell cell, boolean up, Field field) {
        double sin = Math.sin(HIVE_TILT) * (up ? 1 : -1);
        double cos = Math.cos(HIVE_TILT);
        double side = cell == HiveCell.FAR ? 1 : -1;
        double tagY = field.blueHiveY + side * (TAGS_FROM_PIVOT * cos + TAGS_BELOW_PIVOT * sin);
        double tagZ = PIVOT_HEIGHT + TAGS_FROM_PIVOT * sin - TAGS_BELOW_PIVOT * cos;

        double tilt = Math.toRadians(Constants.LIMELIGHT_TILT_UP_DEGREES);

        int seen = 0;
        for (double offset : TAG_X) {
            double dx = field.blueHiveX + offset - camera.x();
            double dy = tagY - camera.y();
            double dz = tagZ - Constants.LIMELIGHT_HEIGHT_INCHES;

            double ahead = dx * Math.cos(camera.heading()) + dy * Math.sin(camera.heading());
            double right = dx * Math.sin(camera.heading()) - dy * Math.cos(camera.heading());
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
}
