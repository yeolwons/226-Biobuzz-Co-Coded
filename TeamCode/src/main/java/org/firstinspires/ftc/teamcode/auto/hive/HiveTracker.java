package org.firstinspires.ftc.teamcode.auto.hive;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Works out which CELL is up, and counts HIVE TIPS, from the height of our AprilTags.
 *
 * How it works, once per new camera frame:
 *   1. Ignore tags that aren't ours, and tags at impossible heights.
 *   2. Take the middle height of the tags on each CELL.
 *   3. High means that CELL is up. Low means the other one is up. In between means it's moving.
 *   4. After several matching frames in a row, believe it. If the raised CELL changed, that's a tip.
 *
 * Plain Java with no robot code, so it can be tested on a laptop.
 */
public class HiveTracker {
    /** What one camera frame shows. */
    private enum Look { FAR_UP, AUDIENCE_UP, MOVING, NOTHING }

    private final boolean blueAlliance;

    private HiveState state;
    private HiveCell raisedCell;
    private boolean raisedCellConfirmed;
    private int tipCount;

    private Look lastLook;
    private int matchingFrames;
    private double lastFrameId;
    private double lastSeenSeconds;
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
        state = HiveState.UNKNOWN;
        tipCount = 0;
        lastLook = Look.NOTHING;
        matchingFrames = 0;
        lastFrameId = Double.NaN;
        lastSeenSeconds = Double.NEGATIVE_INFINITY;
        rejectedCount = 0;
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
     */
    public void update(double nowSeconds, double frameId, double frameAgeSeconds, List<TagSighting> tags) {
        boolean newFrame = frameId != lastFrameId;

        if (newFrame && frameAgeSeconds <= AutoConstants.HIVE_MAX_FRAME_AGE_SECONDS) {
            lastFrameId = frameId;
            Look look = lookAt(tags);

            if (look != Look.NOTHING) {
                lastSeenSeconds = nowSeconds;
                useLook(look);
            }
        }

        if (nowSeconds - lastSeenSeconds > AutoConstants.HIVE_LOST_SECONDS) {
            state = HiveState.UNKNOWN; // raisedCell and tipCount keep their last known values
            lastLook = Look.NOTHING;
            matchingFrames = 0;
            farHeightInches = Double.NaN;
            audienceHeightInches = Double.NaN;
        }
    }

    private Look lookAt(List<TagSighting> tags) {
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

        Look far = judge(farHeightInches, HiveCell.FAR,
                AutoConstants.HIVE_FAR_TAGS_UP_INCHES, AutoConstants.HIVE_FAR_TAGS_DOWN_INCHES);
        Look audience = judge(audienceHeightInches, HiveCell.AUDIENCE,
                AutoConstants.HIVE_AUDIENCE_TAGS_UP_INCHES, AutoConstants.HIVE_AUDIENCE_TAGS_DOWN_INCHES);

        if (far == Look.NOTHING) return audience;
        if (audience == Look.NOTHING || far == audience) return far;
        if (far == Look.MOVING || audience == Look.MOVING) return Look.MOVING;

        rejectedCount++; // both up or both down can't happen, so this is a bad frame
        return Look.NOTHING;
    }

    /** Which CELL is up, going only by the height of one CELL's tags. */
    private Look judge(double heightInches, HiveCell cell, double upInches, double downInches) {
        if (Double.isNaN(heightInches)) return Look.NOTHING;

        double halfway = (upInches + downInches) / 2;
        double band = AutoConstants.HIVE_MOVING_BAND_INCHES;

        if (Math.abs(heightInches - halfway) <= band) return Look.MOVING;

        HiveCell up = heightInches > halfway ? cell : cell.opposite();
        return up == HiveCell.FAR ? Look.FAR_UP : Look.AUDIENCE_UP;
    }

    private void useLook(Look look) {
        matchingFrames = look == lastLook ? matchingFrames + 1 : 1;
        lastLook = look;

        if (look == Look.MOVING) {
            if (matchingFrames >= AutoConstants.HIVE_FRAMES_TO_CALL_MOVING) {
                state = HiveState.SWINGING;
            }
            return;
        }

        HiveCell cell = look == Look.FAR_UP ? HiveCell.FAR : HiveCell.AUDIENCE;
        HiveState steady = look == Look.FAR_UP ? HiveState.FAR_UP : HiveState.AUDIENCE_UP;

        if (matchingFrames >= AutoConstants.HIVE_FRAMES_TO_CONFIRM) {
            if (cell != raisedCell) {
                tipCount++;
            }
            raisedCell = cell;
            raisedCellConfirmed = true;
            state = steady;
        } else if (isSteady() && state != steady
                && matchingFrames >= AutoConstants.HIVE_FRAMES_TO_CALL_MOVING) {
            state = HiveState.SWINGING; // it has left the old position, but isn't confirmed yet
        }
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

    public int getMatchingFrames() {
        return matchingFrames;
    }

    /** Our tags at impossible heights, plus frames that made no sense. */
    public int getRejectedCount() {
        return rejectedCount;
    }

    public double getSecondsSinceSeen(double nowSeconds) {
        return nowSeconds - lastSeenSeconds;
    }
}
