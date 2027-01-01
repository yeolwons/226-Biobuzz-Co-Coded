# Phase 6: Two Tip Auto and Adaptive Auto

**Neither has run on the robot.** All results are estimates, from the real executor driving a pretend robot. How to run them is in the [README](README.md).

## The three autos

They run the same code. Only these settings differ (`auto/run/AutoKind.java`):

| | One Tip | Two Tip | Adaptive |
|---|---|---|---|
| Goes for | 1 tip | 2 tips | 3 tips, or 2 when a third no longer fits |
| Shoots from the two corners | No, easier spots | No, easier spots | Yes, to save time |
| Perfect run, today's waits | 1 tip, parked at 7 s | 2 tips, parked at 22 s | 2 tips, parked at 21 s |
| Perfect run, 1 s pickups and feeds | 1 tip, 6 s | 2 tips, 16 s | **3 tips, 24 s** |

## How often it works

1,000 random matches each, with random timing, tip weight, slow pickups and missing balls. Every one of them parked.

| Shots that go in | One Tip: gets 1 | Two Tip: gets 2 | Adaptive: 2 or more / 3, today's waits | Adaptive: 2 or more / 3, 1 s waits |
|---|---|---|---|---|
| 70% | 99.7% | 31% | 30% / 0% | 31% / 0% |
| 80% | 100% | 73% | 73% / 0% | 74% / 4% |
| 90% | 100% | 91% | 91% / 1% | 91% / **12%** |
| 95% | 100% | 96% | 96% / 2% | 96% / **26%** |
| 100% | 100% | 99.5% | 99% / 3% | 99% / **48%** |

- **2 tips is a realistic goal now**, if about 9 of 10 shots go in. Below 80% it drops fast, so accuracy comes first for 2 tips.
- **3 tips needs 1 s pickups and 1 s feeds.** With today's waits it almost never happens.
- **These are higher than in Phase 3.5**, where the simpler simulator gave 60% for 2 tips. That one adds half a second of aiming at every stop and much slower pickups. The truth is somewhere in between, and only the robot can tell.

## The scenarios from our brief

Tips, and when it parked. Today's waits.

| Scenario | One Tip | Two Tip | Adaptive |
|---|---|---|---|
| Perfect run | 1, 7 s | 2, 22 s | 2, 21 s |
| 1 miss | 1, 13 s | 2, 27 s | 2, 26 s |
| 3 misses | 1, 13 s | 2, 26 s | 2, 25 s |
| Tips one ball early | 1, 7 s | 2, 18 s | 2, 21 s |
| Tips one ball late | 1, 13 s | 2, 27 s | 2, 26 s |
| No Limelight, no misses | 1, 7 s | 2, 18 s | 2, 21 s |
| Camera reads 8 in too low | 1, 7 s | 2, 22 s | 2, 25 s |
| Empty audience FLOWER | 1, 7 s | 2, 26 s | 2, 25 s |
| No partner balls | 1, 7 s | 2, 26 s | 2, 25 s |
| Held for 5 s | 1, 10 s | 2, 22 s | 2, 25 s |
| Pickups 50% slower than we wait | 1, 7 s | 2, 22 s | 2, 21 s |
| HIVE swings 2 s late | 1, 9 s | 2, 22 s | 2, 21 s |
| Shooter doesn't work | 0, 9 s | 0, 9 s | 0, 9 s |

## What hurts the most

At 90% accuracy, how often Two Tip Auto still gets 2 tips (400 random matches each):

| What's different | Today's waits | 1 s waits |
|---|---|---|
| Nothing | 91% | 92% |
| **No Limelight** | **26%** | **26%** |
| **The partner leaves nothing, and we didn't know** | **27%** | **28%** |
| The partner leaves nothing, and we chose that in the menu | 28% | **86%** |
| Something holds the robot for 5 s | 25% | 25% |
| The partner shoots their 4, from 6 s | 92% | 93% |

- **The Limelight is worth more than anything else here.** Without it we don't notice a miss.
- **Ask your partner before every match**, and set the menu. With faster pickups it is the difference between 28% and 86%.
- **A ball counter would help with the second problem.** The robot would know right away that the corner was empty.
- **If the partner can't help, use Two Tip Auto.** Adaptive gets 2 tips in only 56% of those matches, even with 1 s waits.

## Your open decisions

| Decision | Setting | What the numbers say |
|---|---|---|
| Can a tip beat PARK? | `TIP_BEATS_PARK`, off | No real difference with these autos. Leave it off. |
| Path 1 around or under the HIVE | `FAST_DRIVE_UNDER_HIVE`, off | Around is as quick and avoids the legs and most of the spill |
| Corners or easier spots | `AutoKind` | Two Tip doesn't need the corners. Adaptive does, unless they go in less often. At 70% from the corners, use the easier spots. |

## Changed in this phase

- **After being held for a few seconds the robot carries on.** Before, it gave up after 3 tries and parked with 20 s left. A source it couldn't reach is now tried again later.

## Our brief's "done" list

| Done means | Now |
|---|---|
| The project builds and the unit tests pass | Yes, 164 tests |
| All paths pass the collision checks | Yes: both routes, both alliances, both field sizes, and backup paths |
| Red and blue both work from the same logic | Yes, on the laptop |
| Losing the Limelight still gives a working auto | Yes, on the laptop. It parks, but gets 2 tips much less often. |
| A short README | [Yes](README.md) |
| **It works on the robot** | **Not tested yet** |

## Not built

- **Picking up spilled POLLEN and NECTAR.** It could help with a third tip, but we don't know yet if the intake can take NECTAR.
- **Shooting while driving.** The biggest possible gain for 3 tips, and the hardest to build.
- **A ball counter.** The switch in the CAD isn't confirmed on the robot.
- **The adjustable hood** in TeleOp. Auto is ready for it.
