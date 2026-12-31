package org.firstinspires.ftc.teamcode.auto.hive;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Pretend camera frames at 20 per second. Blue unless the test says red. */
public class HiveTrackerTest {
    private static final double UP = 49;
    private static final double DOWN = 34;
    private static final double SECONDS_PER_FRAME = 0.05;

    private HiveTracker tracker = new HiveTracker(true);
    private double now = 0;
    private double frameId = 0;

    private static List<TagSighting> tags(double height, int... ids) {
        List<TagSighting> list = new ArrayList<>();
        for (int id : ids) list.add(new TagSighting(id, 40, 0, height));
        return list;
    }

    private void frames(int count, List<TagSighting> tags) {
        for (int i = 0; i < count; i++) {
            now += SECONDS_PER_FRAME;
            frameId++;
            tracker.update(now, frameId, 0.05, tags, 0);
        }
    }

    /** Both blue clusters, with the far one at this height and the audience one opposite. */
    private static List<TagSighting> bothBlue(double farHeight) {
        List<TagSighting> list = tags(farHeight, 42, 43, 44, 45);
        list.addAll(tags(UP + DOWN - farHeight, 38, 39, 40, 41));
        return list;
    }

    private void swingToAudienceUp() {
        for (double far = UP; far >= DOWN; far -= 1) frames(1, bothBlue(far));
    }

    @Test
    public void startsUnknownAndAssumesTheOfficialSetup() {
        assertEquals(HiveState.UNKNOWN, tracker.getState());
        assertEquals(HiveCell.FAR, tracker.getRaisedCell());
        assertFalse(tracker.isRaisedCellConfirmed());
        assertEquals(HiveCell.AUDIENCE, new HiveTracker(false).getRaisedCell());
    }

    @Test
    public void confirmsAfterFiveNewFrames() {
        frames(4, bothBlue(UP));
        assertEquals(HiveState.UNKNOWN, tracker.getState());
        frames(1, bothBlue(UP));
        assertEquals(HiveState.FAR_UP, tracker.getState());
        assertEquals("seeing the starting position is not a tip", 0, tracker.getTipCount());
    }

    @Test
    public void theSameFrameReadManyTimesCountsOnce() {
        for (int i = 0; i < 20; i++) {
            now += 0.01;
            tracker.update(now, 1, 0.05, bothBlue(UP), 0);
        }
        assertEquals(HiveState.UNKNOWN, tracker.getState());
    }

    @Test
    public void aFullTipSwingsThenCountsOnce() {
        frames(10, bothBlue(UP));
        for (double far = UP; far > 41; far -= 1) frames(1, bothBlue(far));
        assertEquals(HiveState.SWINGING, tracker.getState());
        assertEquals(0, tracker.getTipCount());

        swingToAudienceUp();
        frames(10, bothBlue(DOWN));
        assertEquals(HiveState.AUDIENCE_UP, tracker.getState());
        assertEquals(HiveCell.AUDIENCE, tracker.getRaisedCell());
        assertEquals(1, tracker.getTipCount());

        frames(50, bothBlue(DOWN));
        assertEquals("still one tip", 1, tracker.getTipCount());
    }

    @Test
    public void threeTips() {
        frames(10, bothBlue(UP));
        frames(10, bothBlue(DOWN));
        frames(10, bothBlue(UP));
        frames(10, bothBlue(DOWN));
        assertEquals(3, tracker.getTipCount());
    }

    @Test
    public void aWobbleThatFallsBackIsNotATip() {
        frames(10, bothBlue(UP));
        frames(4, bothBlue(42));
        assertEquals(HiveState.SWINGING, tracker.getState());
        frames(10, bothBlue(UP));
        assertEquals(HiveState.FAR_UP, tracker.getState());
        assertEquals(0, tracker.getTipCount());
    }

    @Test
    public void oneBadFrameOnlyPausesUs() {
        frames(10, bothBlue(UP));
        frames(1, bothBlue(DOWN));
        assertEquals("hold fire to be safe", HiveState.SWINGING, tracker.getState());
        frames(5, bothBlue(UP));
        assertEquals(HiveState.FAR_UP, tracker.getState());
        assertEquals(0, tracker.getTipCount());
    }

    @Test
    public void smallJitterIsStillSteady() {
        frames(10, bothBlue(UP));
        for (int i = 0; i < 40; i++) {
            frames(1, bothBlue(UP + (i % 3 - 1) * 0.6));
            assertEquals(HiveState.FAR_UP, tracker.getState());
        }
    }

