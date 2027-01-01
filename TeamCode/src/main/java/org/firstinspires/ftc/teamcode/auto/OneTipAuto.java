package org.firstinspires.ftc.teamcode.auto;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.auto.run.AutoKind;

/**
 * Our reliable fallback: tip the HIVE once, then LEAVE and PARK.
 *
 * It shoots its 4 preloads from the start and waits there to see whether the HIVE tipped. If it did, it
 * parks. If not, it gets 4 more balls from the nearest source and tries again.
 */
@Autonomous(name = "One Tip Auto", group = "!Auto")
public class OneTipAuto extends PlannedAuto {
    @Override
    protected AutoKind kind() {
        return AutoKind.ONE_TIP;
    }
}
