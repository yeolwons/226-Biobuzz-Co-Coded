package org.firstinspires.ftc.teamcode.auto.plan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.junit.Test;

public class WorldStateTest {
    private final WorldState world = new WorldState(true, new PlannerSettings());

    /** Shots at 1 s: by now a tip must have started. */
    private static final double TIP_IS_OVERDUE = 1.05 + AutoConstants.TIP_STARTED_BY_SECONDS;

    private void shoot(int balls) {
        for (int i = 0; i < balls; i++) world.shotFired();
    }

    @Test
    public void startsLikeTheOfficialSetup() {
        assertEquals(4, world.getPollenHeld());
        assertEquals("3 NECTAR + 3 POLLEN tips", 3, world.getBallsToTip());
        assertEquals(HiveCell.FAR, world.getRaisedCell());
        assertEquals(HiveCell.AUDIENCE, new WorldState(false, new PlannerSettings()).getRaisedCell());
    }

    @Test
    public void aTipSeenByTheCameraEmptiesTheCell() {
        shoot(3);
        assertTrue(world.isWaitingForTip());
        world.update(3, HiveState.SWINGING);
        world.update(4, HiveState.AUDIENCE_UP);
        assertEquals(1, world.getTips());
        assertFalse(world.isLastTipAssumed());
        assertEquals("an empty CELL needs 8", 8, world.getBallsToTip());
    }

    @Test
    public void anEarlyTipCounts() {
        shoot(2);
        world.update(3, HiveState.AUDIENCE_UP);
        assertEquals(1, world.getTips());
        assertEquals(8, world.getBallsToTip());
    }

    @Test
    public void seeingNoTipAfterEnoughShotsMeansAMiss() {
        world.update(1, HiveState.FAR_UP);
        shoot(3);
        world.update(1.5, HiveState.FAR_UP);
        assertTrue("too soon to say", world.isWaitingForTip());
        world.update(TIP_IS_OVERDUE, HiveState.FAR_UP);
        assertEquals(1, world.getBallsToTip());
        assertEquals(0, world.getTips());
    }

    @Test
    public void withoutACameraItGoesByShotsAndTime() {
        world.update(1, HiveState.UNKNOWN);
        shoot(3);
        world.update(2, HiveState.UNKNOWN);
        assertEquals("not yet", 0, world.getTips());
        world.update(TIP_IS_OVERDUE, HiveState.UNKNOWN);
        assertEquals(1, world.getTips());
        assertTrue(world.isLastTipAssumed());
    }

    @Test
    public void notSeeingTagsIsNotATip() {
        shoot(2);
        for (int second = 1; second < 20; second++) world.update(second, HiveState.UNKNOWN);
        assertEquals(0, world.getTips());
    }

    @Test
    public void swingingThenLosingTheTagsIsATip() {
        world.update(0.1, HiveState.FAR_UP); // the camera works
        shoot(2);
        world.update(2, HiveState.SWINGING);
        world.update(2.2, HiveState.UNKNOWN);
        assertEquals(0, world.getTips());
        world.update(3, HiveState.UNKNOWN);
        assertEquals(1, world.getTips());
    }

    @Test
    public void aWrongGuessIsTakenBack() {
        world.update(0.1, HiveState.FAR_UP); // the camera works
        shoot(3);
        world.update(5, HiveState.UNKNOWN);
        assertEquals(1, world.getTips());
        world.update(6, HiveState.FAR_UP); // it never tipped
        assertEquals(0, world.getTips());
        assertEquals(HiveCell.FAR, world.getRaisedCell());
        assertEquals(1, world.getBallsToTip());
    }

    @Test
    public void aRightGuessIsNotCountedTwice() {
        shoot(3);
        world.update(5, HiveState.UNKNOWN);
        world.update(6, HiveState.AUDIENCE_UP);
        world.update(7, HiveState.AUDIENCE_UP);
        assertEquals(1, world.getTips());
        assertFalse(world.isLastTipAssumed());
    }

    @Test
    public void neverBelievesWeHoldMoreThanFour() {
        world.collected(Source.GARDEN, 4);
        assertEquals(4, world.getPollenHeld());
    }

    @Test
    public void redIsTurnedToMatchBlue() {
        PlannerSettings settings = new PlannerSettings();
        settings.route = Route.BACKUP;
        WorldState red = new WorldState(false, settings);
        assertEquals(Field.OURS.sizeInches - 101, red.getX(), 0.001);
        assertEquals(Field.OURS.sizeInches - 135, red.getY(), 0.001);
        assertEquals(101, red.getBlueViewX(), 0.001);
        assertEquals(HiveCell.FAR, red.getBlueViewRaisedCell());
    }

    // ----- Found in the Phase 2 review -----

    @Test
    public void oneSlowTipIsNotCountedTwice() {
        shoot(4);
        world.update(TIP_IS_OVERDUE, HiveState.UNKNOWN);
        assertEquals("guessed", 1, world.getTips());
        world.update(TIP_IS_OVERDUE + 0.1, HiveState.SWINGING); // the same tip, seen late
        world.update(TIP_IS_OVERDUE + 0.9, HiveState.UNKNOWN);
        assertEquals(1, world.getTips());
        world.update(TIP_IS_OVERDUE + 1.4, HiveState.AUDIENCE_UP);
        assertEquals(1, world.getTips());
        assertEquals("the new CELL is empty", 8, world.getBallsToTip());
    }

