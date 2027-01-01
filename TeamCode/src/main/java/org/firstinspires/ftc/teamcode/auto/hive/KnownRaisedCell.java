package org.firstinspires.ftc.teamcode.auto.hive;

/**
 * For TeleOp: which CELL is up, if the camera knows.
 *
 * It remembers the last CELL it clearly saw up, because from one side of the HIVE our tags are only
 * visible when the CELL on that side is up. It forgets when the HIVE starts to swing, and when the camera
 * stops working. If it remembers the wrong one, the camera sees the tags of the right one and corrects it.
 */
public class KnownRaisedCell {
    private HiveCell known;

    /** Call every loop. Returns null if we don't know. */
    public HiveCell update(HiveState seen, boolean cameraWorks) {
        if (!cameraWorks || seen == HiveState.SWINGING) {
            known = null;
        } else if (seen == HiveState.FAR_UP) {
            known = HiveCell.FAR;
        } else if (seen == HiveState.AUDIENCE_UP) {
            known = HiveCell.AUDIENCE;
        }
        return known;
    }
}
