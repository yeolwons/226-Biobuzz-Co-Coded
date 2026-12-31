package org.firstinspires.ftc.teamcode.auto.hive;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Works out which CELL is up, and counts HIVE TIPS, from the height of our AprilTags.
 *
 * How it works, once per new camera frame:
 *   1. Ignore tags that aren't ours, and tags at impossible heights.
 *   2. Turn the tag heights into one number, the lean. It is about +7.5 in when the far CELL is
 *      up, about -7.5 in when the audience CELL is up, and 0 halfway.
 *   3. Look at the last few leans. If they are still changing, the HIVE is SWINGING.
 *   4. If they have stopped changing, the sign says which CELL is up. If that CELL is new,
 *      count a tip.
 *
 * Plain Java with no robot code, so it can be tested on a laptop.
 */
public class HiveTracker {
    private static final double FAR_HALFWAY_INCHES =
            (AutoConstants.HIVE_FAR_TAGS_UP_INCHES + AutoConstants.HIVE_FAR_TAGS_DOWN_INCHES) / 2;
    private static final double AUDIENCE_HALFWAY_INCHES =
            (AutoConstants.HIVE_AUDIENCE_TAGS_UP_INCHES + AutoConstants.HIVE_AUDIENCE_TAGS_DOWN_INCHES) / 2;

    private final boolean blueAlliance;

    private HiveState state;
    private HiveCell raisedCell;
    private boolean raisedCellConfirmed;
    private int tipCount;

    private final Deque<Double> recentLeans = new ArrayDeque<>();
    private double lastFrameId;
    private double lastSeenSeconds;
    private double lastFastTurnSeconds;
    private int rejectedCount;

    // NaN when that CELL's tags weren't in the last frame
    private double farHeightInches;
    private double audienceHeightInches;

    public HiveTracker(boolean blueAlliance) {
        this.blueAlliance = blueAlliance;
        reset(HiveCell.raisedAtMatchStart(blueAlliance));
    }

    /** Starts over with no tips. raisedCell is the CELL that is up right now. */
    public void reset(HiveCell raisedCell) {
        this.raisedCell = raisedCell;
        raisedCellConfirmed = false;
        tipCount = 0;
        lastFrameId = Double.NaN;
        lastSeenSeconds = Double.NEGATIVE_INFINITY;
        lastFastTurnSeconds = Double.NEGATIVE_INFINITY;
        rejectedCount = 0;
        forgetWhatWeSaw();
    }

    private void forgetWhatWeSaw() {
        state = HiveState.UNKNOWN; // raisedCell and tipCount keep their last known values
        recentLeans.clear();
        farHeightInches = Double.NaN;
        audienceHeightInches = Double.NaN;
    }

    /**
     * Call every loop, even when there is no new frame.
     *
     * @param nowSeconds      any clock that only goes forward
     * @param frameId         changes when the camera sends a new frame, so no frame counts twice
     * @param frameAgeSeconds how old the frame is
     * @param tags            every tag in the frame
     * @param turretDegreesPerSecond how fast the turret is turning, in either direction
     */
    public void update(double nowSeconds, double frameId, double frameAgeSeconds, List<TagSighting> tags,
                       double turretDegreesPerSecond) {
        boolean newFrame = frameId != lastFrameId;

        // The frame we have now was taken a moment ago, so check how fast we were turning back then.
        if (Math.abs(turretDegreesPerSecond) > AutoConstants.HIVE_MAX_TURRET_DEGREES_PER_SECOND) {
            lastFastTurnSeconds = nowSeconds;
        }
        boolean blurry = nowSeconds - frameAgeSeconds <= lastFastTurnSeconds;

        if (newFrame && !blurry && frameAgeSeconds <= AutoConstants.HIVE_MAX_FRAME_AGE_SECONDS) {
            lastFrameId = frameId;
            double lean = measureLean(tags);

            if (!Double.isNaN(lean)) {
                lastSeenSeconds = nowSeconds;
                useLean(lean);
            }
        }

        if (nowSeconds - lastSeenSeconds > AutoConstants.HIVE_LOST_SECONDS) {
            forgetWhatWeSaw();
        }
    }

