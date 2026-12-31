package org.firstinspires.ftc.teamcode.auto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FieldTest {
    /** Official positions, measured from the center, must come out right for either field size. */
    @Test
    public void everythingIsPlacedFromTheCenter() {
        for (double size : new double[]{141.5, 144}) {
            Field field = new Field(size);
            assertEquals(size / 2, field.centerInches, 0.001);
            assertEquals(12.75, field.blueHiveX - field.centerInches, 0.001);
            assertEquals(24, field.audienceFlowerX - field.centerInches, 0.001);
            assertEquals(24, field.sideFlowerY - field.centerInches, 0.001);
            assertEquals(size - 2.4, field.sideFlowerX, 0.001);
        }
    }

    @Test
    public void turningTwiceGetsYouBack() {
        Field field = new Field(141.5);
        assertEquals(40.5, field.turn(101), 0.001);
        assertEquals(101, field.turn(field.turn(101)), 0.001);
        assertEquals(field.centerInches, field.turn(field.centerInches), 0.001);
    }

    @Test
    public void ourFieldIsOneOfTheSizesWeCheckPathsFor() {
        assertTrue("PathLibraryTest checks 141.5 and 144. Add yours there if it's outside that range.",
                Field.OURS.sizeInches >= 141.5 && Field.OURS.sizeInches <= 144);
    }
}
