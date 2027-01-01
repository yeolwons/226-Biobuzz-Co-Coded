# Final report

**Nothing has run on the robot.** "Passes laptop tests" means the real auto code drove a pretend robot correctly. 191 tests, 0 failures, and the robot app builds.

## 1. Ready for a first robot test?

- **One Tip: yes**, after test plan steps 1 to 5. It parks in every simulated match and drives the least.
- **Two Tip: no.** One Tip must pass on the robot first. **Adaptive: no.** Two Tip comes first, and a third tip needs 1 s pickups and feeds.

## 2. What changed in this review

- **Flower arm hold:** the arm stays down and the intake runs for **1.0 s** after the robot starts to leave a FLOWER, then lifts while driving. No time is added. **1.0 s isn't safe everywhere:** on Path 2 it lifts after 18 in (about 0.8 s), on Path 4 after 0.65 s, and on 10 rare paths after 7 to 36 in, or it could hit the HIVE, a FLOWER or a wall. It's up before parking.
- **Alliance:** a large warning shows until someone picks. **If nobody does, the robot stands still:** then nobody checked the start position either, and from a wrong start it drives into a wall.
- **TeleOp** aims at the raised CELL when the camera knows it, otherwise the closest, like before. **Dpad left** turns it off.
- **Field sizes:** every path is checked at 140.5, 141, 141.5 and 144 in. Nothing is hit. Our usual 2 in gap shrinks to 1.95 in at 141 and 1.7 in at 140.5. On Path 4 the arm can get 1.3 in from the wall if the robot is quicker than we guessed.
- **Bugs fixed, each with a test:** with a dead Pinpoint the robot drove blind at the HIVE (now it stands still). BACKUP drove 0.2 in into the wall on a 141 in field. Straightening the turret after Init made every shot miss. On Path 1 the arm could stay up. The arm could still move after 30 s (G403).

## 3. Audit

| Request | State | File | Tested |
|---|---|---|---|
| Phase 0.5 bug fixes | Done | `PoseStorage`, `AutoCommands`, `ThreeTipAuto` | Laptop |
| Tip tracker, HIVE Test, calibration | Done | `auto/hive`, `HiveTestOpMode` | Laptop |
| Planner, simulator, 10 scenarios, 1,000 random matches | Done | `auto/plan` | Laptop |
| Your route, BACKUP route, collision checks, red and blue | Done | `auto/path` | Laptop |
| Executor, test OpModes, three autos, init choices, log, README | Done | `auto`, `auto/run`, `auto/test`, `docs` | Laptop, OpModes only build |
| Turret camera in auto, TeleOp and HIVE Test. Works unplugged. | Done | `HiveWatcher`, `Limelight` | Laptop |
| Jammed intake, low battery | Partly: only noticed when the HIVE doesn't tip, or shown on the screen | `WorldState`, `PlannedAuto` | Partly |
| Fire 3, save the 4th | Built, off: it cost 0.3 tips per match | `PlannerSettings` | Laptop |
| Hood values | Missing, until you have them | `AutoConstants` | No |
| Ball counter, shooting while driving, reusing the spill | Later | None yet | No |

## 4. Numbers that are still guesses, most dangerous first

