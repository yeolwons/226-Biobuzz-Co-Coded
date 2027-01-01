# Phase 2: Planner and match simulator

> **Out of date.** The numbers, the front camera and the route have all changed. See [phase-3.5-fast-route.md](phase-3.5-fast-route.md). The planner rules below still hold.

**All results here are ESTIMATES.** They use guessed times and speeds. Nothing has run on the robot, and `ThreeTipAuto` doesn't use the planner yet.

## The short answer

- **Aim for 2 tips.** On our own, even a perfect run gets 2 with today's estimated times. The third needs about 4 s more than we have.
- **3 tips needs a partner who can shoot**, starting at 6 s or later. Then a perfect run gets 3, but only about 2% of random matches do.
- **Old, the camera is on the turret now. The front camera could stay fixed, on one condition:** it must get a clear look at the HIVE on the drive from the audience FLOWER back to the far side. If that look fails, we lose most of the benefit, and the turret is the better place.
- **Don't save the 4th ball.** Shooting all 4 at the first CELL covers one miss. Saving it costs about 0.3 tips per match.
- **Accuracy matters most.** Going from 90% to 80% costs about 0.2 tips per match.

## How the planner thinks

It checks these rules from top to bottom and does the first one that fits. Every decision has a reason, which will go in the match log.

1. Only just enough time left to park: **park**.
2. We've shot enough and still hold balls: **wait** briefly to see if it tipped.
3. We have the tips we wanted, and the camera agreed with the last one: **park**.
4. We can finish the tip, or we hold 3 or more: **shoot** at the raised CELL. Wait if the HIVE is moving.
5. **Collect** from the first source in the list that leaves time to come back, shoot and park. Never more than fits, and no trip for just 1 ball unless it finishes the tip.
6. Nothing else fits: **shoot** what we hold if there's time, otherwise **park**.

If the HIVE seems to move for more than 4 s, it stops waiting, in case the HIVE is stuck.

Order of sources: GARDEN, audience FLOWER, side FLOWER, partner's balls. Change it in `AutoConstants.PLAN_SOURCE_ORDER`.

### Knowing whether it tipped

| What we see | What we believe |
|---|---|
| The other CELL is up | It tipped, even if it was early |
| Enough balls in, but still the same CELL up after 1.2 s | At least one missed, so 1 more is needed |
| It was swinging, then the tags disappeared, and the CELL was nearly full | It tipped, because the tags turn away |
| Can't see, and we shot enough 1.5 s ago | Assume it tipped, and check when we see the tags again |
| Can't see, and we haven't shot enough | Nothing changes |

If an assumed tip turns out to be wrong, it is taken back. One limit: with no camera for a long time, two wrong guesses in a row look the same as two real tips.

## Results

### The scenarios you asked for (old: camera fixed at the front)

| Scenario | Tips | Parked at |
|---|---|---|
| Perfect run | 2 | 25.9 s |
| 1 miss | 2 | 25.9 s |
| 3 misses | 2 | 25.8 s |
| Tips one ball early / one ball late | 2 / 2 | 25.9 / 25.8 s |
| No Limelight, no misses | 2 | 25.9 s |
| No Limelight, 1 miss after the first tip | **1** | 25.9 s |
| Empty audience FLOWER | 2 | 23.8 s |
| No partner balls | 2 | 25.9 s |
| 5 s delay | 2 | 22.3 s |
| Pickups 50% slower | 2 | 28.7 s |
| Everything empty except preloads | 1 | 18.2 s |

### Which camera position?

Average tips over 1,000 random matches, with random timing, tip weight and missing balls:

| Shots that go in | No camera, or front as now | Front, facing the HIVE as we pass | Same, but the look going back fails | On the turret |
|---|---|---|---|---|
| 100% | 1.86 | 1.96 | 1.86 | 1.95 |
| 90% | 1.44 | **1.81** | 1.48 | 1.81 |
| 80% | 1.17 | **1.63** | 1.23 | 1.63 |
| 70% | 0.83 | **1.26** | 1.06 | 1.26 |

