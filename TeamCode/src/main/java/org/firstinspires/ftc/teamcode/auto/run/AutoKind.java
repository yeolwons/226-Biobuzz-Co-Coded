package org.firstinspires.ftc.teamcode.auto.run;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.plan.PlannerSettings;

/**
 * Our three autos. They run the same code and only differ in these settings.
 * If shots from the two corners miss much more often than from the other spots, change true to false here.
 */
public enum AutoKind {
    /** The reliable fallback. Time to spare, so it shoots from the easier spots. */
    ONE_TIP(1, false),
    /** With today's slow pickups, only the corners leave time to fix a miss. */
    TWO_TIPS(2, true),
    /** Goes for 3, and settles for 2 when a third no longer fits. The corners are quickest. */
    ADAPTIVE(3, true);

    public final int mostTips;
    private final boolean shootFromCorners;

    AutoKind(int mostTips, boolean shootFromCorners) {
        this.mostTips = mostTips;
        this.shootFromCorners = shootFromCorners;
    }

    public void adjust(PlannerSettings settings) {
        settings.shootFromCorners = shootFromCorners;
        settings.tipBeatsPark = AutoConstants.TIP_BEATS_PARK;
    }
}
