package org.firstinspires.ftc.teamcode.auto;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.auto.run.AutoKind;

/**
 * Tips the HIVE twice, then LEAVE and PARK. It shoots right where it picks up, and uses the time
 * that's left to fix misses.
 */
@Autonomous(name = "Two Tip Auto", group = "!Auto")
public class TwoTipAuto extends PlannedAuto {
    @Override
    protected AutoKind kind() {
        return AutoKind.TWO_TIPS;
    }
}
