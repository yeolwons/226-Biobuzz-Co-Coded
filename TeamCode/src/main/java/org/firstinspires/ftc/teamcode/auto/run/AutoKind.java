package org.firstinspires.ftc.teamcode.auto.run;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.plan.PlannerSettings;

/** Our three autos. They run the same code and only differ in these settings. */
public enum AutoKind {
    /** The reliable fallback. Time to spare, so it shoots from the easier spots. */
    ONE_TIP(1, false),
    /** The easier spots get 2 tips as often as the corners do, so there's no reason to take the hard shots. */
    TWO_TIPS(2, false),
    /** Goes for 3, and settles for 2 when a third no longer fits. Only the corners are quick enough. */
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
