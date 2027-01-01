package org.firstinspires.ftc.teamcode.auto;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.auto.run.AutoKind;

/**
 * Goes for 3 tips. When a third no longer fits, it makes sure of PARK with 2.
 *
 * With today's pickup and feed times it gets 2. A third needs about 1 s FLOWER pickups and 1 s feeds.
 */
@Autonomous(name = "Adaptive Auto (3 tips)", group = "!Auto")
public class AdaptiveAuto extends PlannedAuto {
    @Override
    protected AutoKind kind() {
        return AutoKind.ADAPTIVE;
    }
}
