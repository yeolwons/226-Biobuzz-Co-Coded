# Phase 3: Waypoints, paths and collision checks

> **This is now the backup route.** The main one is in [phase-3.5-fast-route.md](phase-3.5-fast-route.md). The 2.8 in start question below is explained there: the field is probably 141.5 in, not 144. The camera is on the turret now, so facing the HIVE is no longer needed.

**Nothing here has run on the robot**, and no auto uses these paths yet. `ThreeTipAuto` and its paths are unchanged. Times are estimates.

![The main route in four steps](phase-3-paths.png)

## Answer this first: where does the robot really start?

The code says the robot starts at y = 135. Four separate clues say it is really about **2.8 in closer to the far wall**:

| Clue | As coded | If 2.8 in closer |
|---|---|---|
| Rule G304: must touch the wall at the start | 2.8 in gap | Touching |
| GARDEN balls sit against the far wall, y = 141 to 144 | Robot's side reaches 141.2, so it misses them | Reaches 144, so it gets them |
| Side FLOWER is at y = 96 | Robot lines up at 93 | 95.8 |
| Audience FLOWER | Robot's body would overlap it by 0.3 in | 2.5 in to spare |

The last clue is weak on its own, because fields can be off by an inch. Together they agree.

If that's right, `ThreeTipAuto` works because every spot was tuned with the same 2.8 in error. TeleOp then also starts 2.8 in off.

**Please check:** place the robot the way you do for a match and measure from the far wall to the nearest side of the robot. If it's touching, the start should be y = 137.8, and every tuned y should go up by 2.8.

**Also measure left to right.** The robot lines up at x = 94 for a FLOWER at x = 96, so x may be off by about 2 in as well. If it is, the robot would pass only about 0.8 in from the blue wall while picking up the partner's balls.

**I haven't moved any numbers.** Apart from touching on purpose, listed below, every path keeps 2 in clear both ways. But if the start really is y = 135, the robot will bump the audience FLOWER about half an inch before it gets there.

## What was built

- **`auto/plan/Place.java`:** every named spot, with its heading, for blue.
- **`auto/path/PathLibrary.java`:** every path the planner can ask for, built during init. Red is blue turned 180° around the middle of the field, so there is one set of numbers.
- **`auto/path/PathTimer.java`:** estimates how long each path takes. The planner now uses these instead of straight-line guesses.

### New headings, compared with ThreeTipAuto

| Spot | Position | Old heading | New heading | Why |
|---|---|---|---|---|
| `SHOOT_FAR` | same | 270° | **235°** | The front camera we had then sees all 4 tags of the CELL we shoot at |
| `SHOOT_AUDIENCE` | same | 270° | **125°** | Same |
| `FLOWER_AUDIENCE_APPROACH` | y = 24, was 23 | 270° | 270° | Room for the arm to clear the FLOWER |

Shot angles aren't set here. With these headings the turret points nearly straight ahead at both spots.

### The front camera now gets a long look

> **Old.** The Limelight is on the turret now and looks at the HIVE by itself.

On every drive between the two ends of the field, the robot turns to face the HIVE, keeps facing it, then turns to its next heading. That should give **12 to 41 pictures in a row**, whichever CELL is up. The tracker needs 5. The old Path 5 gave almost none.

The cost is small: about 0.25 s on the drive to shot 2, and about 0.9 s on the drive back, part of which is backing straight out of the FLOWER.

### Leaving a FLOWER

The robot backs **straight out** before turning, 9 in at the audience FLOWER and 7 in at the side one. My first draft turned right away, and the check showed the arm swinging into the wall.

### Leaving the far wall

The robot drives 6 in away from the wall before it starts turning, so its corner doesn't scrape the wall. Coming back to the GARDEN, it stops turning 6 in before.

### Time limits

Each path gets its own limit: 1.4 times its estimate, plus 0.5 s. The single 4 s limit in `ThreeTipAuto` would be too short for the longest new path (4.1 s).

## Collision checks

`PathLibraryTest` drives the robot's outline along every path, for red and blue, and for both start positions. It fails and prints the path, the position and the obstacle if anything is closer than 2 in.

