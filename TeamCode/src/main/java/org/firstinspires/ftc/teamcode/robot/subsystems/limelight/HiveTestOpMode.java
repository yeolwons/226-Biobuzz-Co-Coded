package org.firstinspires.ftc.teamcode.robot.subsystems.limelight;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.hive.HeightRecorder;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.firstinspires.ftc.teamcode.auto.hive.HiveTracker;
import org.firstinspires.ftc.teamcode.auto.hive.TagSighting;
import org.firstinspires.ftc.teamcode.robot.Constants;
import org.firstinspires.ftc.teamcode.robot.subsystems.turret.Turret;

import java.util.List;
import java.util.Locale;

/**
 * Shows what the turret Limelight sees on our HIVE, and calibrates the tag heights.
 * No motors run. Push the robot and turn the turret by hand. Press Init with the turret pointing
 * straight ahead, because that becomes 0 degrees. Steps are in docs/phase-1-hive-test.md.
 */
@TeleOp(name = "HIVE Test", group = "Test")
public class HiveTestOpMode extends OpMode {
    private static final int CALIBRATION_FRAMES = 30;
    private static final double CALIBRATION_TIMEOUT_SECONDS = 10;

    private Limelight limelight;
    private Turret turret;
    private HiveTracker tracker;
    private boolean blueAlliance = true;

    private HiveState lastState = HiveState.UNKNOWN;
    private double turretSpeed = 0;
    private double lastFrameId = Double.NaN;
    private int framesThisSecond = 0;
    private int framesPerSecond = 0;
    private double secondStarted = 0;

    private HeightRecorder recorder; // null when not recording
    private HiveCell recordingCell;
    private double recordingStarted;
    private int rejectedBeforeRecording;

    @Override
    public void init() {
        limelight = new Limelight(hardwareMap, Constants.AllianceColor.BLUE);
        turret = new Turret(hardwareMap);
        turret.resetTurretEncoder();
        turret.letTurnByHand();
        tracker = new HiveTracker(blueAlliance);
        telemetry.log().setCapacity(8);
    }

    @Override
    public void init_loop() {
        limelight.update();
        if (gamepad1.xWasPressed()) chooseAlliance(true);
        if (gamepad1.bWasPressed()) chooseAlliance(false);

        telemetry.addData("Alliance", "%s   (X = blue, B = red)", blueAlliance ? "BLUE" : "RED");
        telemetry.addData("Limelight", limelight.isConnected()
                ? "connected" : "NOT CONNECTED: wait 20 s, then check the blue USB port");
        telemetry.update();
    }

    private void chooseAlliance(boolean blue) {
        blueAlliance = blue;
        tracker = new HiveTracker(blueAlliance);
    }

    @Override
    public void start() {
        // Forget anything seen during init, so the count starts at 0 like a real match.
        tracker.reset(HiveCell.raisedAtMatchStart(blueAlliance));
    }

    @Override
    public void loop() {
        double now = getRuntime();
        limelight.update();
        turretSpeed = turret.getDegreesPerSecond();
        double frameId = limelight.getFrameId();
        boolean newFrame = frameId != lastFrameId;
        List<TagSighting> tags = limelight.getTagSightings(turret.getCurrentAngle());

        tracker.update(now, frameId, limelight.getFrameAgeSeconds(), tags, turretSpeed);
        if (newFrame) {
            lastFrameId = frameId;
            framesThisSecond++;
            record();
        }
        checkRecordingTimeout(now);
        countFrames(now);
        logStateChange(now);
        readButtons();
        show(now, tags);
    }

    private void readButtons() {
        if (gamepad1.aWasPressed()) startRecording(HiveCell.FAR);
        if (gamepad1.yWasPressed()) startRecording(HiveCell.AUDIENCE);

        if (gamepad1.dpadUpWasPressed()) {
            tracker.reset(tracker.getRaisedCell());
            telemetry.log().add("Tip count back to 0");
        }
    }

    private void startRecording(HiveCell raisedCell) {
        recordingCell = raisedCell;
        recorder = new HeightRecorder(CALIBRATION_FRAMES);
        recordingStarted = getRuntime();
        rejectedBeforeRecording = tracker.getRejectedCount();
    }

