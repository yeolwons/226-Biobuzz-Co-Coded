package org.firstinspires.ftc.teamcode.robot.utils;

import com.acmerobotics.dashboard.FtcDashboard;

import org.firstinspires.ftc.robotcore.external.Telemetry;

/** Things that must be off in a match. Call from init() of every OpMode we use in matches. */
public class MatchCheck {

    /**
     * Shows a warning on the Driver Station if FTC Dashboard is on (rule R704).
     * To turn it off: run the TeleOp called "Enable/Disable Dashboard" once.
     * It stays off after a restart, until someone runs that OpMode again.
     */
    public static void warnIfDashboardOn(Telemetry telemetry) {
        addDashboardWarning(telemetry);
        telemetry.update();
    }

    /** The same, for OpModes that call telemetry.update() themselves. */
    public static void addDashboardWarning(Telemetry telemetry) {
        FtcDashboard dashboard = FtcDashboard.getInstance();

        if (dashboard != null && dashboard.isEnabled()) {
            telemetry.addLine("!!! DASHBOARD IS ON: NOT ALLOWED IN A MATCH !!!");
            telemetry.addLine("Run TeleOp \"Enable/Disable Dashboard\" to turn it off.");
        } else {
            telemetry.addLine("Dashboard is off. OK for a match.");
        }
    }
}
