package org.firstinspires.ftc.teamcode.auto.hive;

/** The two CELLS of our HIVE. One is always up and the other is down. */
public enum HiveCell {
    /** The CELL on the side away from the audience. */
    FAR,
    /** The CELL on the audience side. */
    AUDIENCE;

    public HiveCell opposite() {
        return this == FAR ? AUDIENCE : FAR;
    }

    /** Which of OUR cells this AprilTag is on, or null if it isn't our tag (manual section 9.9). */
    public static HiveCell ofTag(int tagId, boolean blueAlliance) {
        if (blueAlliance) {
            if (tagId >= 42 && tagId <= 45) return FAR;
            if (tagId >= 38 && tagId <= 41) return AUDIENCE;
        } else {
            if (tagId >= 30 && tagId <= 33) return FAR;
            if (tagId >= 34 && tagId <= 37) return AUDIENCE;
        }
        return null;
    }

    /** The CELL that is up when the match starts (manual field setup). */
    public static HiveCell raisedAtMatchStart(boolean blueAlliance) {
        return blueAlliance ? FAR : AUDIENCE;
    }
}
