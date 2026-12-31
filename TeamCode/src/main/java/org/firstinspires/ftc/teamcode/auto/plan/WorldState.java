package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;

import java.util.EnumMap;
import java.util.Map;

/**
 * Everything we believe about the match right now. The planner only reads this.
 *
 * "Load" is how full the raised CELL is, counted in POLLEN. The field calibration says 8 POLLEN
 * tips it, and so do 3 NECTAR + 3 POLLEN, so one NECTAR counts as 5/3 of a POLLEN.
 */
public class WorldState {
    public final boolean blueAlliance;

    private double elapsedSeconds = 0;
    private double x;
    private double y;
    private int pollenHeld = 4; // preloads
    private final Map<Source, Integer> remaining = new EnumMap<>(Source.class);

    private HiveState hiveState = HiveState.UNKNOWN;
    private HiveCell raisedCell;
    private double cellLoad = AutoConstants.STARTING_NECTAR * AutoConstants.NECTAR_LOAD;
    private int tips = 0;
    private boolean lastTipAssumed = false; // true until the camera agrees

    private double lastShotSeconds = Double.NEGATIVE_INFINITY;
    private double lastSwingSeconds = Double.NEGATIVE_INFINITY;
    private boolean sawSwing = false;

    public WorldState(boolean blueAlliance, PlannerSettings settings) {
        this.blueAlliance = blueAlliance;
        raisedCell = HiveCell.raisedAtMatchStart(blueAlliance);

        for (Source source : Source.values()) {
            remaining.put(source, Source.STARTING_POLLEN);
        }
        if (settings.partnerMode != PartnerMode.DROPS) {
            remaining.put(Source.PARTNER, 0);
        }
        setBlueViewPosition(Place.START.blueX, Place.START.blueY);
    }

    // ----- Updates: call these as things happen -----

    /** Real field position. */
    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /** Position in blue view: for red, turned 180 degrees so it matches the blue spots. */
    public void setBlueViewPosition(double blueX, double blueY) {
        setPosition(blueAlliance ? blueX : 144 - blueX, blueAlliance ? blueY : 144 - blueY);
    }

    public void collected(Source source, int balls) {
        pollenHeld = Math.min(AutoConstants.MAX_BALLS_HELD, pollenHeld + balls);
        remaining.put(source, Math.max(0, remaining.get(source) - balls));
    }

    /** We tried this source and it is no longer worth visiting. */
    public void sourceIsEmpty(Source source) {
        remaining.put(source, 0);
    }

    /** One ball has left the robot. We hope it went in; the HIVE tells us later if it didn't. */
    public void shotFired() {
        pollenHeld = Math.max(0, pollenHeld - 1);
        cellLoad += 1;
        lastShotSeconds = elapsedSeconds;
    }

    /**
     * Call every loop with the time and what the HIVE tracker says.
     * When we can see the HIVE we believe it. When we can't, we go by shots fired and time.
     */
    public void update(double elapsedSeconds, HiveState seen) {
        this.elapsedSeconds = elapsedSeconds;
        this.hiveState = seen;

        if (seen == HiveState.SWINGING) {
            sawSwing = true;
            lastSwingSeconds = elapsedSeconds;
        } else if (seen == HiveState.UNKNOWN) {
            guessWithoutCamera();
        } else {
            sawSwing = false;
            believeCamera(seen == HiveState.FAR_UP ? HiveCell.FAR : HiveCell.AUDIENCE);
        }
    }

    private void believeCamera(HiveCell seenRaised) {
        double sinceShot = elapsedSeconds - lastShotSeconds;

        if (seenRaised == raisedCell) {
            lastTipAssumed = false; // if we had guessed a tip, we were right
            if (isWaitingForTip() && sinceShot > AutoConstants.MISS_AFTER_SECONDS) {
                cellLoad = AutoConstants.TIP_LOAD - 1; // it should have tipped, so at least one missed
            }
        } else if (lastTipAssumed) {
            // We guessed a tip that didn't happen. Take it back.
            tips--;
            raisedCell = seenRaised;
            cellLoad = AutoConstants.TIP_LOAD - 1;
            lastTipAssumed = false;
        } else {
            countTip(false); // a real tip, maybe earlier than we expected
        }
    }

    private void guessWithoutCamera() {
        // From a shooting spot, the tags turn away when the HIVE tips. So "it was swinging and now
        // the tags are gone" means it tipped.
        boolean swungAway = sawSwing
                && elapsedSeconds - lastSwingSeconds > AutoConstants.TIP_AFTER_SWING_LOST_SECONDS;
        boolean shotEnough = isWaitingForTip()
                && elapsedSeconds - lastShotSeconds > AutoConstants.TIP_AFTER_LAST_SHOT_SECONDS;

        if (swungAway || shotEnough) {
            countTip(true);
        }
    }

    private void countTip(boolean assumed) {
        tips++;
        raisedCell = raisedCell.opposite();
        cellLoad = 0; // it spilled, and the CELL that is up now was empty
        lastTipAssumed = assumed;
        sawSwing = false;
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
        return blueAlliance ? x : 144 - x;
    }

    public double getBlueViewY() {
        return blueAlliance ? y : 144 - y;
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

    /** Tips so far, including any we assumed because the camera couldn't see. */
    public int getTips() {
        return tips;
    }

    public boolean isLastTipAssumed() {
        return lastTipAssumed;
    }
}
