package org.firstinspires.ftc.teamcode.auto.run;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.Field;
import org.firstinspires.ftc.teamcode.auto.path.PathSet;
import org.firstinspires.ftc.teamcode.auto.plan.PlannerSettings;
import org.firstinspires.ftc.teamcode.auto.plan.Route;
import org.firstinspires.ftc.teamcode.auto.plan.TravelTimes;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

public class MatchLogTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private MatchLog playedMatch() {
        PathSet paths = PathSet.forRoute(Route.FAST, true, Field.OURS);
        TravelTimes times = new TravelTimes();
        paths.giveTimesTo(times);
        PretendRobot robot = new PretendRobot(true, Route.FAST, paths, 1);
        MatchLog log = new MatchLog("test");
        AutoExecutor executor = new AutoExecutor(robot, paths, Field.OURS, true, new PlannerSettings(), times, log::event);
        while (robot.now < 30) {
            robot.step();
            executor.update(robot.now);
            log.update(robot.now, robot.pose(), executor, 12.5);
        }
        return log;
    }

    @Test
    public void everyLineFitsTheTable() throws IOException {
        File logs = new File(folder.getRoot(), "auto-logs");
        assertEquals("Log saved: auto-1.csv", playedMatch().save(logs, "auto-1.csv"));

        List<String> lines = Files.readAllLines(new File(logs, "auto-1.csv").toPath());
        int columns = lines.get(1).split(",").length;
        int events = 0;
        for (String line : lines.subList(2, lines.size() - 1)) {
            String beforeEvent = line.contains("\"") ? line.substring(0, line.indexOf('"')) : line;
            assertEquals(line, columns - 1, beforeEvent.chars().filter(c -> c == ',').count());
            if (line.contains("\"")) events++;
        }
        assertTrue("about 10 lines a second, not " + lines.size(), lines.size() > 250 && lines.size() < 400);
        assertTrue("decisions are in there", events > 10);
    }

    @Test
    public void keepsOnlyTheNewestFiles() throws IOException {
        MatchLog log = new MatchLog("test");
        for (int i = 100; i < 100 + AutoConstants.LOG_FILES_TO_KEEP + 5; i++) {
            log.save(folder.getRoot(), "auto-" + i + ".csv");
        }
        assertEquals(AutoConstants.LOG_FILES_TO_KEEP, folder.getRoot().listFiles().length);
        assertTrue("newest is kept", new File(folder.getRoot(), "auto-" + (104 + AutoConstants.LOG_FILES_TO_KEEP) + ".csv").exists());
    }

    @Test
    public void aFullOrMissingDiskIsNotACrash() throws IOException {
        File notAFolder = folder.newFile("taken");
        assertTrue(new MatchLog("test").save(notAFolder, "auto-1.csv").startsWith("Log NOT saved"));
    }
}
