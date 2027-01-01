package org.firstinspires.ftc.teamcode.auto.run;

import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.firstinspires.ftc.teamcode.auto.hive.HiveTracker;
import org.firstinspires.ftc.teamcode.robot.Constants;
import org.firstinspires.ftc.teamcode.robot.subsystems.limelight.Limelight;
import org.firstinspires.ftc.teamcode.robot.subsystems.turret.Turret;

/** The Limelight and the HIVE tracker together. Works without a Limelight: then it's always UNKNOWN. */
public class HiveWatcher {
    private final Limelight limelight; // null if it isn't in the robot configuration
    private final Turret turret;
    private HiveTracker tracker;

    public HiveWatcher(HardwareMap hardwareMap, boolean blueAlliance, Turret turret) {
        this.turret = turret;
        tracker = new HiveTracker(blueAlliance);

        Limelight found = null;
        try {
            found = new Limelight(hardwareMap, blueAlliance ? Constants.AllianceColor.BLUE : Constants.AllianceColor.RED);
        } catch (IllegalArgumentException notInTheConfiguration) {
            // Keep going. A missing camera must not stop our auto.
        }
        limelight = found;
    }

    /** Forgets everything seen so far. Call when AUTO starts, so nothing from init counts as a tip. */
    public void startOver(boolean blueAlliance) {
        tracker = new HiveTracker(blueAlliance);
    }

    public void update(double nowSeconds) {
        if (limelight == null) return;
        limelight.update();
        tracker.update(nowSeconds, limelight.getFrameId(), limelight.getFrameAgeSeconds(),
                limelight.getTagSightings(turret.getCurrentAngle()), turret.getDegreesPerSecond());
    }

    public HiveState getState() {
        return tracker.getState();
    }

    /** False if there's no Limelight, or it stopped sending data. */
    public boolean isConnected() {
        return limelight != null && limelight.isConnected();
    }

    public String getStatus() {
        if (limelight == null) return "NOT IN THE ROBOT CONFIGURATION";
        return limelight.isConnected() ? "connected" : "NOT CONNECTED";
    }

    public void stop() {
        if (limelight != null) limelight.stop();
    }
}
