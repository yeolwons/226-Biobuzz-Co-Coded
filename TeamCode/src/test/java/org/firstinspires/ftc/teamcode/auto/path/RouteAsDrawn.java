package org.firstinspires.ftc.teamcode.auto.path;

import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;

import java.util.LinkedHashMap;
import java.util.Map;

/** The six paths exactly as in rllyfastthreetip.json, only for comparing with FastRoute. */
class RouteAsDrawn {
    static Map<String, Path> paths() {
        Map<String, Path> paths = new LinkedHashMap<>();
        add(paths, "Path 1", 270, 270, p(88.457, 135.140), p(74.385, 25.221), p(97.647, 41.031), p(94.699, 14.956));
        add(paths, "Path 2", 270, 270, p(94.699, 14.956), p(136.352, 36.259), p(135.209, 10.430));
        add(paths, "Path 3", 270, 0, p(135.209, 10.430), p(90.381, 85.711), p(127.076, 94.495));
        add(paths, "Path 4", 0, 45, p(127.076, 94.495), p(94.012, 101.003), p(124.119, 114.310));
        add(paths, "Path 5", 45, 90, p(124.119, 114.310), p(133.272, 119.037), p(135.406, 131.111));
        add(paths, "Path 6", 90, 180, p(135.406, 131.111), p(101.226, 88.953), p(133.033, 48.772));
        return paths;
    }

    private static Pose p(double x, double y) {
        return new Pose(x, y, 0);
    }

    private static void add(Map<String, Path> paths, String name, double startDegrees, double endDegrees, Pose... points) {
        paths.put(name, Paths.curve(points).linear(Math.toRadians(startDegrees), Math.toRadians(endDegrees)));
    }
}