    /** How far the HIVE leans, from the tag heights. NaN if this frame can't tell us. */
    private double measureLean(List<TagSighting> tags) {
        List<Double> farHeights = new ArrayList<>();
        List<Double> audienceHeights = new ArrayList<>();

        for (TagSighting tag : tags) {
            HiveCell cell = HiveCell.ofTag(tag.id, blueAlliance);
            if (cell == null) continue; // not our HIVE

            boolean possible = tag.heightInches >= AutoConstants.HIVE_TAG_MIN_HEIGHT_INCHES
                    && tag.heightInches <= AutoConstants.HIVE_TAG_MAX_HEIGHT_INCHES;
            if (!possible) {
                rejectedCount++;
                continue;
            }

            (cell == HiveCell.FAR ? farHeights : audienceHeights).add(tag.heightInches);
        }

        farHeightInches = middle(farHeights);
        audienceHeightInches = middle(audienceHeights);

        // When one CELL goes up the other goes down, so the audience side is flipped.
        double farLean = farHeightInches - FAR_HALFWAY_INCHES;
        double audienceLean = AUDIENCE_HALFWAY_INCHES - audienceHeightInches;

        if (Double.isNaN(farLean)) return audienceLean;
        if (Double.isNaN(audienceLean)) return farLean;

        if (sideOf(farLean) * sideOf(audienceLean) < 0) {
            rejectedCount++; // both up or both down can't happen, so this is a bad frame
            return Double.NaN;
        }
        return (farLean + audienceLean) / 2;
    }

    /** 1 if the far CELL is clearly up, -1 if the audience CELL is, 0 if it's in between. */
    private static int sideOf(double leanInches) {
        if (Math.abs(leanInches) <= AutoConstants.HIVE_MIDDLE_BAND_INCHES) return 0;
        return leanInches > 0 ? 1 : -1;
    }

    private void useLean(double lean) {
        recentLeans.addLast(lean);
        if (recentLeans.size() > AutoConstants.HIVE_FRAMES_TO_CONFIRM) {
            recentLeans.removeFirst();
        }

        int side = sideOf(lean);
        boolean changing = getRecentChangeInches() > AutoConstants.HIVE_STILL_INCHES;

        if (changing || (side == 0 && isSteady())) {
            state = HiveState.SWINGING;
            return;
        }
        if (recentLeans.size() < AutoConstants.HIVE_FRAMES_TO_CONFIRM) {
            return; // not enough frames yet to be sure
        }
        if (side == 0) {
            state = HiveState.SWINGING; // stopped halfway, so it isn't safely up on either side
            return;
        }

        HiveCell nowRaised = side > 0 ? HiveCell.FAR : HiveCell.AUDIENCE;
        if (nowRaised != raisedCell) {
            tipCount++;
        }
        raisedCell = nowRaised;
        raisedCellConfirmed = true;
        state = nowRaised == HiveCell.FAR ? HiveState.FAR_UP : HiveState.AUDIENCE_UP;
    }

    /** The middle value, so one bad reading doesn't matter. NaN if the list is empty. */
    private static double middle(List<Double> values) {
        if (values.isEmpty()) return Double.NaN;

        Collections.sort(values);
        int half = values.size() / 2;
        return values.size() % 2 == 1
                ? values.get(half)
                : (values.get(half - 1) + values.get(half)) / 2;
    }

    public HiveState getState() {
        return state;
    }

    /** True only when we can see that the HIVE is not moving. */
    public boolean isSteady() {
        return state == HiveState.FAR_UP || state == HiveState.AUDIENCE_UP;
    }

    /** The CELL we last saw up. Until we've seen one, this is the CELL that starts up. */
    public HiveCell getRaisedCell() {
        return raisedCell;
    }

    /** False until the camera has confirmed a raised CELL at least once. */
    public boolean isRaisedCellConfirmed() {
        return raisedCellConfirmed;
    }

    /** Tips we have confirmed. If we lose sight of the HIVE for two tips in a row, we miss both. */
    public int getTipCount() {
        return tipCount;
    }

    public double getFarHeightInches() {
        return farHeightInches;
    }

    public double getAudienceHeightInches() {
        return audienceHeightInches;
    }

    /** How much the lean has changed over the last few frames. Near 0 when the HIVE is still. */
    public double getRecentChangeInches() {
        if (recentLeans.isEmpty()) return 0;
        return Collections.max(recentLeans) - Collections.min(recentLeans);
    }

    /** Our tags at impossible heights, plus frames that made no sense. */
    public int getRejectedCount() {
        return rejectedCount;
    }

    public double getSecondsSinceSeen(double nowSeconds) {
        return nowSeconds - lastSeenSeconds;
    }
}
