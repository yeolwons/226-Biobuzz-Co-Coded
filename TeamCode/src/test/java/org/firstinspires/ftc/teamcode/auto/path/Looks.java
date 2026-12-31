package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.plan.Place;

/** For the simulator: on which drives does the front camera get a long enough look at the HIVE? */
public class Looks {
    private static final boolean[][][] SEES =
            new boolean[Place.values().length][Place.values().length][HiveCell.values().length];

    static {
        PathLibrary paths = new PathLibrary(true, Field.OURS);
        for (Place from : Place.values()) {
            for (Place to : Place.values()) {
                Path path = paths.get(from, to.approach() == null ? to : to.approach());
                if (path == null) continue;
                for (HiveCell raised : HiveCell.values()) {
                    SEES[from.ordinal()][to.ordinal()][raised.ordinal()] =
                            CameraView.framesInARow(path, raised, Field.OURS) >= 2 * AutoConstants.HIVE_FRAMES_TO_CONFIRM;
                }
            }
        }
    }

    public static boolean sees(Place from, Place to, HiveCell raised) {
        return SEES[from.ordinal()][to.ordinal()][raised.ordinal()];
    }
}
