package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Everything we believe about the match right now. The planner only reads this.
 *
 * "Load" is how full the raised CELL is, counted in POLLEN. The field calibration says 8 POLLEN
 * tips it, and so do 3 NECTAR + 3 POLLEN, so one NECTAR counts as 5/3 of a POLLEN.
 */
public class WorldState {
    public final boolean blueAlliance;
    private final Field field = Field.OURS;

    private double elapsedSeconds = 0;
    private double x;
    private double y;
    private int pollenHeld = 4; // preloads
    private final Map<Source, Integer> remaining = new EnumMap<>(Source.class);
    private final Set<Source> triedAndFailed = EnumSet.noneOf(Source.class);
    private boolean wasBlocked = false;

    private HiveState hiveState = HiveState.UNKNOWN;
    private HiveCell raisedCell;
    private double cellLoad = AutoConstants.STARTING_NECTAR * AutoConstants.NECTAR_LOAD;
    private int tips = 0;
    private boolean lastTipAssumed = false; // true until the camera agrees
    private double loadBeforeLastTip = 0;   // so a wrong guess can be taken back
    private boolean fixingAMiss = false; // true from when we notice a miss until the next tip
    private boolean partnerShotsCounted;
    private final double partnerShotsDoneSeconds;

    private double lastShotSeconds = Double.NEGATIVE_INFINITY;
    private double lastSwingSeconds = Double.NEGATIVE_INFINITY;
    private double swingStartedSeconds = Double.NaN;
    private boolean sawSwing = false;
    private double lastSeenSteadySeconds = Double.NEGATIVE_INFINITY; // same CELL still up

    private final boolean partnerShoots;
    private boolean anyShots = false;
    private boolean cameraChecked = false; // it has agreed with us at least once
    private String cameraProblem = null;   // not null: ignore the camera for the rest of the match

    public WorldState(boolean blueAlliance, PlannerSettings settings) {
        this.blueAlliance = blueAlliance;
        raisedCell = HiveCell.raisedAtMatchStart(blueAlliance);

        for (Source source : Source.values()) {
            remaining.put(source, Source.STARTING_POLLEN);
        }
        if (settings.partnerMode != PartnerMode.DROPS) {
            remaining.put(Source.PARTNER, 0);
        }
        partnerShoots = settings.partnerMode == PartnerMode.SHOOTS;
        partnerShotsCounted = !partnerShoots;
        partnerShotsDoneSeconds = settings.partnerShotsDoneSeconds;
        setBlueViewPosition(settings.route.start.blueX, settings.route.start.blueY);
    }

    // ----- Updates: call these as things happen -----

    /** Real field position. */
    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /** Position in blue view: for red, turned 180 degrees so it matches the blue spots. */
    public void setBlueViewPosition(double blueX, double blueY) {
        setPosition(blueAlliance ? blueX : field.turn(blueX), blueAlliance ? blueY : field.turn(blueY));
    }

    /** Call after every pickup, even if we got 0. If the source ran out, also call sourceIsEmpty(). */
    public void collected(Source source, int balls) {
        pollenHeld = Math.min(AutoConstants.MAX_BALLS_HELD, pollenHeld + balls);
        remaining.put(source, Math.max(0, remaining.get(source) - balls));
    }

    /** We tried this source and it is no longer worth visiting. */
    public void sourceIsEmpty(Source source) {
        remaining.put(source, 0);
    }

    /**
     * We couldn't get there. Something may have been in the way for a moment, so try the other sources
     * first and this one again later. After a second failure, forget it.
     */
    public void couldNotReach(Source source) {
        if (!triedAndFailed.add(source)) sourceIsEmpty(source);
    }

    /** Something stopped us, so we may not be on our normal paths any more. */
    public void driveFailed() {
        wasBlocked = true;
    }

    public boolean wasBlocked() {
        return wasBlocked;
    }

    public boolean hasFailedBefore(Source source) {
        return triedAndFailed.contains(source);
    }

