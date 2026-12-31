package org.firstinspires.ftc.teamcode.auto.path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.junit.Test;

/** What the turret camera sees from each part of the field. MatchSimulator relies on these. */
public class CameraViewTest {
    private static final Field[] FIELDS = {new Field(141.5), new Field(144)};

    /** True if it sees 2 or more tags with the robot facing any way. */
    private static boolean sees(double x, double y, HiveCell aimAt, HiveCell raised, Field field) {
        for (int heading = 0; heading < 360; heading += 45) {
            if (CameraView.tagsSeen(new Pose(x, y, Math.toRadians(heading)), aimAt, raised, field) < 2) return false;
        }
        return true;
    }

    @Test
    public void onTheFarSideWeSeeTheTagsOnlyWhenTheFarCellIsUp() {
        for (Field field : FIELDS) {
            for (double x = 80; x <= 134; x += 6) {
                for (double y = 108; y <= 132; y += 6) {
                    assertTrue(x + ", " + y, sees(x, y, HiveCell.FAR, HiveCell.FAR, field));
                }
                assertEquals(0, CameraView.tagsSeen(new Pose(x, 125, 0), HiveCell.FAR, HiveCell.AUDIENCE, field));
            }
        }
    }

    @Test
    public void onTheAudienceSideWeSeeThemOnlyWhenTheAudienceCellIsUp() {
        for (Field field : FIELDS) {
            for (double x = 80; x <= 134; x += 6) {
                for (double y = 10; y <= 34; y += 6) {
                    assertTrue(x + ", " + y, sees(x, y, HiveCell.AUDIENCE, HiveCell.AUDIENCE, field));
                }
                assertEquals(0, CameraView.tagsSeen(new Pose(x, 17, 0), HiveCell.AUDIENCE, HiveCell.FAR, field));
            }
        }
    }

    @Test
    public void besideTheHiveAimingAtItsMiddleShowsUsBothWays() {
        for (Field field : FIELDS) {
            for (HiveCell raised : HiveCell.values()) {
                for (double x = 114; x <= 126; x += 3) {
                    for (double y = 60; y <= 80; y += 4) {
                        assertTrue(x + ", " + y + " with " + raised + " up in " + field.sizeInches,
                                sees(x, y, null, raised, field));
                    }
                }
            }
        }
    }
}
