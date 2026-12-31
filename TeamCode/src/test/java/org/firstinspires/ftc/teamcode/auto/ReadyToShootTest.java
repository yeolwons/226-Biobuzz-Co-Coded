package org.firstinspires.ftc.teamcode.auto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.behaviors.EndCondition;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class ReadyToShootTest {
    private boolean shooterReady;
    private boolean turretReady;
    private boolean hoodReady = true;
    private final List<String> log = new ArrayList<>();

    private Command start(double timeoutSeconds) {
        Command wait = AutoCommands.waitUntilReadyToShoot(
                () -> shooterReady, () -> turretReady, () -> hoodReady, timeoutSeconds, log::add);
        wait.start();
        return wait;
    }

    @Test
    public void needsBothAtTheSameMoment() {
        Command wait = start(60);
        assertFalse(wait.done());

        shooterReady = true;
        assertFalse("shooter alone is not enough", wait.done());

        shooterReady = false;
        turretReady = true;
        assertFalse("turret alone is not enough", wait.done());

        shooterReady = true;
        assertTrue(wait.done());
    }

    @Test
    public void waitsForTheHoodToo() {
        shooterReady = true;
        turretReady = true;
        hoodReady = false;
        Command wait = start(60);
        assertFalse(wait.done());
        hoodReady = true;
        assertTrue(wait.done());
    }

    @Test
    public void timeoutEndsTheWaitAndNamesTheProblem() throws InterruptedException {
        shooterReady = true;
        Command wait = start(0.05);
        assertFalse(wait.done());

        Thread.sleep(80);
        assertTrue(wait.done());

        wait.end(EndCondition.NATURALLY);
        assertEquals(1, log.size());
        assertTrue(log.get(0).contains("TURRET NOT READY"));
        assertFalse(log.get(0).contains("SHOOTER NOT READY"));
    }
}