It checks the walls, the whole HIVE base, all four FLOWERS and the other alliance's side. The arm counts as out until the robot is 16 in from the FLOWER, because we don't know how long it takes to lift.

**Touching on purpose:**
- the far wall, at the start and along the GARDEN, but only while parallel to it
- a FLOWER with the arm and the front of the robot, and the wall behind it with the arm, while picking up

The tightest gaps on the main route:

| Path | HIVE | FLOWER | Wall |
|---|---|---|---|
| GARDEN to shot 2 | 5.4 | 6.0 | 3.9 once it turns |
| Shot 2 to audience FLOWER | 16.2 | 6.4 | 11.6 |
| Audience FLOWER to side FLOWER | 5.9 | 3.0 | 4.5 |
| Side FLOWER to shot 4 | 8.5 | 4.3 | 8.0 |
| Shot 4 to park | 10.6 | 8.7 | 6.3 |

One rare path, side FLOWER to audience FLOWER, passes only **2.2 in** from the HIVE. The planner uses it in very few matches. The full table is in `TeamCode/build/reports/auto-paths.txt` after a test run.

**What it can't check:** other robots, loose balls, how closely the robot really follows a path, and anything the CAD leaves out, like wires. The picture counts don't include blur, bad lighting, or the HIVE frame getting in the way.

## What the simulator says now

These replace the Phase 2 numbers. Real curves, turns and stops take longer than straight lines.

| 1,000 matches, 90% of shots go in | Phase 2 | Now |
|---|---|---|
| Average tips | 1.81 | **1.79** |
| Perfect run | 2 tips, parked at 25.9 s | 2 tips, parked at **28.6 s** |
| Front camera / turret camera | 1.81 / 1.81 | **1.79 / 1.78** |
| Partner shoots from 6 s | 1.95 | **1.89** |
| 3 tips, even with a shooting partner | 2% | **0%** |

- **The front camera is as good as the turret**, now also when the partner shoots. **Old:** since Phase 3.5 it is on the turret, planned at 35°.
- **That still depends on the look on the way back** from the audience FLOWER. Without it, 1.79 drops to 1.46.
- **3 tips isn't realistic** at these speeds. It takes 20% quicker driving, 1 s FLOWER pickups and 1 s feeding together, and even then only 3% of matches get 3.
- **Only 1.4 s is spare** at the end of a perfect run, and lowering the arm isn't counted, because we don't know how long it takes. It happens once at each FLOWER.

### A choice for you: partner's balls before the side FLOWER

Your brief puts the partner's balls last. In the simulator, taking them **before** the side FLOWER raises the average from 1.79 to **1.84**. They are quicker to reach and don't need the arm, and it's easier to go back from there and fix a miss. But it only works if the partner really drops them. If nobody drops balls, the average is 1.33.

I left your order as it is. It is one line to change: `PLAN_SOURCE_ORDER` in `AutoConstants.java`.

## Bugs found while doing this

- **The planner sometimes drove back to the start to shoot.** No path goes there. Fixed, and now a test fails if any simulated drive has no real path.
- **My simulator let the camera see on every drive.** Now it uses each path's real view.

The read-only reviewer then found these, now fixed:

- **No path from the start to the audience side.** It was needed if we start late with a partner who shoots, and the straight-line backup would have hit the HIVE. A test now tries every source order, late starts and every partner mode.
- **The robot turned while still against the far wall**, and my check allowed it.
- **The straight-line backup crashed** if the robot was already there.

**For Phase 4:** the straight-line backup, `buildLive()`, isn't checked for collisions. From the GARDEN corner, a straight line to PARK clips the side FLOWER.

## Test on the robot

No auto uses these paths yet, so for now:

1. **Measure the start**, both ways, as above.
2. **Check two camera spots** with "HIVE Test". Put the robot by hand at (108.5, 121.5) facing 235° and at (108.5, 23) facing 125°. With the near CELL up, you should see 4 tags each time.
3. **Check one look.** Push the robot by hand from (116, 50) to (120, 80), always facing the HIVE. It should show which CELL is up the whole way, and the state should not flicker.
4. **Time the arm** going up and down. It must be up within about 7 in of driving after the robot has backed out.
