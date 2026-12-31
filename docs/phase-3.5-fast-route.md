# Phase 3.5: The fast route

**Nothing here has run on the robot**, and no auto uses it yet. `ThreeTipAuto` still drives its own paths. All times are estimates.

![The route as drawn, and fixed](phase-3.5-route.png)

## The short answer

- **Your order works, and it's the first plan that can reach 3 tips.** It needs FLOWER pickups and feeding at about 1 s each. With today's 2.0 s and 1.5 s waits, it gets 2.
- **As drawn, the robot would hit things on 5 of the 6 paths.** All are fixed. It costs about 1 s more driving.
- **The field is probably 141.5 in, not 144.** That explains the 2.8 in start gap. Please measure it.
- **Going around the HIVE is as fast as going under it**, and safer. I made around the default. You decide.
- **After the waits, accuracy decides everything.**

## Your decisions

1. **Path 1: around or under?** (`FAST_DRIVE_UNDER_HIVE`)
2. **Can a tip beat PARK?** If we hold the winning balls late, shoot them and maybe miss PARK: 20 points against 5. (`tipBeatsPark`, off now)
3. **Shoot from the two corners, or from better spots?** Measure first, see below. (`shootFromCorners`, on now)

## Field size: which theory fits

| Clue | If the field is 144 in | If it is 141.5 in |
|---|---|---|
| Start at y = 135, side to the far wall | 2.8 in gap, but it must touch | 0.3 in |
| GARDEN balls against the far wall | Robot drives past them | Robot reaches them |
| Side FLOWER, code lines up at y = 93 | 3 in off | 1.8 in off |
| Audience FLOWER, code lines up at x = 94 | 2 in off | 0.75 in off |

**141.5 in fits every clue, including the sideways one that the "shifted start" idea couldn't explain.** AndyMark also lists the official walls as [143.3 in on the outside](https://andymark.com/am-0481b), so the inside can't be 144. The official setup guide says the tiles are wider than the inside and get trimmed.

You left the measurement blank, so:
- `FIELD_SIZE_INCHES` in `AutoConstants.java` is **141.5** for now. It is the only place to change.
- Every path is checked for both sizes. No old points were moved.
- The new route's spots are measured from the wall, HIVE or FLOWER they belong to, so they stay right for either size.

**This changes where TeleOp starts after auto** by 1.25 in, because the center of the field moved. TeleOp's dpad-up reset spot (7 in from both walls of a 144 in field) would be 1.25 in off in x and y. I left it alone.

## Before and after

Checked with the CAD size. Gaps are the smallest over both field sizes. Before is on a 141.5 in field.

| Path | Time before | Time after | Smallest gap before | Smallest gap after | What changed |
|---|---|---|---|---|---|
| 1 | 2.99 s | 3.17 s | **1.1 in into the back wall**, and 1.1 in into a HIVE leg | 2.0 in, HIVE | Start heading is 270°, back touching the wall. Goes around the HIVE. |
| 1, under | | 3.23 s | | 2.1 in, HIVE leg | Moved toward the middle of the field |
| 2 | 2.10 s | 2.76 s | **1.1 in into the FLOWER** with the arm | 2.6 in, FLOWER | Backs straight out 8.7 in first. Drives straight in for the last 11 in. |
| 3 | 2.79 s | 3.04 s | **Clips the side FLOWER** while turning | 2.0 in, blue wall | Turn finishes 13 in before the FLOWER |
| 4 | 2.01 s | 1.84 s | 1.2 in, FLOWER | 3.3 in, FLOWER | Backs straight out first, then a shorter curve |
| 5 | 1.18 s | 1.33 s | **0.7 in into the blue wall** | 2.5 in, blue wall | Turn finishes sooner |
| 6 | 2.57 s | 2.51 s | 0.5 in, wall | 2.1 in, FLOWER | Parks facing 90° instead of 180°, so it doesn't turn beside the wall |
| **All** | **13.6 s** | **14.7 s** | | | |

Spots moved less than 1.6 in, except the start's y. Touching on purpose: the back wall at the start, the walls in the two corners, and the FLOWERS.

### The HIVE's legs lean in

The path tool draws only the bar on the floor. In the official drawing, the legs lean toward the middle. At the robot's height (13.8 in) they stick out over the open floor, so the lane under our half of the HIVE is only about 16 in wide. The robot is 12.4 in wide. There is plenty of height: the lowest CELL is 30.6 in up.

### Path 1 and the spill

Our 3rd ball tips the HIVE. The balls fall about **1.0 to 2.0 s** after our 4th shot, on the far side of the HIVE. G409 says we can't catch them before they touch something else.

| Choice | In the spill area | Time |
|---|---|---|
| Under, leave right away | 0.8 to 1.4 s: **balls land on the robot** | 3.2 s |
| Under, skip the 4th shot and leave sooner | 0.4 to 1.0 s: out just as they fall, and no spare for a miss | 3.2 s |
| Under, wait first | After 2.0 s: safe | 4.4 s |
| **Around, leave right away** | 0.8 to 0.9 s: out before they fall | 3.2 s |

