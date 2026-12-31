package org.firstinspires.ftc.teamcode.auto.hive;

/** Where one AprilTag is, measured from the robot's center at floor level. */
public class TagSighting {
    public final int id;
    public final double forwardInches;
    public final double leftInches;
    public final double heightInches;

    public TagSighting(int id, double forwardInches, double leftInches, double heightInches) {
        this.id = id;
        this.forwardInches = forwardInches;
        this.leftInches = leftInches;
        this.heightInches = heightInches;
    }
}
