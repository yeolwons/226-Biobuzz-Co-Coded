package org.firstinspires.ftc.teamcode.auto.plan;

/** Where we can pick up POLLEN. Each one starts with 4. */
public enum Source {
    /** The row along the far wall. We drive along it. */
    GARDEN(Place.GARDEN_START, Place.GARDEN_END),
    /** The FLOWER on the audience wall. We can shoot from there without driving. */
    FLOWER_AUDIENCE(Place.FLOWER_AUDIENCE, Place.FLOWER_AUDIENCE),
    /** The FLOWER on our own alliance wall. */
    FLOWER_SIDE(Place.FLOWER_SIDE, Place.FLOWER_SIDE),
    /** What our partner drops in the LOADING ZONE area. We drive along it. */
    PARTNER(Place.PARTNER_START, Place.PARTNER_END);

    public static final int STARTING_POLLEN = 4;

    public final Place from;
    public final Place to;

    Source(Place from, Place to) {
        this.from = from;
        this.to = to;
    }

    public boolean isFlower() {
        return this == FLOWER_AUDIENCE || this == FLOWER_SIDE;
    }
}
