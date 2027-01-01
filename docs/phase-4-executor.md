# Phase 4: The executor and the test OpModes

**Nothing here has run on the robot.** One Tip Auto from [Phase 5](phase-5-one-tip-auto.md) uses it.

## What was built

| Part | What it does |
|---|---|
| `auto/run/AutoExecutor.java` | Does what the planner decides, one small step per loop |
| `auto/run/AutoRobot.java` | The short list of things the executor can ask a robot |
| `auto/run/RobotHardware.java` | The real robot, made from the subsystems we already have |
| `auto/run/Aimer.java` | Turret angle and shot distance from where the robot is |
| `auto/run/HiveWatcher.java` | Limelight and tip tracker together. A missing camera doesn't stop the auto. |
| **Turret Aim Test** | Turret keeps aiming while you push the robot by hand |
| **Shooting Spot Test** | Shoots from each spot on the route and counts what went in |
| **Route Step Test** | Drives one path with its pickup at 30, 60 or 100% speed |

The three tests are in the TeleOp list, group "Test". What to do with them is in the [robot test plan](robot-test-plan.md).

## How the executor works

| Task | Steps |
|---|---|
| Collect | Drive. If the arm needs it, stop and lower the arm, then drive straight in. Pick up. |
| Shoot | Drive. Wait until everything is ready. Feed. |
| Park | Drive. Switch everything off. |

While it drives, the turret and shooter already get ready for the next shot.

**Before it shoots**, all of these must be true: the robot is nearly still, the shooter is within 150 RPM, the turret is within 1.5°, the hood is ready, the right CELL is up, and the HIVE isn't moving.

## When something goes wrong

| Problem | What it does |
|---|---|
| Not ready after 2 s (3 s for the first shot) | Shoots if it's close: 300 RPM and 4°. Otherwise it doesn't. |
| Not ready twice in a row | Stops trying to shoot, and parks |
| Blocked: moves less than 1 in for 1 s | Gives up on that path and picks another task |
| A path takes too long | Same |
| 6 drives fail in a row | Parks |
| One bad reading from the Pinpoint | Wheels wait for the next good one |
| The Pinpoint fails for 0.2 s, or a pod is unplugged | Stands still for the rest of AUTO |
| Not where it should be | Drives a backup path through the open lane beside the HIVE |
| Under the HIVE with no safe way out | Stays there instead of driving into a leg |
| The HIVE is moving, or tips while feeding | Stops feeding and asks the planner again |
| Limelight missing or unplugged | Goes by shots fired and time |
| The nose reaches a wall just before the path ends | Counts as arrived after 0.2 s |
| Blocked while the intake was already running | Assumes it got the balls and goes to shoot, so it never holds more than 4 |
| 29.9 s, or B in a test | Everything off, turret too, and it stays off |

## How it was tested

A pretend robot with a turret speed, spin-up, arm time, camera view and tipping HIVE runs the **real** executor, planner and tip tracker. 139 laptop tests pass, including:

- A perfect run gets 2 tips and parks with today's waits, and 3 tips with 1 s waits.
- Red does exactly the same as blue.
- A broken shooter, a stuck turret, a slow arm, no camera, missing balls, a robot blocked for 1 s, 4 s and for good.
- The arm is down in time at our top speed, braking as late and hard as Pedro does.
- 400 matches with random trouble and random speeds. All of them end switched off, and at least 90% park.

**The turret speed (300° per second) and spin-up are my guesses**, so times on the robot will differ.

## What changed from before

- **The arm:** on Path 1 it starts going down 58 in before the FLOWER, so the robot doesn't have to stop. Path 1 never turns and has open floor ahead. Before every other FLOWER the robot stops 9 in away and waits for the arm. At the side FLOWER that costs 0.6 s.
- **Ball limit:** nothing counts balls yet, so the planner never goes to a source with more balls than we have room for (G407).
- **Shot distance:** measured the same way TeleOp does it, because our RPM line was tuned that way.
- **The turret aims from its own axis**, 2.67 in behind the robot's center. TeleOp aims from the robot's center. The idea is also in the `yeolwons` branch (`ShotCalculator`). I wrote it new, and didn't change TeleOp.

## Things to know

- **The arm time is 0.5 s each way, given by the team.** The code trusts it, with a 20% margin. If the arm gets slower than that, for example with a low battery, it hits the FLOWER.
- **Leaving a FLOWER, the arm stays down for 1.0 s** with the intake running, so no balls fall out. Then it lifts while the robot drives. On 11 paths it lifts sooner if the robot has driven a set distance, because then it could hit something: on Path 2 that's 18 in, about 0.8 s. On Path 4 it's 0.65 s. To park, it lifts as soon as it's clear. The distances are in `PathSet.java`.
- **Without a ball counter** the robot believes every pickup got 4. It finds out only when the HIVE doesn't tip. When it isn't sure, it assumes it holds more, not fewer, because of the 4-ball limit.
- **Turn the turret straight ahead before you press Start.** Its zero is wherever it points then. After a wrong zero it can run into its hard stop.

## Numbers I chose

These are first guesses, all in `AutoConstants.java` under "AutoExecutor": how still the robot must be to shoot (3 in/s), the loose limits (300 RPM, 4°), blocked (1 in in 1 s), the number of tries, and when the intake turns on (24 in before the balls) and off (10 in after).

## Fixed after the review

The read-only reviewer compared my pretend robot with how Pedro really drives, and found problems my tests had hidden. All are fixed, each with a test:

- **At full speed the arm wasn't down in time** at the audience FLOWER. Pedro brakes much later than I had assumed.
- **B and the end of auto left the turret powered.**
- **Route Step Test turned the turret**, so the next run started with a wrong zero and could have hit the hard stop.
- After an interrupted feed it could pick up a 5th ball.
- Paths 2 and 4 in Route Step Test lifted the arm while it was still in the FLOWER.
- Backup paths didn't stop for a slow arm.
- Each corner could cost an extra second if the nose touched the wall early.
