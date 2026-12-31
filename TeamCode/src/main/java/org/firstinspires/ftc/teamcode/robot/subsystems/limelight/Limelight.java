package org.firstinspires.ftc.teamcode.robot.subsystems.limelight;

import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Position;
import org.firstinspires.ftc.teamcode.auto.hive.CameraMount;
import org.firstinspires.ftc.teamcode.auto.hive.TagSighting;
import org.firstinspires.ftc.teamcode.robot.Constants;

import java.util.ArrayList;
import java.util.Formatter;
import java.util.List;
import java.util.Set;

public class Limelight {
    public Limelight3A limelight;
    private double tx = 0.0;
    private Constants.AllianceColor allianceColor;

    private static final Set<Integer> BLUE_HIVE_IDS = Set.of(38, 39, 40, 41, 42, 43, 44, 45);
    private static final Set<Integer> RED_HIVE_IDS  = Set.of(30, 31, 32, 33, 34, 35, 36, 37);

    private final CameraMount mount = new CameraMount(
            Constants.TURRET_FORWARD_INCHES,
            Constants.TURRET_LEFT_INCHES,
            Constants.LIMELIGHT_FORWARD_OF_TURRET_INCHES,
            Constants.LIMELIGHT_LEFT_OF_TURRET_INCHES,
            Constants.LIMELIGHT_HEIGHT_INCHES,
            Constants.LIMELIGHT_TILT_UP_DEGREES);
    private int tagsWithout3D = 0;
    private LLResult frame; // the newest frame, read once per loop by update()

    public Limelight(HardwareMap hardwareMap, Constants.AllianceColor allianceColor) {
        limelight = hardwareMap.get(Limelight3A.class, Constants.limelight);
        limelight.pipelineSwitch(0);
        limelight.setPollRateHz(100);
        limelight.start();
        update();

        this.allianceColor = allianceColor;
    }

    public void getClosest(){
        LLResult result = limelight.getLatestResult();
        if (result != null && result.isValid()) {
            tx = result.getTx();
        }
    }

    public boolean hiveTagVisible() {
        LLResult result = limelight.getLatestResult();
        if (result == null || !result.isValid()) {
            return false;
        }

        List<LLResultTypes.FiducialResult> fiducials = result.getFiducialResults();
        if (fiducials == null || fiducials.isEmpty()) {
            return false;
        }

        Set<Integer> allowedIds = (allianceColor == Constants.AllianceColor.BLUE)
                ? BLUE_HIVE_IDS
                : RED_HIVE_IDS;

        for (LLResultTypes.FiducialResult fiducial : fiducials) {
            if (allowedIds.contains(fiducial.getFiducialId())) {
                return true;
            }
        }
        return false;
    }

    public String getVisibleHiveTagsSummary() {
        LLResult result = limelight.getLatestResult();
        if (result == null || !result.isValid()) {
            return "none";
        }

        List<LLResultTypes.FiducialResult> fiducials = result.getFiducialResults();
        if (fiducials == null || fiducials.isEmpty()) {
            return "none";
        }

        List<String> tags = new ArrayList<>();
        for (LLResultTypes.FiducialResult fiducial : fiducials) {
            int id = fiducial.getFiducialId();
            if (BLUE_HIVE_IDS.contains(id)) {
                tags.add("B" + id);
            } else if (RED_HIVE_IDS.contains(id)) {
                tags.add("R" + id);
            } else {
                tags.add(String.valueOf(id));
            }
        }

        return tags.isEmpty() ? "none" : String.join(", ", tags);
    }
    public double getTx() {
        return tx;
    }

    public void switchPipeline(int pipeline) {
        limelight.pipelineSwitch(pipeline);
    }

    /**
     * Call once per loop, before the methods below. They all read this one frame, so the tags,
     * the frame ID and the age always belong together.
     */
    public void update() {
        frame = limelight.getLatestResult();
    }

    /** True if the Limelight has sent data in the last 250 ms. */
    public boolean isConnected() {
        return limelight.isConnected();
    }

    /** Changes every time the camera takes a new picture. */
    public double getFrameId() {
        return frame.getTimestamp();
    }

    /** Time since this data arrived, plus the Limelight's own delay in taking and processing it. */
    public double getFrameAgeSeconds() {
        double ageMs = frame.getStaleness() + frame.getCaptureLatency() + frame.getTargetingLatency();
        return ageMs / 1000.0;
    }

    public int getPipelineIndex() {
        return frame.getPipelineIndex();
    }

    /**
     * Every tag in the newest frame, measured from the robot. Both alliances' tags are included.
     * The pipeline must have "Full 3D" on and the tag size set to 82.55 mm (3.25 in).
     *
     * @param turretDegrees which way the turret points, from Turret.getCurrentAngle()
     */
    public List<TagSighting> getTagSightings(double turretDegrees) {
        List<TagSighting> sightings = new ArrayList<>();
        tagsWithout3D = 0;

        for (LLResultTypes.FiducialResult fiducial : frame.getFiducialResults()) {
            Position position = fiducial.getTargetPoseCameraSpace().getPosition().toUnit(DistanceUnit.INCH);

            if (position.z <= 0) { // zero when 3D is off. A real tag is always in front of the lens.
                tagsWithout3D++;
                continue;
            }

            sightings.add(mount.locate(fiducial.getFiducialId(), position.x, position.y, position.z, turretDegrees));
        }
        return sightings;
    }

    /** Tags in the newest frame that had no 3D position. If this isn't 0, turn on "Full 3D". */
    public int getTagsWithout3D() {
        return tagsWithout3D;
    }

    public void stop() {
        limelight.stop();
    }
}
