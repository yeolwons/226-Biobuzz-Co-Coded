# Status after Phase 3

> **Start with the [README](README.md).** This page is from before Phase 3.5.
>
> **Newer:** Phase 3.5 is in [phase-3.5-fast-route.md](phase-3.5-fast-route.md), Phase 4 is in [phase-4-executor.md](phase-4-executor.md), and Phase 5 is in [phase-5-one-tip-auto.md](phase-5-one-tip-auto.md).

Written before any Phase 3.5 change. **Nothing on this branch has run on the robot.**

## Done

| Phase | What we have | Used by an auto yet? |
|---|---|---|
| 0.5 | 5 bug fixes, Path 5 moved away from the HIVE, CAD sizes in `Constants` | Yes, `ThreeTipAuto` and TeleOp |
| 1 | HIVE tip tracker and the "HIVE Test" OpMode | No |
| 2 | Planner and match simulator | No |
| 3 | 44 paths with collision checks, red and blue | No |

## What was tested, and how

All of it on a laptop. `./gradlew :TeamCode:testDebugUnitTest`: **84 tests, 0 failures.** The full robot app also builds.

| Tests | Count | What they prove |
|---|---|---|
| `PoseStorageConversionTest` | 4 | Auto to TeleOp position math |
| `ReadyToShootTest` | 2 | Waits for the turret and the shooter |
| `PathCommandsTest` | 4 | Path timeouts, with the real Pedro follower and a pretend robot |
| `CameraMountTest`, `HeightRecorderTest` | 5 | Tag height math and calibration averages |
| `HiveTrackerTest` | 20 | Tip counting, with made-up camera frames |
| `WorldStateTest`, `PlannerTest` | 31 | What we believe, and each planner rule |
| `MatchSimulatorTest` | 6 | Thousands of pretend matches all end parked, with a real path for every drive |
| `PathLibraryTest` | 12 | The CAD outline hits nothing, red matches blue |

These prove the logic does what we meant. They don't prove the robot does.

## Still a guess

- **Every time and speed** in the simulator: driving, turning, pickups (2.0 s), feeding (1.5 s for 4), settling, spin-up, tip time. Arm time isn't counted at all.
- **Tag heights** (49 in up, 34 in down), worked out from the official drawing.
- **Field size.** I assumed 144 in.
- **CAD sizes.** You said they are good, but nobody has written down a measurement.
- **How many shots go in**, from any spot.
- **Limits I chose:** 1.5 in for "HIVE is still", 65° and 16 pixels for a readable tag, 1.4 times the estimate for path timeouts.

## Open bugs

| Bug | Where | Effect |
|---|---|---|
| `ThreeTipAuto` probably can't finish in 30 s | paths about 18 s + fixed waits 11.5 s + spin-up | May not park |
| Shots 3 to 5 don't match the geometry | `ThreeTipAuto` | 10 to 14° off, cause not found |
| Flower arm may still be moving on the drive to flower 2 | `ThreeTipAuto` | Could hit the FLOWER |
| TeleOp aims at the closest CELL, not the raised one | `Robot`, `Pinpoint` | Shoots at the wrong CELL after some tips |
| TeleOp reset spot (dpad up) doesn't match the robot size | `Robot.java` | Position off by 0.3 to 0.8 in, more if the field isn't 144 in |
| Straight-line backup paths aren't collision-checked | `PathLibrary.buildLive` | Matters in Phase 4 |
| With faster feeding the simulator sometimes gets fewer tips | planner's choice of source | Shows the planner isn't always picking well |

## What we need from you

1. **Field size, wall to wall**, in inches.
2. **Where the robot starts**: which side touches the wall, and the gap if any.
3. **How many of 20 shots go in**, from each spot.
4. **Times:** 4 balls from a FLOWER, 4 balls fired, arm down and up, one HIVE tip.
5. **Is the ball counter switch wired**, and to which port?
6. **Camera and hood**, once they are built: where the lens sits, its tilt, the hood servo's name, and its safe range.
7. **GitHub access** to `jadonx/226-Biobuzz`. For now everything is on the `yeolwons` fork.