    @Test
    public void aShakyPictureWithNoShotsIsNotATip() {
        world.update(1, HiveState.SWINGING);
        world.update(2, HiveState.UNKNOWN);
        assertEquals(0, world.getTips());
        world.update(3, HiveState.FAR_UP);
        assertEquals("nothing was added", 3, world.getBallsToTip());
    }

    @Test
    public void takingBackAGuessRestoresTheLoad() {
        world.update(0.1, HiveState.FAR_UP); // the camera works
        shoot(1); // load 6, so close enough for a swing to count
        world.update(1, HiveState.SWINGING);
        world.update(2, HiveState.UNKNOWN);
        assertEquals(1, world.getTips());
        world.update(3, HiveState.FAR_UP);
        assertEquals(0, world.getTips());
        assertEquals(2, world.getBallsToTip());
    }

    // ----- Found in the Phase 6 review: when do we call it a miss? -----

    @Test
    public void drivingOffWhileItStillHasntMovedIsAMiss() {
        world.update(1, HiveState.FAR_UP);
        shoot(4);
        double lastSeen = 1.05 + AutoConstants.TIP_USUALLY_STARTED_BY_SECONDS;
        world.update(lastSeen, HiveState.FAR_UP); // the last thing we see
        world.update(lastSeen + 0.1, HiveState.UNKNOWN);
        assertTrue("the tags may come back", world.isWaitingForTip());
        world.update(10, HiveState.UNKNOWN);
        assertEquals(0, world.getTips());
        assertTrue(world.isFixingAMiss());
    }

    @Test
    public void drivingOffTooSoonToKnowTrustsOurShots() {
        world.update(1, HiveState.FAR_UP);
        shoot(4);
        world.update(1.5, HiveState.FAR_UP); // the balls are still in the air
        world.update(TIP_IS_OVERDUE, HiveState.UNKNOWN);
        assertEquals(1, world.getTips());
        assertTrue(world.isLastTipAssumed());
    }

    @Test
    public void countsOnAPartnerWhoShoots() {
        PlannerSettings settings = new PlannerSettings();
        settings.partnerMode = PartnerMode.SHOOTS;
        settings.partnerShotsDoneSeconds = 8;
        WorldState shared = new WorldState(true, settings);
        shared.update(4, HiveState.AUDIENCE_UP);
        assertEquals(8, shared.getBallsToTip());
        shared.update(8.1, HiveState.UNKNOWN);
        shared.update(8.2, HiveState.UNKNOWN);
        assertEquals("their 4, counted once", 4, shared.getBallsToTip());
    }

    // ----- Found in the Phase 5 review: a camera that reads wrong -----

    @Test
    public void ignoresACameraThatShowsTheWrongCellBeforeAnyShot() {
        world.update(0.3, HiveState.AUDIENCE_UP);
        assertEquals("nobody has shot yet, so that can't be a tip", 0, world.getTips());
        assertEquals(HiveState.UNKNOWN, world.getHiveState());
        assertTrue(world.getCameraProblem() != null);

        shoot(4);
        world.update(1, HiveState.AUDIENCE_UP);
        assertEquals("still ignored", 0, world.getTips());
        world.update(3, HiveState.AUDIENCE_UP);
        assertEquals("goes by the shots instead", 1, world.getTips());
    }

    @Test
    public void ignoresACameraThatSaysItMovesBeforeAnyShot() {
        world.update(0.1, HiveState.SWINGING);
        assertEquals("doesn't hold our fire", HiveState.UNKNOWN, world.getHiveState());
        world.update(0.7, HiveState.SWINGING);
        assertTrue(world.getCameraProblem() != null);
    }

    @Test
    public void ignoresACameraThatSaysItNeverStopsMoving() {
        world.update(0.1, HiveState.FAR_UP);
        shoot(4);
        world.update(1, HiveState.SWINGING);
        assertEquals(HiveState.SWINGING, world.getHiveState());
        world.update(5.5, HiveState.SWINGING);
        assertEquals(HiveState.UNKNOWN, world.getHiveState());
    }

    @Test
    public void aSwingSeenBeforeShootingIsNeverATip() {
        world.update(0.1, HiveState.FAR_UP);
        world.update(0.5, HiveState.SWINGING);
        world.update(1, HiveState.UNKNOWN);
        shoot(1);
        world.update(1.1, HiveState.UNKNOWN);
        assertEquals(0, world.getTips());
    }

    @Test
    public void aPartnerWhoShootsCanTipItBeforeWeDo() {
        PlannerSettings settings = new PlannerSettings();
        settings.partnerMode = PartnerMode.SHOOTS;
        WorldState shared = new WorldState(true, settings);
        shared.update(0.2, HiveState.FAR_UP);
        shared.update(5, HiveState.AUDIENCE_UP);
        assertEquals(1, shared.getTips());
    }
}