| Number | If it's wrong | How to measure it |
|---|---|---|
| Field size, 141.5 in | Drives into walls | Tape, wall to wall, both ways |
| Robot size and arm reach, CAD | Arm or corner hits something | Tape, arm up and down |
| Turret range, -90° to 270° | Hits its stop, pulls the cable | By hand, robot off |
| Arm 0.5 s (**given by you**), on a low battery | Arm hits the FLOWER | Stopwatch or slow-motion video |
| Speeding up, 60 in/s² (safe up to 120), and 75% of top speed | Arm still out near the HIVE, or late to park | Path times, Route Step Test |
| Arm hold, 1.0 s | Balls fall out | Route Step Test, paths 2 and 4 |
| Limelight: 4 in ahead, 0 left, 12 high, 35°. Tags: 49 and 34 in | Wrong CELL, or camera ignored | [Exact steps](phase-1-hive-test.md#measure-the-limelight), then HIVE Test |
| Slowest tip start, 1.2 s | A good tip looks like a miss | Shooting Spot Test log |
| Shots that go in, and RPM, at each spot | Fewer tips | 20 shots per spot |
| Pickup 2.0 s, feeding 4 balls 1.5 s | Lost time or balls | Stopwatch |

## 5. Tips and finish time (ESTIMATES)

Average of 1,000 random matches. **Before and after this review are identical.**

| Shots that go in | One Tip | Two Tip | Adaptive, today's waits | Adaptive, 1 s waits |
|---|---|---|---|---|
| 80% | 1.00, 8.7 s | 1.73, 25.5 s | 1.73, 25.6 s | 1.77, 25.5 s |
| 90% | 1.00, 8.1 s | 1.92, 24.4 s | 1.92, 25.2 s | 2.04, 25.3 s |
| 95% | 1.00, 7.9 s | 1.97, 23.4 s | 1.97, 24.8 s | 2.22, 25.3 s |

## 6. Known problems, worst first

1. **Without the camera, misses go unnoticed.** At 90% accuracy Two Tip gets 2 tips in 26% of matches, not 92%.
2. **Nothing counts balls.** If the partner's balls are missing, 2 tips drops to 28%. The intake now runs longer, so a loose ball could become a 5th (G407).
3. **Pedro's tuning page runs in every match** and may break R704.
4. **After being blocked,** the way around can pass within 0.25 in of the HIVE, or brush the far wall on BACKUP.
5. **TeleOp camera aiming:** right after a tip it uses the closest CELL until it sees tags again. If the tilt is 9° or more off, it can pick the wrong CELL.
6. **BACKUP's side FLOWER spot** is 1.75 in off. Moving it changes the route, so I left it. **`ThreeTipAuto`** is blue only, and probably too slow.

## 7. First 2 hours with the robot, then step 4 of the [test plan](robot-test-plan.md)

| Time | Do | Stop if |
|---|---|---|
| 0:00 | Measure the field and the robot, arm up and down. Turn the turret through its range by hand. | Field isn't 140.5 to 144 in, robot over 18 in, cable pulls |
| 0:20 | [Measure the Limelight](phase-1-hive-test.md#measure-the-limelight), put in its 4 numbers | It sticks out over 4.8 in from the turret's axis |
| 0:35 | **HIVE Test:** record the heights, tip it by hand 10 times | Up and down under 10 in apart, or not exactly 10 tips |
| 1:00 | Turret Aim Test, then TeleOp aiming | It hits a stop, shakes, or is over 5° off |
| 1:15 | Time the arm on a low battery. Over 0.6 s: change the number first. Then Route Step Test, path 1, no balls: 30% three times, then 60% | It touches anything, or stops over 2 in off |
| 1:45 | Path 2 at 30%, 4 balls in the corner | Balls fall out, or the arm isn't up before the corner |

## 8. What the ball counter will need

The CAD shows a switch in the transfer, on the centerline, 3.2 in ahead of center and 0.9 in above the floor. Is it on the robot? It needs one free digital port and a name in the robot configuration. Files: a new `BallCounter` subsystem, `Constants`, `AutoRobot`, `RobotHardware`, `AutoExecutor` (stop at 4, skip an empty corner), `PlannerSettings`, `MatchLog`, and `PretendRobot` with its tests.

## 9. Questions only you can answer

1. **If nobody picks an alliance, should it still shoot the 4 preloads?** That could save 20 points, but only from the right start position.
2. **Is 0.65 s on Path 4 enough?** 1.0 s leaves 1.8 in to the wall instead of 2. Should the time start when the robot starts to move, like now?
3. **May we remove Pedro's tuning library for matches?** We can't turn its page off in code. Ask an inspector about R704.
4. **Should `ThreeTipAuto` leave the Driver Station list?** After running it on red, TeleOp aims the wrong way until you reset it.
5. **Still open, both off now:** may a tip beat PARK, and may Path 1 go under the HIVE?
