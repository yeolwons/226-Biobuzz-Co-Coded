# Phase 3.5: The fast route

**Nothing here has run on the robot**, and no auto uses it yet. `ThreeTipAuto` still drives its own paths. All times are estimates.

![The route as drawn, and fixed](phase-3.5-route.png)

## Seconds for each path and action

![Times on the field map, and the whole route against the 30 s limit](route-times.png)

## The short answer

- **Your order works, and it's the first plan that can reach 3 tips.** It needs FLOWER pickups and feeding at about 1 s each. With today's 2.0 s and 1.5 s waits, it gets 2.
- **As drawn, the robot goes into a wall, a FLOWER or the HIVE on 3 of the 6 paths,** and passes within 1.2 in on the other 3. All are fixed. It costs about 1 s more driving.
- **The field is probably 141.5 in, not 144.** That explains the 2.8 in start gap. Please measure it.
- **Going around the HIVE takes about as long as going under it**, with less risk. I made around the default. You decide.
- **Time is the main thing stopping a third tip.** With today's waits the whole route takes 31.4 s. After that, accuracy decides.

## Your decisions

1. **Path 1: around or under?** (`FAST_DRIVE_UNDER_HIVE`)
2. **Can a tip beat PARK?** If we hold the winning balls late, shoot them and maybe miss PARK: 20 points against 5. With today's waits it is worth about 3 points a match, and under 1 with 1 s waits. (`tipBeatsPark`, off now)
3. **Shoot from the two corners, or from better spots?** Measure first, see below. (in `AutoKind.java`: on for Two Tip and Adaptive, off for One Tip)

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
- Every path is now checked for 140.5, 141, 141.5 and 144 in.
- The new route's spots are measured from the wall, HIVE or FLOWER they belong to, so they stay right for either size.

**This changes where TeleOp starts after auto** by 1.25 in, because the center of the field moved. TeleOp's dpad-up reset spot (7 in from both walls of a 144 in field) would be 1.25 in off in x and y. I left it alone.

## Before and after

Checked with the CAD size. Gaps are the smallest of a 141.5 and a 144 in field, from Phase 3.5. The newest are in the [final report](final-report.md).

| Path | Time before | Time after | Smallest gap before | Smallest gap after | What changed |
|---|---|---|---|---|---|
| 1 | 2.99 s | 3.17 s | **1.1 in into the back wall**, and 1.1 in into a HIVE leg | 2.0 in, HIVE | Start heading is 270°, back touching the wall. Goes around the HIVE. |
| 1, under | | 3.23 s | | 2.1 in, HIVE leg | Moved toward the middle of the field |
| 2 | 2.10 s | 2.76 s | **1.1 in into the FLOWER** with the arm | 2.6 in, FLOWER | Backs straight out 8.7 in first. Drives straight in for the last 11 in. |
| 3 | 2.79 s | 3.04 s | 0.4 in, wall. Still turning as it reaches the side FLOWER. | 2.0 in, blue wall | Turn finishes 13 in before the FLOWER |
| 4 | 2.01 s | 1.84 s | 1.2 in, FLOWER | 3.3 in, FLOWER | Backs straight out first, then a shorter curve |
| 5 | 1.18 s | 1.33 s | **0.7 in into the blue wall** | 2.5 in, blue wall | Turn finishes sooner |
| 6 | 2.57 s | 2.51 s | 0.5 in, wall | 2.1 in, FLOWER | Parks facing 90° instead of 180°, so it doesn't turn beside the wall |
| **All** | **13.6 s** | **14.7 s** | | | |

Spots moved less than 1.6 in, except the start's y. Touching on purpose: the back wall at the start, the walls in the two corners, and the FLOWERS.

### The HIVE's legs lean in

The path tool draws only the bar on the floor. In the official drawing, the legs lean toward the middle. At the robot's height (13.8 in) they stick out over the open floor, so the lane under our half of the HIVE is only about 16 in wide. The robot is 12.4 in wide. There is plenty of height: the lowest CELL is 30.6 in up.

### Path 1 and the spill

Our 3rd ball tips the HIVE. The balls fall about **1.0 to 2.0 s** after our 4th shot, on the far side of the HIVE. G409 says we can't catch them before they touch something else. We drive off 0.4 s after the 4th shot, when the feed stops.

| Choice | In the spill area | Path 1 time |
|---|---|---|
| Under, leave right away | 1.2 to 1.8 s: **right through it** | 3.2 s |
| Under, skip the 4th shot and leave sooner | 0.8 to 1.4 s: still in it, and no spare for a miss | 3.2 s |
| Under, wait 0.8 s first | After 2.0 s: safe | 4.0 s |
| **Around, leave right away** | 1.2 to 1.3 s: **clips the edge for 0.1 s** | 3.2 s |

Around isn't perfectly clear of the spill, but it is in it for 0.1 s instead of 0.6 s. The manual's own example says one or two POLLEN landing on a robot that is driving by probably isn't a strategic violation. A ball could still bounce into the robot, so watch for that.

### The partner's balls

- **Where:** in the audience corner, touching the audience wall, in a tight 2 by 2 block with its middle **6 in from the blue wall**. The robot drives straight at the wall for the last 11 in, so anything within about 4 in to either side and 8 in of the wall goes in.
- **When:** in the Phase 6 tests we get there after about **12 s** with today's waits, or **10 s** with 1 s waits. The partner must be out of the corner by **9 s**.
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

