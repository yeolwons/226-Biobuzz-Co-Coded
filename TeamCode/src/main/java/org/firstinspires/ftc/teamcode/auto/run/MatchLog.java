package org.firstinspires.ftc.teamcode.auto.run;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.auto.AutoConstants;
import org.firstinspires.ftc.teamcode.auto.plan.WorldState;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;

/**
 * What happened in one auto, as a table that opens in a spreadsheet.
 *
 * It only collects text in memory while the robot runs, so it doesn't slow the loop. save() writes the
 * file, and that is only called once the auto is over.
 */
public class MatchLog {
    private static final String COLUMNS =
            "seconds,x,y,heading,step,held,cell load,tips,tip is a guess,HIVE,balls fed,battery volts,event\n";

    private final StringBuilder text = new StringBuilder(64 * 1024);
    private double nextLine = 0;
    private int loops = 0;
    private double slowestLoop = 0;
    private double lastLoop = Double.NaN;

    public MatchLog(String choices) {
        text.append("# ").append(choices).append('\n').append(COLUMNS);
    }

    /** Call every loop. Adds a line every LOG_SECONDS. */
    public void update(double seconds, Pose pose, AutoExecutor executor, double batteryVolts) {
        if (!Double.isNaN(lastLoop)) slowestLoop = Math.max(slowestLoop, seconds - lastLoop);
        lastLoop = seconds;
        loops++;
        if (seconds < nextLine) return;

        nextLine = seconds + AutoConstants.LOG_SECONDS;
        WorldState world = executor.getWorld();
        text.append(String.format(Locale.US, "%.2f,%.1f,%.1f,%.0f,%s,%d,%.1f,%d,%s,%s,%d,%.1f,\n",
                seconds, pose.x(), pose.y(), Math.toDegrees(pose.heading()), executor.getStep(),
                world.getPollenHeld(), world.getCellLoad(), world.getTips(), world.isLastTipAssumed() ? "yes" : "",
                world.getHiveState(), executor.getShotsFired(), batteryVolts));
    }

    /** A decision, a finished path, a timeout: anything the executor says. */
    public void event(String message) {
        String time = message.trim().split(" ")[0]; // the executor starts every message with the time
        text.append(time).append(",,,,,,,,,,,,\"").append(message.trim().replace('"', '\'')).append("\"\n");
    }

    public String getText() {
        double average = loops < 2 ? 0 : lastLoop / loops * 1000;
        return text + String.format(Locale.US, "# %d loops, average %.0f ms, slowest %.0f ms\n",
                loops, average, slowestLoop * 1000);
    }

    /** Writes the file, and deletes the oldest ones. Returns what to show on the Driver Station. */
    public String save(File folder, String fileName) {
        if (!folder.isDirectory() && !folder.mkdirs()) return "Log NOT saved: can't make " + folder;

        File file = new File(folder, fileName);
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(getText());
        } catch (IOException problem) {
            return "Log NOT saved: " + problem.getMessage();
        }
        deleteOldest(folder);
        return "Log saved: " + file.getName();
    }

    private static void deleteOldest(File folder) {
        File[] logs = folder.listFiles((where, name) -> name.startsWith("auto-") && name.endsWith(".csv"));
        if (logs == null) return;

        Arrays.sort(logs); // the names start with the date, so this is oldest first
        for (int i = 0; i < logs.length - AutoConstants.LOG_FILES_TO_KEEP; i++) {
            logs[i].delete();
        }
    }
}
