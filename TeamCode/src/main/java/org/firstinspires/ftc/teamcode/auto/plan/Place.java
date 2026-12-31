package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;

/**
 * Named spots on the field, in inches and degrees in the Pedro frame, for BLUE.
 * They are the spots ThreeTipAuto already drives to (PedroPaths). Red uses the same spots turned
 * 180 degrees around the field center, because the field is built that way.
 */
public enum Place {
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
    // Both shooting spots face the HIVE, so the front camera sees the CELL we shoot at.
    // ThreeTipAuto uses 270 at both.
    SHOOT_FAR(108.5, 121.5, 235),
    SHOOT_AUDIENCE(108.5, 23, 125),
    PARK(131.5, 46, 270);

    public final double blueX;
    public final double blueY;
    public final double blueHeadingDegrees;

    Place(double blueX, double blueY, double blueHeadingDegrees) {
        this.blueX = blueX;
        this.blueY = blueY;
        this.blueHeadingDegrees = blueHeadingDegrees;
    }

    /** For a FLOWER, the lined-up spot to stop at first. Otherwise null. */
    public Place approach() {
        if (this == FLOWER_AUDIENCE) return FLOWER_AUDIENCE_APPROACH;
        if (this == FLOWER_SIDE) return FLOWER_SIDE_APPROACH;
        return null;
    }

    /** Spots we can shoot from into this CELL. "Blue view" means red has been turned to match blue. */
    public static Place[] shootingSpotsFor(HiveCell blueViewCell) {
        return blueViewCell == HiveCell.FAR
                ? new Place[]{START, SHOOT_FAR}
                : new Place[]{SHOOT_AUDIENCE, FLOWER_AUDIENCE};
    }
}