Average tips over 1,000 random matches, and how many got 3. The random matches also vary the timing, how full a CELL must be, and whether balls are missing. Tip time and arm time (0.5 s, a guess) are included. The new route lowers the arm while driving on Path 1, which never turns. It stops to lower it at the side FLOWER.

| Accuracy | Old route, today's waits | New route, today's waits | Old route, 1 s waits | New route, 1 s waits |
|---|---|---|---|---|
| 80% | 1.42 | 1.41 | 1.55 | **1.68**, 1% get 3 |
| 90% | 1.61 | 1.60 | 1.73 | **1.86**, 3% get 3 |
| 95% | 1.70 | 1.70 | 1.81 | **1.96**, 6% get 3 |
| 100% | 1.83 | 1.84 | 1.91 | **2.08**, 10% get 3 |

- **Corrected in Phase 4.** The numbers are lower than before, because the robot now stops at the side FLOWER to lower the arm. That costs 0.6 s, until you measure the arm at under about 0.2 s.
- With today's waits the routes are equal. **The new route only pays off with faster pickups and feeding.**
- A perfect run of the new route with 1 s waits gets 3 tips and parks at about 27 s.
- **3 tips is still rare**, even at 100% accuracy. One reason is that in 48% of my random matches some balls are missing. That number is my guess, not data.
- **A slow arm ends it:** if the arm takes 1.0 s, no random match gets 3.

### The 3 improvements that raise the chance of 3 tips the most

I tried every set of three, from 90% accuracy and today's waits:

| Set | Matches with 3 tips | Average |
|---|---|---|
| **FLOWER pickup in 1 s + 95% accuracy + shooting while driving** | **24%** | 2.18 |
| FLOWER pickup in 1 s + feed 4 balls in 1 s + driving 20% quicker | 13% | 1.96 |
| FLOWER pickup in 1 s + feed 4 balls in 1 s + settling in 0.2 s, not 0.5 | 13% | 1.96 |

- **It's mostly about time.** Without shooting while driving, the best sets are all time savings, and accuracy isn't in any of them.
- **My advice, in order: FLOWER pickup, then feeding, then accuracy.** The first two are tuning.
- **Shooting while driving is the biggest single gain** (13% with it alone, 0% with any other one alone). But I simulated the best case, where it costs no time and no accuracy, and it is the hardest to build. Plan it after the others.

### Other findings

- **Losing the Limelight costs 0.4 tips**, and we'd shoot about 2 balls per match at the wrong CELL.
- **If the partner leaves nothing, we average 1.34.** The route depends on them.
- **Driving quicker has a risk:** the camera gets less time to check tip 1 on the way past. In 5% of matches we never noticed that it hadn't tipped.

## How the planner follows the route

It goes in order. It leaves the route only for a miss (then it gets the quickest balls for that CELL), an empty source, a late tip or low time. With 2 tips and no time for a third, it parks.

## Turret camera

The camera math, "HIVE Test", the simulator and the docs now use a camera on the turret. **It is mounted now, but not measured, so these numbers are still a plan:** 4 in ahead of the turret's axis, 12 in high, tilted up 35°.

- **35° works:** it sees all 4 tags from every shooting spot on this route.
- **Any turret angle:** turning the turret never changes a tag's calculated height, so tip tracking works at every angle. There's a test for it.
- **Fast turns:** frames are ignored while the turret turns faster than 90° per second. That limit is a placeholder.
- **Beside the HIVE, aim at its middle,** not at a CELL. Then the camera sees tags whichever CELL is up. That's for Phase 4.
- **18 in start size:** fine with the turret pointing forward, which it does at our start. No part of it may stick out more than 4.8 in from the axis, or the robot is over 18 in when the turret points backward. **Never start with the turret pointing back.**
- **Cable:** at the shooting spots the turret is between about -6° and 232°. It can turn 360°, so leave slack for all of it.
- **Path 1 turns the turret all the way around.** The HIVE is on the robot's right, and partway past it the turret reaches its -90° limit. It then has to swing to the other side, and the camera sees nothing while it does. So tip 1 has to be checked before that, from the far side. The simulator includes this. Phase 4 must plan for it.

## Adjustable hood

`ShotTable` turns a distance into an RPM and a hood angle, and every shot now waits for the turret, the shooter and the hood. `USE_ADJUSTABLE_HOOD` is false, so today's fixed hood works as before. All hood values are TODO. If it is turned on with one missing, `ThreeTipAuto` refuses to start.

**Don't turn it on before Phase 4.** Nothing moves the hood yet, in auto or TeleOp.

## A crash we avoided

Pedro's own piecewise headings can crash at the very end of a path made of several parts, because of rounding. That would have stopped the robot mid-match. Both routes now use our own small version (`Headings.java`), and a test reads every path right to its end.

## Fixed after the review

The read-only reviewer found no blockers, but it changed several of my conclusions. All of these are fixed, and the numbers above are the corrected ones:

- "A tip beats PARK" did nothing for the third tip.
- Shooting while driving was never really simulated, and I had wrongly advised leaving it for later.
- The new route treated arm time as free, which made 3 tips look more likely than it is.
- The spill timing left out the time between the 4th shot and driving off.
- The turret can't follow the HIVE all the way along Path 1.
