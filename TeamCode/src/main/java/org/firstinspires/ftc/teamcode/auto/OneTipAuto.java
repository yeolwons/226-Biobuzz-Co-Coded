package org.firstinspires.ftc.teamcode.auto;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.auto.plan.PlannerSettings;

/**
 * Our reliable fallback: tip the HIVE once, then LEAVE and PARK.
 *
 * It shoots its 4 preloads from the start and waits there to see whether the HIVE tipped. If it did, it
 * parks. If not, it gets 4 more balls from the nearest source and tries again.
 */
@Autonomous(name = "One Tip Auto", group = "!Auto")
public class OneTipAuto extends PlannedAuto {
    @Override
    protected int mostTips() {
        return 1;
    }

    @Override
    protected void adjust(PlannerSettings settings) {
        settings.shootFromCorners = false; // there's plenty of time, so use the easier spots
    }
}
