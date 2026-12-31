# Phase 0.5 review: checks and camera plan

Nothing here has run on the robot. Positions are inches in the Pedro frame (0 to 144, audience wall at y = 0, blue wall at x = 144). Robot sizes are from the CAD report: **CAD, verify on robot**. They are in `robot/Constants.java`, added after this review with the team's OK. No code uses them yet.

"Far CELL" is the blue CELL away from the audience (tags 42-45). "Audience CELL" is the blue one near the audience (tags 38-41).

## Part 2.1: Robot size checks

### Clearance at every waypoint

| Waypoint | Pose | Arm | Closest wall | Gap to HIVE base |
|---|---|---|---|---|
| Start, shot 1 | 101, 135, 0° | up | far, **2.8** (G304 needs 0) | 37.3 |
| End of path 1 | 130, 135, 0° | up | far 2.8, blue 3.5 | 45.4 |
| Shot 2 | 108.5, 23, 270° | up | audience 12.5 | 22.8 |
| End of path 3 | 94, 23, 270° | down | audience 7.1 | 22.1 |
| Shot 3, flower 1 | 94, 15, 270° | down | audience **-0.9** (4.5 to the robot's body) | 30.1 |
| End of path 5 | 118.5, 93, 0° | up | blue 15.0 | 14.3 |
| Flower 2 | 125.5, 93, 0° | down | blue 2.6 | 21.3 |
| Shots 4 and 5 | 108.5, 121.5, 270° | down / up | far 15.0 | 15.2 / 20.3 |
| End of path 8 | 135, 77, 270° | up | blue 2.8 | 32.1 |
| End of path 9 | 135, 67, 270° | up | blue 2.8 | 32.1 |
| Park | 131.5, 46, 270° | up | blue 6.3 | 28.6 |

"Arm down" uses the farthest reach at any angle (15.91), because the real working angle isn't known. The -0.9 means the arm could touch the wall before the robot reaches y = 15.

### Closest pass on each path

| Path | HIVE base | Path | HIVE base |
|---|---|---|---|
| 2 | 8.1 | 8 | 8.7 |
| **5** | **about 7** (was 2.0) | 10 | 13.6 |
| 7 | 14.4 | 11 | 11.0 |

**Path 5 was moved after this review.** It used to pass 2.0 in from the HIVE base even if the robot drove perfectly. The closest point was the robot's **back-right corner**, near (107.7, 48.5) at 300°, so lifting the arm didn't help. The team approved moving the path.

Only the curve's control point changed, from (118.5, 70.5) to (126, 60). Both ends are the same. The gap is now about 7 in, and still about 3.3 in if the robot is 4 in off toward the HIVE and turned 5° wrong. The path is 2 in longer. The robot leaves the flower at a wider angle (35° from straight back, was 24°), so watch that the arm doesn't catch.

### Start contact

At y = 135 the robot's side is 2.8 in from the far wall. Touching it at 0° means y is about 137.8. If you already place the robot against the wall, the code is wrong by 2.8 in from the first moment.

### Places that assume a robot size

| Branch | File | Assumes |
|---|---|---|
| main | `robot/Robot.java:232-234` | Reset poses 7 in from both walls. CAD gives 7.5 to the back and 6.2 to the side. |
| main | `auto/PedroPaths.java` | Start y = 135, and x = 135 beside the blue wall: 9 in to the wall. |
| main | `archived/auto/AutoPaths.java:36-53` | Road Runner poses 7 to 8 in from the walls. |
| main | `robot/subsystems/pinpoint/PinpointTest.java:44` | 8 in and 6 in from the walls. |
| main | `MeepMeepTesting.java:26` | `setDimensions(12, 13)`. CAD is 12.4 wide, 17.9 long. |
| yeolwons | `robot/subsystem/Drive.java:24-36` | Reset poses 6.25, 6.5, 8.75 and 9 in from the walls. These don't agree with each other: the same side of the robot is 6.25 in some and 8.75 in others. |
| yeolwons | `Auto.java:277`, `test/PathTestAuto.java:27` | Start y = 135.25. |

### Ball counter switch and color sensor

Neither is in the code on either branch. The robot configuration isn't in the repo; it lives on the Control Hub, so look there.

## Part 2.2: Every fixed wait in ThreeTipAuto

| Wait | Time | Waiting for | Could be replaced by |
|---|---|---|---|
| Transfer, 5 shots | 1.5 s each, 7.5 s total | Balls to leave | "N balls fired" from the ball count, with 1.5 s as the timeout |
| At flower 1 | 2.0 s | POLLEN to come in | "Robot is full" or "no new ball for a moment", with 2.0 s as the timeout |
| At flower 2 | 2.0 s | Same | Same |
| Ready to shoot, 5 shots | up to 2.0 s each | Turret and shooter | Already a condition. 2.0 s is only the limit. |
| Each path, 11 | up to 4.0 s each | Reaching the end | Already a condition. 4.0 s is a placeholder limit. |
| Flower arm | none | Nothing: the code doesn't wait for the arm | Measure its travel time. The servo gives no position back. |

The two flower waits and five transfers are 11.5 s of fixed time in a 30 s auto. Ball counting is what unlocks it.

## Part 2.3: Ways to count balls

None of these uses a motor, so the 8-motor limit doesn't matter.

| | Ball counter switch | Color sensor | Flywheel RPM dips |
|---|---|---|---|
| Counts | Balls passing the transfer entrance | Same, and can tell POLLEN from NECTAR | Balls actually shot |
| Needs | One digital port | One I2C port | Nothing new |
| Loop cost | Very small | Several ms per read | None, we already read RPM |
| Main risk | Holes in the ball can make it count twice | Holes, lighting, slow reads | Balls close together look like one dip |
| Can it say how many we hold? | Counts in only | Counts in only | Counts out only |

**Recommendation:** use the switch for balls in and RPM dips for balls out. Held = in minus out. That is what "fire 3, save 1" needs, and neither one does it alone. Add the color sensor only if NECTAR turns out to matter.

**Do first:** log RPM at full loop speed while firing 4 balls, five times. If you can see 4 separate dips each time, half of this already works with no new parts.

## Part 2.4: Why shots 3 to 5 look 11 to 13° off

Rechecked with the turret 2.67 in behind center, aiming at the middle of the raised CELL's opening:

| Shot | Code | Geometry says | Difference | Misses the middle by | Opening is about |
|---|---|---|---|---|---|
| 1 | 255° | 253° | +2° | 2 in | ±9° wide |
| 2 | 215° | 219° | -4° | 3 in | ±10° |
| 3 | 205° | 195° | **+10°** | 7 in | ±12° |
| 4, 5 | -20° | -34° | **+14°** | 11 in | ±9° |

So shot 3 could still go in near the edge. Shots 4 and 5 should miss, if the robot is where the code thinks it is.

What this rules out:
- **Turret zero off:** would shift all five shots the same way. Shots 1 and 2 are fine.
- **Wrong ticks per degree:** can't be right at 255° and 215° but wrong at 205° and -20°.
- **2.8 in start error:** changes shots 3 to 5 by only 1 to 2°.

Likely causes, most likely first:
1. **The robot isn't where the code thinks after flower 1.** All the angles are multiples of 5 and arrived in the same commit as the current waypoints ("basic 3 tip auto working"), so they look tuned by eye. They may be right for where the robot really was. The arm can touch the wall at shot 3, which could twist or stop the robot.
2. **Shots 4 and 5 are aimed at the wrong CELL.** -20° is exactly the angle to the audience CELL. But 4200 RPM is the speed for the far one, so the two don't match each other.
3. **The turret slips on big moves.** It turns 225° between shots 3 and 4.
4. **Shots 3 to 5 don't really go in**, and nobody has checked them one by one.

### The test that decides it (about 15 minutes)

1. Place the robot by hand at exactly (108.5, 121.5, 270°), using a tape measure. Tip the HIVE so the far CELL is up. Shooter at 4200.
2. Shoot 5 balls with the turret at -20°, then 5 at -34°. Write down how many go in.
3. Also check with a protractor that the turret is really at those angles.

- **-34° works and -20° doesn't:** the angle is only right because the robot is somewhere else during auto. Run the auto, stop it at shot 4, and compare the tape measure to X, Y and Heading on the Driver Station.
- **-20° works:** the turret or ball path isn't what we think. Check the protractor reading and whether balls curve.

Repeat at (94, 15, 270°) with 205° and 195°.

## Part 3: Camera plan

> **Decided after this review:** the Limelight stays fixed at the front, not on the turret. The paths will turn the robot to face the HIVE instead. See `docs/phase-1-hive-test.md`.

### Main result

**No tilt fixes the front camera. It points the wrong way.** At the shooting spots the HIVE is to the right of or behind the robot, at 118°, 151°, 169° and 42° from the front. The Limelight 3A sees only 27° to each side.

**From a shooting spot, no camera position can see the tags with the HIVE tipped both ways.** The tags are on the bottom of each CELL. When the near CELL is up, both blue clusters face you. When it tips, both turn to face the other side (86 to 96° away from you). This is still useful: at a shooting spot, "I see our tags" means "the CELL I want is up".

Both positions can only be seen from beside the HIVE, roughly y = 45 to 100.

### What I used

- Limelight 3A view: 54.5° wide, 42° tall ([Limelight docs](https://docs.limelightvision.io/docs/docs-limelight/getting-started/limelight-3a)). This matches the CAD report's 42° guess.
- Official HIVE drawing. I worked out a tilt of about 30 to 33°. **Correction:** Figure 9-10 prints it, and it is exactly **30°**. It also puts our HIVE's middle at x = 84.75, where I used 84. Neither changes the conclusions.
- A tag counts as visible if all of it is in view, it is turned less than 65° away, and it is at least 16 pixels wide at 640x480. The 65° and 16 pixels are my own rule of thumb. I didn't model the HIVE frame blocking the view.

### Best mount: on the turret, tilted 35°

The turret already points at the HIVE for every shot. 34 to 40° kept all 4 tags of at least one cluster in view at every spot, even with the aim 12° off. 35° shows all 8.

| Tilt and mount | Shooting spot | Far CELL up | Audience CELL up |
|---|---|---|---|
| **49.8°, front (today)** | Start | none | none |
| | Shot 2 | none | none |
| | Shot 3 | none | none |
| | Shots 4, 5 | far 2 of 4 | none |
| **20 to 35°, front** | Start, shots 2, 3 | none | none |
| | Shots 4, 5 | audience 3 of 4 | none |
| **35°, on the turret** | Start | far 4, audience 4 | none |
| | Shot 2 | none | far 4, audience 4 |
| | Shot 3 | none | far 4, audience 4 |
| | Shots 4, 5 | far 4, audience 4 | none |
| **45 to 50°, on the turret** | Start, shots 4, 5 | far 4 | none |
| | Shots 2, 3 | none | audience 4 |

The far CELL is up for shots from the start and shots 4 and 5. The audience CELL is up for shots 2 and 3. So each spot sees tags exactly when it should shoot.

**If the turret can't carry it:** a fixed camera at the back-right, turned 140° right of front and tilted 35°, sees tags at the start and shots 2 and 3, but some only partly (2 or 3 of 4). It sees nothing at shots 4 and 5.

### Things to check before moving it

- **Size:** the robot with the arm out is limited to 24 in. Everything on the turret must stay within about 5 in of the turret's axis (4.8 today). I assumed the lens is 4 in from the axis and 12 in high. Measure the real camera.
- **Start size:** at the start the camera must point over the robot, not past it. There is only about 0.15 in of spare length.
- **Cable:** the turret turns 360°. The USB cable has to survive that.
- **Turret load:** the turret will be heavier, so retune it.
- **Flower arm:** with the camera on the turret it can only cross the bottom edge of the picture, when the turret points near the front. If the camera stays in front, a lower tilt makes the moving arm block it for longer.
- **Reading it:** the camera then turns with the turret, so its position must be worked out from the turret angle.

### Field test (no robot code, about 20 minutes)

1. Put the Limelight on a box: lens 12 in high, tilted up 35°. Open its web page on a laptop (practice only).
2. Put the lens where the turret would hold it: (97.2, 131.2) for the start, (106.0, 28.8) for shot 2, (93.0, 21.5) for shot 3, (106.2, 120.9) for shots 4 and 5. Point it at the near CELL.
3. At each spot, tip the HIVE both ways and write down the tag numbers you see.
4. Expect 8 blue tags when the near CELL is up and **none** when it is down. Any tag seen with the near CELL down means my geometry is wrong, so stop and tell us.
5. Repeat one spot at 30° and 45°.

## Not measured yet: what each one blocks

| Missing | Blocks |
|---|---|
| Robot length at start, and with the arm out | Proving we pass the 18 in and 24 in limits; the camera mount |
| Which side touches the wall at start | The correct start pose, and so every shot angle |
| Switch and color sensor installed and wired | Ball counting, "fire 3, save 1", shorter waits |
| Servo name (`flowerIntake` or `flower`) | If it is `flower`, main's auto and TeleOp fail at init. Main uses `flowerIntake`. |
| Turret zero and hard stops | Automatic aiming, the turret-mounted camera, porting the wrap code |
| Time to fire 4 balls, real auto time, usual tips | Real path timeouts, and the planner's time estimates |
| Whether we can pick up NECTAR, and what partners do | The planner's choices and the simulator's partner modes |

## Parts of yeolwons

| Part | Decision |
|---|---|
| "Turret and shooter both ready" check in `ShootCommand` | **Brought over** in fix 2, rewritten without starting other commands from inside it. |
| `ShotCalculator` (aims from position, with turret offset) | Next. Needs the CAD numbers approved, and its flight time multiplies by distance where it should divide by speed. |
| Turret wrap handling | Later. Needs the hard stops measured. |
| Reset poses | Later. They depend on robot size. |
| `Alliance` helper | Later, with red and blue support. Main already has `AllianceColor`, so we should not have both. |
| `Auto`, TeleOp and Robot | Skip. The auto never updates the turret or shooter, and the TeleOp is commented out. |
