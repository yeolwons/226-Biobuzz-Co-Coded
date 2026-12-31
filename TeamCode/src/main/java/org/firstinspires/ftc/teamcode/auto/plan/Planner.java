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
        if (world.isWaitingForTip() && held > 0 && isAtShootingSpot(world) && !world.isSwingStuck()) {
            return Decision.waitHere("shot enough, checking for a tip");
        }

        // 3. We have all the tips we want, and the last one wasn't just a guess.
        if (world.getTips() >= settings.targetTips && !world.isLastTipAssumed()) {
            return Decision.park(settings.route.park, "got " + world.getTips() + " tips");
        }

        // 4. We have a safe number of tips and can't finish another one, so don't risk being late.
        if (world.getTips() >= AutoConstants.PLAN_SAFE_TIPS && !canFinishAnotherTip(world)) {
            return Decision.park(settings.route.park, "no time to finish tip " + (world.getTips() + 1));
        }

        // 5. Shoot when we can finish the tip, or when we're full.
        boolean canFinishTip = needed > 0 && held >= needed;
        boolean full = held >= settings.shootWhenHolding;
        if (canFinishTip || full) {
            Decision shoot = shootIfItFits(world, canFinishTip ? "can finish the tip" : "holding " + held);
            if (shoot != null) return shoot;
        }

        // 6. Get more, if there is time to come back and shoot them.
        if (!full) {
            for (Source source : settings.order()) {
                int balls = Math.min(world.getRemaining(source), AutoConstants.MAX_BALLS_HELD - held);
                boolean worthIt = balls >= AutoConstants.PLAN_MIN_PICKUP
                        || (balls > 0 && held + balls >= needed);
                if (worthIt && collectFits(world, source)) {
                    return Decision.collect(source, settings.route.from(source), balls, "need " + needed + " to tip, holding " + held);
                }
            }
        }

        // 7. Nothing else fits, so use what we have. It still fills the CELL for TELEOP.
        if (held > 0) {
            Decision shoot = shootIfItFits(world, "no time to collect more");
            if (shoot != null) return shoot;
        }

        return Decision.park(settings.route.park, "nothing else fits in " + Math.round(world.getTimeLeftSeconds()) + " s");
    }

    /** Check this every loop, even in the middle of a task. */
    public boolean mustPark(WorldState world) {
        return world.getTimeLeftSeconds() <= secondsFromHere(world, settings.route.park) + AutoConstants.PARK_MARGIN_SECONDS;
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
                + AutoConstants.PARK_MARGIN_SECONDS <= world.getTimeLeftSeconds();
    }

    /** SHOOT, or WAIT if we're there but the HIVE is moving, or null if we can't. */
    private Decision shootIfItFits(WorldState world, String reason) {
        if (world.getHiveState() == HiveState.SWINGING && isAtShootingSpot(world)) {
            return world.isSwingStuck() ? null : Decision.waitHere("HIVE is moving");
        }

        Place spot = nearestShootingSpot(world, world.getBlueViewX(), world.getBlueViewY());
        int balls = ballsToShoot(world, world.getPollenHeld());

        double seconds = secondsFromHere(world, spot)
                + times.shootSeconds(balls)
                + times.driveSeconds(spot, settings.route.park)
                + AutoConstants.PARK_MARGIN_SECONDS;

        return seconds <= world.getTimeLeftSeconds() ? Decision.shoot(spot, balls, reason) : null;
    }

    private boolean collectFits(WorldState world, Source source) {
        Place spot = nearestShootingSpot(world, settings.route.to(source).blueX, settings.route.to(source).blueY);
        int heldAfter = Math.min(AutoConstants.MAX_BALLS_HELD,
                world.getPollenHeld() + world.getRemaining(source));

        double seconds = secondsFromHere(world, settings.route.from(source))
                + times.pickupSeconds(settings.route, source)
                + times.driveSeconds(settings.route.to(source), spot)
                + times.shootSeconds(ballsToShoot(world, heldAfter))
                + times.driveSeconds(spot, settings.route.park)
                + AutoConstants.PARK_MARGIN_SECONDS;

        return seconds <= world.getTimeLeftSeconds();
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
