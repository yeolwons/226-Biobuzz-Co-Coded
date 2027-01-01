package org.firstinspires.ftc.teamcode.auto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.auto.plan.Place;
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
        assertTrue("The path tests check 140.5, 141, 141.5 and 144. Add yours in CollisionChecker if it's outside that range.",
                Field.OURS.sizeInches >= 140.5 && Field.OURS.sizeInches <= 144);
    }

    /** Found in the final review: on a 141 in field the route went 0.2 in into the wall. */
    @Test
    public void wallSpotsFollowTheFieldSize() {
        for (Field field : new Field[]{new Field(140.5), new Field(141), new Field(141.5), new Field(144)}) {
            assertEquals(6.5, field.sizeInches - Place.START.blueY(field), 0.001);
            assertEquals(6.5, field.sizeInches - Place.GARDEN_END.blueY(field), 0.001);
            assertEquals(6.5, field.sizeInches - Place.PARTNER_START.blueX(field), 0.001);
            assertEquals(16, field.sizeInches - Place.FLOWER_SIDE.blueX(field), 0.001);
        }
        Field drawnOn = new Field(141.5);
        assertEquals(101, Place.START.blueX(drawnOn), 0.001);
        assertEquals(135, Place.START.blueY(drawnOn), 0.001);
        assertEquals(125.5, Place.FLOWER_SIDE.blueX(drawnOn), 0.001);
        assertEquals(93, Place.FLOWER_SIDE.blueY(drawnOn), 0.001);
        assertEquals(46, Place.PARK.blueY(drawnOn), 0.001);
    }
}
