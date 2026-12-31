# Phase 2: Planner and match simulator

**All results here are ESTIMATES.** They use guessed times and speeds. Nothing has run on the robot, and `ThreeTipAuto` doesn't use the planner yet.

## The short answer

- **Aim for 2 tips.** With today's estimated times, even a perfect run gets 2. The third needs about 4 s more than we have.
- **The front camera can stay fixed**, if the robot turns to face the HIVE as it drives past it. That scores the same as a camera on the turret.
- **Don't save the 4th ball.** Shooting all 4 at the first CELL covers one miss. Saving it costs about half a tip per match.
- **Accuracy matters most.** Going from 90% to 80% costs more than any choice below gains.

## How the planner thinks

It checks these rules from top to bottom and does the first one that fits. Every decision has a reason, which will go in the match log.

1. Only just enough time left to park: **park**.
2. We've shot enough and still hold balls: **wait** briefly to see if it tipped.
3. We have the tips we wanted: **park**.
4. We can finish the tip, or we hold 3 or more: **shoot** at the raised CELL. Wait if the HIVE is moving.
5. **Collect** from the first source in the list that leaves time to come back, shoot and park.
6. Nothing else fits: **shoot** what we hold if there's time, otherwise **park**.

Order of sources: GARDEN, audience FLOWER, side FLOWER, partner's balls. Change it in `AutoConstants.PLAN_SOURCE_ORDER`.

### Knowing whether it tipped

| What we see | What we believe |
|---|---|
| The other CELL is up | It tipped, even if it was early |
| Enough balls in, but still the same CELL up after 1.2 s | At least one missed, so 1 more is needed |
| It was swinging, then the tags disappeared | It tipped, because the tags turn away |
| Can't see, and we shot enough 1.5 s ago | Assume it tipped, and check when we see the tags again |
| Can't see, and we haven't shot enough | Nothing changes |

If an assumed tip turns out to be wrong, it is taken back.

## Results

### The scenarios you asked for (camera fixed at the front, looking as we pass)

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

| Shots that go in | No camera | Front, as now | Front, facing the HIVE as we pass | On the turret |
|---|---|---|---|---|
| 100% | 1.86 | 1.86 | 1.96 | 1.95 |
| 90% | 1.44 | 1.44 | **1.81** | 1.80 |
| 80% | 1.17 | 1.17 | **1.63** | 1.63 |
| 70% | 0.83 | 0.83 | **1.26** | 1.26 |

- **As now**, the front camera only sees the HIVE at shots 4 and 5. By then it is too late to help.
- **Facing the HIVE as we pass** means turning the other way on the long drives, so the front sweeps past the HIVE between about y = 45 and 100. The robot turns farther, but the path is the same length. The simulator doesn't charge extra time for that turn, and assumes the picture isn't blurry. Both need a robot test.
- Without a useful camera, one miss makes us shoot at a CELL that isn't up: 1.8 balls per match at 90%, and 5.5 at 70%.
- **So there is no need to move the camera to the turret.** Keep it as the backup plan if the picture is too blurry while driving.

### Other choices (90% of shots go in)

| Choice | Average tips | Matches with 2 or more |
|---|---|---|
| **Plan as it is** | **1.81** | 82% |
| Save extra balls (fire 3, save 1) | 1.35 | 35% |
| Only shoot when holding 4 | 1.76 | 76% |
| No ball counting | 1.84 | 84% |
| Partner's balls before the side FLOWER | 1.84 | 84% |
| Partner shoots their 4, starting at 3 s | 1.86 | 86% |
| Partner shoots their 4, starting at 6 s | **1.97** | 97% |

- **Saving a ball hurts** because we can hold only 4. With 1 saved, we can pick up only 3.
- **Ball counting isn't worth building for this plan.** Small differences like 1.81 and 1.84 are within what the guessed times could change.
- **A partner who can shoot should wait until about 6 s**, after our first tip. Earlier, their balls land in a CELL that is already about to tip.

### What 3 tips would take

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

Send me these and I'll run it again.

## Not included

- **Picking up spilled balls and NECTAR.** It might be the best way to a third tip, but we don't know if the intake can take NECTAR.
- **Blocked robots, jams and low battery.** The robot code in Phase 4 has to handle those.
- **Other robots.** The simulator has no traffic.

## Run it yourself

In Android Studio, right-click `MatchSimulatorTest` and choose Run. The full report is saved to `TeamCode/build/reports/auto-simulation.txt`. To try different times, change the `EST_` numbers.
