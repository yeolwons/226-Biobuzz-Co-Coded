package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;

/**
 * Named spots on the field, in inches in the Pedro frame, for BLUE.
 * They are the same points ThreeTipAuto already drives to (PedroPaths). Red uses the same spots
 * turned 180 degrees around the field center, because the field is built that way.
 */
public enum Place {
    START(101, 135),
    GARDEN_START(101, 135),
    GARDEN_END(130, 135),
    FLOWER_AUDIENCE(94, 15),
    FLOWER_SIDE(125.5, 93),
    PARTNER_START(135, 77),
    PARTNER_END(135, 67),
    SHOOT_FAR(108.5, 121.5),
    SHOOT_AUDIENCE(108.5, 23),
    PARK(131.5, 46);

    public final double blueX;
    public final double blueY;

    Place(double blueX, double blueY) {
        this.blueX = blueX;
        this.blueY = blueY;
    }

    /** Spots we can shoot from into this CELL. "Blue view" means red has been turned to match blue. */
    public static Place[] shootingSpotsFor(HiveCell blueViewCell) {
        return blueViewCell == HiveCell.FAR
                ? new Place[]{START, SHOOT_FAR}
                : new Place[]{SHOOT_AUDIENCE, FLOWER_AUDIENCE};
    }
}
