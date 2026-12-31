package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.Field;

/**
 * Named spots on the field, in inches and degrees in the Pedro frame, for BLUE. Red uses the same
 * spots turned 180 degrees around the field's center, because the field is built that way.
 *
 * Route says which of these each route uses.
 */
public enum Place {
    // ----- Fast route (rllyfastthreetip.json) -----
    // Measured from whatever they belong to, so they stay right when FIELD_SIZE_INCHES changes:
    // the center for the HIVE and FLOWERS, or the wall the robot touches.
    /** Back against the far wall. The file has y = 135.14, which goes 1 in through a 141.5 in wall. */
    FAST_START(From.CENTER, 17.7, From.FAR_WALL, 7.34, 270),
    FAST_FLOWER_AUDIENCE(From.CENTER, 23.95, From.ZERO, 14.96, 270),
    /** Nose against the audience wall, side by the blue wall. Our partner's balls are here. */
    FAST_CORNER(From.FAR_WALL, 6.3, From.ZERO, 10.6, 270),
    FAST_FLOWER_SIDE(From.FAR_WALL, 16, From.CENTER, 23.75, 0),
    FAST_SHOOT_FAR(From.CENTER, 53.4, From.CENTER, 43.55, 45),
    /** Nose against the far wall, side by the blue wall. */
    FAST_GARDEN(From.FAR_WALL, 6.3, From.FAR_WALL, 10.6, 90),
    FAST_PARK(From.FAR_WALL, 8.45, From.CENTER, -22, 90),
    /** Better spots to shoot from than the two corners. See docs/phase-3.5-fast-route.md. */
    FAST_SHOOT_AUDIENCE(From.CENTER, 41, From.CENTER, -45, 270),
    FAST_SHOOT_LAST(From.CENTER, 45, From.CENTER, 45, 90),

    // ----- Backup route. Mostly the spots ThreeTipAuto drives to (PedroPaths). -----
    START(101, 135, 0),
    GARDEN_START(101, 135, 0),
    GARDEN_END(130, 135, 0),
    /** Lined up with the FLOWER, far enough back to lower the arm. */
    FLOWER_AUDIENCE_APPROACH(94, 24, 270),
    FLOWER_AUDIENCE(94, 15, 270),
    FLOWER_SIDE_APPROACH(118.5, 93, 0),
    FLOWER_SIDE(125.5, 93, 0),
    PARTNER_START(135, 77, 270),
    PARTNER_END(135, 67, 270),
    // Both shooting spots face the HIVE. ThreeTipAuto uses 270 at both.
    SHOOT_FAR(108.5, 121.5, 235),
    SHOOT_AUDIENCE(108.5, 23, 125),
    PARK(131.5, 46, 270);

    private enum From { ZERO, CENTER, FAR_WALL }

    private final From xFrom;
    private final double xInches;
    private final From yFrom;
    private final double yInches;

    /** On our field. */
    public final double blueX;
    public final double blueY;
    public final double blueHeadingDegrees;

    Place(double blueX, double blueY, double blueHeadingDegrees) {
        this(From.ZERO, blueX, From.ZERO, blueY, blueHeadingDegrees);
    }

    Place(From xFrom, double xInches, From yFrom, double yInches, double blueHeadingDegrees) {
        this.xFrom = xFrom;
        this.xInches = xInches;
        this.yFrom = yFrom;
        this.yInches = yInches;
        this.blueHeadingDegrees = blueHeadingDegrees;
        blueX = blueX(Field.OURS);
        blueY = blueY(Field.OURS);
    }

    public double blueX(Field field) {
        return position(xFrom, xInches, field);
    }

    public double blueY(Field field) {
        return position(yFrom, yInches, field);
    }

    private static double position(From from, double inches, Field field) {
        if (from == From.CENTER) return field.centerInches + inches;
        if (from == From.FAR_WALL) return field.sizeInches - inches; // back from the wall
        return inches;
    }

    /** True if the last part has to be straight, because of a FLOWER or a wall in front of us. */
    public boolean needsStraightApproach() {
        return this == FAST_FLOWER_AUDIENCE || this == FAST_FLOWER_SIDE || this == FAST_CORNER || this == FAST_GARDEN
                || this == FLOWER_AUDIENCE || this == FLOWER_SIDE;
    }

    /** Backup route only: for a FLOWER, the lined-up spot to stop at first. Otherwise null. */
    public Place approach() {
        if (this == FLOWER_AUDIENCE) return FLOWER_AUDIENCE_APPROACH;
        if (this == FLOWER_SIDE) return FLOWER_SIDE_APPROACH;
        return null;
    }
}
