package org.firstinspires.ftc.teamcode.auto;

import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;

/**
 * The size of the field and where things are on it. Everything that needs the field's size or
 * center gets it from here.
 *
 * Positions are in inches in the Pedro frame: (0, 0) is the corner between the audience wall and
 * the red wall. Blue is on the right. Everything on the field is placed from its CENTER, because
 * the tiles are trimmed to sit in the middle of the walls (official field setup guide, 7.2-7.4).
 */
public class Field {
    /** The field we play on. Change its size in AutoConstants. */
    public static final Field OURS = new Field(AutoConstants.FIELD_SIZE_INCHES);

    // From the official drawings (manual section 9).
    private static final double HIVE_CENTER_TO_CENTER_INCHES = 25.5;
    private static final double TILE_INCHES = 24;
    /** From the HIVE's middle to the middle of the raised CELL's opening. Worked out from Figure 9-10. */
    private static final double RAISED_OPENING_FROM_CENTER_INCHES = 16.5;
    /** From the wall to the middle of a FLOWER's opening. */
    private static final double FLOWER_FROM_WALL_INCHES = 2.4;

    /** Inside of one wall to the inside of the opposite wall. */
    public final double sizeInches;
    /** The middle of the field, the same in x and y. */
    public final double centerInches;

    /** Middle of the BLUE HIVE, where it pivots. */
    public final double blueHiveX;
    public final double blueHiveY;

    /** The FLOWERS on blue's side: one on the audience wall, one on the blue wall. */
    public final double audienceFlowerX;
    public final double audienceFlowerY = FLOWER_FROM_WALL_INCHES;
    public final double sideFlowerX;
    public final double sideFlowerY;

    public Field(double sizeInches) {
        this.sizeInches = sizeInches;
        centerInches = sizeInches / 2;
        blueHiveX = centerInches + HIVE_CENTER_TO_CENTER_INCHES / 2;
        blueHiveY = centerInches;
        audienceFlowerX = centerInches + TILE_INCHES;
        sideFlowerX = sizeInches - FLOWER_FROM_WALL_INCHES;
        sideFlowerY = centerInches + TILE_INCHES;
    }

    /** The y of the middle of a CELL's opening, when that CELL is up. Its x is blueHiveX. */
    public double raisedOpeningY(HiveCell cell) {
        return blueHiveY + (cell == HiveCell.FAR ? 1 : -1) * RAISED_OPENING_FROM_CENTER_INCHES;
    }

    /** Turns an x or a y 180 degrees around the middle. This is how blue spots become red ones. */
    public double turn(double xOrY) {
        return sizeInches - xOrY;
    }
}
