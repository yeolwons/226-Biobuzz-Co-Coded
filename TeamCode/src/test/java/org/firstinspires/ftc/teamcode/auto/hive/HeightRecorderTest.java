package org.firstinspires.ftc.teamcode.auto.hive;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HeightRecorderTest {
    @Test
    public void averagesOnlyWhatItSaw() {
        HeightRecorder recorder = new HeightRecorder(3);
        recorder.add(48, Double.NaN);
        recorder.add(Double.NaN, Double.NaN); // nothing seen, so it doesn't count
        recorder.add(50, 34);
        assertFalse(recorder.isDone());
        recorder.add(49, 34);
        assertTrue(recorder.isDone());

        assertEquals(49, recorder.getFarAverage(), 0.001);
        assertEquals(34, recorder.getAudienceAverage(), 0.001);
        assertEquals(2, recorder.getSpreadInches(), 0.001);
    }
}
