package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;

/**
 * Picks the next task. It is a list of rules, checked from top to bottom. The first one that
 * fits wins. Ask again whenever a task finishes.
 *
 * When everything goes well, this simply follows the route: its balls in order, shooting after each
 * pickup. It only leaves the route for a miss, an empty source, a late tip or low time.
 */
public class Planner {
    private final PlannerSettings settings;
    private final TravelTimes times;

    public Planner(PlannerSettings settings, TravelTimes times) {
        this.settings = settings;
        this.times = times;
    }

    public Decision decide(WorldState world) {
        // 1. Leave in time to park.
        if (mustPark(world)) {
            return Decision.park(settings.route.park, "only just enough time left to park");
        }

        int held = world.getPollenHeld();
        int needed = world.getBallsToTip();

        // 2. Enough balls are in, so see whether it tipped before using the ones we saved.
        if (world.isWaitingForTip() && held > 0 && isAtShootingSpot(world)) {
            return Decision.waitHere("shot enough, checking for a tip");
        }

        // 3. That should have been the last tip we want. Stay and make sure, if we could still fix a miss.
        boolean lastTipPending = world.isWaitingForTip() && world.getTips() + 1 >= settings.targetTips;
        if (lastTipPending && isAtShootingSpot(world) && canFixAMiss(world)) {
            return Decision.waitHere("checking that the last tip worked");
        }

        // 4. We have all the tips we want.
        if (world.getTips() >= settings.targetTips) {
            return Decision.park(settings.route.park, "got " + world.getTips() + " tips");
        }

        // 5. We have a safe number of tips and can't finish another one, so don't risk being late.
        boolean lateTip = settings.tipBeatsPark && canStillFinishATip(world);
        if (world.getTips() >= AutoConstants.PLAN_SAFE_TIPS && !canFinishAnotherTip(world) && !lateTip) {
            return Decision.park(settings.route.park, "no time to finish tip " + (world.getTips() + 1));
        }

        // 6. Shoot when we can finish the tip, or when we're full.
        boolean canFinishTip = needed > 0 && held >= needed;
        boolean full = held >= settings.shootWhenHolding;
        if (canFinishTip || full) {
            Decision shoot = shootIfItFits(world, canFinishTip ? "can finish the tip" : "holding " + held);
            if (shoot != null) return shoot;
        }

        // 7. Get more, if there is time to come back and shoot them.
        if (!full) {
            Source next = nextSource(world, held, needed);
            if (next != null) {
                return Decision.collect(next, settings.route.from(next), ballsAt(world, next),
                        (world.isFixingAMiss() ? "quickest way to fix a miss, need " : "need ")
                                + needed + " to tip, holding " + held);
            }
        }

        // 8. Nothing else fits, so use what we have. It still fills the CELL for TELEOP.
        if (held > 0) {
            Decision shoot = shootIfItFits(world, "no time to collect more");
            if (shoot != null) return shoot;
        }

        return Decision.park(settings.route.park, "nothing else fits in " + Math.round(world.getTimeLeftSeconds()) + " s");
    }

    /** Check this every loop, even in the middle of a task. */
    public boolean mustPark(WorldState world) {
        if (settings.tipBeatsPark && canStillFinishATip(world)) return false;
        return world.getTimeLeftSeconds() <= secondsFromHere(world, settings.route.park) + parkMarginSeconds(world);
    }

    private double parkMarginSeconds(WorldState world) {
        return AutoConstants.PARK_MARGIN_SECONDS
                + (world.wasBlocked() ? AutoConstants.EXTRA_PARK_MARGIN_AFTER_BLOCK_SECONDS : 0);
    }

    /** We hold enough, and there's time to get them in before AUTO ends, ignoring PARK. */
    private boolean canStillFinishATip(WorldState world) {
        int needed = world.getBallsToTip();
        if (needed == 0 || world.getPollenHeld() < needed) return false;

        Place spot = nearestShootingSpot(world, world.getBlueViewX(), world.getBlueViewY());
        return secondsFromHere(world, spot) + times.shootSeconds(needed) + AutoConstants.EST_BALL_FLIGHT_SECONDS
                <= world.getTimeLeftSeconds();
    }

    /** Could we still get enough balls in for one more tip, following the route, and park on time? */
    private boolean canFinishAnotherTip(WorldState world) {
        int needed = world.isWaitingForTip() ? (int) AutoConstants.TIP_LOAD : world.getBallsToTip();
        int held = world.getPollenHeld();
        double x = world.getBlueViewX();
        double y = world.getBlueViewY();
        double seconds = 0;

        if (held > 0) { // what we already hold
            Place spot = nearestShootingSpot(world, x, y);
            seconds += times.driveSeconds(x, y, spot) + times.shootSeconds(held);
            needed -= held;
            x = spot.blueX;
            y = spot.blueY;
        }
        for (Source source : settings.order()) {
            if (needed <= 0) break;
            int balls = Math.min(world.getRemaining(source), AutoConstants.MAX_BALLS_HELD);
            if (balls == 0) continue;

            Place to = settings.route.to(source);
            Place spot = nearestShootingSpot(world, to.blueX, to.blueY);
            seconds += times.driveSeconds(x, y, settings.route.from(source))
                    + times.pickupSeconds(settings.route, source)
                    + times.driveSeconds(to, spot) + times.shootSeconds(balls);
            needed -= balls;
            x = spot.blueX;
            y = spot.blueY;
        }
        return needed <= 0 && seconds + times.driveSeconds(x, y, settings.route.park)
                + parkMarginSeconds(world) <= world.getTimeLeftSeconds();
    }

