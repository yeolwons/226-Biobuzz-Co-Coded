# Phase 4: The executor and the test OpModes

**Nothing here has run on the robot.** No match auto uses the executor yet. That's Phase 5.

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
| 3 drives fail in a row | Parks |
| Not where it should be | Drives a backup path through the open lane beside the HIVE |
| Under the HIVE with no safe way out | Stays there instead of driving into a leg |
| The HIVE is moving, or tips while feeding | Stops feeding and asks the planner again |
| Limelight missing or unplugged | Goes by shots fired and time |
| 29.9 s | Everything off |

## How it was tested

A pretend robot with a turret speed, spin-up, arm time, camera view and tipping HIVE runs the **real** executor, planner and tip tracker. 136 laptop tests pass, including:

- A perfect run gets 2 tips and parks with today's waits, and 3 tips with 1 s waits.
- Red does exactly the same as blue.
- A broken shooter, a stuck turret, a slow arm, no camera, missing balls, a robot blocked for 1 s, 4 s and for good.
- 400 matches with random trouble. All of them end switched off, and at least 90% park.

**The turret speed (300° per second) and spin-up are my guesses**, so times on the robot will differ.

## What changed from before

- **The arm:** at the side FLOWER the drive in is too short to lower the arm on the way, so the robot stops for it. That costs 0.6 s.
- **Ball limit:** nothing counts balls yet, so the planner never goes to a source with more balls than we have room for (G407).
- **Shot distance:** measured the same way TeleOp does it, because our RPM line was tuned that way.
- **The turret aims from its own axis**, 2.67 in behind the robot's center. TeleOp aims from the robot's center. The idea is also in the `yeolwons` branch (`ShotCalculator`). I wrote it new, and didn't change TeleOp.

## Things to know

- **`EST_ARM_SECONDS` must be measured before Route Step Test.** The code trusts it. If the real arm is slower, it hits the FLOWER.
- **The arm lifts while the robot starts to turn** after backing 7 in out of a FLOWER. Your brief says to retract before turning. Waiting for it would cost about 0.5 s at each FLOWER. Paths stay 2 in clear even with the arm still out.
- **Without a ball counter** the robot believes every pickup got 4. It finds out only when the HIVE doesn't tip.
- **The match log file** (section 11 of the brief) comes with the auto in Phase 5. For now the decisions and times go to the Driver Station.

## Numbers I chose

These are first guesses, all in `AutoConstants.java` under "AutoExecutor": how still the robot must be to shoot (3 in/s), the loose limits (300 RPM, 4°), blocked (1 in in 1 s), the number of tries, and when the intake turns on (24 in before the balls) and off (10 in after).
