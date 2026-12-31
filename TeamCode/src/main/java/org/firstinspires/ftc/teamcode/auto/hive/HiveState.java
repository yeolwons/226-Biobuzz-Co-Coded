package org.firstinspires.ftc.teamcode.auto.hive;

public enum HiveState {
    /** Tag heights have stopped changing, far CELL up. */
    FAR_UP,
    /** Tag heights have stopped changing, audience CELL up. */
    AUDIENCE_UP,
    /** Moving. Don't shoot. */
    SWINGING,
    /** We can't see our tags. This does NOT mean "no tip". */
    UNKNOWN
}