    /** The HIVE must never look steady while it is moving, for quick and slow swings. */
    @Test
    public void neverSteadyDuringASwing() {
        for (double swingSeconds : new double[]{0.4, 0.7, 1.0, 1.5}) {
            tracker = new HiveTracker(true);
            frames(10, bothBlue(UP));

            int steps = (int) Math.round(swingSeconds / SECONDS_PER_FRAME);
            for (int i = 1; i < steps; i++) {
                double far = UP - (UP - DOWN) * i / steps;
                frames(1, bothBlue(far));
                if (UP - far > 1.6) {
                    assertFalse(swingSeconds + " s swing, far tags at " + far, tracker.isSteady());
                }
                assertEquals("no tip until it stops", 0, tracker.getTipCount());
            }

            frames(5, bothBlue(DOWN));
            assertEquals(HiveState.AUDIENCE_UP, tracker.getState());
            assertEquals(1, tracker.getTipCount());
        }
    }

    @Test
    public void stuckHalfwayIsNotSteady() {
        frames(10, bothBlue(UP));
        frames(30, bothBlue(42));
        assertEquals(HiveState.SWINGING, tracker.getState());
        assertEquals(0, tracker.getTipCount());
    }

    @Test
    public void noTagsMeansUnknownNotNoTip() {
        frames(10, bothBlue(UP));
        frames(10, Collections.<TagSighting>emptyList());
        assertEquals(HiveState.UNKNOWN, tracker.getState());
        assertEquals("keeps the last CELL it saw", HiveCell.FAR, tracker.getRaisedCell());
        assertEquals(0, tracker.getTipCount());
    }

    @Test
    public void aTipWhileHiddenIsCountedWhenTagsComeBack() {
        frames(10, bothBlue(UP));
        frames(20, Collections.<TagSighting>emptyList());
        frames(5, tags(UP, 38, 39));
        assertEquals(HiveState.AUDIENCE_UP, tracker.getState());
        assertEquals(1, tracker.getTipCount());
    }

    @Test
    public void theFirstTipCountsEvenIfWeNeverSawTheStart() {
        frames(5, tags(UP, 38, 39));
        assertEquals(1, tracker.getTipCount());
    }

    @Test
    public void oneCellIsEnough() {
        frames(5, tags(DOWN, 40));
        assertEquals("audience CELL down means far CELL up", HiveState.FAR_UP, tracker.getState());
    }

    @Test
    public void ignoresTheOtherAlliance() {
        frames(20, tags(DOWN, 30, 31, 32, 33));
        assertEquals(HiveState.UNKNOWN, tracker.getState());
    }

    @Test
    public void redWorksFromTheOtherSide() {
        tracker = new HiveTracker(false);
        frames(5, tags(UP, 34, 35, 36, 37));
        assertEquals(HiveState.AUDIENCE_UP, tracker.getState());
        assertEquals(0, tracker.getTipCount());
        frames(5, tags(UP, 30, 31, 32, 33));
        assertEquals(HiveState.FAR_UP, tracker.getState());
        assertEquals(1, tracker.getTipCount());
    }

    @Test
    public void ignoresOldFrames() {
        for (int i = 0; i < 10; i++) {
            now += SECONDS_PER_FRAME;
            frameId++;
            tracker.update(now, frameId, 1.0, bothBlue(UP), 0);
        }
        assertEquals(HiveState.UNKNOWN, tracker.getState());
    }

    @Test
    public void aFrozenCameraBecomesUnknown() {
        frames(10, bothBlue(UP));
        for (int i = 0; i < 50; i++) {
            now += 0.01;
            tracker.update(now, frameId, 0.05, bothBlue(UP), 0);
        }
        assertEquals(HiveState.UNKNOWN, tracker.getState());
    }

    @Test
    public void rejectsImpossibleReadings() {
        frames(10, tags(UP, 38, 42)); // both CELLS up at once
        assertEquals(HiveState.UNKNOWN, tracker.getState());
        frames(10, tags(5, 42)); // on the floor
        assertEquals(HiveState.UNKNOWN, tracker.getState());
        assertEquals(20, tracker.getRejectedCount());
    }

    @Test
    public void resetStartsOver() {
        frames(10, bothBlue(UP));
        frames(10, bothBlue(DOWN));
        tracker.reset(HiveCell.AUDIENCE);
        assertEquals(0, tracker.getTipCount());
        frames(10, bothBlue(DOWN));
        assertEquals(0, tracker.getTipCount());
        assertTrue(tracker.isRaisedCellConfirmed());
    }

    @Test
    public void ignoresFramesTakenWhileTheTurretTurnsFast() {
        for (int i = 0; i < 20; i++) {
            now += SECONDS_PER_FRAME;
            tracker.update(now, ++frameId, 0.05, bothBlue(UP), -200); // either direction
        }
        assertEquals(HiveState.UNKNOWN, tracker.getState());

        now += SECONDS_PER_FRAME;
        tracker.update(now, ++frameId, 0.12, bothBlue(UP), 0);
        assertTrue("stopped now, but this frame was taken while turning", Double.isNaN(tracker.getFarHeightInches()));
        frames(6, bothBlue(UP));
        assertEquals(HiveState.FAR_UP, tracker.getState());
    }
}
