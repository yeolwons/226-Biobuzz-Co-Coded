package org.firstinspires.ftc.teamcode.auto.plan;

import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;

import static org.firstinspires.ftc.teamcode.auto.plan.Place.*;

/**
 * Which spots to use, and in what order to visit the balls. FAST is our main route. BACKUP is the
 * route from Phase 3, for when driving under the HIVE doesn't work out.
 */
public enum Route {
    /**
     * Start, under the HIVE to the audience FLOWER, our partner's balls in the audience corner, the
     * side FLOWER, the GARDEN, PARK.
     */
    FAST(new Source[]{Source.FLOWER_AUDIENCE, Source.PARTNER, Source.FLOWER_SIDE, Source.GARDEN},
            FAST_START, FAST_PARK),
    BACKUP(new Source[]{Source.GARDEN, Source.FLOWER_AUDIENCE, Source.FLOWER_SIDE, Source.PARTNER},
            START, PARK);

    /** First choice first. */
    public final Source[] order;
    public final Place start;
    public final Place park;

    Route(Source[] order, Place start, Place park) {
        this.order = order;
        this.start = start;
        this.park = park;
    }

    /** Where to drive to for these balls. */
    public Place from(Source source) {
        boolean fast = this == FAST;
        switch (source) {
            case FLOWER_AUDIENCE:
                return fast ? FAST_FLOWER_AUDIENCE : FLOWER_AUDIENCE;
            case FLOWER_SIDE:
                return fast ? FAST_FLOWER_SIDE : FLOWER_SIDE;
            case PARTNER:
                return fast ? FAST_CORNER : PARTNER_START;
            default:
                return fast ? FAST_GARDEN : GARDEN_START;
        }
    }

    /** Where we are after picking them up. The same spot, unless we drive along a row of balls. */
    public Place to(Source source) {
        if (this == BACKUP && source == Source.PARTNER) return PARTNER_END;
        if (this == BACKUP && source == Source.GARDEN) return GARDEN_END;
        return from(source);
    }

    /**
     * Spots we can shoot from into this CELL. "Blue view" means red has been turned to match blue.
     *
     * @param fromCorners FAST only: true to shoot right where we pick up in the two corners, like the
     *                    route file. false to drive to a spot with a better view of the CELL first.
     */
    public Place[] shootingSpots(HiveCell blueViewCell, boolean fromCorners) {
        boolean far = blueViewCell == HiveCell.FAR;
        if (this == BACKUP) {
            return far ? new Place[]{START, SHOOT_FAR} : new Place[]{SHOOT_AUDIENCE, FLOWER_AUDIENCE};
        }
        if (fromCorners) {
            return far ? new Place[]{FAST_START, FAST_SHOOT_FAR, FAST_GARDEN}
                    : new Place[]{FAST_FLOWER_AUDIENCE, FAST_CORNER, FAST_SHOOT_AUDIENCE};
        }
        return far ? new Place[]{FAST_START, FAST_SHOOT_FAR, FAST_SHOOT_LAST}
                : new Place[]{FAST_FLOWER_AUDIENCE, FAST_SHOOT_AUDIENCE};
    }
}
