package org.firstinspires.ftc.teamcode.auto.plan;

/** Where we can pick up POLLEN. Each one starts with 4. Route says where to drive for each. */
public enum Source {
    /** The row in the far corner, against the far wall. */
    GARDEN,
    /** The FLOWER on the audience wall. */
    FLOWER_AUDIENCE,
    /** The FLOWER on our own alliance wall. */
    FLOWER_SIDE,
    /** The preloads our partner leaves for us. */
    PARTNER;

    public static final int STARTING_POLLEN = 4;

    public boolean isFlower() {
        return this == FLOWER_AUDIENCE || this == FLOWER_SIDE;
    }
}