    private void record() {
        if (recorder == null) return;

        recorder.add(tracker.getFarHeightInches(), tracker.getAudienceHeightInches());

        if (recorder.isDone()) {
            boolean farUp = recordingCell == HiveCell.FAR;
            telemetry.log().add(String.format(Locale.US, "HIVE_FAR_TAGS_%s_INCHES = %.1f",
                    farUp ? "UP" : "DOWN", recorder.getFarAverage()));
            telemetry.log().add(String.format(Locale.US, "HIVE_AUDIENCE_TAGS_%s_INCHES = %.1f  (spread %.1f)",
                    farUp ? "DOWN" : "UP", recorder.getAudienceAverage(), recorder.getSpreadInches()));
            warnIfRejected();
            recorder = null;
        }
    }

    private void checkRecordingTimeout(double now) {
        if (recorder != null && now - recordingStarted > CALIBRATION_TIMEOUT_SECONDS) {
            telemetry.log().add("Recording stopped: only " + recorder.getFrames() + " good frames");
            warnIfRejected();
            recorder = null;
        }
    }

    /** Heights that can't be right usually mean the marker size or the camera tilt is wrong. */
    private void warnIfRejected() {
        int rejected = tracker.getRejectedCount() - rejectedBeforeRecording;
        if (rejected > 0) {
            telemetry.log().add(rejected + " impossible readings: check marker size and tilt");
        }
    }

    private void countFrames(double now) {
        if (now - secondStarted >= 1) {
            framesPerSecond = framesThisSecond;
            framesThisSecond = 0;
            secondStarted = now;
        }
    }

    private void logStateChange(double now) {
        if (tracker.getState() != lastState) {
            lastState = tracker.getState();
            telemetry.log().add(String.format(Locale.US, "%.1f s  %s  (tips %d)",
                    now, lastState, tracker.getTipCount()));
        }
    }

    private void show(double now, List<TagSighting> tags) {
        telemetry.addData("Alliance", blueAlliance ? "BLUE" : "RED");
        telemetry.addData("HIVE", tracker.getState());
        telemetry.addData("Raised CELL", "%s%s", tracker.getRaisedCell(),
                tracker.isRaisedCellConfirmed() ? "" : " (assumed, not seen yet)");
        telemetry.addData("Tips", tracker.getTipCount());
        telemetry.addData("Far tags height", "%.1f in  (up %.1f, down %.1f)",
                tracker.getFarHeightInches(),
                AutoConstants.HIVE_FAR_TAGS_UP_INCHES, AutoConstants.HIVE_FAR_TAGS_DOWN_INCHES);
        telemetry.addData("Audience tags height", "%.1f in  (up %.1f, down %.1f)",
                tracker.getAudienceHeightInches(),
                AutoConstants.HIVE_AUDIENCE_TAGS_UP_INCHES, AutoConstants.HIVE_AUDIENCE_TAGS_DOWN_INCHES);

        boolean tooFast = Math.abs(turretSpeed) > AutoConstants.HIVE_MAX_TURRET_DEGREES_PER_SECOND;
        telemetry.addData("Turret", "%.0f deg, %.0f deg/s%s", turret.getCurrentAngle(), turretSpeed,
                tooFast ? "  TOO FAST, ignoring frames" : "");

        for (TagSighting tag : tags) {
            boolean ours = HiveCell.ofTag(tag.id, blueAlliance) != null;
            telemetry.addData("Tag " + tag.id + (ours ? "" : " (not ours)"),
                    "height %.1f, forward %.1f, left %.1f in",
                    tag.heightInches, tag.forwardInches, tag.leftInches);
        }
        if (limelight.getTagsWithout3D() > 0) {
            telemetry.addLine("TAG SEEN BUT NO 3D POSITION: turn on Full 3D in the pipeline");
        }

        telemetry.addData("Frame", "age %.0f ms, %d per second, change %.1f in, %d rejected",
                limelight.getFrameAgeSeconds() * 1000, framesPerSecond,
                tracker.getRecentChangeInches(), tracker.getRejectedCount());
        telemetry.addData("Limelight", "%s, pipeline %d",
                limelight.isConnected() ? "connected" : "NOT CONNECTED", limelight.getPipelineIndex());

        telemetry.addLine(recorder == null
                ? "A = record with FAR up, Y = record with AUDIENCE up, dpad up = tips to 0"
                : "Recording " + recorder.getFrames() + " of " + CALIBRATION_FRAMES + ", hold still");
        telemetry.update();
    }

    @Override
    public void stop() {
        limelight.stop();
    }
}
