package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;

/** The choices we make before the match. */
public class PlannerSettings {
    /** Go and park once we have this many tips. */
    public int targetTips = 3;
    public PartnerMode partnerMode = PartnerMode.DROPS;
    /** Only for SHOOTS: when their 4 balls should all be in. Agree this with the partner. */
    public double partnerShotsDoneSeconds = AutoConstants.PLAN_PARTNER_SHOTS_DONE_SECONDS;
    /** Which spots and paths to use. */
    public Route route = Route.FAST;
    /** First choice first. null = the route's own order. */
    public Source[] sourceOrder = null;
    /**
     * True: if we hold enough to finish a tip, shoot even when it makes us miss PARK. A TIP is 20 points
     * and PARK is 5. False: always leave in time to park.
     */
    public boolean tipBeatsPark = false;
    /**
     * True only if a sensor counts the balls we pick up. We don't have one yet. Without it the intake
     * can't stop at 4 (G407), so we never go for more balls than we have room for.
     */
    public boolean countsBalls = false;
    /** FAST only. See Route.shootingSpots(). In our autos, AutoKind sets this. Change it there. */
    public boolean shootFromCorners = true;
    /** Go and shoot once we hold this many, even if it won't finish the tip. */
    public int shootWhenHolding = AutoConstants.PLAN_SHOOT_WHEN_HOLDING;
    /**
     * True: after the balls we need, keep the rest for the next CELL. Needs a way to count shots.
     * False: always shoot everything we hold.
     */
    public boolean saveExtraBalls = false;

    Source[] order() {
        return sourceOrder != null ? sourceOrder : route.order;
    }
}
