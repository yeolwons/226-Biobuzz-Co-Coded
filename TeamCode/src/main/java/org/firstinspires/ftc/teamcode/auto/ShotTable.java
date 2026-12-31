package org.firstinspires.ftc.teamcode.auto;

/**
 * Which RPM and hood angle to use for a distance. Plain Java, so it can be tested on a laptop.
 *
 * With the fixed hood, RPM comes from the line we already use in TeleOp. With the adjustable hood,
 * both come from a table of shots we have tested, and distances in between are averaged.
 */
public class ShotTable {
    /** One tested shot. */
    public static class Shot {
        public final double distanceInches;
        public final double rpm;
        /** NaN with the fixed hood. */
        public final double hoodDegrees;

        public Shot(double distanceInches, double rpm, double hoodDegrees) {
            this.distanceInches = distanceInches;
            this.rpm = rpm;
            this.hoodDegrees = hoodDegrees;
        }
    }

    private final boolean adjustableHood;
    private final Shot[] tested;

    /** @param tested shots that went in, nearest first. Not used with the fixed hood. */
    public ShotTable(boolean adjustableHood, Shot[] tested) {
        this.adjustableHood = adjustableHood;
        this.tested = tested;

        if (!adjustableHood) return;
        if (tested.length < 2) {
            throw new IllegalStateException("The adjustable hood is on, but HOOD_SHOTS in AutoConstants "
                    + "has fewer than 2 tested shots. Fill it in, or set USE_ADJUSTABLE_HOOD to false.");
        }
        for (int i = 1; i < tested.length; i++) {
            if (tested[i].distanceInches <= tested[i - 1].distanceInches) {
                throw new IllegalStateException("HOOD_SHOTS must go from nearest to farthest.");
            }
        }
    }

    public static ShotTable fromConstants() {
        return new ShotTable(AutoConstants.USE_ADJUSTABLE_HOOD, AutoConstants.HOOD_SHOTS);
    }

    /** RPM for the fixed hood. From our own test shots; it is the same line TeleOp uses. */
    public static double fixedHoodRPM(double distanceInches) {
        return 11.21947 * distanceInches + 3721.01098;
    }

    /** @param distanceInches from the turret's axis to the CELL's opening, along the floor */
    public Shot forDistance(double distanceInches) {
        if (!adjustableHood) {
            return new Shot(distanceInches, fixedHoodRPM(distanceInches), Double.NaN);
        }

        // Outside what we've tested, use the nearest tested shot instead of guessing.
        if (distanceInches <= tested[0].distanceInches) return tested[0];
        if (distanceInches >= tested[tested.length - 1].distanceInches) return tested[tested.length - 1];

        int far = 1;
        while (tested[far].distanceInches < distanceInches) far++;
        Shot a = tested[far - 1];
        Shot b = tested[far];
        double part = (distanceInches - a.distanceInches) / (b.distanceInches - a.distanceInches);
        return new Shot(distanceInches,
                a.rpm + (b.rpm - a.rpm) * part,
                a.hoodDegrees + (b.hoodDegrees - a.hoodDegrees) * part);
    }
}
