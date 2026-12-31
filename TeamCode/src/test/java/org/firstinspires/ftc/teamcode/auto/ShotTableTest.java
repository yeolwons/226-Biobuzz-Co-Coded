package org.firstinspires.ftc.teamcode.auto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The shots in here are made up. The real ones go in AutoConstants.HOOD_SHOTS. */
public class ShotTableTest {
    private static final ShotTable.Shot[] MADE_UP = {
            new ShotTable.Shot(40, 4000, 20), new ShotTable.Shot(60, 4400, 30), new ShotTable.Shot(70, 4500, 40)};

    @Test
    public void fixedHoodUsesTheTeleOpLine() {
        ShotTable table = new ShotTable(false, new ShotTable.Shot[0]);
        assertEquals(11.21947 * 50 + 3721.01098, table.forDistance(50).rpm, 0.01);
        assertTrue(Double.isNaN(table.forDistance(50).hoodDegrees));
    }

    @Test
    public void averagesBetweenTestedShots() {
        ShotTable table = new ShotTable(true, MADE_UP);
        assertEquals(4200, table.forDistance(50).rpm, 0.01);
        assertEquals(25, table.forDistance(50).hoodDegrees, 0.01);
        assertEquals(35, table.forDistance(65).hoodDegrees, 0.01);
        assertEquals(4400, table.forDistance(60).rpm, 0.01);
    }

    @Test
    public void neverGuessesPastWhatWeTested() {
        ShotTable table = new ShotTable(true, MADE_UP);
        assertEquals(4000, table.forDistance(10).rpm, 0.01);
        assertEquals(40, table.forDistance(200).hoodDegrees, 0.01);
    }

    @Test(expected = IllegalStateException.class)
    public void refusesToStartWithAnEmptyTable() {
        new ShotTable(true, new ShotTable.Shot[0]);
    }

    @Test
    public void theFixedHoodIsWhatWeUseToday() {
        ShotTable.fromConstants().forDistance(50); // must not throw
    }
}
