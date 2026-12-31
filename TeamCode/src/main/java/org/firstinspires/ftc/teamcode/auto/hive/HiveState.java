package org.firstinspires.ftc.teamcode.auto.hive;

public enum HiveState {
    /** Not moving, far CELL up. */
    FAR_UP,
    /** Not moving, audience CELL up. */
    AUDIENCE_UP,
    /** Moving. Don't shoot. */
    SWINGING,
    /** We can't see our tags. This does NOT mean "no tip". */
    UNKNOWN
}