    /** SHOOT, or WAIT if we're there but the HIVE is moving, or null if we can't. */
    private Decision shootIfItFits(WorldState world, String reason) {
        if (world.getHiveState() == HiveState.SWINGING && isAtShootingSpot(world)) {
            return Decision.waitHere("HIVE is moving");
        }

        Place spot = nearestShootingSpot(world, world.getBlueViewX(), world.getBlueViewY());
        int balls = ballsToShoot(world, world.getPollenHeld());

        double seconds = secondsFromHere(world, spot)
                + times.shootSeconds(balls)
                + times.driveSeconds(spot, settings.route.park)
                + parkMarginSeconds(world);

        if (seconds <= world.getTimeLeftSeconds()) return Decision.shoot(spot, balls, reason);
        if (settings.tipBeatsPark && canStillFinishATip(world)) {
            return Decision.shoot(spot, balls, "a tip is worth more than PARK");
        }
        return null;
    }

    /**
     * The first source on the route that fits. But when a shot missed, the one that gets more balls to
     * that CELL quickest. Null if nothing fits.
     */
    private Source nextSource(WorldState world, int held, int needed) {
        Source fresh = nextSource(world, held, needed, false);
        return fresh != null ? fresh : nextSource(world, held, needed, true);
    }

    /** @param lastChoices look only at the sources we'd rather not use now, or only at the others */
    private Source nextSource(WorldState world, int held, int needed, boolean lastChoices) {
        Source best = null;
        double bestSeconds = Double.POSITIVE_INFINITY;

        for (Source source : settings.order()) {
            if (isLastChoice(world, source) != lastChoices) continue;
            int balls = ballsAt(world, source);
            boolean worthIt = balls >= AutoConstants.PLAN_MIN_PICKUP || (balls > 0 && held + balls >= needed);
            if (!worthIt || !collectFits(world, source)) continue;
            if (!world.isFixingAMiss()) return source;

            double seconds = secondsToCollectAndShoot(world, source);
            if (seconds < bestSeconds) {
                best = source;
                bestSeconds = seconds;
            }
        }
        return best;
    }

    /** We couldn't reach it before, or our partner may still be in that corner. */
    private boolean isLastChoice(WorldState world, Source source) {
        double arriveAt = AutoConstants.AUTO_SECONDS - world.getTimeLeftSeconds()
                + secondsFromHere(world, settings.route.from(source));
        boolean partnerMayBeThere = source == Source.PARTNER && arriveAt < AutoConstants.PLAN_PARTNER_OUT_BY_SECONDS;
        return world.hasFailedBefore(source) || partnerMayBeThere;
    }

    /** If it turns out we missed, is there a source close enough to try again? */
    private boolean canFixAMiss(WorldState world) {
        for (Source source : settings.order()) {
            if (ballsAt(world, source) > 0 && collectFits(world, source)) return true;
        }
        return false;
    }

    private int ballsAt(WorldState world, Source source) {
        int space = AutoConstants.MAX_BALLS_HELD - world.getPollenHeld();
        int there = world.getRemaining(source);
        if (!settings.countsBalls && there > space) return 0; // we couldn't stop at 4
        return Math.min(there, space);
    }

    private boolean collectFits(WorldState world, Source source) {
        Place to = settings.route.to(source);
        Place spot = nearestShootingSpot(world, to.blueX, to.blueY);
        return secondsToCollectAndShoot(world, source)
                + times.driveSeconds(spot, settings.route.park)
                + parkMarginSeconds(world) <= world.getTimeLeftSeconds();
    }

    private double secondsToCollectAndShoot(WorldState world, Source source) {
        Place to = settings.route.to(source);
        Place spot = nearestShootingSpot(world, to.blueX, to.blueY);
        int heldAfter = Math.min(AutoConstants.MAX_BALLS_HELD, world.getPollenHeld() + world.getRemaining(source));

        return secondsFromHere(world, settings.route.from(source))
                + times.pickupSeconds(settings.route, source)
                + times.driveSeconds(to, spot)
                + times.shootSeconds(ballsToShoot(world, heldAfter));
    }

    private int ballsToShoot(WorldState world, int held) {
        int needed = world.getBallsToTip();
        return settings.saveExtraBalls && needed > 0 ? Math.min(held, needed) : held;
    }

    private Place nearestShootingSpot(WorldState world, double blueX, double blueY) {
        HiveCell target = world.getBlueViewRaisedCell();
        if (world.isWaitingForTip()) {
            target = target.opposite(); // it is about to tip
        }

        Place best = null;
        double bestSeconds = Double.POSITIVE_INFINITY;
        for (Place spot : settings.route.shootingSpots(target, settings.shootFromCorners)) {
            // The start is only for the first shots, while we're still there. No path goes back to it.
            boolean atSpot = Math.hypot(blueX - spot.blueX, blueY - spot.blueY) < AutoConstants.AT_PLACE_INCHES;
            if (spot == settings.route.start && !atSpot) continue;

            double seconds = times.driveSeconds(blueX, blueY, spot);
            if (seconds < bestSeconds) {
                best = spot;
                bestSeconds = seconds;
            }
        }
        return best;
    }

    private boolean isAtShootingSpot(WorldState world) {
        for (Place spot : settings.route.shootingSpots(world.getBlueViewRaisedCell(), settings.shootFromCorners)) {
            double inches = Math.hypot(world.getBlueViewX() - spot.blueX, world.getBlueViewY() - spot.blueY);
            if (inches < AutoConstants.AT_PLACE_INCHES) return true;
        }
        return false;
    }

    private double secondsFromHere(WorldState world, Place place) {
        return times.driveSeconds(world.getBlueViewX(), world.getBlueViewY(), place);
    }
}
