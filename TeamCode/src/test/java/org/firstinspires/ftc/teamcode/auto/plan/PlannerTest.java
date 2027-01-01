package org.firstinspires.ftc.teamcode.auto.plan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.junit.Test;

/** One test for each rule in Planner.decide(). They use the BACKUP route unless they say FAST. */
public class PlannerTest {
    private final PlannerSettings settings = backup();
    private WorldState world = new WorldState(true, settings);

    private static PlannerSettings backup() {
        PlannerSettings settings = new PlannerSettings();
        settings.route = Route.BACKUP;
        settings.countsBalls = true;
        return settings;
    }

    private Decision decide() {
        return new Planner(settings, new TravelTimes()).decide(world);
    }

    private void at(Place place) {
        world.setBlueViewPosition(place.blueX, place.blueY);
    }

    private void shoot(int balls) {
        for (int i = 0; i < balls; i++) world.shotFired();
    }

    @Test
    public void rule1ParksInTime() {
        world.update(28, HiveState.UNKNOWN);
        assertEquals(Decision.Task.PARK, decide().task);
        at(Place.PARK);
        world.update(28, HiveState.UNKNOWN);
        assertTrue("already there, so there is no hurry", !new Planner(settings, new TravelTimes()).mustPark(world));
    }

    @Test
    public void rule2ChecksForATipBeforeUsingSavedBalls() {
        shoot(3);
        assertEquals(Decision.Task.WAIT, decide().task);
    }

    @Test
    public void rule3ParksAtTheTargetTips() {
        settings.targetTips = 1;
        world.update(4, HiveState.AUDIENCE_UP);
        assertEquals(Decision.Task.PARK, decide().task);
    }

    @Test
    public void rule4ShootsWhenItCanFinishTheTip() {
        Decision decision = decide();
        assertEquals(Decision.Task.SHOOT, decision.task);
        assertEquals(Place.START, decision.place);
        assertEquals("the 4th ball covers one miss", 4, decision.ballsToShoot);

        settings.saveExtraBalls = true;
        assertEquals(3, decide().ballsToShoot);
    }

    @Test
    public void rule4HoldsFireWhileTheHiveMoves() {
        world.update(2, HiveState.SWINGING);
        assertEquals(Decision.Task.WAIT, decide().task);
    }

    @Test
    public void rule4AimsAtTheRaisedCell() {
        world.update(4, HiveState.AUDIENCE_UP);
        at(Place.GARDEN_END);
        assertEquals(Place.SHOOT_AUDIENCE, decide().place);
        at(Place.FLOWER_AUDIENCE);
        assertEquals("no need to drive", Place.FLOWER_AUDIENCE, decide().place);
    }

    @Test
    public void rule5CollectsInOrder() {
        shoot(4);
        assertEquals(Source.GARDEN, decide().source);
        world.sourceIsEmpty(Source.GARDEN);
        assertEquals(Source.FLOWER_AUDIENCE, decide().source);

        settings.sourceOrder = new Source[]{Source.PARTNER, Source.FLOWER_SIDE};
        assertEquals(Source.PARTNER, decide().source);
    }

    @Test
    public void rule5IgnoresPartnerBallsThatWontBeThere() {
        settings.partnerMode = PartnerMode.NOTHING;
        settings.sourceOrder = new Source[]{Source.PARTNER, Source.GARDEN};
        world = new WorldState(true, settings);
        shoot(4);
        assertEquals(Source.GARDEN, decide().source);
    }

    @Test
    public void rule6UsesWhatWeHaveWhenTimeIsShort() {
        world.update(4, HiveState.AUDIENCE_UP);
        shoot(2);
        at(Place.SHOOT_AUDIENCE);
        world.update(24.5, HiveState.AUDIENCE_UP);
        Decision decision = decide();
        assertEquals(Decision.Task.SHOOT, decision.task);
        assertEquals(2, decision.ballsToShoot);
    }

    @Test
    public void everyDecisionSaysWhy() {
        assertTrue(decide().toString().length() > 10);
    }

    /** Found in Phase 3: it used to drive back to START to shoot, and no path goes there. */
    @Test
    public void neverDrivesBackToStartToShoot() {
        world.update(4, HiveState.AUDIENCE_UP);
        world.update(12, HiveState.FAR_UP);
        for (Place from : new Place[]{Place.FLOWER_AUDIENCE, Place.GARDEN_END, Place.FLOWER_SIDE, Place.PARK}) {
            at(from);
            assertEquals("from " + from, Place.SHOOT_FAR, decide().place);
        }
    }

    // ----- FAST route -----

    @Test
    public void fastRouteGoesInOrder() {
        settings.route = Route.FAST;
        world = new WorldState(true, settings);
        assertEquals(Place.FAST_START, decide().place);
        shoot(4);
        assertEquals(Place.FAST_FLOWER_AUDIENCE, decide().place);
        world.sourceIsEmpty(Source.FLOWER_AUDIENCE);
        assertEquals("their balls aren't there, so skip on", Place.FAST_CORNER, decide().place);
        world.sourceIsEmpty(Source.PARTNER);
        assertEquals(Place.FAST_FLOWER_SIDE, decide().place);
        world.sourceIsEmpty(Source.FLOWER_SIDE);
        assertEquals(Place.FAST_GARDEN, decide().place);
    }

