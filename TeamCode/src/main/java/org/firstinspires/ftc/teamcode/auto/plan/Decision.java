package org.firstinspires.ftc.teamcode.auto.plan;

/** What to do next, and why. The reason goes in the match log. */
public class Decision {
    public enum Task { COLLECT, SHOOT, WAIT, PARK }

    public final Task task;
    /** Only for COLLECT, otherwise null. */
    public final Source source;
    /** Where to drive. Null for WAIT. */
    public final Place place;
    /** Only for SHOOT, otherwise 0. */
    public final int ballsToShoot;
    public final String reason;

    private Decision(Task task, Source source, Place place, int ballsToShoot, String reason) {
        this.task = task;
        this.source = source;
        this.place = place;
        this.ballsToShoot = ballsToShoot;
        this.reason = reason;
    }

    static Decision collect(Source source, String reason) {
        return new Decision(Task.COLLECT, source, source.from, 0, reason);
    }

    static Decision shoot(Place place, int balls, String reason) {
        return new Decision(Task.SHOOT, null, place, balls, reason);
    }

    static Decision waitHere(String reason) {
        return new Decision(Task.WAIT, null, null, 0, reason);
    }

    static Decision park(String reason) {
        return new Decision(Task.PARK, null, Place.PARK, 0, reason);
    }

    @Override
    public String toString() {
        String what = task == Task.COLLECT ? task + " " + source
                : task == Task.SHOOT ? task + " " + ballsToShoot + " from " + place
                : task.toString();
        return what + ": " + reason;
    }
}