- **As now**, the front camera only sees the HIVE at shots 4 and 5. By then it is too late to help.
- **Facing the HIVE as we pass** means turning the other way on the long drives, so the front sweeps past the HIVE. The path is the same length, but the robot turns farther. The simulator doesn't charge extra time for that.
- **The look that matters** is on path 5, from the audience FLOWER back to the far side. On today's curve it lasts only about 0.2 to 0.35 s, which is 3 to 7 pictures. The tracker needs 5. So in Phase 3 that path should hold its heading toward the HIVE for longer.
- Without a useful camera, one miss makes us shoot at a CELL that isn't up: 1.8 balls per match at 90%, and 5.5 at 70%.

**Decision rule:** build the paths with the front camera first. Test that one look on the robot. If it fails more than about 1 time in 4, move the camera to the turret.

### Other choices (90% of shots go in)

| Choice | Average tips | Matches with 2 or more |
|---|---|---|
| **Plan as it is** | **1.81** | 82% |
| Save extra balls (fire 3, save 1) | 1.49 | 49% |
| Only shoot when holding 4 | 1.79 | 79% |
| No ball counting | 1.84 | 84% |
| Partner's balls before the side FLOWER | 1.84 | 84% |
| Partner shoots from 3 s | **1.45** | 45% |
| Partner shoots from 6 s | **1.95** | 93% |
| Partner shoots from 9 s | **1.95** | 93% |

- **Saving a ball hurts** mostly because the 4th ball covers a miss. It also leaves room to pick up only 3.
- **Ball counting doesn't add tips, but it helps us follow G407.** Without it nothing stops the intake at 4, and we held too many in 2% of matches. Differences as small as 1.81 and 1.84 don't mean much here.
- **A partner who shoots must wait until about 6 s**, after our first tip. Any earlier and their balls land in a CELL that is already about to tip, while we think they counted. Agree the time before the match, then set `partnerShotsDoneSeconds`.

### What 3 tips would take

Without a partner who shoots:

| If we could... | Perfect run | Random matches with 3 tips |
|---|---|---|
| Do everything at today's estimates | 2 tips | 0% |
| Pick up a FLOWER in 1.0 s, not 2.0 | 2 | 0% |
| Feed 4 balls in 1.0 s, not 1.5 | 2 | 0% |
| Drive faster (75 in/s, 90 in/s²) | 2 | 0% |
| Drive faster **and** pick up in 1.0 s | **3** | 2% |
| All three | **3** | 13% |

Even then it is rare, because tips 2 and 3 need 8 balls each, brought 4 at a time. **One miss on those 16 balls ends the chance.**

## Measure these, because they decide the answer

In order of importance. They are the `EST_` numbers in `AutoConstants.java`.

1. **How many of 20 shots go in**, from each shooting spot.
2. **Real path times.** `ThreeTipAuto` already shows them on the Driver Station.
3. **Time to pick up 4 from a FLOWER.** Today's 2.0 s is a fixed wait, not a measurement.
4. **Time to fire 4 balls.**
5. **How long a tip takes**, from the last ball to the HIVE stopping.
6. **Does the front camera get 5 clear pictures** while driving past the HIVE? "HIVE Test" shows them if you push the robot past by hand.

Send me these and I'll run it again.

## Not included

- **Picking up spilled balls and NECTAR.** It might be the best way to a third tip, but we don't know if the intake can take NECTAR.
- **Blocked robots, jams and low battery.** The robot code in Phase 4 has to handle those.
- **Other robots.** The simulator has no traffic.

## Run it yourself

In Android Studio, right-click `MatchSimulatorTest` and choose Run. The full report is saved to `TeamCode/build/reports/auto-simulation.txt`. To try different times, change the `EST_` numbers.

## Fixed after the review

The read-only reviewer found these, and each one now has a test:

- One slow tip could be counted twice, and a shaky picture could count as a tip.
- Taking back a wrong guess set the wrong load.
- The planner could shoot while the HIVE moved, when time was short.
- It could wait for the rest of auto if the HIVE looked stuck.
- It crossed the field for a single ball.
- It didn't say how many balls to pick up, so the robot could have held more than 4.
- The simulator was too kind to the front camera, and ignored partner shots.
