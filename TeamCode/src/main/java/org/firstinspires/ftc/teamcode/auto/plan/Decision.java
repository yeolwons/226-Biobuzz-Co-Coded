package org.firstinspires.ftc.teamcode.auto.plan;

/** What to do next, and why. The reason goes in the match log. */
public class Decision {
    public enum Task { COLLECT, SHOOT, WAIT, PARK }

    public final Task task;
    /** Only for COLLECT, otherwise null. */
    public final Source source;
    /** Where to drive. Null for WAIT. */
    public final Place place;
    /** Only for COLLECT, otherwise 0. Stop the intake at this many, so we never hold more than 4 (G407). */
    public final int ballsToPickUp;
    /** Only for SHOOT, otherwise 0. */
    public final int ballsToShoot;
    public final String reason;

    private Decision(Task task, Source source, Place place, int ballsToPickUp, int ballsToShoot,
                     String reason) {
        this.task = task;
        this.source = source;
        this.place = place;
        this.ballsToPickUp = ballsToPickUp;
        this.ballsToShoot = ballsToShoot;
        this.reason = reason;
    }

    public static Decision collect(Source source, Place place, int balls, String reason) {
        return new Decision(Task.COLLECT, source, place, balls, 0, reason);
    }

    public static Decision shoot(Place place, int balls, String reason) {
        return new Decision(Task.SHOOT, null, place, 0, balls, reason);
    }

    public static Decision waitHere(String reason) {
        return new Decision(Task.WAIT, null, null, 0, 0, reason);
    }

    public static Decision park(Place place, String reason) {
        return new Decision(Task.PARK, null, place, 0, 0, reason);
    }

    @Override
    public String toString() {
        String what = task == Task.COLLECT ? task + " " + ballsToPickUp + " " + source
                : task == Task.SHOOT ? task + " " + ballsToShoot + " from " + place
                : task.toString();
        return what + ": " + reason;
    }
}