    /** One ball has left the robot. We hope it went in; the HIVE tells us later if it didn't. */
    public void shotFired() {
        pollenHeld = Math.max(0, pollenHeld - 1);
        cellLoad += 1;
        anyShots = true;
        lastShotSeconds = elapsedSeconds;
    }

    /** We stopped feeding partway through a ball, so it may still be in the robot. Count it as held (G407). */
    public void lastBallMayStillBeHeld() {
        pollenHeld = Math.min(AutoConstants.MAX_BALLS_HELD, pollenHeld + 1);
    }

    /**
     * Call every loop with the time and what the HIVE tracker says.
     * When we can see the HIVE we believe it. When we can't, we go by shots fired and time.
     */
    public void update(double elapsedSeconds, HiveState seen) {
        this.elapsedSeconds = elapsedSeconds;
        countPartnerShots();

        if (seen != HiveState.SWINGING) {
            swingStartedSeconds = Double.NaN;
        } else if (Double.isNaN(swingStartedSeconds)) {
            swingStartedSeconds = elapsedSeconds;
        }
        hiveState = checkCamera(seen);

        if (hiveState == HiveState.SWINGING) {
            // Only a nearly full CELL can tip. Anything else is a shaky picture.
            if (isNearlyFull()) {
                sawSwing = true;
                lastSwingSeconds = elapsedSeconds;
            }
        } else if (hiveState == HiveState.UNKNOWN) {
            guessWithoutCamera();
        } else {
            sawSwing = false;
            believeCamera(hiveState == HiveState.FAR_UP ? HiveCell.FAR : HiveCell.AUDIENCE);
        }
    }

    /**
     * A camera that reads wrong is worse than no camera. A bent mount or wrong tag heights could make us
     * wait forever, or think the HIVE tipped. We know how the HIVE is set when the match starts, so the
     * camera has to show that before we believe it. If it says something impossible, we ignore it from
     * then on and go by our shots.
     */
    private HiveState checkCamera(HiveState seen) {
        if (cameraProblem != null || seen == HiveState.UNKNOWN) return HiveState.UNKNOWN;

        double swinging = elapsedSeconds - swingStartedSeconds;
        boolean canHaveTipped = anyShots
                || (partnerShoots && elapsedSeconds > AutoConstants.PARTNER_CANT_TIP_BEFORE_SECONDS);

        if (seen == HiveState.SWINGING) {
            if (!canHaveTipped && swinging > AutoConstants.CAMERA_WRONG_SECONDS) {
                cameraProblem = "it says the HIVE is moving, before any shot";
            } else if (swinging > AutoConstants.HIVE_STUCK_SECONDS) {
                cameraProblem = "it says the HIVE never stops moving";
            }
            if (cameraProblem != null) sawSwing = false;
            return cameraProblem == null && cameraChecked ? seen : HiveState.UNKNOWN;
        }

        HiveCell seenRaised = seen == HiveState.FAR_UP ? HiveCell.FAR : HiveCell.AUDIENCE;
        if (!canHaveTipped && seenRaised != raisedCell) {
            cameraProblem = "it says the wrong CELL is up at the start";
            return HiveState.UNKNOWN;
        }
        if (!cameraChecked && seenRaised != raisedCell && !isNearlyFull() && !partnerShoots) {
            return HiveState.UNKNOWN; // it can't have tipped yet, and this camera hasn't been right so far
        }
        cameraChecked = true;
        return seen;
    }

    private boolean isNearlyFull() {
        return cellLoad >= AutoConstants.TIP_LOAD - AutoConstants.TIP_EARLY_BALLS;
    }

    /** If our partner shoots too, expect their balls in the CELL once they should be done. */
    private void countPartnerShots() {
        if (partnerShotsCounted || elapsedSeconds < partnerShotsDoneSeconds) return;

        partnerShotsCounted = true;
        cellLoad += Source.STARTING_POLLEN;
        lastShotSeconds = elapsedSeconds;
    }

