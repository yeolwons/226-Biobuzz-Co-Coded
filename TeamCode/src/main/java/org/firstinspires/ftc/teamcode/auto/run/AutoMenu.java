package org.firstinspires.ftc.teamcode.auto.run;

import org.firstinspires.ftc.teamcode.auto.hive.HiveCell;
import org.firstinspires.ftc.teamcode.auto.hive.HiveState;
import org.firstinspires.ftc.teamcode.auto.plan.PartnerMode;
import org.firstinspires.ftc.teamcode.auto.plan.PlannerSettings;
import org.firstinspires.ftc.teamcode.auto.plan.Route;

import java.util.ArrayList;
import java.util.List;

/**
 * The choices we make during init: alliance, start position, what our partner does, and how many tips to
 * go for. Up and down pick a line, left and right change it. Plain Java, so it can be tested.
 */
public class AutoMenu {
    private enum Line { ALLIANCE, START, PARTNER, TIPS }

    private final int mostTips;
    private Line line = Line.ALLIANCE;
    private boolean blueAlliance = true;
    private Route route = Route.FAST;
    private PartnerMode partnerMode = PartnerMode.DROPS;
    private int targetTips;

    /** @param mostTips the most this auto may go for, and what it starts with */
    public AutoMenu(int mostTips) {
        this.mostTips = mostTips;
        targetTips = mostTips;
    }

    public void up() {
        line = next(Line.values(), line, -1);
    }

    public void down() {
        line = next(Line.values(), line, 1);
    }

    public void left() {
        change(-1);
    }

    public void right() {
        change(1);
    }

    private void change(int by) {
        switch (line) {
            case ALLIANCE:
                blueAlliance = !blueAlliance;
                break;
            case START:
                route = next(Route.values(), route, by);
                break;
            case PARTNER:
                partnerMode = next(PartnerMode.values(), partnerMode, by);
                break;
            case TIPS:
                targetTips = Math.max(1, Math.min(mostTips, targetTips + by));
                break;
        }
    }

    private static <T extends Enum<T>> T next(T[] all, T now, int by) {
        return all[(now.ordinal() + by + all.length) % all.length];
    }

    public boolean isBlueAlliance() {
        return blueAlliance;
    }

    public Route getRoute() {
        return route;
    }

    public PlannerSettings getSettings() {
        PlannerSettings settings = new PlannerSettings();
        settings.route = route;
        settings.partnerMode = partnerMode;
        settings.targetTips = targetTips;
        return settings;
    }

    /** One line per choice, with an arrow at the one you're changing. */
    public List<String> getLines() {
        List<String> lines = new ArrayList<>();
        lines.add(show(Line.ALLIANCE, "Alliance", blueAlliance ? "BLUE" : "RED"));
        lines.add(show(Line.START, "Start", startText()));
        lines.add(show(Line.PARTNER, "Partner", partnerText()));
        lines.add(show(Line.TIPS, "Tips to go for", "" + targetTips));
        return lines;
    }

    private String show(Line which, String name, String value) {
        return (which == line ? "> " : "   ") + name + ": " + value;
    }

    private String startText() {
        String wall = blueAlliance ? "far wall" : "audience wall";
        return route == Route.FAST ? "FAST, back on the " + wall : "BACKUP, side on the " + wall;
    }

    private String partnerText() {
        switch (partnerMode) {
            case DROPS:
                return "leaves us their 4 balls";
            case SHOOTS:
                return "shoots their 4, done by " + (int) new PlannerSettings().partnerShotsDoneSeconds + " s";
            default:
                return "nothing we can use";
        }
    }

    /** Does the camera see what it should before a match? For the Driver Station, during init. */
    public String getCameraCheck(HiveState seen) {
        boolean farUp = HiveCell.raisedAtMatchStart(blueAlliance) == HiveCell.FAR;
        HiveState expected = farUp ? HiveState.FAR_UP : HiveState.AUDIENCE_UP;

        if (seen == expected) return "OK, sees the right CELL up";
        if (seen != HiveState.UNKNOWN) {
            return "!!! WRONG: says " + seen + ". Check the alliance, how the HIVE is set, and the tag heights";
        }
        return route == Route.FAST ? "can't see our tags" : "can't see our tags (normal for BACKUP: the turret points away)";
    }

    /** All choices in one line, for the log. */
    public String getSummary() {
        return (blueAlliance ? "BLUE" : "RED") + ", " + route + " route, partner " + partnerMode + ", " + targetTips + " tips";
    }
}
