package org.firstinspires.ftc.teamcode.auto.hive;

/**
 * Where the camera sits. It is on the turret, tilted up, and faces the same way as the shooter.
 *
 * Turning the turret changes which way the camera points, but not its height or its tilt. So a
 * tag's HEIGHT comes out the same at any turret angle.
 */
public class CameraMount {
    private final double turretForwardInches;
    private final double turretLeftInches;
    private final double cameraForwardInches;
    private final double cameraLeftInches;
    private final double heightInches;
    private final double tiltRadians;

    /**
     * @param turretForwardInches the turret's axis, from the robot's center (behind is negative)
     * @param cameraForwardInches the lens, from the turret's axis, in the direction the shooter points
     */
    public CameraMount(double turretForwardInches, double turretLeftInches,
                       double cameraForwardInches, double cameraLeftInches,
                       double heightInches, double tiltUpDegrees) {
        this.turretForwardInches = turretForwardInches;
        this.turretLeftInches = turretLeftInches;
        this.cameraForwardInches = cameraForwardInches;
        this.cameraLeftInches = cameraLeftInches;
        this.heightInches = heightInches;
        this.tiltRadians = Math.toRadians(tiltUpDegrees);
    }

    /**
     * Turns a tag position measured by the camera into one measured from the robot.
     * Limelight camera space: right is positive, DOWN is positive, and out of the lens is positive.
     *
     * @param turretDegrees 0 = robot front, counterclockwise is positive, like Turret
     */
    public TagSighting locate(int tagId, double rightInches, double downInches, double outInches,
                              double turretDegrees) {
        double cosTilt = Math.cos(tiltRadians);
        double sinTilt = Math.sin(tiltRadians);

        // From the turret's axis, along the way the turret points
        double ahead = cameraForwardInches + outInches * cosTilt + downInches * sinTilt;
        double left = cameraLeftInches - rightInches;
        double height = heightInches + outInches * sinTilt - downInches * cosTilt;

        // Turn that to match the robot
        double cosTurret = Math.cos(Math.toRadians(turretDegrees));
        double sinTurret = Math.sin(Math.toRadians(turretDegrees));
        return new TagSighting(
                tagId,
                turretForwardInches + ahead * cosTurret - left * sinTurret,
                turretLeftInches + ahead * sinTurret + left * cosTurret,
                height
        );
    }
}
