package org.firstinspires.ftc.teamcode.auto.run;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.firstinspires.ftc.teamcode.auto.plan.PartnerMode;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.junit.Test;

public class AutoMenuTest {
    @Test
    public void changesEveryChoice() {
        AutoMenu menu = new AutoMenu(3);
        menu.left();
        assertTrue(menu.isBlueAlliance());
        menu.right();
        assertFalse(menu.isBlueAlliance());
        menu.down();
        menu.right();
        assertEquals(Route.BACKUP, menu.getRoute());
        menu.down();
        menu.right();
        menu.down();
        menu.left();

        assertEquals(2, menu.getSettings().targetTips);
        assertEquals(Route.BACKUP, menu.getSettings().route);
        assertEquals(PartnerMode.SHOOTS, menu.getSettings().partnerMode);
    }

    @Test
    public void goesAroundAndKeepsTipsInRange() {
        AutoMenu menu = new AutoMenu(1);
        menu.up(); // from the first line to the last
        menu.right();
        menu.left();
        menu.left();
        assertEquals(1, menu.getSettings().targetTips);
        assertTrue(menu.getLines().get(3).startsWith(">"));
    }

    @Test
    public void saysWhichWallToTouch() {
        AutoMenu menu = new AutoMenu(1);
        menu.left(); // blue
        assertTrue(menu.getLines().get(1).contains("far wall"));
        menu.right(); // red
        assertTrue(menu.getLines().get(1).contains("audience wall"));
    }

    @Test
    public void warnsWhenTheCameraSeesTheWrongThing() {
        AutoMenu menu = new AutoMenu(1);
        menu.left(); // blue
        assertTrue(menu.getCameraCheck(HiveState.FAR_UP).startsWith("OK"));
        assertTrue(menu.getCameraCheck(HiveState.AUDIENCE_UP).contains("WRONG"));
        assertTrue(menu.getCameraCheck(HiveState.SWINGING).contains("WRONG"));
        menu.right(); // red starts the other way
        assertTrue(menu.getCameraCheck(HiveState.AUDIENCE_UP).startsWith("OK"));
    }

    /** Nobody is BLUE by accident. */
    @Test
    public void warnsUntilSomeonePicksAnAlliance() {
        AutoMenu menu = new AutoMenu(3);
        menu.down(); // changing something else doesn't count
        menu.right();
        menu.up();
        assertFalse(menu.isAlliancePicked());
        assertTrue(menu.getWarning().toString().contains("WILL NOT MOVE"));
        assertTrue(menu.getLines().get(0).contains("???"));
        assertFalse(menu.getCameraCheck(HiveState.FAR_UP).contains("OK"));

        menu.right();
        menu.right(); // pressing it twice doesn't change it back
        assertTrue(menu.isAlliancePicked());
        assertFalse(menu.isBlueAlliance());
        assertTrue(menu.getWarning().isEmpty());
        menu.left();
        assertTrue(menu.isBlueAlliance());
    }
}
