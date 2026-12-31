package org.firstinspires.ftc.teamcode.auto.hive;

/** Where the camera sits on the robot. It faces the robot's front and is tilted up. */
public class CameraMount {
    private final double forwardInches;
    private final double leftInches;
    private final double heightInches;
    private final double tiltRadians;

    public CameraMount(double forwardInches, double leftInches, double heightInches, double tiltUpDegrees) {
        this.forwardInches = forwardInches;
        this.leftInches = leftInches;
        this.heightInches = heightInches;
        this.tiltRadians = Math.toRadians(tiltUpDegrees);
    }

    /**
     * Turns a tag position measured by the camera into one measured from the robot.
     * Limelight camera space: right is positive, DOWN is positive, and out of the lens is positive.
     */
    public TagSighting locate(int tagId, double rightInches, double downInches, double outInches) {
        double cos = Math.cos(tiltRadians);
        double sin = Math.sin(tiltRadians);

        return new TagSighting(
                tagId,
                forwardInches + outInches * cos + downInches * sin,
                leftInches - rightInches,
                heightInches + outInches * sin - downInches * cos
        );
    }
}