    @Test
    public void aMissSendsUsToTheQuickestBalls() {
        settings.route = Route.FAST;
        world = new WorldState(true, settings);
        shoot(4);
        world.update(3.5, HiveState.FAR_UP);
        world.update(5, HiveState.FAR_UP); // still not tipped
        assertTrue(world.isFixingAMiss());
        assertEquals("the GARDEN is nearest to the far CELL", Source.GARDEN, decide().source);
    }

    @Test
    public void parksWithTwoSafeTipsWhenAThirdCannotFit() {
        settings.route = Route.FAST;
        world = new WorldState(true, settings);
        world.update(5, HiveState.AUDIENCE_UP);
        world.update(17, HiveState.FAR_UP);
        assertEquals(2, world.getTips());
        at(Place.FAST_SHOOT_FAR);
        for (Source done : new Source[]{Source.FLOWER_AUDIENCE, Source.PARTNER, Source.FLOWER_SIDE}) {
            world.sourceIsEmpty(done);
        }
        shoot(4);
        world.update(20, HiveState.FAR_UP); // needs 4 more, and there's time
        assertEquals(Decision.Task.COLLECT, decide().task);
        world.update(25.5, HiveState.FAR_UP); // now there isn't
        assertEquals(Decision.Task.PARK, decide().task);
    }

    @Test
    public void aTipCanBeatParkIfWeChooseIt() {
        world.update(4, HiveState.AUDIENCE_UP);
        shoot(4);
        world.collected(Source.GARDEN, 4);
        at(Place.SHOOT_AUDIENCE);
        world.update(26.8, HiveState.AUDIENCE_UP);
        assertEquals(Decision.Task.PARK, decide().task);
        settings.tipBeatsPark = true;
        assertEquals(Decision.Task.SHOOT, decide().task);
        world.update(28.5, HiveState.AUDIENCE_UP);
        assertEquals("too late for either", Decision.Task.PARK, decide().task);
    }

    /** Found in the Phase 3.5 review: it worked for tip 2 but not for tip 3. */
    @Test
    public void aTipCanBeatParkForTheThirdTipToo() {
        settings.route = Route.FAST;
        settings.tipBeatsPark = true;
        world = new WorldState(true, settings);
        world.update(5, HiveState.AUDIENCE_UP);
        world.update(17, HiveState.FAR_UP);
        shoot(4);
        world.collected(Source.GARDEN, 4);
        at(Place.FAST_GARDEN);
        world.update(26, HiveState.FAR_UP);
        assertEquals(Decision.Task.SHOOT, decide().task);
        settings.tipBeatsPark = false;
        assertEquals(Decision.Task.PARK, decide().task);
    }

    // ----- Found in the Phase 2 review -----

    @Test
    public void neverPicksUpMoreThanFits() {
        world.update(4, HiveState.AUDIENCE_UP); // tip 1 came early, and we still hold 4
        shoot(2);
        assertEquals("holding 2, so only 2 more (G407)", 2, decide().ballsToPickUp);
    }

    @Test
    public void doesNotCrossTheFieldForOneBall() {
        shoot(4);
        world.update(4, HiveState.AUDIENCE_UP);
        world.collected(Source.GARDEN, 3); // one left there
        shoot(3);
        assertEquals(Source.FLOWER_AUDIENCE, decide().source);
    }

    @Test
    public void staysToCheckTheLastTipBeforeDrivingOff() {
        settings.targetTips = 1;
        world.update(0.5, HiveState.FAR_UP);
        shoot(4);
        world.update(1, HiveState.FAR_UP);
        assertEquals("it may have missed", Decision.Task.WAIT, decide().task);
        world.update(1.5, HiveState.SWINGING);
        assertEquals(Decision.Task.WAIT, decide().task);
        world.update(2.2, HiveState.UNKNOWN); // the tags turned away
        assertEquals("we saw it swing, so that's a tip", Decision.Task.PARK, decide().task);
    }

    @Test
    public void aMissedLastTipIsTriedAgain() {
        settings.targetTips = 1;
        world.update(0.5, HiveState.FAR_UP);
        shoot(4);
        world.update(3, HiveState.FAR_UP); // it should have tipped by now
        assertEquals(Decision.Task.COLLECT, decide().task);
    }

    @Test
    public void doesNotTrustAGuessIfTheCameraLostTheHive() {
        settings.targetTips = 1;
        world.update(0.5, HiveState.FAR_UP);
        shoot(4);
        world.update(3, HiveState.UNKNOWN); // no swing seen
        assertEquals(1, world.getTips());
        assertEquals("keep going until the camera agrees", Decision.Task.COLLECT, decide().task);
    }

    @Test
    public void withoutACameraItParksAfterEnoughShots() {
        settings.targetTips = 1;
        shoot(4);
        world.update(3, HiveState.UNKNOWN);
        assertEquals(1, world.getTips());
        assertEquals("looking longer won't help", Decision.Task.PARK, decide().task);
    }

    @Test
    public void rule6AlsoHoldsFireWhileTheHiveMoves() {
        world.update(4, HiveState.AUDIENCE_UP);
        shoot(2);
        at(Place.SHOOT_AUDIENCE);
        world.update(24.5, HiveState.SWINGING);
        assertEquals(Decision.Task.WAIT, decide().task);
    }

    @Test
    public void doesNotWaitForeverForAStuckHive() {
        world.update(4, HiveState.AUDIENCE_UP);
        at(Place.SHOOT_AUDIENCE);
        world.update(8, HiveState.SWINGING);
        assertEquals(Decision.Task.WAIT, decide().task);
        world.update(13, HiveState.SWINGING);
        assertTrue(decide().task != Decision.Task.WAIT);
    }
}