    private void believeCamera(HiveCell seenRaised) {
        double sinceShot = elapsedSeconds - lastShotSeconds;

        if (seenRaised == raisedCell) {
            lastTipAssumed = false; // if we had guessed a tip, we were right
            lastSeenSteadySeconds = elapsedSeconds;
            if (isWaitingForTip() && sinceShot > AutoConstants.TIP_STARTED_BY_SECONDS) countMiss();
        } else if (lastTipAssumed) {
            // We guessed a tip that didn't happen. Take it back.
            tips--;
            raisedCell = seenRaised;
            cellLoad = Math.min(loadBeforeLastTip, AutoConstants.TIP_LOAD - 1);
            lastTipAssumed = false;
            fixingAMiss = true;
        } else {
            countTip(false); // a real tip, maybe earlier than we expected
        }
    }

    private void guessWithoutCamera() {
        // From a shooting spot, the tags turn away when the HIVE tips. So "it was swinging and now
        // the tags are gone" means it tipped. But only if the CELL was nearly full: a glimpse of a
        // swing we already counted, or a shaky picture, must not count as another tip.
        boolean swungAway = sawSwing && isNearlyFull()
                && elapsedSeconds - lastSwingSeconds > AutoConstants.LOST_SIGHT_SECONDS;
        if (swungAway) {
            countTip(true);
            return;
        }
        if (!isWaitingForTip() || sawSwing) return;

        // We drove off and lost sight of it. If it still hadn't moved when a tip usually starts, we missed.
        boolean sawNoTip = lastSeenSteadySeconds - lastShotSeconds > AutoConstants.TIP_USUALLY_STARTED_BY_SECONDS;
        if (sawNoTip) {
            if (elapsedSeconds - lastSeenSteadySeconds > AutoConstants.LOST_SIGHT_SECONDS) countMiss();
        } else if (elapsedSeconds - lastShotSeconds > AutoConstants.TIP_STARTED_BY_SECONDS) {
            countTip(true); // no idea, so trust our shots
        }
    }

    /** It should have tipped, so at least one ball missed. */
    private void countMiss() {
        cellLoad = AutoConstants.TIP_LOAD - 1;
        fixingAMiss = true;
    }

    private void countTip(boolean assumed) {
        tips++;
        loadBeforeLastTip = cellLoad;
        raisedCell = raisedCell.opposite();
        cellLoad = 0; // it spilled, and the CELL that is up now was empty
        lastTipAssumed = assumed;
        sawSwing = false;
        fixingAMiss = false;
    }

    // ----- Questions the planner asks -----

    public double getTimeLeftSeconds() {
        return AutoConstants.AUTO_SECONDS - elapsedSeconds;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getBlueViewX() {
        return blueAlliance ? x : field.turn(x);
    }

    public double getBlueViewY() {
        return blueAlliance ? y : field.turn(y);
    }

    public int getPollenHeld() {
        return pollenHeld;
    }

    public int getRemaining(Source source) {
        return remaining.get(source);
    }

    public HiveState getHiveState() {
        return hiveState;
    }

    public HiveCell getRaisedCell() {
        return raisedCell;
    }

    /** Red's audience CELL is where blue's far CELL is, once the field is turned 180 degrees. */
    public HiveCell getBlueViewRaisedCell() {
        return blueAlliance ? raisedCell : raisedCell.opposite();
    }

    public double getCellLoad() {
        return cellLoad;
    }

    /** POLLEN still needed to tip the raised CELL, if nothing misses. */
    public int getBallsToTip() {
        return (int) Math.max(0, Math.ceil(AutoConstants.TIP_LOAD - cellLoad - 0.001));
    }

    /** We think we've put enough in, but we don't know yet whether it tipped. */
    public boolean isWaitingForTip() {
        return getBallsToTip() == 0;
    }

    /** We know a shot missed, and that CELL still hasn't tipped. */
    public boolean isFixingAMiss() {
        return fixingAMiss;
    }

    /** Tips so far, including any we assumed because the camera couldn't see. */
    public int getTips() {
        return tips;
    }

    public boolean isLastTipAssumed() {
        return lastTipAssumed;
    }

    /** Why we stopped believing the camera, or null if we still do. */
    public String getCameraProblem() {
        return cameraProblem;
    }
}
