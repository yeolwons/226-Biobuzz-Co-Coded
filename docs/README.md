# Our autonomous

Three autos that shoot, watch the HIVE, and change their plan when a shot misses or a tip comes late.

**None of this has run on the robot yet.** All times are estimates until you measure them.

## Which auto to use

| Auto | When |
|---|---|
| **One Tip Auto** | Our fallback. Use it until the others have passed their tests, or when something on the robot is unreliable. |
| **Two Tip Auto** | The normal choice, once it has passed step 7 of the test plan |
| **Adaptive Auto (3 tips)** | Once FLOWER pickups and feeding each take about 1 s. Before that it gets 2 tips, like Two Tip Auto. |
| ThreeTipAuto | The old auto. It follows a fixed list and doesn't watch the HIVE. |

## Before every match

1. Robot at its start, **turret pointing straight ahead**, arm up, 4 balls in. The turret must be straight when you press Start.
2. Press Init. Set alliance (**left = BLUE, right = RED**), start, partner and tips with the dpad. **You must do it every time. If nobody picks an alliance, the robot stands still.**
3. Check the screen: camera **OK**, battery, **Dashboard off**.
4. Agree with your partner:
   - **They leave us 4 balls:** in the audience corner, in a 2 by 2 block against the audience wall, its middle 6 in from our wall. They must be **out of the corner by 9 s**.
   - **They shoot:** not before 6 s, and done by 8 s.
   - **Neither:** use Two Tip Auto and choose "nothing we can use". A second tip is then unlikely with today's pickups (about 3 in 10 matches), and about 7 in 10 once pickups and feeds take 1 s.

## How it works

```
Limelight -> HiveTracker -> WorldState -> Planner -> AutoExecutor -> the robot
             which CELL     what we       what to    does it, step
             is up          believe       do next    by step
```

| Part | Where | Job |
|---|---|---|
| `HiveTracker` | `auto/hive` | Which CELL is up, from the height of our AprilTags |
| `WorldState` | `auto/plan` | Position, balls, CELL load, tips, time. Ignores a camera that reads wrong. |
| `Planner` | `auto/plan` | A short list of rules, first match wins. Every decision has a reason. |
| `FastPaths`, `PathLibrary` | `auto/path` | Every path, for blue. Red is turned 180°. |
| `AutoExecutor` | `auto/run` | Drives, picks up, aims, shoots. Every step has a time limit. |
| `PlannedAuto` | `auto` | Init choices, the loop and the match log, for all three autos |

Everything except `RobotHardware`, `HiveWatcher` and the OpModes also runs on a laptop.

## How to tune it

Every number is in `auto/AutoConstants.java`, with its unit in the name. Robot sizes are in `robot/Constants.java`.

| Measure this | Put it in |
|---|---|
| Field, wall to wall | `FIELD_SIZE_INCHES` |
| Flower arm, the slower of up and down | `EST_ARM_SECONDS`, now 0.5 s, given by the team. If this is too small, the arm hits the FLOWER. |
| How long the arm stays down after a FLOWER | `FLOWER_HOLD_SECONDS`, and the distances in `PathSet.armHoldInches()`. **Don't make them longer** without running the tests: the arm could hit the HIVE or a wall. |
| Limelight position and tilt ([how](phase-1-hive-test.md#measure-the-limelight)) | the four `LIMELIGHT_` numbers in `Constants.java` |
| Tag heights, from HIVE Test | the four `HIVE_..._TAGS_` numbers |
| Seconds to get 4 balls from a FLOWER | `EST_FLOWER_PICKUP_SECONDS` |
| Seconds to feed 4 balls, divided by 4 | `EST_SECONDS_PER_BALL` |
| Turret always off by the same angle | `TURRET_TRIM_DEGREES` |
| **From the last ball landing until the HIVE starts to swing**, the slowest you see | `EST_SLOWEST_TIP_START_SECONDS`, plus 0.2 s. If it's too short, the robot thinks a good tip missed and drives past the HIVE while it tips. |
| The same, but a usual one | `EST_USUAL_TIP_START_SECONDS` |
| Path times from the log | `EST_SHARE_OF_TOP_SPEED`: lower it if the real times are longer |

`EST_FLOWER_PICKUP_SECONDS` and `EST_SECONDS_PER_BALL` are also how long the robot really waits and feeds. **They are the two numbers that decide whether 3 tips is possible.**

After any change, run the laptop tests: in Android Studio, right-click `TeamCode/src/test/java` and choose Run. They check every path for collisions and play thousands of matches. Reports are in `TeamCode/build/reports`.

## Field test checklist, in order

The full version, with what counts as "stop", is in [robot-test-plan.md](robot-test-plan.md).

1. Field size and start pose, with a tape measure
2. **HIVE Test**: camera position, tag heights, tip count
3. **Turret Aim Test**, TeleOp aiming, then **Route Step Test** path 1 at 30%
4. **Route Step Test**: every other path
5. **Shooting Spot Test**: 20 shots from every spot
6. **One Tip Auto**: 5 good runs in a row
7. **Two Tip Auto**, then **Adaptive Auto**

## After a match

The log is on the Control Hub in `FIRST/data/auto-logs`. Open it in a spreadsheet. The last column says what the robot decided and why.

## TeleOp

The turret aims at the CELL that's up when the camera knows which one it is. Otherwise it aims at the closest CELL, like before. **dpad left** switches this off and on, and the screen shows which CELL it's aiming at. To start with it off, set `TELEOP_AIM_AT_RAISED_CELL` in `Constants.java` to false.

## More detail

**[Final report](final-report.md)** · [status](status.md) · [HIVE tracking](phase-1-hive-test.md) · [the route](phase-3.5-fast-route.md) · [the executor](phase-4-executor.md) · [One Tip Auto](phase-5-one-tip-auto.md) · [2 and 3 tips](phase-6-two-and-three-tips.md) · [backup route](phase-3-paths.md)