### The partner's balls

- **Where:** in the audience corner, touching the audience wall, in a tight 2 by 2 block with its middle **6 in from the blue wall**. The robot drives straight at the wall for the last 11 in, so anything within about 4 in to either side and 8 in of the wall goes in.
- **When:** we get there about **13.6 s** in with today's waits, or 11.6 s with 1 s waits. The partner must be out of the corner by **11 s**.
- **If they aren't there:** the robot skips them and goes on. But it only knows if something counts the balls. Without the ball counter switch it will shoot at nothing.

### Shooting spots

The CELL's opening is 20 in wide, but from the side it looks narrower. "Room" is how far off the aim can be.

| Spot | Distance | Room for error |
|---|---|---|
| Audience FLOWER | 38 in | ±12.0° |
| Start | 50 in | ±9.7° |
| (124, 114) | 46 in | ±5.0° |
| **Audience corner** | 66 in | **±4.2°** |
| **GARDEN corner** | 66 in | **±4.2°** |
| Instead of the audience corner: (111.75, 25.75) | 38 in | ±8.0° |
| Instead of the GARDEN corner: (115.75, 115.75) | 41 in | ±6.7° |
| Instead of (124, 114): the old spot (108.5, 121.5) | 45 in | ±8.4° |

The two replacement spots are built. Using both costs about 2.4 s, which is enough to lose the third tip. So **measure how many go in from the corners first**.

## Which route is better?

Average tips over 1,000 random matches, and how many got 3. The random matches also vary the timing, how full a CELL must be, and whether balls are missing. Arm time (0.5 s) and tip time are included.

| Accuracy | Old route, today's waits | New route, today's waits | Old route, 1 s waits | New route, 1 s waits |
|---|---|---|---|---|
| 80% | 1.42 | 1.37 | 1.55 | **1.69**, 2% get 3 |
| 90% | 1.61 | 1.58 | 1.73 | **1.92**, 9% get 3 |
| 95% | 1.70 | 1.68 | 1.81 | **2.07**, 17% get 3 |
| 100% | 1.83 | 1.85 | 1.91 | **2.27**, 29% get 3 |

- With today's waits the routes are about equal. **The new route only pays off with faster pickups and feeding.**
- A perfect run of the new route with 1 s waits gets 3 tips and parks at about 27 s.
- Even at 100% accuracy 3 tips isn't certain, because in 48% of my random matches some balls are missing. That number is my guess, not data.

### The 3 improvements that raise the chance of 3 tips the most

I tried every set of three, from 90% accuracy and today's waits:

| Set | Matches with 3 tips | Average |
|---|---|---|
| **FLOWER pickup in 1 s + drive 20% quicker + 95% accuracy** | **24%** | 2.16 |
| Feed 4 balls in 1 s + drive 20% quicker + 95% accuracy | 22% | 2.12 |
| FLOWER pickup in 1 s + feed in 1 s + 95% accuracy | 17% | 2.07 |

No single one gets there alone. If I had to pick an order: **pickup, then accuracy, then drive speed.** Shooting while driving added nothing once the others were done, so I'd leave it for later.

### Other findings

- **Losing the Limelight costs 0.4 tips**, and we'd shoot at the wrong CELL about 2.6 times per match.
- **If the partner leaves nothing, we average 1.34.** The route depends on them.
- **Driving quicker has a risk:** the camera gets less time to check tip 1 on the way past. In 5% of matches we never noticed that it hadn't tipped.

## How the planner follows the route

It goes in order. It leaves the route only for a miss (then it gets the quickest balls for that CELL), an empty source, a late tip or low time. With 2 tips and no time for a third, it parks.

## Turret camera

The camera math, "HIVE Test", the simulator and the docs now use a camera on the turret. **The position is a plan, not a measurement:** 4 in ahead of the turret's axis, 12 in high, tilted up 35°.

- **35° works:** it sees all 4 tags from every shooting spot on this route.
- **Any turret angle:** turning the turret never changes a tag's calculated height, so tip tracking works at every angle. There's a test for it.
- **Fast turns:** frames are ignored while the turret turns faster than 90° per second. That limit is a placeholder.
- **Beside the HIVE, aim at its middle,** not at a CELL. Then the camera sees tags whichever CELL is up. That's for Phase 4.
- **18 in start size:** fine with the turret pointing forward, which it does at our start. If the camera reaches 5 in from the axis and the turret points backward, the robot is 18.2 in long. **Never start with the turret pointing back.**
- **Cable:** this route uses turret angles from about -6° to 232°. The turret can turn 360°, so leave slack for all of it.

## Adjustable hood

`ShotTable` turns a distance into an RPM and a hood angle, and every shot now waits for the turret, the shooter and the hood. `USE_ADJUSTABLE_HOOD` is false, so today's fixed hood works as before. All hood values are TODO. If it is turned on with one missing, the robot refuses to start.

## A crash we avoided

Pedro's own piecewise headings can crash at the very end of a path made of several parts, because of rounding. That would have stopped the robot mid-match. Both routes now use our own small version (`Headings.java`), and a test reads every path right to its end.
