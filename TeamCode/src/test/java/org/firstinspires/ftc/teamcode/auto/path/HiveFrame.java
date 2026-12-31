package org.firstinspires.ftc.teamcode.auto.path;

import org.firstinspires.ftc.teamcode.auto.Field;

/**
 * The real HIVE frame, for paths that drive under it. From official Figures 9-8 and 9-10.
 *
 * Seen from above: a bar on the floor on the red side and one on the blue side, running toward the
 * audience. Between them the floor is open. From each end of a bar, a leg goes up. The legs lean in
 * toward the middle both ways, so they stick out over the open floor at the robot's height.
 */
class HiveFrame {
    // Printed in the manual
    static final double WIDTH_INCHES = 49.46;
    static final double DEPTH_INCHES = 38.95;
    static final double PIVOT_HEIGHT_INCHES = 43.95;
    static final double LOWEST_CELL_INCHES = 30.6;

    // Measured off Figure 9-10, using its printed sizes for scale. Good to about half an inch.
    private static final double BAR_WIDTH = 2.2;
    private static final double LEG_HALF_WIDTH = 1.1;
    private static final double LEG_LEAN_X_PER_INCH_UP = 0.272;
    private static final double LEG_LEAN_Y_PER_INCH_UP = 0.457;

    /** Legs matter up to here: the robot's 13.8 in, plus about 2 in for a camera or hood on top. */
    static final double CHECK_HEIGHT_INCHES = 16;

    /** Inches from a point on the robot's outline to the nearest bar or leg. Negative inside. */
    static double distance(double x, double y, Field field) {
        // The frame is the same on all four corners, so fold everything into one corner.
        double dx = Math.abs(x - field.centerInches);
        double dy = Math.abs(y - field.centerInches);

        double barOuter = WIDTH_INCHES / 2;
        double barInner = barOuter - BAR_WIDTH;
        double overX = Math.max(barInner - dx, dx - barOuter);
        double overY = dy - DEPTH_INCHES / 2;
        double toBar = overX <= 0 && overY <= 0 ? Math.max(overX, overY)
                : Math.hypot(Math.max(overX, 0), Math.max(overY, 0));

        double footX = barOuter - BAR_WIDTH / 2;
        double footY = DEPTH_INCHES / 2 - LEG_HALF_WIDTH;
        double topX = footX - LEG_LEAN_X_PER_INCH_UP * CHECK_HEIGHT_INCHES;
        double topY = footY - LEG_LEAN_Y_PER_INCH_UP * CHECK_HEIGHT_INCHES;
        double toLeg = distanceToLine(dx, dy, footX, footY, topX, topY) - LEG_HALF_WIDTH;

        return Math.min(toBar, toLeg);
    }

    /** The old rule: treat everything between the bars as solid. */
    static double distanceToSolidBlock(double x, double y, Field field) {
        double dx = Math.abs(x - field.centerInches) - WIDTH_INCHES / 2;
        double dy = Math.abs(y - field.centerInches) - DEPTH_INCHES / 2;
        if (dx <= 0 && dy <= 0) return Math.max(dx, dy);
        return Math.hypot(Math.max(dx, 0), Math.max(dy, 0));
    }

    private static double distanceToLine(double x, double y, double x1, double y1, double x2, double y2) {
        double lengthSquared = (x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1);
        double part = ((x - x1) * (x2 - x1) + (y - y1) * (y2 - y1)) / lengthSquared;
        part = Math.max(0, Math.min(1, part));
        return Math.hypot(x - x1 - part * (x2 - x1), y - y1 - part * (y2 - y1));
    }
}
